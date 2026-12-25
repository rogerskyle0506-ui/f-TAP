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
