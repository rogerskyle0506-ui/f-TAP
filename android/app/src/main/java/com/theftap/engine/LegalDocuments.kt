package com.theftap.engine

/**
 * IN-APP TERMS OF SERVICE, PRIVACY POLICY & HOUSE RULES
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
    const val LAST_UPDATED: String = "December 24, 2026"

    val quickSummaryBullets: List<String> = listOf(
        "Adult Comedy + Clean Mode: Rule #1 allows swearing for standard bartenders (blocking hate speech & violence threats); selecting The Holy One enables strict PG Clean Mode.",
        "100% Local & RAM-Only: Zero accounts, zero cloud servers, zero tracking, zero ads.",
        "Not a Safety Tool: Never rely on Last Call, Call Bouncer, or the Sobriety Alarm for medical or life-safety emergencies.",
        "Your Replies, Your Call: You are responsible for any Take the Bullet or Wingman text you send."
    )

    val termsSections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Adult Comedy, Rule #1 & Clean Mode",
            body = "f-TAP is an adult-oriented entertainment, call/notification-filtering, and alarm app with blunt humor and strong profanity across its standard cast. Selecting The Holy One enables strict Clean Mode (anti-profanity filter). Two hard lines are enforced everywhere: explicit hate speech/racism and threats of murder, violence, or physical harm are blocked."
        ),
        LegalSection(
            heading = "2. Fictional & Parody Characters",
            body = "All bartenders inside f-TAP are fictional or comedic parody personas created strictly for entertainment and satire. No character implies affiliation with or endorsement by any real person, religious organization, or government office."
        ),
        LegalSection(
            heading = "3. Not an Emergency or Safety Service",
            body = "VIP lists, Safe Words, Call Screening, Do Not Disturb sync, and 3x Emergency Repeat overrides are convenience features only. Android battery savers, carrier limits, or OS updates can affect calls, notifications, and alarms. Never rely on f-TAP for medical, life-safety, or emergency communications."
        ),
        LegalSection(
            heading = "4. Your Responsibility for Replies",
            body = "Take the Bullet, The Wingman, and Direct Shade Reply generate comedic excuses and roasts. You are solely responsible for any message you copy, share, or send to others."
        ),
        LegalSection(
            heading = "5. Local, Home PC & BYO-AI Models",
            body = "If you connect your own local Wi-Fi AI server (Ollama or LM Studio), import local weights, or provide your own HTTPS AI API key, replies come from your chosen model/provider. The developer is not responsible for third-party model outputs or API charges."
        ),
        LegalSection(
            heading = "6. Proprietary Rights & As-Is Notice",
            body = "f-TAP and its code, art, animations, and branding are proprietary software (All Rights Reserved). Personal use only—no reselling, cloning, or republishing without permission. Provided AS IS without warranties; the developer is not liable for missed calls, missed messages, missed alarms, or social fallout."
        )
    )

    val privacySections: List<LegalSection> = listOf(
        LegalSection(
            heading = "1. Zero Cloud, Zero Accounts, Zero Tracking",
            body = "f-TAP has no login, no cloud database, no analytics SDKs, and no ads. Nothing you write or receive is sent to the developer."
        ),
        LegalSection(
            heading = "2. RAM-Only Message & Call Handling",
            body = "Intercepted notification previews, blocked call entries, quick-reply hooks, chaos scores, and screenshot trap counters live strictly in temporary memory (RAM). Tapping Clear Session Tab or closing the app erases them completely."
        ),
        LegalSection(
            heading = "3. Local-Only Device Storage & Keystore Encryption",
            body = "Your chosen bartender, dialect, VIP names/numbers, safe words, alarm schedule, optional LAN URL, and Terms acceptance stay in private on-device storage with cloud backup disabled (allowBackup=false). Optional BYO-AI API keys are encrypted at rest with AES-256-GCM inside AndroidKeyStore. Barstool Confessions audio stays in private app cache until you tap Burn All."
        ),
        LegalSection(
            heading = "4. Offline OCR & Optional Network Features",
            body = "Screenshot Drop-In runs 100% offline on-device via ML Kit. Network calls only happen if you manually configure a Home PC/BYO-AI Bridge (private LAN HTTP or HTTPS) or tap Sync on Weekly Slang OTA."
        ),
        LegalSection(
            heading = "5. Permissions Explained",
            body = "Notification Access filters alerts during Last Call/Day Shift; Do Not Disturb Access locks silence while letting Red Rope breakthroughs ring; Call Screening blocks non-VIP calls; optional Contacts access matches VIP caller names locally; Exact Alarms power the Sobriety Alarm; Microphone is optional for Barstool Confessions; Screen Capture Protection blocks screenshots and recordings of the app."
        )
    )

    fun needsConsent(acceptedVersion: Int): Boolean = acceptedVersion < LEGAL_VERSION
}
