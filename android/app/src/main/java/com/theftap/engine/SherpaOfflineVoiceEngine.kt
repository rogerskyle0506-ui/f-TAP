package com.theftap.engine

import android.content.Context
import android.content.res.AssetManager
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Embedded 100% Offline Neural Voice Synthesizer powered by sherpa-onnx.
 * - Supports:
 *   - Custom Orange Barron Piper VITS `.onnx` voice pack (for The Orange Barron)
 *   - Custom George Carlin Piper VITS `.onnx` voice pack (optional for male bartenders: Unfiltered, Executive, Holy One, Chill)
 *   - Bundled multi-speaker KittenTTS Nano FP16 model (8 human voices for Karen & fallback)
 * - Keeps only ONE native ONNX model loaded in RAM at a time to prevent Android low-memory kills.
 * - Automatically heals raw Piper `.onnx` metadata before native loading so custom packs never crash.
 */
class SherpaOfflineVoiceEngine(context: Context) {

    private val appCtx = context.applicationContext
    private val lock = Any()

    private var activeTtsInstance: Any? = null
    private var activeModelKey: String? = null

    fun isAvailable(): Boolean = OfflineVoicePackManager.isSherpaRuntimePresent()

    fun invalidateVoiceCache() {
        synchronized(lock) {
            releaseInstance(activeTtsInstance)
            activeTtsInstance = null
            activeModelKey = null
        }
    }

    fun release() = invalidateVoiceCache()

    suspend fun synthesizeToWav(
        text: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true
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

            // 1. Dedicated Orange Barron (Trump) Offline Voice Pack
            if (character == BartenderCharacter.ORANGE_BARRON) {
                val barronDir = OfflineVoicePackManager.barronVoiceDir(appCtx)
                val barronOnnx = OfflineVoicePackManager.findOnnxFile(barronDir)
                if (barronOnnx != null) {
                    val tts = getOrLoadExclusiveTts(key = "barron:${barronOnnx.absolutePath}", dir = barronDir, onnxFile = barronOnnx)
                    val (samples, sampleRate) = invokeGenerate(tts, cleanText, sid = 0, speed = 0.96f)
                    val outWav = File(appCtx.cacheDir, "ftap_offline_barron.wav")
                    OfflineVoicePackManager.writePcm16Wav(samples, sampleRate, outWav)
                    return@runCatching outWav to "Offline Barron"
                }
            }

            // 2. George Carlin Offline Voice Pack for Male Bartenders (Unfiltered, Executive, Holy One, Chill)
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
                    val tts = getOrLoadExclusiveTts(key = "carlin:${carlinOnnx.absolutePath}", dir = carlinDir, onnxFile = carlinOnnx)
                    val (samples, sampleRate) = invokeGenerate(tts, cleanText, sid = 0, speed = speed)
                    val outWav = File(appCtx.cacheDir, "ftap_offline_carlin.wav")
                    OfflineVoicePackManager.writePcm16Wav(samples, sampleRate, outWav)
                    return@runCatching outWav to "Offline Carlin (${character.shortLabel})"
                }
            }

            // 3. Built-In Multi-Voice Offline Neural Engine (KittenTTS Nano FP16 — Karen & Default Cast)
            val defaultDir = OfflineVoicePackManager.defaultNeuralDir(appCtx)
            val defaultOnnx = OfflineVoicePackManager.findOnnxFile(defaultDir)
                ?: throw IllegalStateException("Bundled offline neural voice model not found.")

            val tts = getOrLoadExclusiveTts(key = "default:${defaultOnnx.absolutePath}", dir = defaultDir, onnxFile = defaultOnnx)
            val (sid, speed) = mapCharacterToDefaultSpeaker(character)
            val (samples, sampleRate) = invokeGenerate(tts, cleanText, sid = sid, speed = speed)
            val outWav = File(appCtx.cacheDir, "ftap_offline_neural.wav")
            OfflineVoicePackManager.writePcm16Wav(samples, sampleRate, outWav)
            outWav to "Offline Neural (${character.shortLabel})"
        }
    }

    private fun mapCharacterToDefaultSpeaker(character: BartenderCharacter): Pair<Int, Float> = when (character) {
        BartenderCharacter.CHILL -> 0 to 0.98f
        BartenderCharacter.KAREN -> 1 to 1.06f
        BartenderCharacter.EXECUTIVE -> 2 to 0.99f
        BartenderCharacter.UNFILTERED -> 4 to 1.02f
        BartenderCharacter.HOLY_ONE -> 6 to 0.92f
        BartenderCharacter.ORANGE_BARRON -> 4 to 0.93f
    }

    /**
     * Loads the requested OfflineTts model, releasing any previously loaded native model first
     * so total native memory stays small and stable on every Android phone.
     */
    private fun getOrLoadExclusiveTts(key: String, dir: File, onnxFile: File): Any {
        synchronized(lock) {
            if (activeTtsInstance != null && activeModelKey == key) {
                return activeTtsInstance!!
            }
            releaseInstance(activeTtsInstance)
            activeTtsInstance = null
            activeModelKey = null

            // Auto-heal tokens.txt and missing Piper ONNX metadata_props right before native init!
            OfflineVoicePackManager.prepareVoiceDirectoryForSherpa(dir)

            val tokensFile = File(dir, "tokens.txt")
            if (!tokensFile.exists() || tokensFile.length() == 0L) {
                throw IllegalStateException("Missing tokens.txt for ${onnxFile.name}")
            }
            val voicesBin = File(dir, "voices.bin")
            val espeakDir = OfflineVoicePackManager.findEspeakDataDir(appCtx, dir)
                ?: throw IllegalStateException("Offline phonemizer data (espeak-ng-data) not extracted yet.")

            val instance = if (voicesBin.exists()) {
                createKittenOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    voicesPath = voicesBin.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir.absolutePath
                )
            } else {
                createVitsOfflineTts(
                    modelPath = onnxFile.absolutePath,
                    tokensPath = tokensFile.absolutePath,
                    dataDirPath = espeakDir.absolutePath
                )
            }
            activeTtsInstance = instance
            activeModelKey = key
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
        invokeSetter(vitsCfg, "setDataDir", String::class.java, dataDirPath)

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
        invokeSetter(kittenCfg, "setDataDir", String::class.java, dataDirPath)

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
