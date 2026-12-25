package com.theftap.engine

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * PHASE 10.3: CLEAN ANDROID TTS MORNING BRIEFING CONTROLLER
 * - Discovers installed voice engines (Google Speech/Assistant, Samsung TTS, etc.)
 * - Auto-selects the highest-quality local English voice available on the phone
 * - Keeps status messages strictly scoped to TTS playback (zero mix-ups with voice memos or AI)
 * - Always call shutdown() from ViewModel.onCleared().
 */
class MorningBriefingSpeaker(context: Context) {

    private val appCtx = context.applicationContext
    private var tts: TextToSpeech? = null

    @Volatile
    private var ready: Boolean = false

    @Volatile
    private var pendingSpeech: Pair<String, BartenderCharacter>? = null

    @Volatile
    private var preferredEnginePkg: String? = null

    @Volatile
    private var userSwitchedEngine: Boolean = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private val _availableEngines = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val availableEngines: StateFlow<List<Pair<String, String>>> = _availableEngines.asStateFlow()

    private val _activeVoiceLabel = MutableStateFlow("System Default")
    val activeVoiceLabel: StateFlow<String> = _activeVoiceLabel.asStateFlow()

    /**
     * Passively initializes Android TTS engine discovery on startup so voice engine chips
     * appear immediately on the Daily tab without waiting for the first Play tap.
     */
    fun warmUp() {
        ensureInitialized()
    }

    fun setPreferredEngine(packageName: String?) {
        val clean = packageName?.trim()?.takeIf { it.isNotEmpty() }
        if (clean == preferredEnginePkg && tts != null) return
        preferredEnginePkg = clean
        userSwitchedEngine = true
        shutdown()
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

    private fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            val listener = TextToSpeech.OnInitListener { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val engines = runCatching {
                        engine?.engines?.map { info ->
                            val label = when {
                                info.name.contains("google", ignoreCase = true) -> "Google Speech"
                                info.name.contains("samsung", ignoreCase = true) -> "Samsung TTS"
                                info.label.isNullOrBlank() -> info.name.substringAfterLast('.')
                                else -> info.label
                            }
                            info.name to label
                        }.orEmpty()
                    }.getOrDefault(emptyList())
                    _availableEngines.value = engines

                    val langResult = engine?.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }

                    val chosenVoice: Voice? = runCatching {
                        engine?.voices
                            ?.filter { v ->
                                v.locale.language == "en" &&
                                    !v.isNetworkConnectionRequired &&
                                    v.quality >= Voice.QUALITY_NORMAL
                            }
                            ?.maxByOrNull { v ->
                                var score = v.quality * 10
                                if (v.locale.country.equals("US", ignoreCase = true) ||
                                    v.locale.country.equals("CA", ignoreCase = true)
                                ) score += 25
                                if (v.name.contains("network", ignoreCase = true)) score -= 50
                                if (v.name.contains("local", ignoreCase = true)) score += 10
                                score
                            }
                    }.getOrNull()

                    if (chosenVoice != null) {
                        runCatching { engine?.voice = chosenVoice }
                        _activeVoiceLabel.value = formatVoiceLabel(chosenVoice.name)
                    } else {
                        _activeVoiceLabel.value = formatVoiceLabel(engine?.defaultVoice?.name)
                    }

                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _status.value = "Speaking morning briefing..."
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _status.value = "Morning briefing finished."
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
                        speakNow(queued.first, queued.second)
                    } else if (userSwitchedEngine) {
                        userSwitchedEngine = false
                        _status.value = "Voice ready — tap Play Briefing."
                    }
                } else {
                    ready = false
                    _isSpeaking.value = false
                    _status.value = "Voice engine unavailable — tap System Voices to pick a voice pack."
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

    private fun formatVoiceLabel(rawName: String?): String {
        if (rawName.isNullOrBlank()) return "System Default"
        return rawName
            .replace("en-us-x-", "US ")
            .replace("en-US-language", "US Default")
            .replace("-local", " HD")
            .take(20)
    }

    fun toggleSpeak(script: String, character: BartenderCharacter) {
        if (_isSpeaking.value) {
            stop()
            return
        }
        _status.value = "Warming up ${character.displayName}'s mic..."
        ensureInitialized()
        if (ready) {
            speakNow(script, character)
        } else {
            pendingSpeech = script to character
        }
    }

    private fun speakNow(script: String, character: BartenderCharacter) {
        val engine = tts ?: return
        val (pitch, rate) = when (character) {
            BartenderCharacter.CHILL -> 0.96f to 0.96f
            BartenderCharacter.KAREN -> 1.07f to 1.03f
            BartenderCharacter.EXECUTIVE -> 0.91f to 0.99f
            BartenderCharacter.UNFILTERED -> 0.98f to 1.03f
            BartenderCharacter.HOLY_ONE -> 0.93f to 0.92f
            BartenderCharacter.ORANGE_BARRON -> 0.90f to 0.96f
        }
        runCatching {
            engine.setPitch(pitch)
            engine.setSpeechRate(rate)
            val id = "ftap_daily_${UUID.randomUUID()}"
            _isSpeaking.value = true
            engine.speak(script, TextToSpeech.QUEUE_FLUSH, null, id)
        }.onFailure {
            _isSpeaking.value = false
            _status.value = "Voice playback failed."
        }
    }

    fun stop() {
        pendingSpeech = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
        _status.value = "Briefing stopped."
    }

    fun shutdown() {
        pendingSpeech = null
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
        _isSpeaking.value = false
    }
}
