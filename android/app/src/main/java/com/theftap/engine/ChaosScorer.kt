package com.theftap.engine

import com.theftap.model.ChaosSnapshot
import com.theftap.model.InterceptDisposition
import com.theftap.model.InterceptEventRam
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.concurrent.atomic.AtomicLong

/**
 * 100% RAM-ONLY CHAOS ENGINE
 * Scores incoming message chaos, tracks rapid-repeat emergency pings,
 * logs Sobriety Lock Shame Mode fails, Complaint Bin shreds, and Anti-Karen traps strictly in RAM.
 */
object ChaosScorer {

    private const val EMERGENCY_WINDOW_MS = 120_000L
    private const val AUTO_REPLY_COOLDOWN_MS = 600_000L // 10 min legacy default for unit-test compat
    private const val REOFFENDER_MIN_GAP_MS = 10_000L   // 10s anti-loop guard between escalation replies
    private const val REOFFENDER_TTL_MS = 12L * 60L * 60L * 1000L // 12h auto-expiry cap
    private const val MAX_REOFFENDER_ENTRIES = 40
    private const val SENT_ECHO_SUPPRESS_MS = 90_000L
    private const val NOTIFICATION_KEY_ECHO_MS = 12_000L
    private const val EMERGENCY_REPEAT_THRESHOLD = 3
    private const val MAX_EVENTS_IN_RAM = 40

    private val lock = Any()
    private val nextId = AtomicLong(1L)

    private val senderPingTimestamps = mutableMapOf<String, MutableList<Long>>()
    private val lastAutoReplyBySender = mutableMapOf<String, Long>()
    private data class SentAutoReplyStamp(
        val packageName: String,
        val notificationKey: String,
        val normalizedBody: String,
        val sentAtMs: Long
    )
    private val recentSentAutoReplies = ArrayDeque<SentAutoReplyStamp>()
    private data class ReOffenderState(
        var strikeCount: Int = 0,
        var lastReplyAtMs: Long = 0L,
        var updatedAtMs: Long = 0L
    )
    private val reOffenderStates = LinkedHashMap<String, ReOffenderState>()
    private val offenderCounts = mutableMapOf<String, Int>()
    private val events = ArrayDeque<InterceptEventRam>()

    private var blockedTotal = 0
    private var bypassedTotal = 0
    private var totalChaosPoints = 0
    private var capsShoutsTotal = 0
    private var panicBurstsTotal = 0
    private var emojiFloodsTotal = 0
    private var shameFailsTotal = 0
    private var shreddedComplaintsTotal = 0
    private var screenshotTrapTotal = 0
    private var lastReactionMs: Long? = null
    private val sessionTags = linkedSetOf<String>()

    private val _snapshot = MutableStateFlow(ChaosSnapshot())
    val snapshot: StateFlow<ChaosSnapshot> = _snapshot.asStateFlow()

    @Volatile
    private var appInForeground: Boolean = false
    @Volatile
    private var lastForegroundAtMs: Long = 0L
    @Volatile
    private var noSnitchOverlayActive: Boolean = false
    @Volatile
    private var noSnitchOpenedAtMs: Long = 0L
    private var lastTrapFlashAtMs: Long = 0L
    private var lastMetaCaptureAtMs: Long = 0L

    private val _trapFlashNonce = MutableStateFlow(0)
    val trapFlashNonce: StateFlow<Int> = _trapFlashNonce.asStateFlow()

    private val _metaCaptureNonce = MutableStateFlow(0)
    val metaCaptureNonce: StateFlow<Int> = _metaCaptureNonce.asStateFlow()

    data class LiveInterceptVoiceEvent(
        val nonce: Long = 0L,
        val sender: String = "",
        val sourceApp: String = "",
        val spokenLine: String = ""
    )

    private val _liveInterceptVoiceEvent = MutableStateFlow(LiveInterceptVoiceEvent())
    val liveInterceptVoiceEvent: StateFlow<LiveInterceptVoiceEvent> = _liveInterceptVoiceEvent.asStateFlow()

