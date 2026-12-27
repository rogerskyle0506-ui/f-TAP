package com.theftap.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationCompat
import android.service.notification.StatusBarNotification
import com.theftap.data.BlackoutStore
import com.theftap.engine.AiBartenderRouter
import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.engine.ReOffenderEscalationEngine
import com.theftap.engine.ReOffenderIntent
import com.theftap.engine.ReplyCombinerCore
import com.theftap.engine.SafetyGate
import com.theftap.model.BulletScenario
import com.theftap.model.InterceptDisposition
import com.theftap.model.SafetyVerdict
import com.theftap.model.TavernMode

/**
 * THE BLACKOUT ENGINE (NotificationListenerService)
 * - Enforces Last Call (Overnight Blackout) & On the Clock (Day Shift)
 * - Honors 3-Layer Bypass: VIP Velvet Rope, Safe Words, & 3x Rapid Emergency Repeat
 * - Captures live Android RemoteInput reply hooks into RAM-only DirectReplyQueue
 *   so one-tap Take the Bullet / Wingman shade replies work cleanly without disk writes.
 */
class BlackoutService : NotificationListenerService() {

    private lateinit var router: AiBartenderRouter

    override fun onCreate() {
        super.onCreate()
        BlackoutStore.init(applicationContext)
        BartenderNotifier.ensureChannels(applicationContext)
        router = AiBartenderRouter(applicationContext)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return

        val config = BlackoutStore.config.value
        val notification = sbn.notification ?: return

        // Layer 4 Anti-Karen Screenshot Trap Bridge (Android 14–16):
        // When FLAG_SECURE blocks a screenshot, SystemUI posts "Unable to take screenshot" / "Couldn't save screenshot".
        // Inspect title, text, bigText, subText, summary, tickerText & channelId even in OPEN_BAR mode!
        if (!ChaosScorer.isNoSnitchOverlayActive() && ChaosScorer.wasRecentlyInForeground()) {
            val sysExtras = notification.extras
            val sysTitle = listOfNotNull(
                sysExtras?.getCharSequence(Notification.EXTRA_TITLE)?.toString(),
                sysExtras?.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString(),
                notification.tickerText?.toString()
            ).joinToString(" ")
            val sysBody = listOfNotNull(
                sysExtras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString(),
                sysExtras?.getCharSequence(Notification.EXTRA_TEXT)?.toString(),
                sysExtras?.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString(),
                sysExtras?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
            ).joinToString(" ")
            if (BlackoutRules.isSystemScreenshotBlockedNotification(
                    packageName = sbn.packageName,
                    title = sysTitle,
                    body = sysBody,
                    channelId = notification.channelId
                )
            ) {
                ChaosScorer.triggerScreenshotTrapFlash()
                return
            }
        }

        if (sbn.isOngoing) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val mode = config.mode
        if (mode == TavernMode.OPEN_BAR) return

        if (!BlackoutRules.shouldInspectPackage(sbn.packageName, notification.category, mode)) {
            return
        }

        val extras = notification.extras

        // Inspect Android MessagingStyle (WhatsApp, Google Messages, Messenger) so we read the TRUE
        // latest message and immediately drop self-authored "You" echo notifications!
        val msgStyle = runCatching {
            NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        }.getOrNull()
        val styleSelfName = msgStyle?.user?.name?.toString()?.trim()
            ?: extras?.getCharSequence("android.selfDisplayName")?.toString()?.trim()
        val latestMsg = msgStyle?.messages?.lastOrNull()
        if (latestMsg != null) {
            val latestAuthor = latestMsg.person?.name?.toString()?.trim()
            val latestText = latestMsg.text?.toString().orEmpty().trim()
            val isFromSelf = latestMsg.person == null ||
                BlackoutRules.isSelfOrEchoSender(latestAuthor, styleSelfName) ||
                BlackoutRules.isOwnAutoReplyText(latestText) ||
                ChaosScorer.isRecentSentAutoReply(sbn.packageName, sbn.key, latestText)
            if (isFromSelf) {
                // Silently dismiss our own post-reply echo notification without triggering another reply!
                runCatching { cancelNotification(sbn.key) }
                return
            }
        }

        val rawTitle = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val sender = latestMsg?.person?.name?.toString()?.trim().orEmpty().ifEmpty { rawTitle }
        val body = latestMsg?.text?.toString()?.trim().orEmpty().ifEmpty {
            (
                extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_TEXT)
                )?.toString().orEmpty().trim()
        }

