package com.theftap.service

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import com.theftap.engine.BartenderShareMedia
import com.theftap.engine.ChaosScorer
import com.theftap.engine.SafetyGate
import com.theftap.model.BartenderCharacter
import com.theftap.model.QueuedReplyPreview
import com.theftap.model.SafetyVerdict
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong

/**
 * 100% RAM-ONLY ANDROID REMOTEINPUT DIRECT-REPLY QUEUE
 * Captures ephemeral RemoteInput reply actions from intercepted SMS/WhatsApp/Messenger/Discord
 * notifications, guards against self-reply echo loops, and attaches a compact transparent bartender
 * PNG whenever the target messaging app's RemoteInput accepts PNG or wildcard image MIME types.
 */
object DirectReplyQueue {

    private const val MAX_SLOTS = 12
    private val lock = Any()
    private val idCounter = AtomicLong(1L)

    private data class ReplySlot(
        val slotId: String,
        val sender: String,
        val sourceApp: String,
        val sourcePackage: String,
        val notificationKey: String,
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

    fun captureFromNotification(
        notification: Notification,
        sender: String,
        sourceApp: String,
        sourcePackage: String = "",
        notificationKey: String = ""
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
                    sourcePackage = sourcePackage,
                    notificationKey = notificationKey,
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

    fun getSenderForSlot(slotId: String): String? = synchronized(lock) {
        slots.firstOrNull { it.slotId == slotId }?.sender
    }

    /**
     * Dispatches a reply directly into the originating chat app via Android RemoteInput.
     * - Records the outgoing reply in ChaosScorer BEFORE firing so instant MessagingStyle echoes
     *   (like WhatsApp's "You" self-notification) are never mistaken for a new incoming text.
     * - If the target chat app's RemoteInput allows PNG or wildcard image MIME types, attaches the compact
     *   240x300 transparent bartender PNG alongside the text.
     */
    fun sendReply(
        context: Context,
        slotId: String,
        replyText: String,
        character: BartenderCharacter? = null,
        attachCardLinkIfTextOnly: Boolean = false
    ): Result<String> {
        val baseText = replyText.trim()
        if (baseText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Reply text is empty."))
        }
        if (SafetyGate.check(baseText) is SafetyVerdict.Blocked) {
            return Result.failure(IllegalStateException("Blocked by Rule #1 Hard Line."))
        }

        val slot = synchronized(lock) {
            slots.firstOrNull { it.slotId == slotId }
        } ?: return Result.failure(IllegalStateException("Reply slot expired from RAM."))

        val pi = slot.actionIntent
        val inputs = slot.remoteInputs

        if (pi == null || inputs.isNullOrEmpty()) {
            return Result.failure(IllegalStateException("Live reply hook expired for ${slot.sender}."))
        }

        return runCatching {
            val appCtx = context.applicationContext
            val fillInIntent = Intent()

            // 1. Check if the messaging app's RemoteInput accepts native PNG image attachments
            var attachedNativePng = false
            if (character != null) {
                val mediaInput = inputs.firstOrNull { ri ->
                    ri.allowedDataTypes.orEmpty().any { mime ->
                        mime.equals("image/png", ignoreCase = true) ||
                            mime.equals("image/*", ignoreCase = true) ||
                            mime.equals("image/webp", ignoreCase = true)
                    }
                }
                if (mediaInput != null) {
                    val pngUri: Uri? = BartenderShareMedia.getCompactBartenderPngUri(appCtx, character)
                    if (pngUri != null) {
                        if (slot.sourcePackage.isNotEmpty()) {
                            runCatching {
                                appCtx.grantUriPermission(
                                    slot.sourcePackage,
                                    pngUri,
                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                )
                            }
                        }
                        fillInIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        RemoteInput.addDataResultToIntent(
                            mediaInput,
                            fillInIntent,
                            mapOf("image/png" to pngUri)
                        )
                        attachedNativePng = true
                    }
                }
            }

            // 2. If messaging app is text-only (e.g. WhatsApp RemoteInput), include the hosted
            //    Open Graph bartender portrait card URL on the opening message so recipients see the character
            val finalText = if (character != null && attachCardLinkIfTextOnly && !attachedNativePng &&
                !baseText.contains(character.bartenderCardUrl(), ignoreCase = true)
            ) {
                val cardLine = "Bartender on duty: ${character.bartenderCardUrl()}"
                if (baseText.contains("— Auto-reply by The F-Tap")) {
                    baseText.replace(
                        "— Auto-reply by The F-Tap",
                        "$cardLine\n— Auto-reply by The F-Tap"
                    )
                } else {
                    "$baseText\n$cardLine"
                }
            } else {
                baseText
            }

            // Register outgoing reply in RAM echo guard BEFORE firing PendingIntent
            if (slot.sourcePackage.isNotEmpty()) {
                ChaosScorer.recordSentAutoReply(
                    packageName = slot.sourcePackage,
                    notificationKey = slot.notificationKey,
                    replyText = finalText
                )
            }

            val bundle = Bundle()
            for (ri in inputs) {
                bundle.putCharSequence(ri.resultKey, finalText)
            }
            RemoteInput.addResultsToIntent(inputs, fillInIntent, bundle)

            pi.send(appCtx, 0, fillInIntent)

            synchronized(lock) {
                slot.lastSentReply = finalText
                publishLocked()
            }
            "Direct reply fired to ${slot.sender} (${slot.sourceApp})!"
        }
    }

    fun wipeAll() {
        synchronized(lock) {
            slots.clear()
            publishLocked()
        }
    }

    private fun findReplyAction(notification: Notification): Notification.Action? {
        val allActions = buildList {
            notification.actions?.let { addAll(it) }
            addAll(Notification.WearableExtender(notification).actions)
        }
        val freeForm = allActions.firstOrNull { action ->
            action.actionIntent != null &&
                action.remoteInputs?.any { it.allowFreeFormInput } == true
        }
        if (freeForm != null) return freeForm

        return allActions.firstOrNull { action ->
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
