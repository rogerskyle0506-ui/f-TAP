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
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.theftap.MainActivity
import com.theftap.R
import com.theftap.SobrietyAlarmActivity
import com.theftap.data.BlackoutStore
import com.theftap.model.BartenderCharacter
import java.util.EnumMap

/**
 * ZERO-SPAM SILENT BOUNCER + DND-PIERCING RED ROPE ALERTS
 * - Blocked notifications NEVER make sound, vibrate, pop up, or wake the screen.
 * - ONLY Red Rope breakthroughs (VIP Whitelist, Safe Word, 3x Emergency Repeat) and
 *   the Morning Sobriety Alarm use `setBypassDnd(true)` with audible sound & vibration.
 */
object BartenderNotifier {

    const val CHANNEL_BOUNCER = "ftap_bouncer_lockscreen_v3"
    const val CHANNEL_EMERGENCY = "ftap_red_rope_bypass_v2"
    const val CHANNEL_RED_ROPE_CALL = "ftap_red_rope_call_v2"
    const val CHANNEL_SOBRIETY_ALARM = "ftap_sobriety_alarm_v1"

    private const val NOTIF_ID_SUMMARY = 4201
    private const val NOTIF_ID_EMERGENCY = 4209
    private const val NOTIF_ID_RED_ROPE_CALL = 4215
    const val NOTIF_ID_ALARM = 4299
    private const val ACCENT_BRASS = 0xFFC89B4B.toInt()

    private val avatarCache = EnumMap<BartenderCharacter, Bitmap>(BartenderCharacter::class.java)
    private var cachedColorLogo: Bitmap? = null

    fun formatBlockedTitle(blockedCount: Int): String {
        val safe = blockedCount.coerceAtLeast(0)
        return if (safe == 1) "1 Notification Blocked" else "$safe Notifications Blocked"
    }

    private fun cachedLargeIcon(context: Context, character: BartenderCharacter): Bitmap? {
        if (BlackoutStore.config.value.useColorLogoInNotifications) {
            synchronized(avatarCache) {
                val existingLogo = cachedColorLogo
                if (existingLogo != null && !existingLogo.isRecycled) return existingLogo
                val decodedLogo = runCatching {
                    BitmapFactory.decodeResource(context.applicationContext.resources, R.drawable.notif_logo_color)
                }.getOrNull()
                if (decodedLogo != null) {
                    cachedColorLogo = decodedLogo
                    return decodedLogo
                }
            }
        }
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
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        // 1. SILENT LOCK-SCREEN BOUNCER CARD (Zero sound, zero vibrate, never wakes screen —
        //    quietly visible when you press your lock button so you know f-TAP stepped in!)
        runCatching {
            val bouncerChannel = NotificationChannel(
                CHANNEL_BOUNCER,
                "The F-Tap Silent Lock-Screen Status",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Silent lock-screen summary showing blocked pings & bartender auto-replies during Last Call (no sound or vibration)."
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(true)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(bouncerChannel)
        }

        // 2. RED ROPE TEXT BYPASS (VIP Whitelist, Safe Word, 3x Repeat) — Pierces Android DND!
        val notifSound = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) }.getOrNull()
        runCatching {
            val notifAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val emergencyChannel = NotificationChannel(
                CHANNEL_EMERGENCY,
                "Red Rope Bypass (VIP, Safe Words & 3x)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Audible alerts that pierce Do Not Disturb for VIPs, Safe Words, and 3x Emergency repeats."
                setBypassDnd(true)
                if (notifSound != null) setSound(notifSound, notifAttrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 280L, 160L, 380L)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(emergencyChannel)
        }

        // 3. RED ROPE CALL BYPASS (VIP Caller or 3x Emergency Call) — Pierces Android DND with Ringtone!
        runCatching {
            val ringSound = runCatching { RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE) }.getOrNull()
                ?: notifSound
            val ringAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val callBypassChannel = NotificationChannel(
                CHANNEL_RED_ROPE_CALL,
                "Red Rope VIP & Emergency Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Rings through Do Not Disturb when a VIP or 3x Emergency caller calls during Last Call."
                setBypassDnd(true)
                if (ringSound != null) setSound(ringSound, ringAttrs)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 600L, 350L, 600L, 350L, 600L)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(callBypassChannel)
        }

