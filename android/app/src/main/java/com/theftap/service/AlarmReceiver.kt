package com.theftap.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import com.theftap.SobrietyAlarmActivity
import com.theftap.data.BlackoutStore

/**
 * PHASE 3 & 8 (HARDENED): LOCK-SCREEN SOBRIETY ALARM RECEIVER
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
                    BartenderNotifier.postSobrietyAlarmNotification(appCtx, config.character)

                    val launchIntent = Intent(appCtx, SobrietyAlarmActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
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
