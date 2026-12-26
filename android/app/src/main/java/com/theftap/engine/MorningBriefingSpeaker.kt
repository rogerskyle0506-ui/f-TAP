package com.theftap.engine

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileInputStream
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
 * ANR-Proof 3-Layer Bartender Voice Controller.
 * - Never blocks the UI Main Thread (all model loading, synthesis & MediaPlayer teardown are non-blocking).
 * - Exposes both `isPreparing` (loading/generating audio) and `isSpeaking` (actively playing sound)
 *   so animations and buttons always match what the user actually hears.
 */
class MorningBriefingSpeaker(context: Context) {

    private val appCtx = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val offlineEngine = SherpaOfflineVoiceEngine(appCtx)
    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var neuralJob: Job? = null
    private var preWarmJob: Job? = null
    private var lipSyncJob: Job? = null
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

    @Volatile
    private var activeScriptKey: String? = null

    @Volatile
    private var activeRequestWasAuto: Boolean = false

    @Volatile
    private var currentRequestGen: Long = 0L

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _isPreparing = MutableStateFlow(false)
    val isPreparing: StateFlow<Boolean> = _isPreparing.asStateFlow()

    private val _isMouthOpen = MutableStateFlow(false)
    val isMouthOpen: StateFlow<Boolean> = _isMouthOpen.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private val _availableEngines = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableEngines: StateFlow<List<Pair<String, String>>> = _availableEngines.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("Offline Neural")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    fun isDeviceAwakeAndUnlocked(): Boolean {
        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = appCtx.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val screenOn = pm?.isInteractive == true
        val locked = km?.isKeyguardLocked == true
        return screenOn && !locked
    }

    fun initSystemTtsOnly() {
        ensureInitialized()
    }

    fun warmUp(
        character: BartenderCharacter = BartenderCharacter.UNFILTERED,
        useCarlinForMaleBartenders: Boolean = true
    ) {
        ensureInitialized()
        preWarmForCharacter(character, useCarlinForMaleBartenders)
    }

    fun preWarmForCharacter(
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean = true
    ) {
        if (!offlineEngine.isAvailable()) return
        preWarmJob?.cancel()
        preWarmJob = scope.launch {
            runCatching {
                offlineEngine.preWarm(character, useCarlinForMaleBartenders)
            }
        }
    }

