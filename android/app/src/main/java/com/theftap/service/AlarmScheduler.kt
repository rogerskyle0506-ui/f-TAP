package com.theftap.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.theftap.MainActivity
import com.theftap.engine.AlarmTimeCalculator
import com.theftap.model.AlarmSettings

/**
 * Schedules exact wake-up alarms using AlarmManager.setAlarmClock (pierces Doze mode & shows system alarm icon).
 */
object AlarmScheduler {

    const val ACTION_TRIGGER_SOBRIETY_ALARM = "com.theftap.ACTION_TRIGGER_SOBRIETY_ALARM"
    private const val REQ_CODE_ALARM = 7701

    fun canScheduleExact(context: Context): Boolean {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun syncAlarm(context: Context, settings: AlarmSettings): Long? {
        if (!settings.enabled) {
            cancelAlarm(context)
            return null
        }

        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerMs = AlarmTimeCalculator.computeNextTriggerMillis(settings.hour, settings.minute)

        val triggerPi = alarmPendingIntent(appCtx)
        val showPi = PendingIntent.getActivity(
            appCtx,
            REQ_CODE_ALARM + 1,
            Intent(appCtx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        runCatching {
            if (canScheduleExact(appCtx)) {
                val info = AlarmManager.AlarmClockInfo(triggerMs, showPi)
                am.setAlarmClock(info, triggerPi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, triggerPi)
            }
        }
        return triggerMs
    }

    fun cancelAlarm(context: Context) {
        val appCtx = context.applicationContext
        val am = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        runCatching { am.cancel(alarmPendingIntent(appCtx)) }
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_SOBRIETY_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
