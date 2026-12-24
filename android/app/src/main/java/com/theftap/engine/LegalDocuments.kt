package com.theftap.engine

/**
 * PHASE 8.5: IN-APP TERMS OF SERVICE, PRIVACY POLICY & HOUSE RULES
 * Pure Kotlin (JVM-testable). Keeps legal copy 100% bundled offline inside the APK.
 */
enum class LegalTab(val label: String) {
    TERMS("Terms of Service"),
    PRIVACY("Privacy Policy")
}

data class LegalSection(
    val heading: String,
    val body: String
)

object LegalDocuments {

    const val LEGAL_VERSION: Int = 1
    const val LAST_UPDATED: String = "December 23, 2026"

    val quickSummaryBullets: List<String> = listOf(
        "18+ Adult Comedy: Strong profanity is wide open (Rule #1); hate speech and violence threats are strictly blocked.",
        "100% Local & RAM-Only: Zero accounts, zero cloud servers, zero tracking, zero ads.",
        "Not a Safety Tool: Never rely on Last Call or the Sobriety Alarm for medical or life-safety emergencies.",
        "Your Replies, Your Call: You are responsible for any Take the Bullet or Wingman text you send."
    )

    val termsSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Adult Comedy & Rule #1 (18+)",
            body = "f-TAP is an adult-oriented entertainment and notification-filtering app with blunt humor and strong profanity. Two hard lines are enforced locally: explicit hate speech/racism and threats of murder, violence, or physical harm are blocked."
        ),
        LegalSection(
            heading = "2. Not an Emergency or Safety Service",
            body = "VIP lists, Safe Words, and 3x Emergency Repeat overrides are convenience features only. Android battery savers, OS updates, or silent modes can affect notifications and alarms. Never rely on f-TAP for medical, life-safety, or emergency communications."
        ),
        LegalSection(
            heading = "3. Your Responsibility for Replies",
            body = "Take the Bullet, The Wingman, and Direct Shade Reply generate comedic excuses and roasts. You are solely responsible for any message you copy, share, or send to others."
        ),
        LegalSection(
            heading = "4. Local & Home PC AI Models",
            body = "If you connect your own local Wi-Fi AI server (Ollama or LM Studio) or import local weights, replies come directly from your hardware. The developer is not responsible for third-party model outputs."
        ),
        LegalSection(
            heading = "5. Proprietary Rights & As-Is Notice",
            body = "f-TAP and its code, art, animations, and branding are proprietary software (All Rights Reserved). Personal use only—no reselling, cloning, or republishing without permission. Provided AS IS without warranties; the developer is not liable for missed messages, missed alarms, or social fallout."
        )
    )

    val privacySections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Zero Cloud, Zero Accounts, Zero Tracking",
            body = "f-TAP has no login, no cloud database, no analytics SDKs, and no ads. Nothing you write or receive is sent to the developer."
        ),
        LegalSection(
            heading = "2. RAM-Only Message Handling",
            body = "Intercepted notification previews, Direct-Reply (RemoteInput) hooks, chaos scores, and screenshot trap counters live strictly in temporary RAM. Tapping Wipe Tab or closing the app clears them completely."
        ),
        LegalSection(
            heading = "3. Local-Only Device Storage",
            body = "Your chosen bartender, dialect, VIP names, safe words, alarm schedule, optional LAN URL, and Terms acceptance stay in private on-device storage with cloud backup disabled (allowBackup=false). Barstool Confessions audio stays in private app cache until you tap Burn All."
        ),
        LegalSection(
            heading = "4. Offline OCR & Optional Network Features",
            body = "Screenshot Drop-In runs 100% offline on-device via ML Kit. Network calls only happen if you manually configure a Home PC AI Bridge (private LAN HTTP or HTTPS) or tap Sync on Weekly Slang OTA."
        ),
        LegalSection(
            heading = "5. Permissions Explained",
            body = "Notification Access filters alerts during Last Call/Day Shift; DND & Exact Alarms power the Sobriety Alarm; Microphone is optional for Barstool Confessions; FLAG_SECURE locks screens against screenshots and recordings."
        )
    )

    fun needsConsent(acceptedVersion: Int): Boolean = acceptedVersion < LEGAL_VERSION
}
