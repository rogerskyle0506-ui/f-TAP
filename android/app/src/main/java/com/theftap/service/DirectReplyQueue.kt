package com.theftap.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.theftap.engine.SafetyGate
import com.theftap.model.QueuedReplyPreview
import com.theftap.model.SafetyVerdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * PHASE 4: 100% RAM-ONLY ANDROID REMOTEINPUT DIRECT-REPLY QUEUE
 * Captures ephemeral RemoteInput reply actions from intercepted SMS/WhatsApp/Messenger/Discord
 * notifications so you can fire a one-tap "Take the Bullet" or "Wingman" reply straight from the
 * notification shade OR from inside the Wingman Studio tab—without saving message bodies to disk.
 */
object DirectReplyQueue {

    private const val MAX_SLOTS = 12
    private val lock = Any()
    private val idCounter = AtomicLong(1L)

    private data class ReplySlot(
        val slotId: String,
        val sender: String,
        val sourceApp: String,
        val receivedAtMs: Long,
        val actionIntent: PendingIntent?,
        val remoteInputs: Array<RemoteInput>?,
        var lastSentReply: String? = null
    ) {
        fun toPreview(): QueuedReplyPreview = QueuedReplyPreview(
            slotId = slotId,
            sender = sender,
            sourceApp = sourceApp,
            receivedAtMs = receivedAtMs,
            hasLiveRemoteInput = actionIntent != null && !remoteInputs.isNullOrEmpty(),
            lastSentReply = lastSentReply
        )
    }

    private val slots = ArrayDeque<ReplySlot>()
    private val _previews = MutableStateFlow<List<QueuedReplyPreview>>(emptyList())
    val previews: StateFlow<List<QueuedReplyPreview>> = _previews.asStateFlow()

    /**
     * Scans a Notification's standard actions + WearableExtender actions for an Android RemoteInput hook.
     * Returns the assigned slotId (always created in RAM so simulated/live tests work smoothly).
     */
    fun captureFromNotification(
        notification: Notification,
        sender: String,
        sourceApp: String
    ): String? {
        val replyAction = findReplyAction(notification) ?: return null
        val slotId = "slot_${idCounter.getAndIncrement()}"
        synchronized(lock) {
            slots.removeAll { it.sender.equals(sender, ignoreCase = true) && it.sourceApp == sourceApp }
            slots.addFirst(
                ReplySlot(
                    slotId = slotId,
                    sender = sender.ifBlank { sourceApp },
                    sourceApp = sourceApp,
                    receivedAtMs = System.currentTimeMillis(),
                    actionIntent = replyAction.actionIntent,
                    remoteInputs = replyAction.remoteInputs
                )
            )
            trimLocked()
            publishLocked()
        }
        return slotId
    }

    /**
     * Registers a simulated RAM-only reply target from the Bouncer Test Bench so users can test
     * the one-tap Take the Bullet / Wingman flow even before receiving a real SMS.
     */
    fun captureSimulatedSlot(sender: String, sourceApp: String = "Sim Test"): String {
        val slotId = "sim_${idCounter.getAndIncrement()}"
        synchronized(lock) {
            slots.removeAll { it.sender.equals(sender, ignoreCase = true) && it.sourceApp == sourceApp }
            slots.addFirst(
                ReplySlot(
                    slotId = slotId,
                    sender = sender.ifBlank { "Drunk Ex" },
                    sourceApp = sourceApp,
                    receivedAtMs = System.currentTimeMillis(),
                    actionIntent = null,
                    remoteInputs = null
                )
            )
            trimLocked()
            publishLocked()
        }
        return slotId
    }

    fun getSenderForSlot(slotId: String): String? = synchronized(lock) {
        slots.firstOrNull { it.slotId == slotId }?.sender
    }

    /**
     * Dispatches a reply directly into the originating chat app via Android RemoteInput.
     * Checks Rule #1 SafetyGate before sending.
     */
    fun sendReply(context: Context, slotId: String, replyText: String): Result<String> {
        val cleanText = replyText.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Reply text is empty."))
        }
        if (SafetyGate.check(cleanText) is SafetyVerdict.Blocked) {
            return Result.failure(IllegalStateException("Blocked by Rule #1 Hard Line."))
        }

        val slot = synchronized(lock) {
            slots.firstOrNull { it.slotId == slotId }
        } ?: return Result.failure(IllegalStateException("Reply slot expired from RAM."))

        val pi = slot.actionIntent
        val inputs = slot.remoteInputs

        if (pi == null || inputs.isNullOrEmpty()) {
            // Simulated slot (no live external PendingIntent) — confirm local test dispatch cleanly
            synchronized(lock) {
                slot.lastSentReply = cleanText
                publishLocked()
            }
            return Result.success("Simulated shade reply sent to ${slot.sender}: \"$cleanText\"")
        }

        return runCatching {
            val fillInIntent = Intent()
            val bundle = Bundle()
            for (ri in inputs) {
                bundle.putCharSequence(ri.resultKey, cleanText)
            }
            RemoteInput.addResultsToIntent(inputs, fillInIntent, bundle)
            pi.send(context.applicationContext, 0, fillInIntent)

            synchronized(lock) {
                slot.lastSentReply = cleanText
                publishLocked()
            }
            "Direct shade reply fired to ${slot.sender} (${slot.sourceApp})!"
        }
    }

    fun wipeAll() {
        synchronized(lock) {
            slots.clear()
            publishLocked()
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val direct = notification.actions?.firstOrNull { action ->
            action.actionIntent != null && !action.remoteInputs.isNullOrEmpty()
        }
        if (direct != null) return direct

        val wearable = Notification.WearableExtender(notification)
        return wearable.actions.firstOrNull { action ->
            action.actionIntent != null && !action.remoteInputs.isNullOrEmpty()
        }
    }

    private fun trimLocked() {
        while (slots.size > MAX_SLOTS) {
            slots.removeLast()
        }
    }

    private fun publishLocked() {
        _previews.value = slots.map { it.toPreview() }
    }
}
