package com.theftap.engine

import android.Manifest
import android.app.NotificationManager
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.theftap.model.PermissionHealth
import com.theftap.service.AlarmScheduler

/**
 * Checks Android permission and role status off the main thread.
 */
object DeviceHealthInspector {

    fun inspectPermissions(context: Context): PermissionHealth {
        val appCtx = context.applicationContext

        val listenerEnabled = runCatching {
            NotificationManagerCompat
                .getEnabledListenerPackages(appCtx)
                .contains(appCtx.packageName)
        }.getOrDefault(false)

        val dndGranted = runCatching {
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.isNotificationPolicyAccessGranted
        }.getOrDefault(false)

        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val batteryOk = runCatching {
            val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isIgnoringBatteryOptimizations(appCtx.packageName)
        }.getOrDefault(false)

        val exactOk = runCatching { AlarmScheduler.canScheduleExact(appCtx) }.getOrDefault(false)

        val audioOk = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        val callScreeningOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val rm = appCtx.getSystemService(Context.ROLE_SERVICE) as? RoleManager
                rm?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
            }.getOrDefault(false)
        } else {
            false
        }

        val contactsOk = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        return PermissionHealth(
            notificationListenerGranted = listenerEnabled,
            dndPolicyGranted = dndGranted,
            postNotificationsGranted = postGranted,
            batteryWhitelisted = batteryOk,
            exactAlarmGranted = exactOk,
            recordAudioGranted = audioOk,
            callScreeningGranted = callScreeningOk,
            contactsGranted = contactsOk
        )
    }
}
