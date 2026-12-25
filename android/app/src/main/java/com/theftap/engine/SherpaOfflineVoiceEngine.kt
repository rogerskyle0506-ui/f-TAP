package com.theftap.engine

import android.content.Context
import android.content.res.AssetManager
import android.os.Process
import com.theftap.model.BartenderCharacter
import com.theftap.model.OfflineVoiceSlot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.sqrt

data class OfflineSpeechClip(
    val wavFile: File,
    val label: String,
    val mouthEnvelope: BooleanArray,
    val envelopeFrameMs: Int = 60,
    val fallbackNotice: String? = null
)

/**
 * High-speed offline neural speech synthesizer powered by sherpa-onnx.
 * - Runs all model loading & inference on a single background-priority worker thread (never blocks UI).
 * - Uses up to 4 CPU threads with background scheduling priority for fast synthesis on octa-core phones.
 * - Caches synthesized clips in RAM and an LRU disk cache (`cacheDir/voice_cache/`, 25 MB cap) for instant replay.
 * - Generates a 60 ms RMS speech envelope so the bartender's mouth opens and closes with the real audio.
 */
class SherpaOfflineVoiceEngine(context: Context) {

    private val appCtx = context.applicationContext

    // Dedicated worker thread at THREAD_PRIORITY_DEFAULT (0): stays in Android's foreground CPU
    // cgroup (100% full clock speed & big cores, avoiding the 5-10x background-cgroup throttle)
    // while never blocking the Main UI thread (which runs at higher priority -4).
    private val voiceExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread({
            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT) }
            runnable.run()
        }, "ftap-offline-voice-worker").apply {
            isDaemon = true
        }
    }
    private val voiceDispatcher = voiceExecutor.asCoroutineDispatcher()

    private var activeTtsInstance: Any? = null

    @Volatile
    private var activeModelKey: String? = null

    @Volatile
    private var runtimeChecked: Boolean = false

    @Volatile
    private var runtimePresentCached: Boolean = false

    private val activeRequestGen = AtomicLong(0L)

    private val cacheLock = Any()
    private data class CachedClip(val wavFile: File, val label: String, val mouthEnvelope: BooleanArray)
    private val phraseCache = object : LinkedHashMap<String, CachedClip>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedClip>?): Boolean {
            return size > 16
        }
    }

    fun isAvailable(): Boolean {
        if (!runtimeChecked) {
            runtimePresentCached = OfflineVoicePackManager.isSherpaRuntimePresent()
            runtimeChecked = true
        }
        return runtimePresentCached
    }

    fun cancelCurrentGeneration(): Long = activeRequestGen.incrementAndGet()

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
                runCatching { voiceCacheDir().deleteRecursively() }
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

    suspend fun synthesizeToClip(
        text: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true,
        requestGen: Long,
        canContinue: () -> Boolean = { true },
        onStatus: (voiceLabel: String, statusMessage: String) -> Unit
    ): Result<OfflineSpeechClip> = withContext(voiceDispatcher) {
        if (!isAvailable()) {
            return@withContext Result.failure(IllegalStateException("Embedded neural runtime not present."))
        }
        val cleanText = trimForFastSpeech(sanitizeForSpeech(text), maxChars = 260)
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

            val cacheKey = "${target.key}|${target.sid}|${target.speed}|$cleanText"

            // 1. Instant RAM Cache Hit (<1ms)
            val memHit = synchronized(cacheLock) { phraseCache[cacheKey] }
            if (memHit != null && memHit.wavFile.exists() && memHit.wavFile.length() > 44L) {
                if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))
                return@withContext Result.success(
                    OfflineSpeechClip(memHit.wavFile, memHit.label, memHit.mouthEnvelope, MOUTH_FRAME_MS)
                )
            }

            // 2. Persistent Disk Cache Hit (<15ms — survives app restarts!)
            val hash = sha1Hex(cacheKey)
            val cacheDir = voiceCacheDir()
            val cachedWav = File(cacheDir, "$hash.wav")
            val cachedEnv = File(cacheDir, "$hash.env")
            if (cachedWav.exists() && cachedWav.length() > 512L) {
                if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))
                cachedWav.setLastModified(System.currentTimeMillis())
                val env = readEnvelopeFile(cachedEnv)
                synchronized(cacheLock) {
                    phraseCache[cacheKey] = CachedClip(cachedWav, target.label, env)
                }
                return@withContext Result.success(
                    OfflineSpeechClip(cachedWav, target.label, env, MOUTH_FRAME_MS)
                )
            }

            // 3. Load / warm ONNX model & synthesize sentences; if a custom voice pack fails
            //    (e.g. incompatible quantized ONNX op), automatically fall back to built-in offline human voice!
            val sentences = splitIntoFastSentences(cleanText, maxChunkChars = 150)
            if (sentences.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("No speakable text."))
            }

            var activeTarget = target
            var fallbackNotice: String? = null
            var synthPair = runSynthesisForTarget(activeTarget, sentences, character, ::stillValid, onStatus)

            if (synthPair.isFailure && activeTarget.isCustomHd) {
                val err = synthPair.exceptionOrNull()
                if (err is CancellationException) throw err
                val reason = describeRootCause(err)
                val builtIn = resolveDefaultBuiltInTarget(character)
                if (builtIn != null && stillValid()) {
                    fallbackNotice = "${activeTarget.label} failed ($reason) — using built-in offline voice"
                    onStatus(builtIn.label, fallbackNotice)
                    activeTarget = builtIn
                    synthPair = runSynthesisForTarget(builtIn, sentences, character, ::stillValid, onStatus)
                }
            }

            val (parts, sampleRate, totalSamples, elapsedMs) = synthPair.getOrElse { err ->
                if (err is CancellationException) throw err
                return@withContext Result.failure(IllegalStateException(describeRootCause(err), err))
            }

            if (!stillValid()) return@withContext Result.failure(CancellationException("Cancelled"))

            val stitched = FloatArray(totalSamples)
            var cursor = 0
            for (part in parts) {
                System.arraycopy(part, 0, stitched, cursor, part.size)
                cursor += part.size
            }

            // Compute exact 60 ms RMS amplitude mouth-open envelope for real-time lip-sync!
            val mouthEnvelope = buildMouthEnvelope(stitched, sampleRate, MOUTH_FRAME_MS)

            // Write WAV with 450 ms trailing silence pad so endings never cut off
            val tmpWav = File(cacheDir, "$hash.tmp")
            OfflineVoicePackManager.writePcm16Wav(
                samples = stitched,
                sampleRate = sampleRate,
                outFile = tmpWav,
                trailingSilenceMs = 450
            )
            if (!tmpWav.renameTo(cachedWav)) {
                tmpWav.copyTo(cachedWav, overwrite = true)
                tmpWav.delete()
            }
            writeEnvelopeFile(cachedEnv, mouthEnvelope)
            pruneDiskCacheIfNeeded(cacheDir, MAX_DISK_CACHE_BYTES)

            if (fallbackNotice == null) {
                synchronized(cacheLock) {
                    phraseCache[cacheKey] = CachedClip(cachedWav, activeTarget.label, mouthEnvelope)
                }
            }

            val readyNote = fallbackNotice ?: "${character.displayName} speaking (${String.format("%.1f", elapsedMs / 1000.0)}s)..."
            Result.success(
                OfflineSpeechClip(
                    wavFile = cachedWav,
                    label = activeTarget.label,
                    mouthEnvelope = mouthEnvelope,
                    envelopeFrameMs = MOUTH_FRAME_MS,
                    fallbackNotice = readyNote
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Result.failure(IllegalStateException(describeRootCause(t), t))
        }
    }

    private data class SynthesizedParts(
        val parts: List<FloatArray>,
        val sampleRate: Int,
        val totalSamples: Int,
        val elapsedMs: Long
    )

    private fun runSynthesisForTarget(
        target: ResolvedModelTarget,
        sentences: List<String>,
        character: BartenderCharacter,
        stillValid: () -> Boolean,
        onStatus: (voiceLabel: String, statusMessage: String) -> Unit
    ): Result<SynthesizedParts> = runCatching {
        val t0 = System.currentTimeMillis()
        val alreadyWarm = activeTtsInstance != null && activeModelKey == target.key
        if (!alreadyWarm) {
            onStatus(target.label, "Loading ${target.label} model...")
        }
        val tts = getOrLoadExclusiveTtsOnWorker(target)
        if (!stillValid()) throw CancellationException("Cancelled")

        val parts = mutableListOf<FloatArray>()
        var sampleRate = 22050
        var totalSamples = 0

        for (idx in sentences.indices) {
            if (!stillValid()) throw CancellationException("Cancelled")
            val stepLabel = if (sentences.size > 1) {
                "Generating ${character.shortLabel}'s voice (${idx + 1}/${sentences.size})..."
            } else {
                "Generating ${character.shortLabel}'s voice..."
            }
            onStatus(target.label, stepLabel)
            val (samples, sr) = invokeGenerate(tts, sentences[idx], sid = target.sid, speed = target.speed)
            if (!stillValid()) throw CancellationException("Cancelled")
            sampleRate = sr
            parts.add(samples)
            totalSamples += samples.size
            if (idx < sentences.lastIndex) {
                val gapSamples = ((sr.toLong() * 140L) / 1000L).toInt().coerceAtLeast(0)
                parts.add(FloatArray(gapSamples))
                totalSamples += gapSamples
            }
        }
        val elapsedMs = (System.currentTimeMillis() - t0).coerceAtLeast(1L)
        SynthesizedParts(parts, sampleRate, totalSamples, elapsedMs)
    }

    private fun resolveDefaultBuiltInTarget(character: BartenderCharacter): ResolvedModelTarget? {
        val defaultDir = OfflineVoicePackManager.defaultNeuralDir(appCtx)
        val defaultOnnx = OfflineVoicePackManager.findOnnxFile(defaultDir) ?: return null
        val (sid, speed) = mapCharacterToDefaultSpeaker(character)
        return ResolvedModelTarget(
            key = "default:${defaultOnnx.absolutePath}:${defaultOnnx.length()}",
            dir = defaultDir,
            onnxFile = defaultOnnx,
            sid = sid,
            speed = speed,
            label = "Offline Neural (${character.shortLabel})",
            isCustomHd = false
        )
    }

    private fun describeRootCause(t: Throwable?): String {
        var cur = t
        while (cur is java.lang.reflect.InvocationTargetException && cur.targetException != null) {
            cur = cur.targetException
        }
        val msg = cur?.localizedMessage?.trim().orEmpty()
        return if (msg.isNotEmpty()) msg.take(72) else (cur?.javaClass?.simpleName ?: "unknown error")
    }

    private fun voiceCacheDir(): File =
        File(appCtx.cacheDir, "voice_cache").apply { if (!exists()) mkdirs() }

    private fun pruneDiskCacheIfNeeded(dir: File, maxBytes: Long) {
        val wavs = dir.listFiles { f -> f.isFile && f.name.endsWith(".wav") } ?: return
        var total = wavs.sumOf { it.length() }
        if (total <= maxBytes) return
        val oldestFirst = wavs.sortedBy { it.lastModified() }
        for (f in oldestFirst) {
            if (total <= maxBytes) break
            total -= f.length()
            val env = File(dir, f.nameWithoutExtension + ".env")
            runCatching { f.delete() }
            runCatching { env.delete() }
        }
    }

    private fun writeEnvelopeFile(file: File, env: BooleanArray) {
        runCatching {
            val bytes = ByteArray(env.size) { i -> if (env[i]) 1 else 0 }
            FileOutputStream(file).use { it.write(bytes) }
        }
    }

    private fun readEnvelopeFile(file: File): BooleanArray {
        if (!file.exists() || file.length() <= 0L || file.length() > 20_000L) return BooleanArray(0)
        return runCatching {
            val bytes = file.readBytes()
            BooleanArray(bytes.size) { i -> bytes[i] != 0.toByte() }
        }.getOrDefault(BooleanArray(0))
    }

    private fun sha1Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-1").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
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
        val dedicatedSlot = OfflineVoiceSlot.forCharacter(character)
        if (dedicatedSlot != null) {
            val slotDir = OfflineVoicePackManager.slotDir(appCtx, dedicatedSlot)
            val slotOnnx = OfflineVoicePackManager.findOnnxFile(slotDir)
            if (slotOnnx != null) {
                val speed = when (character) {
                    BartenderCharacter.ORANGE_BARRON -> 0.96f
                    BartenderCharacter.DONUT_DAD -> 0.96f
                    BartenderCharacter.SLIM_LYRICIST -> 1.08f
                    BartenderCharacter.EL_SKATER -> 1.04f
                    BartenderCharacter.B_MODE -> 1.02f
                    BartenderCharacter.J_CORE -> 0.98f
                    else -> 1.0f
                }
                return ResolvedModelTarget(
                    key = "${dedicatedSlot.id}:${slotOnnx.absolutePath}:${slotOnnx.length()}",
                    dir = slotDir,
                    onnxFile = slotOnnx,
                    sid = 0,
                    speed = speed,
                    label = "Offline ${character.shortLabel}",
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
                    key = "carlin:${carlinOnnx.absolutePath}:${carlinOnnx.length()}",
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
            key = "default:${defaultOnnx.absolutePath}:${defaultOnnx.length()}",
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
        BartenderCharacter.DONUT_DAD -> 6 to 0.95f
        BartenderCharacter.SLIM_LYRICIST -> 4 to 1.09f
        BartenderCharacter.EL_SKATER -> 0 to 1.07f
        BartenderCharacter.B_MODE -> 3 to 1.05f
        BartenderCharacter.J_CORE -> 2 to 0.97f
    }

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

        // Use up to 4 foreground CPU threads so octa-core ARM chips finish synthesis much faster
        val fastThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

        val instance = if (voicesBin.exists()) {
            createKittenOfflineTts(
                modelPath = target.onnxFile.absolutePath,
                voicesPath = voicesBin.absolutePath,
                tokensPath = tokensFile.absolutePath,
                dataDirPath = espeakDir.absolutePath,
                numThreads = fastThreads
            )
        } else {
            createVitsOfflineTts(
                modelPath = target.onnxFile.absolutePath,
                tokensPath = tokensFile.absolutePath,
                dataDirPath = espeakDir.absolutePath,
                numThreads = fastThreads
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
        const val MOUTH_FRAME_MS = 60
        private const val MAX_DISK_CACHE_BYTES = 25L * 1024L * 1024L

        // Pre-compiled speech regexes (zero per-call pattern compilation)
        private val RE_BRACKETS = Regex("""\[[^\]]*]""")
        private val RE_HASHTAG = Regex("""#[a-zA-Z0-9_]+""")
        private val RE_FTAP = Regex("""\b[Ff]-[Tt][Aa][Pp]\b""")
        private val RE_DASH_PUNCT = Regex("""\s*[\u2014\u2013\u2022|;:]\s*""")
        private val RE_SPACED_HYPHEN = Regex("""\s+-\s+""")
        private val RE_END_PUNCT = Regex("""[!?\n\r]+""")
        private val RE_NON_SPEECH = Regex("""[^a-zA-Z0-9' ,.]""")
        private val RE_STRAY_APOS = Regex("""(?<![a-zA-Z0-9])'|'(?![a-zA-Z0-9])""")
        private val RE_SPACE_BEFORE_PUNCT = Regex("""\s+([,.])""")
        private val RE_DUP_PUNCT = Regex("""([,.])\s*([,.])+""")
        private val RE_MULTI_SPACE = Regex("""\s{2,}""")
        private val RE_SENTENCE_SPLIT = Regex("""\.\s+""")
        private val RE_COMMA_SPLIT = Regex(""",\s+""")

        /**
         * Builds a compact per-frame mouth-open envelope from raw PCM audio samples so lip-sync
         * matches real spoken syllables and closes naturally during pauses.
         */
        fun buildMouthEnvelope(
            samples: FloatArray,
            sampleRate: Int,
            frameMs: Int = MOUTH_FRAME_MS
        ): BooleanArray {
            if (samples.isEmpty() || sampleRate <= 0 || frameMs <= 0) return BooleanArray(0)
            val samplesPerFrame = ((sampleRate.toLong() * frameMs.toLong()) / 1000L).toInt().coerceAtLeast(1)
            val frameCount = ((samples.size + samplesPerFrame - 1) / samplesPerFrame).coerceAtLeast(1)
            val rmsValues = FloatArray(frameCount)
            var peakRms = 0f

            for (f in 0 until frameCount) {
                val start = f * samplesPerFrame
                val end = minOf(start + samplesPerFrame, samples.size)
                var sumSq = 0.0
                for (i in start until end) {
                    val v = samples[i].toDouble()
                    sumSq += v * v
                }
                val rms = sqrt(sumSq / (end - start).coerceAtLeast(1)).toFloat()
                rmsValues[f] = rms
                if (rms > peakRms) peakRms = rms
            }

            if (peakRms < 0.008f) return BooleanArray(frameCount) { false }
            val threshold = (peakRms * 0.14f).coerceAtLeast(0.015f)
            val out = BooleanArray(frameCount)
            var consecutiveOpen = 0
            for (f in 0 until frameCount) {
                val active = rmsValues[f] >= threshold
                if (active) {
                    // Gently close mouth for 1 frame after 4 consecutive open frames for natural syllable flapping
                    consecutiveOpen++
                    out[f] = (consecutiveOpen % 5 != 0)
                } else {
                    consecutiveOpen = 0
                    out[f] = false
                }
            }
            return out
        }

        /**
         * Trims overly long scripts cleanly at a sentence boundary so offline synthesis stays snappy
         * without ever cutting a sentence off mid-thought.
         */
        fun trimForFastSpeech(cleaned: String, maxChars: Int = 260): String {
            if (cleaned.length <= maxChars) return cleaned
            val sentences = cleaned.split(RE_SENTENCE_SPLIT)
                .map { it.trim().trimEnd('.').trim() }
                .filter { it.isNotEmpty() }
            if (sentences.isEmpty()) return cleaned.take(maxChars).trimEnd(',', ' ') + "."
            val sb = StringBuilder()
            for (s in sentences) {
                val piece = "$s."
                if (sb.isNotEmpty() && sb.length + 1 + piece.length > maxChars) break
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(piece)
            }
            return if (sb.isNotEmpty()) sb.toString() else (sentences.first().take(maxChars).trimEnd(',', ' ') + ".")
        }

        fun sanitizeForSpeech(raw: String): String {
            var s = raw
                .replace(RE_BRACKETS, "")
                .replace(RE_HASHTAG, "")
                .replace(RE_FTAP, "F Tap")
                .replace("%", " percent")
                .replace("&", " and ")
                .replace("@", " at ")
                .replace("...", ". ")
                .replace("\u2026", ". ")
                .replace(RE_DASH_PUNCT, ", ")
                .replace(RE_SPACED_HYPHEN, ", ")
                .replace("-", " ")
                .replace("/", " or ")
                .replace(RE_END_PUNCT, ". ")
                .replace('\u2019', '\'')
                .replace('\u2018', '\'')
                .replace(RE_NON_SPEECH, " ")

            s = s.replace(RE_STRAY_APOS, "")

            s = s
                .replace(RE_SPACE_BEFORE_PUNCT, "$1")
                .replace(RE_DUP_PUNCT, "$1")
                .replace(RE_MULTI_SPACE, " ")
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
                .split(RE_SENTENCE_SPLIT)
                .map { it.trim().trimEnd('.').trim() }
                .filter { it.isNotEmpty() }
                .map { "$it." }

            val out = mutableListOf<String>()
            for (part in primaryParts) {
                if (part.length <= maxChunkChars) {
                    out.add(part)
                } else {
                    val clauses = part.trimEnd('.').split(RE_COMMA_SPLIT)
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
