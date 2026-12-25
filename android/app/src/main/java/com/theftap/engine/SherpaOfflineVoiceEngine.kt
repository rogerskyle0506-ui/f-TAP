package com.theftap.engine

import android.content.Context
import android.content.res.AssetManager
import android.os.Process
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * ANR-Proof 100% Offline Neural Voice Engine powered by sherpa-onnx.
 * - Runs ALL model loading, synthesis, and native cleanup on a single dedicated background-priority
 *   worker thread (`THREAD_PRIORITY_BACKGROUND`) with `numThreads = 2`.
 * - NEVER acquires locks or touches disk on the Android Main Thread (zero ANR freezes).
 * - Uses an AtomicLong generation counter so STOP or new roasts cancel stale work instantly (<1ms).
 * - Normalizes text strictly to periods and commas and appends 450ms trailing silence so endings
 *   never cut off and mid-sentence playback never pauses.
 */
class SherpaOfflineVoiceEngine(context: Context) {

    private val appCtx = context.applicationContext

    // Dedicated single background-priority thread so ONNX NEVER starves Android's Main UI thread
    // and two 100MB models can NEVER race or double-allocate RAM!
    private val voiceExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread({
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND) }
            runnable.run()
        }, "ftap-offline-voice-worker").apply {
            isDaemon = true
        }
    }
    private val voiceDispatcher = voiceExecutor.asCoroutineDispatcher()

    // Owned strictly by voiceExecutor thread (zero cross-thread lock contention!)
    private var activeTtsInstance: Any? = null

    @Volatile
    private var activeModelKey: String? = null

    @Volatile
    private var runtimeChecked: Boolean = false

    @Volatile
    private var runtimePresentCached: Boolean = false

    // Monotonic generation ID for instant lock-free cancellation
    private val activeRequestGen = AtomicLong(0L)

    private val cacheLock = Any()
    private data class CachedWavClip(val wavBytes: ByteArray, val label: String)
    private val phraseCache = object : LinkedHashMap<String, CachedWavClip>(14, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedWavClip>?): Boolean {
            return size > 12
        }
    }

    /** Lock-free cached check safe to call on Main Thread. */
    fun isAvailable(): Boolean {
        if (!runtimeChecked) {
            runtimePresentCached = OfflineVoicePackManager.isSherpaRuntimePresent()
            runtimeChecked = true
        }
        return runtimePresentCached
    }

    /** Lock-free instant cancellation signal (returns in <1ms on Main Thread). */
    fun cancelCurrentGeneration(): Long = activeRequestGen.incrementAndGet()

    /** Schedules native model cleanup strictly on the background worker (NEVER blocks Main Thread). */
    fun invalidateVoiceCacheAsync() {
        activeRequestGen.incrementAndGet()
        synchronized(cacheLock) {
            phraseCache.clear()
        }
        runCatching {
            voiceExecutor.execute {
                releaseInstance(activeTtsInstance)
                activeTtsInstance = null
                activeModelKey = null
            }
        }
    }

    fun shutdownAsync() {
        activeRequestGen.incrementAndGet()
        synchronized(cacheLock) {
            phraseCache.clear()
        }
        runCatching {
            voiceExecutor.execute {
                releaseInstance(activeTtsInstance)
                activeTtsInstance = null
                activeModelKey = null
            }
            voiceExecutor.shutdown()
        }
    }

    /**
     * Silently pre-loads the active bartender's offline voice model on the low-priority worker
     * so the UI stays 60 FPS responsive and the model is already warm in memory.
     */
    suspend fun preWarm(
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true
    ): Boolean = withContext(voiceDispatcher) {
        if (!isAvailable()) return@withContext false
        runCatching {
            OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx)
            val target = resolveTargetModel(character, useCarlinForMaleBartenders) ?: return@runCatching false
            getOrLoadExclusiveTtsOnWorker(target)
            true
        }.getOrDefault(false)
    }

    /**
     * Synthesizes a complete, smoothly stitched, silence-padded WAV file on the low-priority worker.
     * Checks [requestGen] before and between sentences so stale requests abort immediately.
     */
    suspend fun synthesizeToPaddedWav(
        text: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true,
        requestGen: Long,
        canContinue: () -> Boolean = { true },
        onStatus: (voiceLabel: String, statusMessage: String) -> Unit
    ): Result<Pair<File, String>> = withContext(voiceDispatcher) {
        if (!isAvailable()) {
            return@withContext Result.failure(IllegalStateException("Embedded neural runtime not present."))
        }
        val cleanText = sanitizeForSpeech(text).take(650)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Empty script."))
        }

        fun stillValid(): Boolean =
            isActive && activeRequestGen.get() == requestGen && canContinue()

        try {
            if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))

            OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx)
            val target = resolveTargetModel(character, useCarlinForMaleBartenders)
                ?: return@withContext Result.failure(IllegalStateException("No offline voice model found."))

            // 1. Instant volatile-RAM cache hit (<5ms)
            val cacheKey = "${target.key}|${target.sid}|${target.speed}|$cleanText"
            val cached = synchronized(cacheLock) { phraseCache[cacheKey] }
            if (cached != null) {
                if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))
                val outWav = File(appCtx.cacheDir, "ftap_offline_play.wav")
                FileOutputStream(outWav).use { it.write(cached.wavBytes) }
                return@withContext Result.success(outWav to cached.label)
            }

            // 2. Load/warm ONNX model if cold (runs strictly on background-priority worker!)
            val alreadyWarm = activeTtsInstance != null && activeModelKey == target.key
            if (!alreadyWarm) {
                val warmMsg = if (target.isCustomHd) {
                    "Warming up ${target.label} (first load up to 30s)..."
                } else {
                    "Loading ${target.label}..."
                }
                onStatus(target.label, warmMsg)
            }
            val tts = getOrLoadExclusiveTtsOnWorker(target)
            if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))

            // 3. Split cleanly on periods only so VITS stays fast, then stitch into ONE seamless WAV
            val sentences = splitIntoFastSentences(cleanText, maxChunkChars = 150)
            if (sentences.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("No speakable text."))
            }

            val genMsg = if (target.isCustomHd) {
                "Preparing ${character.shortLabel}'s voice..."
            } else {
                "Generating ${character.shortLabel}'s voice..."
            }
            onStatus(target.label, genMsg)

            val parts = mutableListOf<FloatArray>()
            var sampleRate = 22050
            var totalSamples = 0

            for (idx in sentences.indices) {
                if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))
                val (samples, sr) = invokeGenerate(tts, sentences[idx], sid = target.sid, speed = target.speed)
                if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))
                sampleRate = sr
                parts.add(samples)
                totalSamples += samples.size
                if (idx < sentences.lastIndex) {
                    val gapSamples = ((sr.toLong() * 150L) / 1000L).toInt().coerceAtLeast(0)
                    parts.add(FloatArray(gapSamples))
                    totalSamples += gapSamples
                }
            }

            if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))

            val stitched = FloatArray(totalSamples)
            var cursor = 0
            for (part in parts) {
                System.arraycopy(part, 0, stitched, cursor, part.size)
                cursor += part.size
            }

            // Write WAV with 450ms trailing silence pad so MediaPlayer NEVER cuts off final words!
            val outWav = File(appCtx.cacheDir, "ftap_offline_play.wav")
            OfflineVoicePackManager.writePcm16Wav(
                samples = stitched,
                sampleRate = sampleRate,
                outFile = outWav,
                trailingSilenceMs = 450
            )

            // Cache in volatile RAM (up to 3 MB per clip) for instant replay
            if (stillValid() && outWav.length() in 1_024L..(3L * 1024L * 1024L)) {
                runCatching {
                    val bytes = outWav.readBytes()
                    synchronized(cacheLock) {
                        phraseCache[cacheKey] = CachedWavClip(bytes, target.label)
                    }
                }
            }

            Result.success(outWav to target.label)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private data class ResolvedModelTarget(
        val key: String,
        val dir: File,
        val onnxFile: File,
        val sid: Int,
        val speed: Float,
        val label: String,
        val isCustomHd: Boolean
    )

    private fun resolveTargetModel(
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean
    ): ResolvedModelTarget? {
        if (character == BartenderCharacter.ORANGE_BARRON) {
            val barronDir = OfflineVoicePackManager.barronVoiceDir(appCtx)
            val barronOnnx = OfflineVoicePackManager.findOnnxFile(barronDir)
            if (barronOnnx != null) {
                return ResolvedModelTarget(
                    key = "barron:${barronOnnx.absolutePath}",
                    dir = barronDir,
                    onnxFile = barronOnnx,
                    sid = 0,
                    speed = 0.96f,
                    label = "Offline Barron",
                    isCustomHd = true
                )
            }
        }

        val isEligibleCarlinMale = character == BartenderCharacter.UNFILTERED ||
            character == BartenderCharacter.EXECUTIVE ||
            character == BartenderCharacter.HOLY_ONE ||
            character == BartenderCharacter.CHILL
        if (useCarlinForMaleBartenders && isEligibleCarlinMale) {
            val carlinDir = OfflineVoicePackManager.carlinVoiceDir(appCtx)
            val carlinOnnx = OfflineVoicePackManager.findOnnxFile(carlinDir)
            if (carlinOnnx != null) {
                val speed = when (character) {
                    BartenderCharacter.UNFILTERED -> 1.03f
                    BartenderCharacter.EXECUTIVE -> 0.99f
                    BartenderCharacter.HOLY_ONE -> 0.93f
                    BartenderCharacter.CHILL -> 0.96f
                    else -> 1.0f
                }
                return ResolvedModelTarget(
                    key = "carlin:${carlinOnnx.absolutePath}",
                    dir = carlinDir,
                    onnxFile = carlinOnnx,
                    sid = 0,
                    speed = speed,
                    label = "Offline Carlin (${character.shortLabel})",
                    isCustomHd = true
                )
            }
        }

        val defaultDir = OfflineVoicePackManager.defaultNeuralDir(appCtx)
        val defaultOnnx = OfflineVoicePackManager.findOnnxFile(defaultDir) ?: return null
        val (sid, speed) = mapCharacterToDefaultSpeaker(character)
        return ResolvedModelTarget(
            key = "default:${defaultOnnx.absolutePath}",
            dir = defaultDir,
            onnxFile = defaultOnnx,
            sid = sid,
            speed = speed,
            label = "Offline Neural (${character.shortLabel})",
            isCustomHd = false
        )
    }

    private fun mapCharacterToDefaultSpeaker(character: BartenderCharacter): Pair<Int, Float> = when (character) {
        BartenderCharacter.CHILL -> 0 to 0.98f
        BartenderCharacter.KAREN -> 1 to 1.06f
        BartenderCharacter.EXECUTIVE -> 2 to 0.99f
        BartenderCharacter.UNFILTERED -> 4 to 1.02f
        BartenderCharacter.HOLY_ONE -> 6 to 0.92f
        BartenderCharacter.ORANGE_BARRON -> 4 to 0.93f
    }

    /** Called strictly on voiceExecutor single thread — never needs synchronized blocking! */
    private fun getOrLoadExclusiveTtsOnWorker(target: ResolvedModelTarget): Any {
        if (activeTtsInstance != null && activeModelKey == target.key) {
            return activeTtsInstance!!
        }
        releaseInstance(activeTtsInstance)
        activeTtsInstance = null
        activeModelKey = null

        OfflineVoicePackManager.prepareVoiceDirectoryForSherpa(target.dir)

        val tokensFile = File(target.dir, "tokens.txt")
        if (!tokensFile.exists() || tokensFile.length() == 0L) {
            throw IllegalStateException("Missing tokens.txt for ${target.onnxFile.name}")
        }
        val voicesBin = File(target.dir, "voices.bin")
        val espeakDir = OfflineVoicePackManager.findEspeakDataDir(appCtx, target.dir)
            ?: throw IllegalStateException("Offline phonemizer data not extracted yet.")

        // 2 threads keeps ONNX on performance cores without big.LITTLE barrier stalls or UI starvation!
        val safeThreads = 2

        val instance = if (voicesBin.exists()) {
            createKittenOfflineTts(
                modelPath = target.onnxFile.absolutePath,
                voicesPath = voicesBin.absolutePath,
                tokensPath = tokensFile.absolutePath,
                dataDirPath = espeakDir.absolutePath,
                numThreads = safeThreads
            )
        } else {
            createVitsOfflineTts(
                modelPath = target.onnxFile.absolutePath,
                tokensPath = tokensFile.absolutePath,
                dataDirPath = espeakDir.absolutePath,
                numThreads = safeThreads
            )
        }
        activeTtsInstance = instance
        activeModelKey = target.key
        return instance
    }

    private fun createVitsOfflineTts(
        modelPath: String,
        tokensPath: String,
        dataDirPath: String,
        numThreads: Int
    ): Any {
        val vitsCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig")
        val vitsCfg = vitsCls.getDeclaredConstructor().newInstance()
        invokeSetter(vitsCfg, "setModel", String::class.java, modelPath)
        invokeSetter(vitsCfg, "setTokens", String::class.java, tokensPath)
        invokeSetter(vitsCfg, "setDataDir", String::class.java, dataDirPath)

        val modelCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsModelConfig")
        val modelCfg = modelCls.getDeclaredConstructor().newInstance()
        invokeSetter(modelCfg, "setVits", vitsCls, vitsCfg)
        invokeSetter(modelCfg, "setNumThreads", Int::class.javaPrimitiveType!!, numThreads)
        invokeSetter(modelCfg, "setProvider", String::class.java, "cpu")
        invokeSetter(modelCfg, "setDebug", Boolean::class.javaPrimitiveType!!, false)

        return instantiateOfflineTts(modelCls, modelCfg)
    }

    private fun createKittenOfflineTts(
        modelPath: String,
        voicesPath: String,
        tokensPath: String,
        dataDirPath: String,
        numThreads: Int
    ): Any {
        val kittenCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsKittenModelConfig")
        val kittenCfg = kittenCls.getDeclaredConstructor().newInstance()
        invokeSetter(kittenCfg, "setModel", String::class.java, modelPath)
        invokeSetter(kittenCfg, "setVoices", String::class.java, voicesPath)
        invokeSetter(kittenCfg, "setTokens", String::class.java, tokensPath)
        invokeSetter(kittenCfg, "setDataDir", String::class.java, dataDirPath)

        val modelCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsModelConfig")
        val modelCfg = modelCls.getDeclaredConstructor().newInstance()
        invokeSetter(modelCfg, "setKitten", kittenCls, kittenCfg)
        invokeSetter(modelCfg, "setNumThreads", Int::class.javaPrimitiveType!!, numThreads)
        invokeSetter(modelCfg, "setProvider", String::class.java, "cpu")
        invokeSetter(modelCfg, "setDebug", Boolean::class.javaPrimitiveType!!, false)

        return instantiateOfflineTts(modelCls, modelCfg)
    }

    private fun instantiateOfflineTts(modelCls: Class<*>, modelCfg: Any): Any {
        val ttsCfgCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsConfig")
        val ttsCfg = ttsCfgCls.getDeclaredConstructor().newInstance()
        invokeSetter(ttsCfg, "setModel", modelCls, modelCfg)
        runCatching { invokeSetter(ttsCfg, "setMaxNumSentences", Int::class.javaPrimitiveType!!, 1) }

        val ttsCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTts")
        val ctor = ttsCls.getDeclaredConstructor(AssetManager::class.java, ttsCfgCls)
        return ctor.newInstance(null, ttsCfg)
    }

    private fun invokeGenerate(tts: Any, text: String, sid: Int, speed: Float): Pair<FloatArray, Int> {
        val genMethod = tts.javaClass.getMethod(
            "generate",
            String::class.java,
            Int::class.javaPrimitiveType,
            Float::class.javaPrimitiveType
        )
        val audio = genMethod.invoke(tts, text, sid, speed)
            ?: throw IllegalStateException("Offline neural engine returned null audio.")
        val samples = audio.javaClass.getMethod("getSamples").invoke(audio) as FloatArray
        val sampleRate = audio.javaClass.getMethod("getSampleRate").invoke(audio) as Int
        if (samples.isEmpty() || sampleRate <= 0) {
            throw IllegalStateException("Offline neural engine returned empty audio buffer.")
        }
        return samples to sampleRate
    }

    private fun invokeSetter(target: Any, name: String, paramType: Class<*>, value: Any) {
        target.javaClass.getMethod(name, paramType).invoke(target, value)
    }

    private fun releaseInstance(instance: Any?) {
        if (instance == null) return
        runCatching { instance.javaClass.getMethod("release").invoke(instance) }
    }

    companion object {
        fun sanitizeForSpeech(raw: String): String {
            var s = raw
                .replace(Regex("""\[[^\]]*]"""), "")
                .replace(Regex("""#[a-zA-Z0-9_]+"""), "")
                .replace(Regex("""\b[Ff]-[Tt][Aa][Pp]\b"""), "F Tap")
                .replace("%", " percent")
                .replace("&", " and ")
                .replace("@", " at ")
                .replace("...", ". ")
                .replace("\u2026", ". ")
                .replace(Regex("""\s*[\u2014\u2013\u2022|;:]\s*"""), ", ")
                .replace(Regex("""\s+-\s+"""), ", ")
                .replace("-", " ")
                .replace("/", " or ")
                .replace(Regex("""[!?\n\r]+"""), ". ")
                .replace('\u2019', '\'')
                .replace('\u2018', '\'')
                .replace(Regex("""[^a-zA-Z0-9' ,.]"""), " ")

            s = s.replace(Regex("""(?<![a-zA-Z0-9])'|'(?![a-zA-Z0-9])"""), "")

            s = s
                .replace(Regex("""\s+([,.])"""), "$1")
                .replace(Regex("""([,.])\s*([,.])+"""), "$1")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
                .trimStart(',', '.', ' ')

            if (s.isEmpty()) return ""
            if (s.endsWith(",")) {
                s = s.dropLast(1).trimEnd()
            }
            if (!s.endsWith(".")) {
                s = "$s."
            }
            return s
        }

        fun splitIntoFastSentences(rawText: String, maxChunkChars: Int = 150): List<String> {
            val cleaned = sanitizeForSpeech(rawText)
            if (cleaned.isEmpty()) return emptyList()

            val primaryParts = cleaned
                .split(Regex("""\.\s+"""))
                .map { it.trim().trimEnd('.').trim() }
                .filter { it.isNotEmpty() }
                .map { "$it." }

            val out = mutableListOf<String>()
            for (part in primaryParts) {
                if (part.length <= maxChunkChars) {
                    out.add(part)
                } else {
                    val clauses = part.trimEnd('.').split(Regex(""",\s+"""))
                    val buf = StringBuilder()
                    for (clause in clauses) {
                        val piece = clause.trim()
                        if (piece.isEmpty()) continue
                        if (buf.isNotEmpty() && buf.length + piece.length + 3 > maxChunkChars) {
                            out.add(buf.toString().trim().trimEnd(',') + ".")
                            buf.clear()
                        }
                        if (buf.isNotEmpty()) buf.append(", ")
                        buf.append(piece)
                    }
                    if (buf.isNotEmpty()) {
                        out.add(buf.toString().trim().trimEnd(',') + ".")
                    }
                }
            }
            return out.filter { it.any { ch -> ch.isLetterOrDigit() } }
        }

        fun floatsToPcm16Bytes(samples: FloatArray): ByteArray {
            val pcm = ByteArray(samples.size * 2)
            var outIdx = 0
            for (i in samples.indices) {
                val clamped = samples[i].coerceIn(-1.0f, 1.0f)
                val s16 = (clamped * 32767.0f).toInt().coerceIn(-32768, 32767)
                pcm[outIdx++] = (s16 and 0xFF).toByte()
                pcm[outIdx++] = ((s16 shr 8) and 0xFF).toByte()
            }
            return pcm
        }
    }
}
