package com.theftap.engine

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * PHASE 5: ZERO-LEAK ANDROID TTS MORNING BRIEFING CONTROLLER
 * Delivers The F-Tap Daily spoken morning briefing with character-tuned pitch & pace.
 * Always call shutdown() from ViewModel.onCleared().
 */
class MorningBriefingSpeaker(context: Context) {

    private val appCtx = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile
    private var ready: Boolean = false
    @Volatile
    private var pendingSpeech: Pair<String, BartenderCharacter>? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    private fun ensureInitialized() {
        if (tts != null) return
        runCatching {
            tts = TextToSpeech(appCtx) { initStatus ->
                if (initStatus == TextToSpeech.SUCCESS) {
                    val engine = tts
                    val langResult = engine?.setLanguage(Locale.US)
                    if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                        engine.setLanguage(Locale.getDefault())
                    }
                    engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                            _status.value = "Reading The F-Tap Daily aloud..."
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            _status.value = "Morning briefing finished."
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                            _status.value = "TTS playback interrupted."
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                            _status.value = "TTS error ($errorCode)."
                        }
                    })
                    ready = true
                    pendingSpeech?.let { (script, char) ->
                        pendingSpeech = null
                        speakNow(script, char)
                    }
                } else {
                    ready = false
                    _isSpeaking.value = false
                    _status.value = "Android TTS voice engine unavailable on this device."
                }
            }
        }.onFailure {
            _isSpeaking.value = false
            _status.value = "Could not start TTS engine."
        }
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
            BartenderCharacter.CHILL -> 0.92f to 0.94f
            BartenderCharacter.KAREN -> 1.14f to 1.06f
            BartenderCharacter.EXECUTIVE -> 0.86f to 1.00f
            BartenderCharacter.UNFILTERED -> 0.98f to 1.08f
        }
        runCatching {
            engine.setPitch(pitch)
            engine.setSpeechRate(rate)
            val id = "ftap_daily_${UUID.randomUUID()}"
            _isSpeaking.value = true
            engine.speak(script, TextToSpeech.QUEUE_FLUSH, null, id)
        }.onFailure {
            _isSpeaking.value = false
            _status.value = "TTS speak failed."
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