    fun invalidateOfflineVoiceCache() {
        offlineEngine.invalidateVoiceCacheAsync()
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

    /**
     * Manual PLAY / STOP toggle:
     * - If already playing audio -> stops immediately.
     * - If preparing a DIFFERENT line -> switches immediately to this requested line.
     * - If an automatic job is already preparing THIS exact line -> keeps it running (promotes to manual)
     *   so tapping Play never accidentally kills a line that was already warming up!
     * - If a manual job is already preparing THIS exact line -> cancels cleanly.
     */
    fun toggleSpeak(
        script: String,
        character: BartenderCharacter,
        neuralConfig: NeuralVoiceRequestConfig = NeuralVoiceRequestConfig()
    ) {
        val clean = script.trim()
        if (clean.isEmpty()) return
        val requestedKey = "${character.id}:$clean"

        if (_isSpeaking.value) {
            stop()
            return
        }
        if (_isPreparing.value || neuralJob?.isActive == true) {
            if (activeScriptKey == requestedKey) {
                if (activeRequestWasAuto) {
                    // Already preparing this exact line automatically — keep going instead of aborting!
                    activeRequestWasAuto = false
                    _status.value = "Loading ${character.shortLabel}'s voice..."
                    return
                }
                stop()
                return
            }
            // Different script requested (e.g. user tapped Play on Daily or AI Test) -> replace immediately!
        }

        speakNowReplacing(
            script = clean,
            character = character,
            neuralConfig = neuralConfig,
            requireUnlockedScreen = false,
            isAutomatic = false
        )
    }

    /**
     * Automatic assistant-style speech (strictly requires Screen ON & UNLOCKED).
     */
    fun speakAutomatic(
        script: String,
        character: BartenderCharacter,
        neuralConfig: NeuralVoiceRequestConfig = NeuralVoiceRequestConfig()
    ) {
        if (!isDeviceAwakeAndUnlocked()) return
        speakNowReplacing(
            script = script,
            character = character,
            neuralConfig = neuralConfig,
            requireUnlockedScreen = true,
            isAutomatic = true
        )
    }

    private fun speakNowReplacing(
        script: String,
        character: BartenderCharacter,
        neuralConfig: NeuralVoiceRequestConfig,
        requireUnlockedScreen: Boolean,
        isAutomatic: Boolean
    ) {
        val cleanScript = script.trim()
        if (cleanScript.isEmpty()) return

        // Instant lock-free cancel of any previous job + bump generation token (<1ms on Main Thread!)
        val reqGen = cancelActiveOnly()
        currentRequestGen = reqGen
        activeScriptKey = "${character.id}:$cleanScript"
        activeRequestWasAuto = isAutomatic

        val canPlayGuard: () -> Boolean = {
            !requireUnlockedScreen || isDeviceAwakeAndUnlocked()
        }

        // Layer 1: Optional Custom Neural Voice Server (only if user configured a URL)
        if (neuralConfig.baseUrl.isNotBlank()) {
            _isPreparing.value = true
            _status.value = "Generating ${character.shortLabel} voice..."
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
                if (!canPlayGuard()) {
                    _isPreparing.value = false
                    return@launch
                }
                if (reqGen != currentRequestGen) return@launch
                res.onSuccess { (audioFile, voiceId) ->
                    _activeVoiceLabel.value = "Neural ($voiceId)"
                    playNeuralAudioFile(audioFile, character, BooleanArray(0), SherpaOfflineVoiceEngine.MOUTH_FRAME_MS, reqGen)
                }.onFailure {
                    speakOfflineOrFallback(cleanScript, character, neuralConfig.useCarlinForMaleBartenders, reqGen, canPlayGuard)
                }
            }
            return
        }

        // Layer 2 (Default): Embedded 100% Offline Neural Voice Engine (zero main-thread I/O or locks!)
        if (offlineEngine.isAvailable()) {
            _isPreparing.value = true
            _status.value = "Preparing ${character.shortLabel}'s voice..."
            neuralJob = scope.launch {
                speakOfflineOrFallback(cleanScript, character, neuralConfig.useCarlinForMaleBartenders, reqGen, canPlayGuard)
            }
            return
        }

        // Layer 3: HD Android TTS fallback
        if (canPlayGuard()) {
            speakViaAndroidTts(SherpaOfflineVoiceEngine.sanitizeForSpeech(cleanScript), character)
        }
    }

    private suspend fun speakOfflineOrFallback(
        script: String,
        character: BartenderCharacter,
        useCarlinForMaleBartenders: Boolean,
        reqGen: Long,
        canPlayGuard: () -> Boolean
    ) {
        if (reqGen != currentRequestGen) return
        if (!canPlayGuard()) {
            if (reqGen == currentRequestGen) _isPreparing.value = false
            return
        }
        var offlineErrorNote: String? = null
        if (offlineEngine.isAvailable()) {
            try {
                val res = offlineEngine.synthesizeToClip(
                    text = script,
                    character = character,
                    useCarlinForMaleBartenders = useCarlinForMaleBartenders,
                    requestGen = reqGen,
                    canContinue = canPlayGuard,
                    onStatus = { voiceLabel, msg ->
                        if (reqGen == currentRequestGen) {
                            _activeVoiceLabel.value = voiceLabel
                            _status.value = msg
                        }
                    }
                )
                // CRITICAL: If a newer request superseded this one while C++ was busy, exit silently
                // without touching the newer request's _isPreparing / _isSpeaking / _status!
                if (reqGen != currentRequestGen) return
                if (!canPlayGuard()) {
                    _isPreparing.value = false
                    _isSpeaking.value = false
                    _isMouthOpen.value = false
                    return
                }
                res.onSuccess { clip ->
                    _activeVoiceLabel.value = clip.label
                    playNeuralAudioFile(
                        audioFile = clip.wavFile,
                        character = character,
                        mouthEnvelope = clip.mouthEnvelope,
                        frameMs = clip.envelopeFrameMs,
                        reqGen = reqGen,
                        statusOverride = clip.fallbackNotice
                    )
                    return
                }
                val err = res.exceptionOrNull()
                if (err is CancellationException) {
                    if (reqGen == currentRequestGen) {
                        _isPreparing.value = false
                        _isSpeaking.value = false
                    }
                    return
                }
                offlineErrorNote = err?.localizedMessage?.take(64) ?: err?.javaClass?.simpleName
            } catch (ce: CancellationException) {
                if (reqGen == currentRequestGen) {
                    _isPreparing.value = false
                    _isSpeaking.value = false
                }
                throw ce
            }
        }
        if (reqGen != currentRequestGen) return
        _isPreparing.value = false
        if (canPlayGuard()) {
            speakViaAndroidTts(
                script = SherpaOfflineVoiceEngine.sanitizeForSpeech(script),
                character = character,
                reasonPrefix = offlineErrorNote
            )
        }
    }

