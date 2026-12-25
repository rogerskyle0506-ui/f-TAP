package com.theftap.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import java.util.UUID

data class NeuralVoiceRequestConfig(
    val baseUrl: String = "",
    val model: String = "tts-1",
    val apiKey: String = "",
    val barronVoiceId: String = "trump",
    val useCarlinForMaleBartenders: Boolean = true
)

/**
 * 3-LAYER BARTENDER VOICE ENGINE
 * - Layer 1: Neural Voice Server / Trump Voice Cloner (/v1/audio/speech via Home PC or HTTPS)
 * - Layer 2: Installed offline neural Android TTS engines (Sherpa-ONNX / VoxSherpa / Kokoro / Piper)
 * - Layer 3: Per-character HD Android voice selection + Donald Trump cadence chunking
 */
class MorningBriefingSpeaker(context: Context) {

    private val appCtx = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val offlineEngine = SherpaOfflineVoiceEngine(appCtx)
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var neuralJob: Job? = null
    private var lastAudioFile: File? = null

    @Volatile
    private var ready: Boolean = false

    @Volatile
    private var pendingSpeech: Pair<String, BartenderCharacter>? = null

    @Volatile
    private var preferredEnginePkg: String? = null

    @Volatile
    private var userSwitchedEngine: Boolean = false

    @Volatile
    private var activeFinalUtteranceId: String? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private val _availableEngines = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableEngines: StateFlow<List<Pair<String, String>>> = _availableEngines.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("System Default")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    fun warmUp() {
        ensureInitialized()
        if (offlineEngine.isAvailable()) {
            scope.launch(Dispatchers.IO) {
                runCatching { OfflineVoicePackManager.ensureBundledVoicesExtracted(appCtx) }
            }
        }
    }

    fun invalidateOfflineVoiceCache() {
        offlineEngine.invalidateVoiceCache()
    }