        if (sender.isEmpty() && body.isEmpty()) return

        // Hard self-echo guard: NEVER intercept or reply to "You", "Me", or our own bartender auto-replies!
        if (BlackoutRules.isSelfOrEchoSender(sender, styleSelfName) ||
            BlackoutRules.isSelfOrEchoSender(rawTitle, styleSelfName) ||
            BlackoutRules.isOwnAutoReplyText(body) ||
            ChaosScorer.isRecentSentAutoReply(sbn.packageName, sbn.key, body)
        ) {
            runCatching { cancelNotification(sbn.key) }
            return
        }

        val appLabel = resolveAppLabel(sbn.packageName)
        val displaySender = sender.ifEmpty { appLabel }
        val analysis = ChaosScorer.analyzeText(body)

        // 1. VIP Velvet Rope Bypass — pierces Android DND with audible Red Rope alert during Last Call!
        if (BlackoutRules.isVipSender(sender, config.vipContacts)) {
            ChaosScorer.recordEvent(
                sender = displaySender,
                sourceApp = appLabel,
                analysis = analysis,
                disposition = InterceptDisposition.BYPASSED_VIP,
                bartenderQuip = "$displaySender is on the VIP list. Velvet rope opened & bypassed DND!"
            )
            if (mode == TavernMode.LAST_CALL) {
                BartenderNotifier.postEmergencyBypassAlert(
                    context = applicationContext,
                    character = config.character,
                    sender = displaySender,
                    reason = "VIP Velvet Rope",
                    relayedMessage = body.take(400)
                )
            }
            return
        }

        // 2. Safe Word Bypass
        val matchedSafeWord = BlackoutRules.containsSafeWord(body, config.safeWords)
        if (matchedSafeWord != null) {
            ChaosScorer.recordEvent(
                sender = displaySender,
                sourceApp = appLabel,
                analysis = analysis,
                disposition = InterceptDisposition.BYPASSED_SAFE_WORD,
                bartenderQuip = "Safe word '$matchedSafeWord' spotted from $displaySender. Letting it through!"
            )
            BartenderNotifier.postEmergencyBypassAlert(
                context = applicationContext,
                character = config.character,
                sender = displaySender,
                reason = "Safe word '$matchedSafeWord' triggered",
                relayedMessage = body.take(400)
            )
            return
        }

        val senderKey = "${sbn.packageName}:${displaySender.lowercase()}"
        val alreadyReplied = ChaosScorer.hasRepliedToSender(senderKey)
        val reOffenderIntent = ReOffenderEscalationEngine.detectIntent(body, config.character)
        val isBotBanter = alreadyReplied && reOffenderIntent == ReOffenderIntent.TALKING_TO_BOT

        // 3. Emergency 3x Repeat Override (skipped if they are just playfully bantering with the bartender bot;
        //    Safe Words above ALWAYS break through regardless!)
        val isEmergencyBurst = if (!isBotBanter) {
            ChaosScorer.recordSenderPingAndCheckEmergency(sender.ifEmpty { sbn.packageName })
        } else {
            false
        }
        if (config.emergencyRepeatBypass && isEmergencyBurst) {
            ChaosScorer.recordEvent(
                sender = displaySender,
                sourceApp = appLabel,
                analysis = analysis,
                disposition = InterceptDisposition.BYPASSED_EMERGENCY_REPEAT,
                bartenderQuip = "$displaySender hammered 3x in 2 mins—emergency override let it through."
            )
            BartenderNotifier.postEmergencyBypassAlert(
                context = applicationContext,
                character = config.character,
                sender = displaySender,
                reason = "3+ rapid messages in 2 minutes",
                relayedMessage = body.take(400)
            )
            return
        }

