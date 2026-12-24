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
        body: String?
    ): Boolean {
        val pkg = packageName.orEmpty().lowercase()
        val isSystemPkg = pkg == "com.android.systemui" ||
            pkg == "android" ||
            pkg.contains("systemui") ||
            pkg.contains("screenshot")
        if (!isSystemPkg) return false

        val combined = "${title.orEmpty()} ${body.orEmpty()}".lowercase()
        if (!combined.contains("screenshot") && !combined.contains("screen capture")) {
            return false
        }
        val blockSignals = listOf(
            "couldn't", "could not", "can't", "cannot",
            "not allowed", "isn't allowed", "blocked",
            "failed", "unable", "restricted", "security", "policy", "protected"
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