    fun setPreferredEngine(packageName: String?) {
        val clean = packageName?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == preferredEnginePkg && tts != null) return
        preferredEnginePkg = clean
        userSwitchedEngine = true
        shutdownTtsOnly()
        _status.value = "Switching voice engine..."
        ensureInitialized()
    }

    fun openSystemTtsSettings(context: Context) {
        val candidates = listOf(
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolved != null) {
                runCatching { context.startActivity(intent) }
                return
            }
        }
    }

    fun toggleSpeak(
        script: String,
        character: BartenderCharacter,
        neuralConfig: NeuralVoiceRequestConfig = NeuralVoiceRequestConfig()
    ) {
        if (_isSpeaking.value || neuralJob?.isActive == true) {
            stop()
            return
        }
        val cleanScript = script.trim()
        if (cleanScript.isEmpty()) return

        // Layer 1: Optional Custom Neural Voice Server (only if user configured a URL)
        if (neuralConfig.baseUrl.isNotBlank()) {
            _status.value = "Generating ${character.shortLabel} neural voice..."
            neuralJob = scope.launch {
                val res = NeuralVoiceClient.synthesizeToCacheFile(
                    context = appCtx,
                    rawBaseUrl = neuralConfig.baseUrl,
                    model = neuralConfig.model,
                    apiKey = neuralConfig.apiKey,
                    character = character,
                    customBarronVoiceId = neuralConfig.barronVoiceId,
                    text = cleanScript
                )
                res.onSuccess { (audioFile, voiceId) ->
                    _activeVoiceLabel.value = "Neural ($voiceId)"
                    playNeuralAudioFile(audioFile, character)
                }.onFailure {
                    // Automatically drop to 100% offline embedded neural voice when server is unreachable!
                    speakOfflineOrAndroidFallback(cleanScript, character, neuralConfig.useCarlinForMaleBartenders)
                }
            }
            return
        }

        // Layer 2 (Default): 100% Offline Embedded Neural Voice (Barron / Carlin / Built-In Human Neural)
        if (offlineEngine.isAvailable()) {
            _status.value = "Synthesizing ${character.shortLabel} offline voice..."
            neuralJob = scope.launch {
                speakOfflineOrAndroidFallback(cleanScript, character, neuralConfig.useCarlinForMaleBartenders)
            }
            return
        }

        // Layer 3: HD Android TTS + Barron Cadence fallback
        speakViaAndroidTts(cleanScript, character)
    }

    private suspend fun speakOfflineOrAndroidFallback(
        script: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean
    ) {
        if (offlineEngine.isAvailable()) {
            val offlineRes = offlineEngine.synthesizeToWav(script, character, useCarlinForMaleBartenders)
            offlineRes.onSuccess { (wavFile, label) ->
                _activeVoiceLabel.value = label
                playNeuralAudioFile(wavFile, character)
                return
            }
        }
        speakViaAndroidTts(script, character)
    }

    private fun playNeuralAudioFile(audioFile: File, character: BartenderCharacter) {
        stopMediaPlayer()
        lastAudioFile = audioFile
        val mp = MediaPlayer()
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setDataSource(audioFile.absolutePath)
            mp.setOnPreparedListener { player ->
                _isSpeaking.value = true
                _status.value = "${character.displayName} speaking..."
                player.start()
            }
            mp.setOnCompletionListener {
                _isSpeaking.value = false
                _status.value = "Finished speaking."
                stopMediaPlayer()
            }
            mp.setOnErrorListener { _, _, _ ->
                _isSpeaking.value = false
                _status.value = "Audio playback interrupted."
                stopMediaPlayer()
                true
            }
            mediaPlayer = mp
            mp.prepareAsync()
        }.onFailure {
            runCatching { mp.release() }
            _isSpeaking.value = false
            _status.value = "Could not play neural voice clip."
        }
    }

    private fun speakViaAndroidTts(script: String, character: BartenderCharacter) {
        _status.value = "Warming up ${character.displayName}'s mic..."
        ensureInitialized()
        if (ready) {
            speakCadenceNow(script, character)
        } else {
            pendingSpeech = script to character
        }
    }

    private fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            val listener = TextToSpeech.OnInitListener { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val discovered = runCatching {
                        engine?.engines?.map { info ->
                            val low = info.name.lowercase()
                            val label = when {
                                low.contains("voxsherpa") -> "VoxSherpa Neural"
                                low.contains("sherpa") -> "Sherpa-ONNX Neural"
                                low.contains("kokoro") -> "Kokoro Neural"
                                low.contains("piper") -> "Piper Neural"
                                low.contains("google") -> "Google Speech"
                                low.contains("samsung") -> "Samsung TTS"
                                info.label.isNullOrBlank() -> info.name.substringAfterLast('.')
                                else -> info.label
                            }
                            info.name to label
                        }.orEmpty()
                    }.getOrDefault(emptyList())
                    _availableEngines.value = discovered

                    // Auto-prefer an installed offline Neural TTS engine (Sherpa-ONNX / VoxSherpa / Kokoro / Piper)
                    // if the user hasn't manually picked a different engine yet!
                    if (preferredEnginePkg == null) {
                        val neuralPkg = discovered.firstOrNull { (pkg, _) ->
                            val l = pkg.lowercase()
                            l.contains("voxsherpa") || l.contains("sherpa") || l.contains("kokoro") || l.contains("piper")
                        }?.first
                        val currentDefault = runCatching { engine?.defaultEngine }.getOrNull()
                        if (neuralPkg != null && neuralPkg != currentDefault) {
                            preferredEnginePkg = neuralPkg
                            shutdownTtsOnly()
                            ensureInitialized()
                            return@OnInitListener
                        }
                    }

                    val langResult = engine?.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }

                    selectBestVoiceForCharacter(engine, BartenderCharacter.ORANGE_BARRON)

                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _status.value = "Speaking..."
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeFinalUtteranceId) {
                                _isSpeaking.value = false
                                _status.value = "Finished speaking."
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _status.value = "Voice playback interrupted."
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _status.value = "Voice engine error ($errorCode). Try System Voices."
                        }
                    })

                    ready = true
                    val queued = pendingSpeech
                    if (queued != null) {
                        pendingSpeech = null
                        userSwitchedEngine = false
                        speakCadenceNow(queued.first, queued.second)
                    } else if (userSwitchedEngine) {
                        userSwitchedEngine = false
                        _status.value = "Voice ready — tap Play or Speak."
                    }
                } else {
                    ready = false
                    _isSpeaking.value = false
                    _status.value = "Voice engine unavailable — tap System Voices to pick a voice."
                }
            }

            tts = if (preferredEnginePkg != null) {
                TextToSpeech(appCtx, listener, preferredEnginePkg)
            } else {
                TextToSpeech(appCtx, listener)
            }
        }.onFailure {
            _isSpeaking.value = false
            _status.value = "Could not start voice engine."
        }
    }

    private fun selectBestVoiceForCharacter(engine: TextToSpeech?, character: BartenderCharacter) {
        if (engine == null) return
        val wantFemale = (character == BartenderCharacter.KAREN)
        val chosenVoice: Voice? = runCatching {
            val allEn = engine.voices
                ?.filter { v -> v.locale.language.equals("en", ignoreCase = true) }
                .orEmpty()
            if (allEn.isEmpty()) return@runCatching null

            allEn.maxByOrNull { v ->
                var score = v.quality * 12
                val n = v.name.lowercase()
                if (v.locale.country.equals("US", ignoreCase = true) ||
                    v.locale.country.equals("CA", ignoreCase = true)
                ) score += 25
                // Prefer high-definition / neural / local voices over legacy low-latency robotics
                if (n.contains("neural") || n.contains("wavenet") || n.contains("studio")) score += 40
                if (n.contains("local") && v.quality >= Voice.QUALITY_HIGH) score += 20
                if (v.isNetworkConnectionRequired) score += 8 // Allow Google neural voices if online
                if (n.contains("legacy") || n.contains("compact")) score -= 40

                // Character voice-gender hints (Google US voice codes: iob/iom/iol/tpd = male; sfg/tpf/iog = female)
                val looksMale = n.contains("male") && !n.contains("female") ||
                    n.contains("-iob-") || n.contains("-iom-") || n.contains("-iol-") ||
                    n.contains("-tpd-") || n.contains("am_") || n.contains("bm_") ||
                    n.contains("ryan") || n.contains("adam") || n.contains("trump")
                val looksFemale = n.contains("female") ||
                    n.contains("-sfg-") || n.contains("-tpf-") || n.contains("-iog-") ||
                    n.contains("af_") || n.contains("bf_") || n.contains("bella")

                if (wantFemale && looksFemale) score += 35
                if (!wantFemale && looksMale) score += 35
                if (character == BartenderCharacter.ORANGE_BARRON && n.contains("trump")) score += 500
                score
            }
        }.getOrNull()

        if (chosenVoice != null) {
            runCatching { engine.voice = chosenVoice }
            _activeVoiceLabel.value = formatVoiceLabel(chosenVoice.name)
        } else {
            _activeVoiceLabel.value = formatVoiceLabel(engine.defaultVoice?.name)
        }
    }

    private fun formatVoiceLabel(rawName: String?): String {
        if (rawName.isNullOrBlank()) return "System Default"
        return rawName
            .replace("en-us-x-", "US ")
            .replace("en-US-language", "US HD")
            .replace("-local", " HD")
            .replace("-network", " Neural")
            .take(22)
    }

    private fun speakCadenceNow(script: String, character: BartenderCharacter) {
        val engine = tts ?: return
        selectBestVoiceForCharacter(engine, character)
        val chunks = NeuralVoiceClient.splitIntoCadenceChunks(script, character)
        if (chunks.isEmpty()) return

        runCatching {
            engine.stop()
            val batchId = UUID.randomUUID().toString().take(8)
            val finalId = "ftap_${batchId}_last"
            activeFinalUtteranceId = finalId
            _isSpeaking.value = true

            chunks.forEachIndexed { idx, chunk ->
                val isLast = idx == chunks.lastIndex
                val queueMode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                engine.setPitch(chunk.pitch)
                engine.setSpeechRate(chunk.rate)
                val uid = if (isLast && chunk.pauseAfterMs <= 0L) finalId else "ftap_${batchId}_$idx"
                engine.speak(chunk.text, queueMode, null, uid)
                if (chunk.pauseAfterMs > 0L) {
                    val pauseId = if (isLast) finalId else "ftap_${batchId}_p$idx"
                    engine.playSilentUtterance(chunk.pauseAfterMs, TextToSpeech.QUEUE_ADD, pauseId)
                }
            }
        }.onFailure {
            _isSpeaking.value = false
            _status.value = "Voice playback failed."
        }
    }

    private fun stopMediaPlayer() {
        mediaPlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        mediaPlayer = null
    }

    private fun shutdownTtsOnly() {
        pendingSpeech = null
        activeFinalUtteranceId = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }

    fun stop() {
        neuralJob?.cancel()
        neuralJob = null
        pendingSpeech = null
        activeFinalUtteranceId = null
        stopMediaPlayer()
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _status.value = "Voice stopped."
    }

    fun shutdown() {
        stop()
        shutdownTtsOnly()
        offlineEngine.release()
        runCatching { lastAudioFile?.delete() }
        lastAudioFile = null
        scope.cancel()
    }
}
