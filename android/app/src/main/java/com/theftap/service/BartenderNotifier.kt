package com.theftap.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.util.EnumMap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.theftap.MainActivity
import com.theftap.R
import com.theftap.SobrietyAlarmActivity
import com.theftap.model.BartenderCharacter

/**
 * Stamps your chosen consistent bartender mini-avatar onto Android lock-screen notifications,
 * attaches Phase 4 one-tap RemoteInput shade actions ("Take the Bullet" & "Send Wingman"),
 * and dispatches the Phase 3 DND-bypass full-screen Sobriety Alarm notification.
 */
object BartenderNotifier {

    const val CHANNEL_BOUNCER = "ftap_bouncer_status"
    const val CHANNEL_EMERGENCY = "ftap_emergency_bypass"
    const val CHANNEL_SOBRIETY_ALARM = "ftap_sobriety_alarm_v1"
    const val CHANNEL_BLOCK_TOAST = "ftap_block_toast_v1"

    private const val NOTIF_ID_SUMMARY = 4201
    private const val NOTIF_ID_EMERGENCY = 4209
    private const val NOTIF_ID_BLOCK_TOAST = 4212
    const val NOTIF_ID_ALARM = 4299

    // Bounded 4-entry avatar cache avoids repeated BitmapFactory decoding & GC churn during message floods
    private val avatarCache = EnumMap<BartenderCharacter, Bitmap>(BartenderCharacter::class.java)

    private fun cachedAvatar(context: Context, character: BartenderCharacter): Bitmap? {
        synchronized(avatarCache) {
            val existing = avatarCache[character]
            if (existing != null && !existing.isRecycled) return existing
            val decoded = runCatching {
                BitmapFactory.decodeResource(context.applicationContext.resources, avatarDrawable(character))
            }.getOrNull()
            if (decoded != null) {
                avatarCache[character] = decoded
            }
            return decoded
        }
    }

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val bouncerChannel = NotificationChannel(
            CHANNEL_BOUNCER,
            "The F-Tap Bouncer",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Quiet summary of intercepted messages while Last Call or On the Clock is active."
        }

        val emergencyChannel = NotificationChannel(
            CHANNEL_EMERGENCY,
            "Safe Word & Emergency Bypass",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority alerts when a Safe Word or 3x Emergency Repeat breaks through."
            enableVibration(true)
        }

        val alarmChannel = NotificationChannel(
            CHANNEL_SOBRIETY_ALARM,
            "Last Call Wake-Up & Sobriety Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen lock-screen wake-up alarm that pierces Do Not Disturb."
            setBypassDnd(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            setSound(null, null)
        }

        nm.createNotificationChannel(bouncerChannel)
        nm.createNotificationChannel(emergencyChannel)
        val blockToastChannel = NotificationChannel(
            CHANNEL_BLOCK_TOAST,
            "Blocked Message Heads-Up",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Quick top-of-screen toast when the bouncer stops a message during Last Call."
            enableVibration(false)
            setSound(null, null)
        }

        nm.createNotificationChannel(alarmChannel)
        nm.createNotificationChannel(blockToastChannel)
    }

    fun postBouncerSummary(
        context: Context,
        character: BartenderCharacter,
        blockedCount: Int,
        latestQuip: String,
        replySlotId: String? = null,
        replySender: String? = null
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val avatar = cachedAvatar(context, character)
        val tapIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_BOUNCER)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setLargeIcon(avatar)
            .setContentTitle("${character.displayName} • $blockedCount 86'd")
            .setContentText(latestQuip)
            .setStyle(NotificationCompat.BigTextStyle().bigText(latestQuip))
            .setContentIntent(tapIntent)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)

        // Phase 4: One-Tap Android Shade Actions when a live RemoteInput reply hook is queued
        if (!replySlotId.isNullOrBlank()) {
            val bulletPi = PendingIntent.getBroadcast(
                context,
                4401,
                Intent(context, ShadeReplyReceiver::class.java).apply {
                    action = ShadeReplyReceiver.ACTION_SHADE_TAKE_BULLET
                    putExtra(ShadeReplyReceiver.EXTRA_SLOT_ID, replySlotId)
                    putExtra(ShadeReplyReceiver.EXTRA_SENDER, replySender.orEmpty())
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val wingmanPi = PendingIntent.getBroadcast(
                context,
                4402,
                Intent(context, ShadeReplyReceiver::class.java).apply {
                    action = ShadeReplyReceiver.ACTION_SHADE_WINGMAN
                    putExtra(ShadeReplyReceiver.EXTRA_SLOT_ID, replySlotId)
                    putExtra(ShadeReplyReceiver.EXTRA_SENDER, replySender.orEmpty())
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(R.drawable.ic_stat_ftap, "Take the Bullet", bulletPi)
            builder.addAction(R.drawable.ic_stat_ftap, "Send Wingman", wingmanPi)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_SUMMARY, builder.build())
        }
    }

    fun postEmergencyBypassAlert(
        context: Context,
        character: BartenderCharacter,
        sender: String,
        reason: String,
        relayedMessage: String = ""
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val avatar = cachedAvatar(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setLargeIcon(avatar)
            .setContentTitle("BYPASS: $sender broke through")
            .setContentText(
                if (relayedMessage.isNotBlank()) "$sender: $relayedMessage"
                else "$reason — ${character.shortLabel} let this one past the velvet rope."
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (relayedMessage.isNotBlank()) {
                        "$reason (${character.shortLabel} let it through)\n\n$sender: \"$relayedMessage\""
                    } else {
                        "$reason — ${character.shortLabel} let this one past the velvet rope."
                    }
                )
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_EMERGENCY, notification)
        }
    }

    fun postSobrietyAlarmNotification(
        context: Context,
        character: BartenderCharacter
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val alarmIntent = Intent(context, SobrietyAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPi = PendingIntent.getActivity(
            context,
            NOTIF_ID_ALARM,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val avatar = cachedAvatar(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_SOBRIETY_ALARM)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setLargeIcon(avatar)
            .setContentTitle("RISE & SHINE — SOBRIETY CHECK")
            .setContentText("${character.displayName} is ringing the Last Call bell. Tap to prove you're awake.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ALARM, notification)
        }
    }

    fun postBlockedHeadsUpToast(
        context: Context,
        character: BartenderCharacter,
        sender: String,
        quip: String
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val avatar = cachedAvatar(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_BLOCK_TOAST)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setLargeIcon(avatar)
            .setContentTitle("${character.shortLabel} stopped $sender")
            .setContentText(quip)
            .setStyle(NotificationCompat.BigTextStyle().bigText(quip))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setTimeoutAfter(5_000L)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_BLOCK_TOAST, notification)
        }
    }

    fun cancelSobrietyAlarmNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(NOTIF_ID_ALARM)
        }
    }

    private fun canPost(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun avatarDrawable(character: BartenderCharacter): Int = when (character) {
        BartenderCharacter.CHILL -> R.drawable.avatar_chill
        BartenderCharacter.KAREN -> R.drawable.avatar_karen
        BartenderCharacter.EXECUTIVE -> R.drawable.avatar_executive
        BartenderCharacter.UNFILTERED -> R.drawable.avatar_unfiltered
    }
}
