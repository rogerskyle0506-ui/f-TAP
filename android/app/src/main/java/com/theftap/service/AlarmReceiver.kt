package com.theftap.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.theftap.data.BlackoutStore
import com.theftap.engine.ChaosScorer

/**
 * LOCK-SCREEN SOBRIETY ALARM RECEIVER
 * - Acquires brief wake lock with guaranteed try/finally release to prevent battery drain
 * - Triggers full-screen SobrietyAlarmActivity (DND bypass) and reschedules on reboot
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        BlackoutStore.init(appCtx)
        val config = BlackoutStore.config.value

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                if (config.alarm.enabled) {
                    AlarmScheduler.syncAlarm(appCtx, config.alarm)
                }
            }

            AlarmScheduler.ACTION_TRIGGER_SOBRIETY_ALARM -> {
                val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
                val wakeLock = pm.newWakeLock(
                    PowerManager.PARTIAL_WAKE_LOCK,
                    "theftap:SobrietyAlarmWakeLock"
                )
                try {
                    runCatching { wakeLock.acquire(10_000L) }
                    // Morning alarm triggered: clear overnight re-offender RAM & stale reply handles (zero bloat!)
                    ChaosScorer.clearReOffenderMemory()
                    DirectReplyQueue.wipeAll()
                    // Start audio/vibration + ongoing notification via singleton before launching UI
                    SobrietyAlarmController.startRinging(appCtx, config.character)
                    val launchIntent = SobrietyAlarmController.buildReturnIntent(appCtx)
                    runCatching { appCtx.startActivity(launchIntent) }

                    if (config.alarm.enabled) {
                        AlarmScheduler.syncAlarm(appCtx, config.alarm)
                    }
                } finally {
                    if (wakeLock.isHeld) {
                        runCatching { wakeLock.release() }
                    }
                }
            }
        }
    }
}