        // 4. Rule #1 Hard-Line Check vs Standard Blackout
        val hardLine = SafetyGate.check(body) is SafetyVerdict.Blocked
        val disposition = when {
            hardLine -> InterceptDisposition.SAFETY_HARD_LINE
            mode == TavernMode.LAST_CALL -> InterceptDisposition.BLOCKED_LAST_CALL
            else -> InterceptDisposition.FILTERED_DAY_SHIFT
        }

        // Capture live RemoteInput direct-reply hook (works on WhatsApp, Messenger, SMS, Discord, Telegram)
        val replySlotId = if (!hardLine) {
            DirectReplyQueue.captureFromNotification(
                notification = notification,
                sender = displaySender,
                sourceApp = appLabel,
                sourcePackage = sbn.packageName,
                notificationKey = sbn.key
            )
        } else {
            null
        }

        // AUTOMATIC 1-TO-50 RE-OFFENDER BARTENDER AUTO-REPLY (Last Call only, fires BEFORE cancel!)
        var autoRepliedLine: String? = null
        if (mode == TavernMode.LAST_CALL && config.autoReplyEnabled && !hardLine && replySlotId != null) {
            val strike = ChaosScorer.nextEscalationStrikeOrNull(senderKey)
            if (strike != null) {
                val friendlyName = BlackoutRules.friendlyFirstName(displaySender)
                val outgoingReply = if (strike == 1) {
                    val coreReply = router.generateTakeTheBullet(
                        character = config.character,
                        dialect = config.dialect,
                        senderName = "",
                        scenario = BulletScenario.DRUNK_FRIEND
                    )
                    ReplyCombinerCore.formatOutgoingBartenderMessage(
                        character = config.character,
                        senderName = friendlyName,
                        bodyText = coreReply,
                        isAutoReply = true
                    )
                } else {
                    ReOffenderEscalationEngine.composeEscalationReply(
                        character = config.character,
                        dialect = config.dialect,
                        senderName = friendlyName,
                        strike = strike,
                        intent = reOffenderIntent
                    )
                }
                val sendRes = DirectReplyQueue.sendReply(
                    context = applicationContext,
                    slotId = replySlotId,
                    replyText = outgoingReply,
                    character = config.character,
                    attachCardLinkIfTextOnly = (strike == 1)
                )
                if (sendRes.isSuccess) {
                    autoRepliedLine = outgoingReply
                }
            }
        }

        val quip = when {
            hardLine -> "Hard-line violation bounced at the door from $displaySender."
            autoRepliedLine != null -> "Auto-replied to $displaySender ($appLabel): \"$autoRepliedLine\""
            else -> router.generateInterceptQuip(
                sender = displaySender,
                analysis = analysis,
                character = config.character,
                dialect = config.dialect
            )
        }

        runCatching { cancelNotification(sbn.key) }

        val snap = ChaosScorer.recordEvent(
            sender = displaySender,
            sourceApp = appLabel,
            analysis = analysis,
            disposition = disposition,
            bartenderQuip = quip
        )

        // Post silent lock-screen status card (zero sound/vibe/wake — visible when checking lock screen)
        BartenderNotifier.postBouncerSummary(
            context = applicationContext,
            character = config.character,
            blockedCount = snap.blockedCount,
            latestQuip = quip,
            replySlotId = replySlotId,
            replySender = displaySender
        )
        // Total Silence Rule: NEVER fire a waking heads-up popup when blocking spam!
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val ai = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrElse {
            packageName.substringAfterLast('.')
        }
    }
}
