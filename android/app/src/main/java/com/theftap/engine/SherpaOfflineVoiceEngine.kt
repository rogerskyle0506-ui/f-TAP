package com.theftap.engine

import android.content.Context
import android.content.res.AssetManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

data class SynthesizedAudioChunk(
    val pcm16: ByteArray,
    val sampleRate: Int,
    val sentenceIndex: Int,
    val totalSentences: Int
)

/**
 * Fast Streaming 100% Offline Neural Voice Engine powered by sherpa-onnx.
 * - Eliminates multi-minute waits by:
 *   - Background model pre-warming (model stays hot in RAM before you even tap)
 *   - Using up to 4 CPU cores + `maxNumSentences = 1`
 *   - Splitting long text into short sentences (avoiding quadratic VITS slowdown)
 *   - Streaming Sentence #1 straight to Android AudioTrack while Sentence #2 synthesizes in parallel
 *   - Caching recent spoken clips in volatile RAM for instant replay
 */
class SherpaOfflineVoiceEngine(context: Context) {

    private val appCtx = context.applicationContext
    private val modelLock = Any()
    private val cacheLock = Any()

    private var activeTtsInstance: Any? = null
    private var activeModelKey: String? = null
    private var activeModelIsCustomHd: Boolean = false

    @Volatile
    private var activeAudioTrack: AudioTrack? = null

