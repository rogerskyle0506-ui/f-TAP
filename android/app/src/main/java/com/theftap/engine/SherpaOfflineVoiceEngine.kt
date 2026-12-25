package com.theftap.engine

import android.content.Context
import android.content.res.AssetManager
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Embedded 100% Offline Neural Voice Synthesizer powered by sherpa-onnx.
 * - Supports both:
 *   - Custom Barron Piper VITS `.onnx` voice packs (for an exact offline Donald Trump voice)
 *   - Bundled multi-speaker KittenTTS Nano FP16 model (8 human voices for all 6 bartenders)
 * - Runs completely on-device with zero internet, zero backend, and zero subscriptions.
 */
class SherpaOfflineVoiceEngine(context: Context) {

    private val appCtx = context.applicationContext
    private val lock = Any()

    private var defaultTtsInstance: Any? = null
    private var barronTtsInstance: Any? = null
    private var barronLoadedPath: String? = null

    fun isAvailable(): Boolean = OfflineVoicePackManager.isSherpaRuntimePresent()

    fun invalidateBarronCache() {
        synchronized(lock) {
            releaseInstance(barronTtsInstance)
            barronTtsInstance = null
            barronLoadedPath = null
        }
    }

    fun release() {
        synchronized(lock) {
            releaseInstance(defaultTtsInstance)
            releaseInstance(barronTtsInstance)
            defaultTtsInstance = null
            barronTtsInstance = null
            barronLoadedPath = null
        }
    }

