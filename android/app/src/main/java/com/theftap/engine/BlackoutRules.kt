package com.theftap.engine

import com.theftap.model.TavernMode

/**
 * Pure deterministic matching for VIP Velvet Rope, Safe Words, and target messaging packages.
 * Easy to unit-test with zero Android framework dependency.
 */
object BlackoutRules {

    val DEFAULT_SAFE_WORDS = listOf(
        "911",
        "emergency",
        "hospital",
        "urgent",
        "fire",
        "police"
    )

    // Common messaging & social packages intercepted during Last Call
    val LAST_CALL_TARGET_PACKAGES = setOf(
        "com.google.android.apps.messaging",
        "com.samsung.android.messaging",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "com.facebook.orca",
        "com.facebook.mlite",
        "com.instagram.android",
        "com.snapchat.android",
        "com.discord",
        "org.telegram.messenger",
        "org.thoughtcrime.securesms",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.reddit.frontpage"
    )

    // Noisy social/entertainment packages filtered during On the Clock (Day Shift)
    val DAY_SHIFT_NOISE_PACKAGES = setOf(
        "com.instagram.android",
        "com.snapchat.android",
        "com.facebook.orca",
        "com.discord",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.reddit.frontpage"
    )

    private val SELF_SENDER_TOKENS = setOf(
        "you", "me", "self", "myself", "moi", "tú", "tu", "yo", "ich", "eu"
    )
    private val RE_FIRST_WORD_SPLIT = Regex("""\s+""")

    /**
     * Detects Android MessagingStyle / WhatsApp self-echo sender labels ("You", "Me", or the user's
     * own MessagingStyle display name) so the bouncer NEVER auto-replies to its own sent messages!
     */
    fun isSelfOrEchoSender(sender: String?, selfDisplayName: String? = null): Boolean {
        val clean = sender.orEmpty().trim().lowercase()
        if (clean.isEmpty()) return false
        if (clean in SELF_SENDER_TOKENS) return true
        val selfClean = selfDisplayName.orEmpty().trim().lowercase()
        if (selfClean.isNotEmpty() && clean == selfClean) return true
        return false
    }

    /**
     * Detects if a notification text body is one of The F-Tap's own auto-replies echoed back by
     * WhatsApp / Messenger / SMS so it can never trigger a second auto-reply loop.
     */
    fun isOwnAutoReplyText(text: String?): Boolean {
        val t = text.orEmpty().trim()
        if (t.isEmpty()) return false
        return t.contains("[The F-Tap", ignoreCase = true) ||
            t.contains("Auto-reply by The F-Tap", ignoreCase = true) ||
            t.contains("Final auto-reply by The F-Tap", ignoreCase = true) ||
            t.contains("Auto-reply from The F-Tap", ignoreCase = true)
    }

    /**
     * Extracts a clean, natural first name for greetings ("Sandor Mailith" -> "Sandor") while
     * safely returning "" for phone numbers, "You", "Me", or blank sender labels.
     */
    fun friendlyFirstName(rawSender: String?): String {
        val cleaned = rawSender.orEmpty()
            .substringAfterLast(':')
            .replace(Regex("""\([^)]*\)"""), "")
            .trim()
        if (cleaned.isEmpty() || isSelfOrEchoSender(cleaned)) return ""
        // Skip raw phone numbers or mostly-digit IDs
        val letters = cleaned.count { it.isLetter() }
        if (letters < 2) return ""
        val first = cleaned.split(RE_FIRST_WORD_SPLIT).firstOrNull().orEmpty().trim(',', ':', '-', ' ')
        if (first.isEmpty() || isSelfOrEchoSender(first)) return ""
        return first
    }

    fun isVipSender(sender: String, vipList: List<String>): Boolean {
        val normSender = sender.trim().lowercase()
        if (normSender.isEmpty()) return false
        return vipList.any { vip ->
            val v = vip.trim().lowercase()
            v.isNotEmpty() && (normSender == v || normSender.contains(v))
        }
    }


    fun normalizePhoneDigits(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return if (digits.length == 11 && digits.startsWith("1")) digits.substring(1) else digits
    }

    /**
     * Matches an incoming phone call against the VIP Velvet Rope by contact name OR phone digits
     * (handles formatting like "(705) 555-1234", "+1 705-555-1234", or last 7+ digits).
     */
    fun isVipCaller(callerName: String, phoneNumber: String, vipList: List<String>): Boolean {
        if (callerName.isNotBlank() && isVipSender(callerName, vipList)) return true
        val normPhone = normalizePhoneDigits(phoneNumber)
        if (normPhone.length < 7) return false
        return vipList.any { vip ->
            val vipDigits = normalizePhoneDigits(vip)
            vipDigits.length >= 7 && (
                normPhone == vipDigits ||
                    normPhone.endsWith(vipDigits) ||
                    vipDigits.endsWith(normPhone)
                )
        }
    }

    fun containsSafeWord(text: String, safeWords: List<String>): String? {
        val normText = text.lowercase()
        if (normText.isBlank()) return null
        return safeWords.firstOrNull { word ->
            val w = word.trim().lowercase()
            w.isNotEmpty() && Regex("""\b${Regex.escape(w)}\b""").containsMatchIn(normText)
        }
    }


    /**
     * Detects Android SystemUI notifications posted when FLAG_SECURE blocks a screenshot
     * (e.g. "Couldn't save screenshot" / "Taking screenshots isn't allowed by the app").
     * Used on Android 14–16 devices where FLAG_SECURE suppresses ScreenCaptureCallback.
     */
    fun isSystemScreenshotBlockedNotification(
        packageName: String?,
        title: String?,
        body: String?,
        channelId: String? = null
    ): Boolean {
        val pkg = packageName.orEmpty().lowercase()
        val isSystemPkg = pkg == "com.android.systemui" ||
            pkg == "android" ||
            pkg.contains("systemui") ||
            pkg.contains("screenshot") ||
            pkg.contains("screencapture")
        if (!isSystemPkg) return false

        val combined = "${title.orEmpty()} ${body.orEmpty()}".lowercase()
        val chan = channelId.orEmpty().lowercase()
        val mentionsCapture = combined.contains("screenshot") ||
            combined.contains("screen capture") ||
            combined.contains("be captured") ||
            combined.contains("screen shot") ||
            chan.contains("screenshot") ||
            chan.contains("scr")
        if (!mentionsCapture) return false

        val blockSignals = listOf(
            "couldn't", "could not", "can't", "cannot",
            "not allowed", "isn't allowed", "blocked",
            "failed", "unable", "restricted", "security", "policy",
            "protected", "private content", "be captured", "denied", "disabled"
        )
        return blockSignals.any { combined.contains(it) }
    }

    fun shouldInspectPackage(
        packageName: String,
        category: String?,
        mode: TavernMode
    ): Boolean {
        if (mode == TavernMode.OPEN_BAR) return false
        if (packageName == "com.theftap" || packageName == "android" || packageName == "com.android.systemui") {
            return false
        }
        return when (mode) {
            TavernMode.LAST_CALL -> {
                packageName in LAST_CALL_TARGET_PACKAGES ||
                    category == "msg" ||
                    category == "social" ||
                    category == "email"
            }
            TavernMode.ON_THE_CLOCK -> {
                packageName in DAY_SHIFT_NOISE_PACKAGES ||
                    category == "social"
            }
            TavernMode.OPEN_BAR -> false
        }
    }
}
