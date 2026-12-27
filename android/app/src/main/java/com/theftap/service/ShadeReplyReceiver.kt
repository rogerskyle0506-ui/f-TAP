package com.theftap.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.theftap.data.BlackoutStore
import com.theftap.engine.AiBartenderRouter
import com.theftap.engine.ChaosScorer
import com.theftap.engine.ReplyCombinerCore
import com.theftap.model.BulletScenario
import com.theftap.model.WingmanHeatTier

/**
 * ONE-TAP ANDROID SHADE DIRECT-REPLY RECEIVER
 * Triggered when the user taps "Take the Bullet" or "Send Wingman" straight on The F-Tap's
 * notification in the Android notification shade.
 */
class ShadeReplyReceiver : BroadcastReceiver() {

    companion object {
        const val ACTION_SHADE_TAKE_BULLET = "com.theftap.ACTION_SHADE_TAKE_BULLET"
        const val ACTION_SHADE_WINGMAN = "com.theftap.ACTION_SHADE_WINGMAN"
        const val EXTRA_SLOT_ID = "extra_reply_slot_id"
        const val EXTRA_SENDER = "extra_sender_name"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        BlackoutStore.init(appCtx)
        val cfg = BlackoutStore.config.value

        val slotId = intent.getStringExtra(EXTRA_SLOT_ID) ?: return
        val sender = intent.getStringExtra(EXTRA_SENDER)
            ?: DirectReplyQueue.getSenderForSlot(slotId)
            ?: ""

        val router = AiBartenderRouter(appCtx)
        val rawMessage = when (intent.action) {
            ACTION_SHADE_TAKE_BULLET -> router.generateTakeTheBullet(
                character = cfg.character,
                dialect = cfg.dialect,
                senderName = "",
                scenario = BulletScenario.DRUNK_FRIEND
            )
            ACTION_SHADE_WINGMAN -> router.generateWingmanExcuse(
                character = cfg.character,
                dialect = cfg.dialect,
                tier = WingmanHeatTier.UNHINGED,
                targetName = ""
            )
            else -> return
        }
        val message = ReplyCombinerCore.formatOutgoingBartenderMessage(
            character = cfg.character,
            senderName = sender,
            bodyText = rawMessage,
            isAutoReply = true
        )

        val result = DirectReplyQueue.sendReply(appCtx, slotId, message, cfg.character, attachCardLinkIfTextOnly = true)
        val confirmText = result.getOrElse { err ->
            "Shade reply couldn't fire: ${err.localizedMessage ?: "chat slot expired"}"
        }

        BartenderNotifier.postBouncerSummary(
            context = appCtx,
            character = cfg.character,
            blockedCount = ChaosScorer.currentCount(),
            latestQuip = confirmText,
            replySlotId = null,
            replySender = null
        )
    }
}