    /**
     * Synthesizes spoken audio strictly offline into a temporary WAV file inside app cacheDir.
     * Returns Pair(wavFile, voiceLabel) on success.
     */
    suspend fun synthesizeToWav(
        text: String,
        character: BartenderCharacter
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        if (!isAvailable()) {
            return@withContext Result.failure(IllegalStateException("Embedded neural runtime not present."))
        }
        val cleanText = text.trim().take(1_200)
        if (cleanText.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Empty script."))
        }

        runCatching {
            OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx)

            // 1. Prefer Custom Barron Offline Voice Pack when The Orange Barron is active!
            if (character == BartenderCharacter.ORANGE_BARRON) {
                val barronDir = OfflineVoicePackManager.barronVoiceDir(appCtx)
                val barronOnnx = OfflineVoicePackManager.findOnnxFile(barronDir)
                if (barronOnnx != null) {
                    val tts = getOrCreateBarronTts(barronDir, barronOnnx)
                    val (samples, sampleRate) = invokeGenerate(tts, cleanText, sid = 0, speed = 0.96f)
                    val outWav = File(appCtx.cacheDir, "ftap_offline_barron.wav")
                    OfflineVoicePackManager.writePcm16Wav(samples, sampleRate, outWav)
                    return@runCatching outWav to "Offline Barron (${barronOnnx.nameWithoutExtension})"
                }
            }

            // 2. Built-In Multi-Voice Offline Neural Engine (KittenTTS Nano FP16 — 8 Human English Voices)
            val defaultDir = OfflineVoicePackManager.defaultNeuralDir(appCtx)
            val defaultOnnx = OfflineVoicePackManager.findOnnxFile(defaultDir)
                ?: throw IllegalStateException("Bundled offline neural voice model not found.")

            val tts = getOrCreateDefaultTts(defaultDir, defaultOnnx)
            val (sid, speed) = mapCharacterToDefaultSpeaker(character)
            val (samples, sampleRate) = invokeGenerate(tts, cleanText, sid = sid, speed = speed)
            val outWav = File(appCtx.cacheDir, "ftap_offline_neural.wav")
            OfflineVoicePackManager.writePcm16Wav(samples, sampleRate, outWav)
            outWav to "Offline Neural (${character.shortLabel})"
        }
    }

    /**
     * Maps our 6 bartenders onto distinct voices in KittenTTS Nano (4 male + 4 female speakers).
     */
    private fun mapCharacterToDefaultSpeaker(character: BartenderCharacter): Pair<Int, Float> = when (character) {
        BartenderCharacter.CHILL -> 0 to 0.98f         // Relaxed male
        BartenderCharacter.KAREN -> 1 to 1.06f         // Expressive female
        BartenderCharacter.EXECUTIVE -> 2 to 0.99f     // Crisp male
        BartenderCharacter.UNFILTERED -> 4 to 1.02f    // Deeper punchy male
        BartenderCharacter.HOLY_ONE -> 6 to 0.92f      // Warm gentle male
        BartenderCharacter.ORANGE_BARRON -> 4 to 0.93f // Authoritative male fallback when no custom .onnx loaded
    }

    private fun getOrCreateBarronTts(dir: File, onnxFile: File): Any {
        synchronized(lock) {
            if (barronTtsInstance != null && barronLoadedPath == onnxFile.absolutePath) {
                return barronTtsInstance!!
            }
            releaseInstance(barronTtsInstance)
            barronTtsInstance = null

            OfflineVoicePackManager.ensureTokensFile(dir)
            val tokensFile = File(dir, "tokens.txt")
            val espeakDir = OfflineVoicePackManager.findEspeakDataDir(appCtx, dir)
            val voicesBin = File(dir, "voices.bin")

            val instance = if (voicesBin.exists()) {
                createKittenOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    voicesPath = voicesBin.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir?.absolutePath.orEmpty()
                )
            } else {
                createVitsOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir?.absolutePath.orEmpty()
                )
            }
            barronTtsInstance = instance
            barronLoadedPath = onnxFile.absolutePath
            return instance
        }
    }

    private fun getOrCreateDefaultTts(dir: File, onnxFile: File): Any {
        synchronized(lock) {
            defaultTtsInstance?.let { return it }

            val tokensFile = File(dir, "tokens.txt")
            val voicesBin = File(dir, "voices.bin")
            val espeakDir = OfflineVoicePackManager.findEspeakDataDir(appCtx, dir)

            val instance = if (voicesBin.exists()) {
                createKittenOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    voicesPath = voicesBin.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir?.absolutePath.orEmpty()
                )
            } else {
                createVitsOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir?.absolutePath.orEmpty()
                )
            }
            defaultTtsInstance = instance
            return instance
        }
    }

    private fun createVitsOfflineTts(
        modelPath: String,
        tokensPath: String,
        dataDirPath: String
    ): Any {
        val vitsCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig")
        val vitsCfg = vitsCls.getDeclaredConstructor().newInstance()
        invokeSetter(vitsCfg, "setModel", String::class.java, modelPath)
        invokeSetter(vitsCfg, "setTokens", String::class.java, tokensPath)
        if (dataDirPath.isNotEmpty()) {
            invokeSetter(vitsCfg, "setDataDir", String::class.java, dataDirPath)
        }

        val modelCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsModelConfig")
        val modelCfg = modelCls.getDeclaredConstructor().newInstance()
        invokeSetter(modelCfg, "setVits", vitsCls, vitsCfg)
        invokeSetter(modelCfg, "setNumThreads", Int::class.javaPrimitiveType!!, 2)
        invokeSetter(modelCfg, "setProvider", String::class.java, "cpu")
        invokeSetter(modelCfg, "setDebug", Boolean::class.javaPrimitiveType!!, false)

        return instantiateOfflineTts(modelCls, modelCfg)
    }

    private fun createKittenOfflineTts(
        modelPath: String,
        voicesPath: String,
        tokensPath: String,
        dataDirPath: String
    ): Any {
        val kittenCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsKittenModelConfig")
        val kittenCfg = kittenCls.getDeclaredConstructor().newInstance()
        invokeSetter(kittenCfg, "setModel", String::class.java, modelPath)
        invokeSetter(kittenCfg, "setVoices", String::class.java, voicesPath)
        invokeSetter(kittenCfg, "setTokens", String::class.java, tokensPath)
        if (dataDirPath.isNotEmpty()) {
            invokeSetter(kittenCfg, "setDataDir", String::class.java, dataDirPath)
        }

        val modelCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsModelConfig")
        val modelCfg = modelCls.getDeclaredConstructor().newInstance()
        invokeSetter(modelCfg, "setKitten", kittenCls, kittenCfg)
        invokeSetter(modelCfg, "setNumThreads", Int::class.javaPrimitiveType!!, 2)
        invokeSetter(modelCfg, "setProvider", String::class.java, "cpu")
        invokeSetter(modelCfg, "setDebug", Boolean::class.javaPrimitiveType!!, false)

        return instantiateOfflineTts(modelCls, modelCfg)
    }

    private fun instantiateOfflineTts(modelCls: Class<*>, modelCfg: Any): Any {
        val ttsCfgCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTtsConfig")
        val ttsCfg = ttsCfgCls.getDeclaredConstructor().newInstance()
        invokeSetter(ttsCfg, "setModel", modelCls, modelCfg)

        val ttsCls = Class.forName("com.k2fsa.sherpa.onnx.OfflineTts")
        val ctor = ttsCls.getDeclaredConstructor(AssetManager::class.java, ttsCfgCls)
        // Passing null AssetManager tells sherpa-onnx to load directly from filesystem paths in filesDir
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
}