    fun isAppStrictlyInForeground(): Boolean = appInForeground

    fun setNoSnitchOverlayActive(active: Boolean, nowMs: Long = System.currentTimeMillis()) {
        synchronized(lock) {
            noSnitchOverlayActive = active
            if (active) {
                noSnitchOpenedAtMs = nowMs
            } else {
                noSnitchOpenedAtMs = 0L
            }
        }
    }

    fun isNoSnitchOverlayActive(): Boolean = noSnitchOverlayActive

    /**
     * Fires when the user screenshots the No-Snitch roast screen itself during the 5-second window.
     * Requires a 650ms grace period after opening (so delayed signals from the initial blocked shot
     * never false-trigger) and a 1.2s debounce so dual OS + hardware signals fire only once.
     */
    fun triggerNoSnitchMetaCapture(nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            if (!noSnitchOverlayActive) return false
            if (nowMs - noSnitchOpenedAtMs < 650L) return false
            if (nowMs - lastMetaCaptureAtMs < 1_200L) return false
            lastMetaCaptureAtMs = nowMs
            _metaCaptureNonce.value = _metaCaptureNonce.value + 1
            return true
        }
    }

    fun setAppForeground(inForeground: Boolean, nowMs: Long = System.currentTimeMillis()) {
        appInForeground = inForeground
        lastForegroundAtMs = nowMs
    }

    /**
     * Returns true if f-TAP is in foreground or paused within the last 2.5 seconds
     * (covering brief system UI focus dips during screenshot capture attempts).
     */
    fun wasRecentlyInForeground(nowMs: Long = System.currentTimeMillis()): Boolean {
        return appInForeground || (nowMs - lastForegroundAtMs) in 0L..6_000L
    }

    /**
     * Debounced trigger for the 5-second pure-black No-Snitching overlay.
     * Prevents duplicate triggers if both ScreenCaptureCallback and SystemUI fire together.
     */
    fun triggerScreenshotTrapFlash(nowMs: Long = System.currentTimeMillis()): Boolean {
        synchronized(lock) {
            if (nowMs - lastTrapFlashAtMs < 5_500L) return false
            lastTrapFlashAtMs = nowMs
            screenshotTrapTotal++
            sessionTags.add("#caughtredhanded")
            publishLocked()
            _trapFlashNonce.value = _trapFlashNonce.value + 1
            return true
        }
    }

    data class MessageAnalysis(
        val chaosPoints: Int,
        val isAllCapsShout: Boolean,
        val isPanicBurst: Boolean,
        val isEmojiFlood: Boolean,
        val tags: List<String>
    )

    private val panicRegex = Regex(
        """\b(call\s*me|pick\s*up|answer\s*me|where\s*are\s*you|hello\?+|are\s*you\s*awake|u\s*up|urgently|wtf)\b""",
        RegexOption.IGNORE_CASE
    )

    fun analyzeText(rawText: String, hourOfDay: Int = currentHour()): MessageAnalysis {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) {
            return MessageAnalysis(
                chaosPoints = 4,
                isAllCapsShout = false,
                isPanicBurst = false,
                isEmojiFlood = false,
                tags = listOf("#barclosed")
            )
        }

        val letters = trimmed.filter { it.isLetter() }
        val upperLetters = letters.count { it.isUpperCase() }
        val capsRatio = if (letters.length >= 6) upperLetters.toDouble() / letters.length else 0.0
        val isCaps = capsRatio >= 0.65

        val exclamations = trimmed.count { it == '!' || it == '?' }
        val isPanic = exclamations >= 3 || panicRegex.containsMatchIn(trimmed)

        val emojiCount = countEmojis(trimmed)
        val isEmojiFlood = emojiCount >= 4

        val isLateNight = hourOfDay >= 23 || hourOfDay < 5
        val isWallOfText = trimmed.length >= 160

        var points = 6
        val tags = mutableListOf<String>()

        if (isCaps) {
            points += 14
            tags += "#allcaps"
        }
        if (isPanic) {
            points += 16
            tags += "#crashout"
        }
        if (isEmojiFlood) {
            points += 10
            tags += "#cringyuncle"
        }
        if (isWallOfText) {
            points += 12
            tags += "#walloftext"
        }
        if (isLateNight) {
            points += 10
            tags += "#2amchaos"
        }
        if (tags.isEmpty()) {
            tags += "#barclosed"
        }

        return MessageAnalysis(
            chaosPoints = points,
            isAllCapsShout = isCaps,
            isPanicBurst = isPanic,
            isEmojiFlood = isEmojiFlood,
            tags = tags.distinct()
        )
    }


    /**
     * Per-sender auto-reply throttle (once per 10 minutes) so the bartender never spams a friend
     * or gets caught in an infinite reply loop with another auto-responder.
     */
    private fun normalizeForEchoMatch(raw: String): String =
        raw.lowercase().filter { it.isLetterOrDigit() }

    /**
     * Records an outgoing bartender auto-reply in RAM so any immediate MessagingStyle echo
     * posted back by WhatsApp / Messenger / SMS is recognized and dropped silently.
     */
    fun recordSentAutoReply(
        packageName: String,
        notificationKey: String = "",
        replyText: String,
        nowMs: Long = System.currentTimeMillis()
    ) {
        val norm = normalizeForEchoMatch(replyText)
        synchronized(lock) {
            recentSentAutoReplies.addFirst(
                SentAutoReplyStamp(
                    packageName = packageName.lowercase(),
                    notificationKey = notificationKey,
                    normalizedBody = norm,
                    sentAtMs = nowMs
                )
            )
            while (recentSentAutoReplies.size > 24) {
                recentSentAutoReplies.removeLast()
            }
        }
    }

    /**
     * Returns true if [incomingBody] or [notificationKey] matches an auto-reply that f-TAP just
     * dispatched to [packageName], preventing WhatsApp "You" self-reply double-firing.
     */
    fun isRecentSentAutoReply(
        packageName: String,
        notificationKey: String = "",
        incomingBody: String,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        val pkg = packageName.lowercase()
        val normIn = normalizeForEchoMatch(incomingBody)
        synchronized(lock) {
            recentSentAutoReplies.removeAll { nowMs - it.sentAtMs > SENT_ECHO_SUPPRESS_MS }
            for (stamp in recentSentAutoReplies) {
                if (stamp.packageName != pkg) continue
                // Same notification key updated within 12s right after we replied
                if (notificationKey.isNotEmpty() &&
                    stamp.notificationKey == notificationKey &&
                    (nowMs - stamp.sentAtMs) in 0L..NOTIFICATION_KEY_ECHO_MS
                ) {
                    return true
                }
                // Body matches or overlaps our own recently sent reply text (even if truncated by WhatsApp!)
                if (normIn.length >= 16 && stamp.normalizedBody.length >= 16) {
                    val sampleIn = normIn.take(48)
                    val sampleSent = stamp.normalizedBody.take(48)
                    if (stamp.normalizedBody.contains(sampleIn) || normIn.contains(sampleSent)) {
                        return true
                    }
                }
            }
            return false
        }
    }

    /**
     * Returns true if we have already auto-replied to [senderKey] during the current Last Call session.
     */
    fun hasRepliedToSender(senderKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = senderKey.trim().lowercase().ifEmpty { return false }
        synchronized(lock) {
            pruneExpiredReOffendersLocked(nowMs)
            return (reOffenderStates[key]?.strikeCount ?: 0) > 0
        }
    }

    /**
     * Checks & advances the 1-to-50 RAM-only re-offender strike counter for [senderKey].
     * - Returns `1..50` when an auto-reply should fire (1 = first cutoff, 2..50 = escalating replies).
     * - Returns `null` if inside the 10-second anti-loop cooldown OR after strike 50 cutoff is reached.
     */
    fun nextEscalationStrikeOrNull(
        senderKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int? {
        val key = senderKey.trim().lowercase().ifEmpty { return null }
        synchronized(lock) {
            pruneExpiredReOffendersLocked(nowMs)
            val existing = reOffenderStates[key]
            if (existing != null) {
                if (existing.strikeCount >= ReOffenderEscalationEngine.MAX_ESCALATION_STRIKE) {
                    return null
                }
                if ((nowMs - existing.lastReplyAtMs) in 0L until REOFFENDER_MIN_GAP_MS) {
                    return null
                }
                existing.strikeCount += 1
                existing.lastReplyAtMs = nowMs
                existing.updatedAtMs = nowMs
                return existing.strikeCount
            }
            if (reOffenderStates.size >= MAX_REOFFENDER_ENTRIES) {
                val oldestKey = reOffenderStates.keys.firstOrNull()
                if (oldestKey != null) reOffenderStates.remove(oldestKey)
            }
            reOffenderStates[key] = ReOffenderState(
                strikeCount = 1,
                lastReplyAtMs = nowMs,
                updatedAtMs = nowMs
            )
            return 1
        }
    }

    /**
     * Immediately clears all overnight re-offender escalation counters and echo stamps from RAM
     * (called automatically on morning alarm wake-up, opening Daily report, or returning to Open Bar)
     * so memory never bloats.
     */
    fun clearReOffenderMemory() {
        synchronized(lock) {
            reOffenderStates.clear()
            lastAutoReplyBySender.clear()
            recentSentAutoReplies.clear()
            senderPingTimestamps.clear()
        }
        CharacterLibraryEngine.clearSessionDecks()
    }

    fun activeReOffenderCount(): Int = synchronized(lock) { reOffenderStates.size }

    private fun pruneExpiredReOffendersLocked(nowMs: Long) {
        val it = reOffenderStates.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            if (nowMs - e.value.updatedAtMs > REOFFENDER_TTL_MS) {
                it.remove()
            }
        }
    }

    fun shouldSendAutoReply(senderKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = senderKey.trim().lowercase().ifEmpty { return false }
        synchronized(lock) {
            val lastSent = lastAutoReplyBySender[key]
            if (lastSent != null && (nowMs - lastSent) in 0L until AUTO_REPLY_COOLDOWN_MS) {
                return false
            }
            lastAutoReplyBySender[key] = nowMs
            return true
        }
    }

    fun recordSenderPingAndCheckEmergency(sender: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val key = sender.trim().lowercase().ifEmpty { "unknown" }
        synchronized(lock) {
            val times = senderPingTimestamps.getOrPut(key) { mutableListOf() }
            times.add(nowMs)
            times.removeAll { nowMs - it > EMERGENCY_WINDOW_MS }
            return times.size >= EMERGENCY_REPEAT_THRESHOLD
        }
    }

    fun recordSobrietyOutcome(shameFails: Int, reactionMs: Long?) {
        synchronized(lock) {
            shameFailsTotal += shameFails.coerceAtLeast(0)
            if (reactionMs != null) {
                lastReactionMs = reactionMs
            }
            if (shameFails > 0) {
                sessionTags.add("#shamemode")
            }
            publishLocked()
        }
    }

    fun recordShreddedComplaint(): Int {
        synchronized(lock) {
            shreddedComplaintsTotal++
            sessionTags.add("#filedintrash")
            publishLocked()
            return shreddedComplaintsTotal
        }
    }

    fun recordScreenshotTrapAttempt(): Int {
        synchronized(lock) {
            screenshotTrapTotal++
            sessionTags.add("#caughtredhanded")
            publishLocked()
            return screenshotTrapTotal
        }
    }

    fun recordEvent(
        sender: String,
        sourceApp: String,
        analysis: MessageAnalysis,
        disposition: InterceptDisposition,
        bartenderQuip: String,
        nowMs: Long = System.currentTimeMillis()
    ): ChaosSnapshot {
        synchronized(lock) {
            val cleanSender = sender.trim().ifEmpty { "Unknown Patron" }
            val isBlocked = disposition == InterceptDisposition.BLOCKED_LAST_CALL ||
                disposition == InterceptDisposition.FILTERED_DAY_SHIFT ||
                disposition == InterceptDisposition.SAFETY_HARD_LINE

            if (isBlocked) {
                blockedTotal++
                val count = (offenderCounts[cleanSender] ?: 0) + 1
                offenderCounts[cleanSender] = count
                if (count >= 3) {
                    sessionTags.add("#doubletexting")
                }
            } else {
                bypassedTotal++
            }

            totalChaosPoints += analysis.chaosPoints
            if (analysis.isAllCapsShout) capsShoutsTotal++
            if (analysis.isPanicBurst) panicBurstsTotal++
            if (analysis.isEmojiFlood) emojiFloodsTotal++
            sessionTags.addAll(analysis.tags)

            val event = InterceptEventRam(
                id = nextId.getAndIncrement(),
                timestampMs = nowMs,
                sender = cleanSender,
                sourceApp = sourceApp,
                disposition = disposition,
                chaosPoints = analysis.chaosPoints,
                tags = analysis.tags,
                bartenderQuip = bartenderQuip
            )
            events.addFirst(event)
            while (events.size > MAX_EVENTS_IN_RAM) {
                events.removeLast()
            }

            if (isBlocked && bartenderQuip.isNotBlank()) {
                _liveInterceptVoiceEvent.value = LiveInterceptVoiceEvent(
                    nonce = event.id,
                    sender = cleanSender,
                    sourceApp = sourceApp,
                    spokenLine = bartenderQuip
                )
            }

            return publishLocked()
        }
    }

    private fun publishLocked(): ChaosSnapshot {
        val top = offenderCounts.maxByOrNull { it.value }
        val meter = totalChaosPoints.coerceIn(0, 100)
        val credit = (850 - (totalChaosPoints * 2) - (shameFailsTotal * 15) + (blockedTotal * 5)).coerceIn(300, 850)

        val snap = ChaosSnapshot(
            blockedCount = blockedTotal,
            bypassedCount = bypassedTotal,
            totalChaosPoints = totalChaosPoints,
            chaosMeter = meter,
            barCreditScore = credit,
            capsShouts = capsShoutsTotal,
            panicBursts = panicBurstsTotal,
            emojiFloods = emojiFloodsTotal,
            shameFailsCount = shameFailsTotal,
            lastSobrietyReactionMs = lastReactionMs,
            topOffender = top?.key ?: "Nobody yet",
            topOffenderPings = top?.value ?: 0,
            activeTags = sessionTags.take(10),
            recentEvents = events.toList(),
            shreddedComplaintsCount = shreddedComplaintsTotal,
            screenshotTrapCount = screenshotTrapTotal
        )
        _snapshot.value = snap
        return snap
    }

    fun currentCount(): Int = _snapshot.value.blockedCount

    fun wipeTab() {
        synchronized(lock) {
            senderPingTimestamps.clear()
            lastAutoReplyBySender.clear()
            recentSentAutoReplies.clear()
            reOffenderStates.clear()
            offenderCounts.clear()
            events.clear()
            blockedTotal = 0
            bypassedTotal = 0
            totalChaosPoints = 0
            capsShoutsTotal = 0
            panicBurstsTotal = 0
            emojiFloodsTotal = 0
            shameFailsTotal = 0
            shreddedComplaintsTotal = 0
            screenshotTrapTotal = 0
            lastTrapFlashAtMs = 0L
            lastMetaCaptureAtMs = 0L
            noSnitchOverlayActive = false
            noSnitchOpenedAtMs = 0L
            lastReactionMs = null
            sessionTags.clear()
            _snapshot.value = ChaosSnapshot()
        }
        CharacterLibraryEngine.clearSessionDecks()
    }

    private fun countEmojis(text: String): Int {
        var count = 0
        var i = 0
        while (i < text.length) {
            val cp = Character.codePointAt(text, i)
            if (cp in 0x1F300..0x1FAFF || cp in 0x2600..0x27BF) {
                count++
            }
            i += Character.charCount(cp)
        }
        return count
    }

    private fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
}