    private fun startEnvelopeLipSync(mp: MediaPlayer, envelope: BooleanArray, frameMs: Int) {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var fallbackStep = 0
            while (_isSpeaking.value && mediaPlayer === mp) {
                val posMs = runCatching { if (mp.isPlaying) mp.currentPosition else -1 }.getOrDefault(-1)
                if (posMs < 0) {
                    _isMouthOpen.value = false
                    delay(50L)
                    continue
                }
                if (envelope.isNotEmpty() && frameMs > 0) {
                    val idx = posMs / frameMs
                    _isMouthOpen.value = idx in envelope.indices && envelope[idx]
                    delay(50L)
                } else {
                    fallbackStep++
                    _isMouthOpen.value = (fallbackStep % 2 == 1)
                    delay(if (fallbackStep % 2 == 1) 135L else 105L)
                }
            }
            _isMouthOpen.value = false
        }
    }

    private fun startFallbackTtsLipSync() {
        lipSyncJob?.cancel()
        lipSyncJob = scope.launch {
            var open = true
            while (_isSpeaking.value) {
                _isMouthOpen.value = open
                open = !open
                delay(if (open) 135L else 105L)
            }
            _isMouthOpen.value = false
        }
    }

    private fun stopLipSync() {
        lipSyncJob?.cancel()
        lipSyncJob = null
        _isMouthOpen.value = false
    }

    private fun playNeuralAudioFile(
        audioFile: File,
        character: BartenderCharacter,
        mouthEnvelope: BooleanArray = BooleanArray(0),
        frameMs: Int = SherpaOfflineVoiceEngine.MOUTH_FRAME_MS,
        reqGen: Long = currentRequestGen,
        statusOverride: String? = null
    ) {
        if (reqGen != currentRequestGen) return
        stopMediaPlayer()
        stopLipSync()
        lastAudioFile = audioFile
        val mp = MediaPlayer()
        runCatching {
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            FileInputStream(audioFile).use { fis ->
                mp.setDataSource(fis.fd)
            }
            mp.setVolume(1.0f, 1.0f)
            mp.setOnPreparedListener { player ->
                if (mediaPlayer !== mp || reqGen != currentRequestGen) {
                    runCatching { player.release() }
                    return@setOnPreparedListener
                }
                _isPreparing.value = false
                _isSpeaking.value = true
                _status.value = statusOverride ?: "${character.displayName} speaking..."
                player.start()
                startEnvelopeLipSync(player, mouthEnvelope, frameMs)
            }
            mp.setOnCompletionListener {
                if (mediaPlayer === mp) {
                    _isPreparing.value = false
                    _isSpeaking.value = false
                    _status.value = null
                    stopLipSync()
                    stopMediaPlayer()
                }
            }
            mp.setOnErrorListener { _, _, _ ->
                if (mediaPlayer === mp) {
                    _isPreparing.value = false
                    _isSpeaking.value = false
                    _status.value = "Audio playback interrupted."
                    stopLipSync()
                    stopMediaPlayer()
                }
                true
            }
            mediaPlayer = mp
            mp.prepareAsync()
        }.onFailure {
            runCatching { mp.release() }
            _isPreparing.value = false
            _isSpeaking.value = false
            stopLipSync()
            _status.value = "Could not play voice clip."
        }
    }

    private fun speakViaAndroidTts(
        script: String,
        character: BartenderCharacter,
        reasonPrefix: String? = null
    ) {
        _status.value = if (!reasonPrefix.isNullOrBlank()) {
            "Offline voice error ($reasonPrefix) — using phone voice..."
        } else {
            "Starting phone voice for ${character.shortLabel}..."
        }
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

                    val langResult = engine?.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }

                    selectBestVoiceForCharacter(engine, BartenderCharacter.ORANGE_BARRON)

                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isPreparing.value = false
                            _isSpeaking.value = true
                            _status.value = "Speaking..."
                            startFallbackTtsLipSync()
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId == null || utteranceId == activeFinalUtteranceId) {
                                _isPreparing.value = false
                                _isSpeaking.value = false
                                _status.value = null
                                stopLipSync()
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isPreparing.value = false
                            _isSpeaking.value = false
                            _status.value = "Voice playback interrupted."
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isPreparing.value = false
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
                        _status.value = "Voice ready — tap Play."
                    }
                } else {
                    ready = false
                    tts = null
                    pendingSpeech = null
                    _isPreparing.value = false
                    _isSpeaking.value = false
                    _status.value = "Phone voice engine unavailable — tap VOICES to select one."
                }
            }

            tts = if (preferredEnginePkg != null) {
                TextToSpeech(appCtx, listener, preferredEnginePkg)
            } else {
                TextToSpeech(appCtx, listener)
            }
        }.onFailure {
            _isSpeaking.value = false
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
                if (n.contains("neural") || n.contains("wavenet") || n.contains("studio")) score += 40
                if (n.contains("local") && v.quality >= Voice.QUALITY_HIGH) score += 20
                if (v.isNetworkConnectionRequired) score += 8
                if (n.contains("legacy") || n.contains("compact")) score -= 40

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

        if (chosenVoice != null && !offlineEngine.isAvailable()) {
            runCatching { engine.voice = chosenVoice }
            _activeVoiceLabel.value = formatVoiceLabel(chosenVoice.name)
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
            _isPreparing.value = false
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
            _isPreparing.value = false
            _isSpeaking.value = false
            _status.value = "Voice playback failed."
        }
    }

    private fun stopMediaPlayer() {
        val mp = mediaPlayer
        mediaPlayer = null
        if (mp != null) {
            scope.launch(Dispatchers.IO) {
                runCatching { if (mp.isPlaying) mp.stop() }
                runCatching { mp.release() }
            }
        }
    }

    private fun shutdownTtsOnly() {
        pendingSpeech = null
        activeFinalUtteranceId = null
        val old = tts
        tts = null
        ready = false
        if (old != null) {
            scope.launch(Dispatchers.IO) {
                runCatching {
                    old.stop()
                    old.shutdown()
                }
            }
        }
    }

    private fun cancelActiveOnly(): Long {
        val nextGen = offlineEngine.cancelCurrentGeneration()
        currentRequestGen = nextGen
        neuralJob?.cancel()
        neuralJob = null
        pendingSpeech = null
        activeFinalUtteranceId = null
        stopMediaPlayer()
        val oldTts = tts
        if (oldTts != null && _isSpeaking.value) {
            scope.launch(Dispatchers.IO) { runCatching { oldTts.stop() } }
        }
        stopLipSync()
        activeScriptKey = null
        activeRequestWasAuto = false
        _isPreparing.value = false
        _isSpeaking.value = false
        return nextGen
    }

    fun stop() {
        cancelActiveOnly()
        _status.value = null
    }

    fun shutdown() {
        preWarmJob?.cancel()
        preWarmJob = null
        cancelActiveOnly()
        shutdownTtsOnly()
        offlineEngine.shutdownAsync()
        runCatching { lastAudioFile?.delete() }
        lastAudioFile = null
        scope.cancel()
    }
}