        // 4. Morning Sobriety Alarm — Pierces Android DND & Lock Screen
        runCatching {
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
            nm.createNotificationChannel(alarmChannel)
        }

        // Clean up legacy noisy heads-up channel from earlier versions so it can never wake the phone
        runCatching { nm.deleteNotificationChannel("ftap_block_toast_v1") }
        runCatching { nm.deleteNotificationChannel("ftap_bouncer_silent_v2") }
    }

    /**
     * Strictly SILENT collapsed counter in the notification tray (zero sound, zero vibrate, zero wake).
     */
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

        val avatar = cachedLargeIcon(context, character)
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
            .setColor(ACCENT_BRASS)
            .setLargeIcon(avatar)
            .setSubText(character.displayName)
            .setContentTitle(formatBlockedTitle(blockedCount))
            .setContentText(latestQuip)
            .setStyle(NotificationCompat.BigTextStyle().bigText(latestQuip))
            .setNumber(blockedCount)
            .setContentIntent(tapIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)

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

    /**
     * DND-piercing audible alert for VIP Whitelist texts, Safe Words, and 3x Emergency Repeats.
     */
    fun postEmergencyBypassAlert(
        context: Context,
        character: BartenderCharacter,
        sender: String,
        reason: String,
        relayedMessage: String = ""
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val tapIntent = PendingIntent.getActivity(
            context,
            4410,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val avatar = cachedLargeIcon(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_EMERGENCY)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setColor(ACCENT_BRASS)
            .setLargeIcon(avatar)
            .setContentTitle("RED ROPE BYPASS: $sender")
            .setContentText(
                if (relayedMessage.isNotBlank()) "$sender: $relayedMessage"
                else "$reason — ${character.shortLabel} let this past the velvet rope."
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    if (relayedMessage.isNotBlank()) {
                        "$reason (${character.shortLabel} bypassed DND)\n\n$sender: \"$relayedMessage\""
                    } else {
                        "$reason — ${character.shortLabel} bypassed Do Not Disturb."
                    }
                )
            )
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(tapIntent)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_EMERGENCY, notification)
        }
    }

    /**
     * DND-piercing audible ringtone alert when a VIP or 3x Emergency caller calls during Last Call.
     */
    fun postRedRopeCallAlert(
        context: Context,
        character: BartenderCharacter,
        caller: String,
        reason: String
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val avatar = cachedLargeIcon(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_RED_ROPE_CALL)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setColor(ACCENT_BRASS)
            .setLargeIcon(avatar)
            .setContentTitle("RED ROPE CALL: $caller")
            .setContentText("$reason — ringing through Do Not Disturb!")
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setTimeoutAfter(25_000L)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_RED_ROPE_CALL, notification)
        }
    }

    fun postSobrietyAlarmNotification(
        context: Context,
        character: BartenderCharacter
    ) {
        if (!canPost(context)) return
        ensureChannels(context)

        val alarmIntent = Intent(context, SobrietyAlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPi = PendingIntent.getActivity(
            context,
            NOTIF_ID_ALARM,
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val avatar = cachedLargeIcon(context, character)
        val notification = NotificationCompat.Builder(context, CHANNEL_SOBRIETY_ALARM)
            .setSmallIcon(R.drawable.ic_stat_ftap)
            .setColor(ACCENT_BRASS)
            .setLargeIcon(avatar)
            .setContentTitle("RISE & SHINE — SOBRIETY CHECK")
            .setContentText("${character.displayName} is ringing the Last Call bell. Tap to prove you're awake.")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPi, true)
            .setContentIntent(fullScreenPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_ALARM, notification)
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
        BartenderCharacter.HOLY_ONE -> R.drawable.avatar_holy_one
        BartenderCharacter.ORANGE_BARRON -> R.drawable.avatar_orange_barron
        BartenderCharacter.DONUT_DAD -> R.drawable.avatar_donut_dad
        BartenderCharacter.SLIM_LYRICIST -> R.drawable.avatar_slim_lyricist
        BartenderCharacter.EL_SKATER -> R.drawable.avatar_el_skater
        BartenderCharacter.B_MODE -> R.drawable.avatar_b_mode
        BartenderCharacter.J_CORE -> R.drawable.avatar_j_core
    }
}