    private data class CachedPcmClip(val pcm16: ByteArray, val sampleRate: Int, val label: String)
    private val phraseCache = object : LinkedHashMap<String, CachedPcmClip>(12, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedPcmClip>?): Boolean {
            return size > 10
        }
    }

    fun isAvailable(): Boolean = OfflineVoicePackManager.isSherpaRuntimePresent()

    fun isModelWarmFor(character: BartenderCharacter, useCarlinForMaleBartenders: Boolean): Boolean {
        val resolved = resolveTargetModel(character, useCarlinForMaleBartenders) ?: return false
        synchronized(modelLock) {
            return activeTtsInstance != null && activeModelKey == resolved.key
        }
    }

    fun usesCustomHdModel(character: BartenderCharacter, useCarlinForMaleBartenders: Boolean): Boolean {
        val resolved = resolveTargetModel(character, useCarlinForMaleBartenders) ?: return false
        return resolved.isCustomHd
    }

    fun stopPlaybackNow() {
        val track = activeAudioTrack
        activeAudioTrack = null
        if (track != null) {
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
    }

    fun invalidateVoiceCache() {
        stopPlaybackNow()
        synchronized(modelLock) {
            releaseInstance(activeTtsInstance)
            activeTtsInstance = null
            activeModelKey = null
            activeModelIsCustomHd = false
        }
        synchronized(cacheLock) {
            phraseCache.clear()
        }
    }

    fun release() = invalidateVoiceCache()

    /**
     * Pre-loads the active bartender's offline voice model silently on a background IO thread
     * so playback starts immediately without waiting for cold ONNX graph initialization.
     */
    suspend fun preWarm(
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true
    ): Boolean = withContext(Dispatchers.IO) {
        if (!isAvailable()) return@withContext false
        runCatching {
            OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx)
            val target = resolveTargetModel(character, useCarlinForMaleBartenders) ?: return@runCatching false
            getOrLoadExclusiveTts(target)
            true
        }.getOrDefault(false)
    }

    /**
     * Synthesizes and streams speech sentence-by-sentence directly into Android AudioTrack.
     * Plays the first sentence as soon as it is ready while synthesizing the next in parallel.
     */
    suspend fun speakStreaming(
        text: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true,
        canPlayAudioNow: () -> Boolean = { true },
        onStatus: (voiceLabel: String, statusMessage: String, isActivelySpeaking: Boolean) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isAvailable()) {
            return@withContext Result.failure(IllegalStateException("Embedded neural runtime not present."))
        }
        val cleanText = sanitizeForSpeech(text).take(1_100)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Empty script."))
        }

        try {
            OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx)
            val target = resolveTargetModel(character, useCarlinForMaleBartenders)
                ?: return@withContext Result.failure(IllegalStateException("No offline voice model found."))

            // 1. Instant RAM Cache Hit (0ms latency!)
            val cacheKey = "${target.key}|${target.sid}|${target.speed}|$cleanText"
            val cached = synchronized(cacheLock) { phraseCache[cacheKey] }
            if (cached != null) {
                if (!canPlayAudioNow()) return@withContext Result.success(cached.label)
                onStatus(cached.label, "${character.displayName} speaking...", true)
                playPcmBuffer(cached.pcm16, cached.sampleRate, canPlayAudioNow)
                onStatus(cached.label, "Finished speaking.", false)
                return@withContext Result.success(cached.label)
            }

            // 2. Warm up model if cold (clearly tell user if it's a ~100MB custom HD voice)
            val alreadyWarm = synchronized(modelLock) {
                activeTtsInstance != null && activeModelKey == target.key
            }
            if (!alreadyWarm) {
                val warmMsg = if (target.isCustomHd) {
                    "Warming up ${target.label} (first load can take up to 30s)..."
                } else {
                    "Loading ${target.label}..."
                }
                onStatus(target.label, warmMsg, false)
            }
            val tts = getOrLoadExclusiveTts(target)
            if (!isActive || !canPlayAudioNow()) return@withContext Result.success(target.label)

            // 3. Split into short low-latency sentences so VITS stays snappy
            val sentences = splitIntoFastSentences(cleanText)
            if (sentences.isEmpty()) return@withContext Result.success(target.label)

            val prepMsg = if (target.isCustomHd) {
                "Generating ${character.shortLabel}'s voice (up to 30s on custom voices)..."
            } else {
                "Generating ${character.shortLabel}'s voice..."
            }
            onStatus(target.label, prepMsg, false)

            // 4. Pipelined Producer -> Consumer Streaming via Channel + AudioTrack
            val channel = Channel<SynthesizedAudioChunk>(capacity = 3)
            val fullPcmCollector = ByteArrayOutputStream()
            var detectedSampleRate = 22050

            coroutineScope {
                val producer = launch(Dispatchers.IO) {
                    try {
                        sentences.forEachIndexed { idx, sentence ->
                            if (!isActive || !canPlayAudioNow()) return@launch
                            val (samples, sr) = invokeGenerate(tts, sentence, sid = target.sid, speed = target.speed)
                            val pcm = floatsToPcm16Bytes(samples)
                            channel.send(SynthesizedAudioChunk(pcm, sr, idx, sentences.size))
                        }
                    } finally {
                        channel.close()
                    }
                }

                var track: AudioTrack? = null
                try {
                    for (chunk in channel) {
                        if (!isActive || !canPlayAudioNow()) {
                            producer.cancel()
                            break
                        }
                        if (track == null || detectedSampleRate != chunk.sampleRate) {
                            stopPlaybackNow()
                            detectedSampleRate = chunk.sampleRate
                            track = createStreamingAudioTrack(detectedSampleRate)
                            activeAudioTrack = track
                            track.play()
                            onStatus(target.label, "${character.displayName} speaking...", true)
                        }
                        if (fullPcmCollector.size() < 4 * 1024 * 1024) {
                            fullPcmCollector.write(chunk.pcm16)
                        }
                        writePcmChunked(track, chunk.pcm16, canPlayAudioNow)
                        // Natural 140ms breath pause between sentences
                        if (chunk.sentenceIndex < chunk.totalSentences - 1 && isActive && canPlayAudioNow()) {
                            val silenceBytes = ByteArray(((detectedSampleRate * 140L) / 1000L).toInt() * 2)
                            writePcmChunked(track, silenceBytes, canPlayAudioNow)
                        }
                    }
                } finally {
                    producer.cancel()
                    stopPlaybackNow()
                }
            }

            // Cache short/medium completed clips in RAM for instant replay
            val collected = fullPcmCollector.toByteArray()
            if (isActive && collected.size in 1_024..(3 * 1024 * 1024)) {
                synchronized(cacheLock) {
                    phraseCache[cacheKey] = CachedPcmClip(collected, detectedSampleRate, target.label)
                }
            }

            onStatus(target.label, "Finished speaking.", false)
            Result.success(target.label)
        } catch (ce: CancellationException) {
            stopPlaybackNow()
            throw ce
        } catch (t: Throwable) {
            stopPlaybackNow()
            Result.failure(t)
        }
    }

    private fun playPcmBuffer(pcm16: ByteArray, sampleRate: Int, canPlayAudioNow: () -> Boolean) {
        stopPlaybackNow()
        val track = createStreamingAudioTrack(sampleRate)
        activeAudioTrack = track
        try {
            track.play()
            writePcmChunked(track, pcm16, canPlayAudioNow)
        } finally {
            stopPlaybackNow()
        }
    }

    private fun writePcmChunked(track: AudioTrack, pcm: ByteArray, canPlayAudioNow: () -> Boolean) {
        var offset = 0
        val step = 8_192
        while (offset < pcm.size) {
            if (!canPlayAudioNow() || activeAudioTrack !== track) return
            val len = minOf(step, pcm.size - offset)
            val written = track.write(pcm, offset, len)
            if (written <= 0) return
            offset += written
        }
    }

    private fun createStreamingAudioTrack(sampleRate: Int): AudioTrack {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(8_192)
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()
        return AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBuf * 2)
            .build()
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

    private fun getOrLoadExclusiveTts(target: ResolvedModelTarget): Any {
        synchronized(modelLock) {
            if (activeTtsInstance != null && activeModelKey == target.key) {
                return activeTtsInstance!!
            }
            releaseInstance(activeTtsInstance)
            activeTtsInstance = null
            activeModelKey = null
            activeModelIsCustomHd = false

            // Fast (<1ms once marked) check for tokens.txt + Piper ONNX metadata_props
            OfflineVoicePackManager.prepareVoiceDirectoryForSherpa(target.dir)

            val tokensFile = File(target.dir, "tokens.txt")
            if (!tokensFile.exists() || tokensFile.length() == 0L) {
                throw IllegalStateException("Missing tokens.txt for ${target.onnxFile.name}")
            }
            val voicesBin = File(target.dir, "voices.bin")
            val espeakDir = OfflineVoicePackManager.findEspeakDataDir(appCtx, target.dir)
                ?: throw IllegalStateException("Offline phonemizer data not extracted yet.")

            val optimalThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

            val instance = if (voicesBin.exists()) {
                createKittenOfflineTts(
                    modelPath = target.onnxFile.absolutePath,
                    voicesPath = voicesBin.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir.absolutePath,
                    numThreads = optimalThreads
                )
            } else {
                createVitsOfflineTts(
                    modelPath = target.onnxFile.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir.absolutePath,
                    numThreads = optimalThreads
                )
            }
            activeTtsInstance = instance
            activeModelKey = target.key
            activeModelIsCustomHd = target.isCustomHd
            return instance
        }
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
        /**
         * Cleans emojis/hashtags/excess punctuation and splits text into short sentences (<= 115 chars)
         * so Piper VITS synthesizes Sentence #1 fast and streams the rest while #1 is playing!
         */
        fun splitIntoFastSentences(rawText: String, maxChunkChars: Int = 115): List<String> {
            val cleaned = sanitizeForSpeech(rawText)
            if (cleaned.isEmpty()) return emptyList()

            val primaryParts = Regex("""[^.!?\u2014;\n]+[.!?]?""")
                .findAll(cleaned)
                .map { it.value.trim().trimStart('\u2014', '-', ',', ' ') }
                .filter { it.isNotEmpty() }
                .toList()
                .ifEmpty { listOf(cleaned) }

            val out = mutableListOf<String>()
            for (part in primaryParts) {
                if (part.length <= maxChunkChars) {
                    out.add(part)
                } else {
                    // Further break very long run-on sentences cleanly on commas or word boundaries
                    val subParts = part.split(Regex(""",\s+"""))
                    val buf = StringBuilder()
                    for (sub in subParts) {
                        val piece = sub.trim()
                        if (piece.isEmpty()) continue
                        if (buf.isNotEmpty() && buf.length + piece.length + 2 > maxChunkChars) {
                            out.add(buf.toString().trim())
                            buf.clear()
                        }
                        if (buf.isNotEmpty()) buf.append(", ")
                        buf.append(piece)
                    }
                    if (buf.isNotEmpty()) {
                        val rem = buf.toString().trim()
                        if (rem.length <= maxChunkChars) {
                            out.add(rem)
                        } else {
                            // Word-wrap extreme clauses
                            val words = rem.split(Regex("""\s+"""))
                            val wbuf = StringBuilder()
                            for (w in words) {
                                if (wbuf.isNotEmpty() && wbuf.length + w.length + 1 > maxChunkChars) {
                                    out.add(wbuf.toString().trim())
                                    wbuf.clear()
                                }
                                if (wbuf.isNotEmpty()) wbuf.append(' ')
                                wbuf.append(w)
                            }
                            if (wbuf.isNotEmpty()) out.add(wbuf.toString().trim())
                        }
                    }
                }
            }
            return out.filter { it.any { ch -> ch.isLetterOrDigit() } }
        }

        fun sanitizeForSpeech(raw: String): String {
            return raw
                .replace(Regex("""\[[^\]]*]"""), "") // Strip bracketed tags like [#crashout]
                .replace(Regex("""#[a-zA-Z0-9_]+"""), "")
                .replace("•", ". ")
                .replace("\n", ". ")
                .replace(Regex("""\s+"""), " ")
                .trim()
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
