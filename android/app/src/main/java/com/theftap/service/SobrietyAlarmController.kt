package com.theftap.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.theftap.SobrietyAlarmActivity
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SINGLETON SOBRIETY ALARM CONTROLLER
 * - Owns the single MediaPlayer, Vibrator, and active ringing StateFlow across the whole app.
 * - Idempotent startRinging() guarantees alarms never double-stack or become orphaned ghosts.
 * - Always posts the persistent ongoing alarm notification so the user can return from anywhere.
 */
object SobrietyAlarmController {

    private val lock = Any()
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null

    private val _isRinging = MutableStateFlow(false)
    val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

    fun startRinging(context: Context, character: BartenderCharacter) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            _isRinging.value = true

            // Always ensure the persistent ongoing notification is up (including for Test Alarms)
            BartenderNotifier.postSobrietyAlarmNotification(appCtx, character)

            // Idempotent audio start: never stack a second MediaPlayer if already ringing
            val alreadyPlaying = runCatching { mediaPlayer?.isPlaying == true }.getOrDefault(false)
            if (!alreadyPlaying) {
                releaseMediaPlayerLocked()
                runCatching {
                    val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    mediaPlayer = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_ALARM)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        setDataSource(appCtx, alarmUri)
                        isLooping = true
                        prepare()
                        start()
                    }
                }
            }

            if (vibrator == null) {
                runCatching {
                    vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        (appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        appCtx.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
                    }
                    val pattern = longArrayOf(0L, 500L, 350L, 700L, 450L)
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                }
            }
        }
    }

    fun stopRinging(context: Context) {
        val appCtx = context.applicationContext
        synchronized(lock) {
            _isRinging.value = false
            releaseMediaPlayerLocked()
            runCatching { vibrator?.cancel() }
            vibrator = null
            BartenderNotifier.cancelSobrietyAlarmNotification(appCtx)
        }
    }

    /**
     * Builds an Intent that brings the active SobrietyAlarmActivity back to the front
     * without resetting the user's progress on Steps 1–3.
     */
    fun buildReturnIntent(context: Context): Intent {
        return Intent(context, SobrietyAlarmActivity::class.java).apply {
            var f = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (context !is Activity) {
                f = f or Intent.FLAG_ACTIVITY_NEW_TASK
            }
            flags = f
        }
    }

    /**
     * Pure JVM-testable state setter for unit testing alarm recovery transitions without Android framework.
     */
    internal fun setRingingStateForTest(active: Boolean) {
        synchronized(lock) {
            _isRinging.value = active
        }
    }

    private fun releaseMediaPlayerLocked() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        mediaPlayer = null
    }
}
