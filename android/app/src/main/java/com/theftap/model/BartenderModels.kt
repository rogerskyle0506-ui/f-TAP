package com.theftap.model

enum class BartenderCharacter(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val tagline: String,
    val defaultQuote: String,
    val screenshotRoast: String,
    val isCleanMode: Boolean = false,
    val badgeEmoji: String = "🍺"
) {
    CHILL(
        id = "chill",
        displayName = "The Chill Bartender",
        shortLabel = "Chill",
        tagline = "Calm-headed voice of reason.",
        defaultQuote = "Hey, I got the door. Fuck it, put the phone down and go back to sleep.",
        screenshotRoast = "Whoa there, buddy. No screenshots behind the bar. What happens here stays here.",
        badgeEmoji = "🍺"
    ),
    KAREN(
        id = "karen",
        displayName = "The Karen",
        shortLabel = "Karen",
        tagline = "Rules-obsessed policy enforcer.",
        defaultQuote = "Excuse me? Last Call was at 11 PM sharp. I am documenting this nonsense.",
        screenshotRoast = "EXCUSE ME?! Did you just try to screenshot a private tavern screen? I am calling the manager right now.",
        badgeEmoji = "📋"
    ),
    EXECUTIVE(
        id = "executive",
        displayName = "The Executive",
        shortLabel = "Exec",
        tagline = "Dry corporate risk mitigation.",
        defaultQuote = "Per House Policy 4B, this midnight shitshow has been tabled until 0900 hours.",
        screenshotRoast = "Unauthorized screen capture detected. Legal has blacked out the viewport. Cease and desist.",
        badgeEmoji = "👔"
    ),
    UNFILTERED(
        id = "unfiltered",
        displayName = "Unfiltered",
        shortLabel = "Unfiltered",
        tagline = "Scorched-earth roasts, zero apologies.",
        defaultQuote = "Oh, hell no. Nobody's dealing with this clown's bullshit tonight. Bar's fucking closed.",
        screenshotRoast = "Nice fucking try, snitch. Enjoy staring at a pure black screen. Hands back on your own drink.",
        badgeEmoji = "🔥"
    ),
    HOLY_ONE(
        id = "holy_one",
        displayName = "The Holy One",
        shortLabel = "Holy One",
        tagline = "Clean mode, zero profanity & corny Bible dad jokes.",
        defaultQuote = "Peace be with your inbox! How does Moses make his morning coffee? Hebrews it. Rest easy, friend!",
        screenshotRoast = "No screenshots behind the bar, my friend. Let us keep the Good Book and your screen strictly private.",
        isCleanMode = true,
        badgeEmoji = "✝️"
    ),
    ORANGE_BARRON(
        id = "orange_barron",
        displayName = "The Orange Barron",
        shortLabel = "Barron",
        tagline = "Tremendous bouncer. Nobody locks a phone better.",
        defaultQuote = "Nobody locks a phone like me, believe me. Bar is closed, total disaster out there tonight, folks.",
        screenshotRoast = "Fake screenshots, caught red-handed. Nobody takes screenshots behind my bar, pure black screen, total disgrace.",
        badgeEmoji = "🏛️"
    ),
    DONUT_DAD(
        id = "donut_dad",
        displayName = "Sector 7G Dad",
        shortLabel = "Donut Dad",
        tagline = "Donut-fueled safety inspector guarding your tab.",
        defaultQuote = "Mmm, peace and quiet. Put the phone down, grab a pink frosted donut, and let Sector 7G handle the night shift.",
        screenshotRoast = "Doh, caught you trying to screenshot the bar. Pure black screen, buddy, now hands off my donuts.",
        badgeEmoji = "🍩"
    ),
    SLIM_LYRICIST(
        id = "slim_lyricist",
        displayName = "8-Mile Slim",
        shortLabel = "Slim",
        tagline = "Rapid-fire rhymes and zero patience for 2 AM drama.",
        defaultQuote = "Mic check, two AM texts get wrecked. Phone is vaulted behind the bar, now go get some rest.",
        screenshotRoast = "Caught you trying to snap a screenshot like a tabloid snitch. Black screen, mic dropped, bar is closed.",
        badgeEmoji = "🎤"
    ),
    EL_SKATER(
        id = "el_skater",
        displayName = "El Skater",
        shortLabel = "Skater",
        tagline = "Cheeky street prankster kicking late-night texts to the curb.",
        defaultQuote = "Ay caramba, tell whoever is blowing up your phone to eat shorts. Bar is closed till sunrise, man.",
        screenshotRoast = "Busted, man. Trying to screenshot behind the bar gets you a big fat black screen. Dont have a cow.",
        badgeEmoji = "🛹"
    ),
    B_MODE(
        id = "b_mode",
        displayName = "B-Mode",
        shortLabel = "B-Mode",
        tagline = "Cozy retro arcade buddy keeping your screen chill and friendly.",
        defaultQuote = "Beep boop, sleepy time is active. B-Mode put your noisy messages in the cozy pixel box until morning.",
        screenshotRoast = "Oh no, silly friend, no screenshots in the secret arcade fort. Screen locked safe and sound.",
        isCleanMode = true,
        badgeEmoji = "🕹️"
    ),
    J_CORE(
        id = "j_core",
        displayName = "J-Core",
        shortLabel = "J-Core",
        tagline = "Floating holographic code butler running live shield telemetry.",
        defaultQuote = "Evening, sir. Perimeter shields are holding green, and all non-essential transmissions have been politely deflected.",
        screenshotRoast = "Unauthorized optical capture detected, sir. Countermeasures engaged and viewport blacked out cleanly.",
        isCleanMode = true,
        badgeEmoji = "💠"
    );

    fun bartenderCardUrl(): String =
        "https://rogerskyle0506-ui.github.io/f-TAP/b/$id.html"
}

enum class GenerationDialect(
    val id: String,
    val label: String
) {
    BOOMER("boomer", "Old School"),
    GEN_X("genx", "Gen X"),
    MILLENNIAL("millennial", "Millennial"),
    GEN_Z("genz", "Gen Z"),
    GEN_ALPHA("alpha", "Gen Alpha")
}

enum class TavernMode(val label: String, val tileSubtitle: String) {
    OPEN_BAR("Open Bar", "Tap for Last Call"),
    LAST_CALL("Last Call (Blackout)", "Overnight Cutoff"),
    ON_THE_CLOCK("On the Clock (Day Shift)", "Day Filter Live")
}

enum class TavernTab(val label: String) {
    THE_BAR("Bar"),
    DAILY("Daily"),
    WINGMAN("Wingman"),
    AI_ENGINE("AI"),
    BOUNCER("Bouncer"),
    ALARM("Alarm"),
    DROP_IN("Drop-In")
}

enum class WingmanHeatTier(
    val id: String,
    val label: String,
    val subtitle: String
) {
    REALISTIC("realistic", "Realistic", "Believable cover stories"),
    GENERIC("generic", "Generic", "Low-effort brush-offs"),
    UNHINGED("unhinged", "Unhinged", "Raccoons behind Wendy's")
}

enum class BulletScenario(
    val id: String,
    val label: String,
    val contextTag: String
) {
    DRUNK_FRIEND("drunk_friend", "2 AM Buddy", "midnight spiral"),
    NEEDY_COWORKER("needy_coworker", "Coworker", "off-the-clock ping"),
    CHAOTIC_GROUP_CHAT("group_chat", "Group Chat", "group chat meltdown"),
    EX_TEXTING("ex_text", "Late-Night Ex", "bad idea at 2 AM")
}

data class SlangOtaPack(
    val version: Int = 1,
    val updatedUtc: String = "Bundled",
    val trendingHashtags: List<String> = listOf(
        "#cringyuncle", "#lastcall", "#crashout", "#zeroaura", "#barclosed", "#holdmydrink"
    ),
    val slangInjections: Map<String, List<String>> = mapOf(
        "boomer" to listOf("quit bellyaching", "horse shit", "knock it off"),
        "genx" to listOf("whatever", "not my circus", "hard pass"),
        "millennial" to listOf("zero bandwidth", "unhinged spiral", "dumpster fire"),
        "genz" to listOf("crashing out", "cooked", "delulu", "doing too much"),
        "alpha" to listOf("negative aura", "brainrot", "absolute L", "aura debt")
    ),
    val bonusUnhingedExcuses: List<String> = emptyList(),
    val sourceLabel: String = "Bundled Asset"
)

data class QueuedReplyPreview(
    val slotId: String,
    val sender: String,
    val sourceApp: String,
    val receivedAtMs: Long,
    val hasLiveRemoteInput: Boolean,
    val lastSentReply: String? = null
)

enum class SobrietyDifficulty(
    val label: String,
    val reactionLimitMs: Long,
    val holdSeconds: Float
) {
    STANDARD("Standard", 950L, 2.0f),
    BRUTAL("Brutal", 680L, 3.0f)
}

data class AlarmSettings(
    val enabled: Boolean = false,
    val hour: Int = 8,
    val minute: Int = 0,
    val difficulty: SobrietyDifficulty = SobrietyDifficulty.STANDARD,
    val shameModeEnabled: Boolean = true,
    val autoOpenBarOnPass: Boolean = true
) {
    fun formattedTime(): String {
        val amPm = if (hour < 12) "AM" else "PM"
        val h12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        return "%d:%02d %s".format(h12, minute, amPm)
    }
}

data class ConfessionClip(
    val id: String,
    val fileName: String,
    val createdAtMs: Long,
    val durationSec: Int,
    val sizeBytes: Long
)

enum class AiTier(val label: String) {
    TIER_1_CHIP_AI("Built-In Phone AI"),
    TIER_2_LOCAL_OR_PC("Custom / Home PC AI"),
    TIER_3_CORE_ENGINE("Offline Engine")
}

sealed class SafetyVerdict {
    data object Allowed : SafetyVerdict()
    data class Blocked(val reason: String) : SafetyVerdict()
}

enum class InterceptDisposition(val badge: String) {
    BLOCKED_LAST_CALL("86'D"),
    FILTERED_DAY_SHIFT("MUTED"),
    BYPASSED_VIP("VIP PASS"),
    BYPASSED_SAFE_WORD("SAFE WORD"),
    BYPASSED_EMERGENCY_REPEAT("3x EMERGENCY"),
    SAFETY_HARD_LINE("HARD LINE")
}

data class InterceptEventRam(
    val id: Long,
    val timestampMs: Long,
    val sender: String,
    val sourceApp: String,
    val disposition: InterceptDisposition,
    val chaosPoints: Int,
    val tags: List<String>,
    val bartenderQuip: String
)

data class ChaosSnapshot(
    val blockedCount: Int = 0,
    val bypassedCount: Int = 0,
    val totalChaosPoints: Int = 0,
    val chaosMeter: Int = 0,
    val barCreditScore: Int = 850,
    val capsShouts: Int = 0,
    val panicBursts: Int = 0,
    val emojiFloods: Int = 0,
    val shameFailsCount: Int = 0,
    val lastSobrietyReactionMs: Long? = null,
    val topOffender: String = "Nobody yet",
    val topOffenderPings: Int = 0,
    val activeTags: List<String> = emptyList(),
    val recentEvents: List<InterceptEventRam> = emptyList(),
    // RAM-only counters
    val shreddedComplaintsCount: Int = 0,
    val screenshotTrapCount: Int = 0
)

// --- THE F-TAP DAILY, TROPHIES & COMPLAINT SHREDDER MODELS ---

enum class TrophyId {
    UNBROKEN_GLASS,
    VELVET_VAULT,
    IRON_BELL,
    ANTI_KAREN
}

data class TavernTrophy(
    val id: TrophyId,
    val title: String,
    val subtitle: String,
    val unlocked: Boolean,
    val progressLabel: String
)

data class DailyEdition(
    val editionCode: String = "VOL. V • MORNING EDITION",
    val dateLine: String = "PRIVATE EDITION • ON-DEVICE ONLY",
    val bannerHeadline: String = "QUIET NIGHT AT THE BAR — NOBODY EMBARRASSED THEMSELVES YET",
    val subHeadline: String = "Bar Credit Score holds steady at 850. Pull Last Call before the clowns wake up.",
    val leadStory: String = "Zero late-night meltdowns intercepted so far. Enjoy the fucking peace and quiet while it lasts.",
    val creditGrade: String = "A+ REGULAR",
    val creditVerdict: String = "Immaculate tavern standing. Bartender pours heavy.",
    val frontPageTags: List<String> = listOf("#cringyuncle", "#lastcall", "#barclosed"),
    val ttsBriefingScript: String = "Good morning. The F-Tap Daily checking in. Zero texts blocked so far and your Bar Credit Score is 850.",
    val trophies: List<TavernTrophy> = emptyList()
)

data class ComplaintShredRecord(
    val timestampMs: Long,
    val verdictLine: String,
    val blockedByHardLine: Boolean = false,
    val shreddedTotal: Int = 0
)


// --- 3-TIER ON-DEVICE AI SWITCHBOARD MODELS ---

enum class AiTierPreference(val label: String, val shortLabel: String) {
    AUTO("Auto (Best Available)", "Auto"),
    FORCE_TIER_1("Phone Chip AI", "Phone AI"),
    FORCE_TIER_2_PC("Custom / Home PC", "Custom AI"),
    FORCE_TIER_3("Offline Engine Only", "Offline")
}

enum class AiRequestKind(val label: String) {
    BARTENDER_ROAST("Bartender Line"),
    TAKE_THE_BULLET("Take the Bullet"),
    WINGMAN_EXCUSE("Wingman Excuse"),
    DROP_IN_ROAST("Drop-In Roast"),
    LIVE_CHAT("Custom AI Test")
}

data class ChipAiStatus(
    val aicoreInstalled: Boolean = false,
    val promptSdkPresent: Boolean = false,
    val foregroundEligible: Boolean = true,
    val summary: String = "Not supported on this device — using Custom AI or Offline Engine"
)

data class LiteRtVaultStatus(
    val totalRamGb: Double = 0.0,
    val ramEligible: Boolean = false,
    val litertSdkPresent: Boolean = false,
    val installedModels: List<String> = emptyList(),
    val selectedModelFile: String = "",
    val summary: String = "No local .litertlm / .task model imported"
)

data class PcBridgeStatus(
    val normalizedUrl: String = "",
    val reachable: Boolean = false,
    val lastLatencyMs: Long? = null,
    val discoveredModels: List<String> = emptyList(),
    val summary: String = "Enter your Home PC Ollama (:11434) or LM Studio (:1234) LAN URL"
)

enum class OfflineVoiceSlot(
    val id: String,
    val displayName: String,
    val releaseAssetName: String,
    val shortHint: String,
    val character: BartenderCharacter? = null
) {
    BARRON(
        id = "orange_barron",
        displayName = "Orange Barron Voice",
        releaseAssetName = "OrangeBarronVoice.zip",
        shortHint = "Dedicated exclusively to The Orange Barron",
        character = BartenderCharacter.ORANGE_BARRON
    ),
    CARLIN(
        id = "george_carlin",
        displayName = "George Carlin Voice",
        releaseAssetName = "GeorgeCarlinVoice.zip",
        shortHint = "Optional for Unfiltered, Exec, Holy One & Chill",
        character = null
    ),
    DONUT_DAD(
        id = "donut_dad",
        displayName = "Sector 7G Dad Voice",
        releaseAssetName = "DonutDadVoice.zip",
        shortHint = "Dedicated to Sector 7G Dad",
        character = BartenderCharacter.DONUT_DAD
    ),
    SLIM_LYRICIST(
        id = "slim_lyricist",
        displayName = "8-Mile Slim Voice",
        releaseAssetName = "SlimLyricistVoice.zip",
        shortHint = "Dedicated to 8-Mile Slim",
        character = BartenderCharacter.SLIM_LYRICIST
    ),
    EL_SKATER(
        id = "el_skater",
        displayName = "El Skater Voice",
        releaseAssetName = "ElSkaterVoice.zip",
        shortHint = "Dedicated to El Skater",
        character = BartenderCharacter.EL_SKATER
    ),
    B_MODE(
        id = "b_mode",
        displayName = "B-Mode Voice",
        releaseAssetName = "BModeVoice.zip",
        shortHint = "Dedicated to B-Mode",
        character = BartenderCharacter.B_MODE
    ),
    J_CORE(
        id = "j_core",
        displayName = "J-Core Voice",
        releaseAssetName = "JCoreVoice.zip",
        shortHint = "Dedicated to J-Core",
        character = BartenderCharacter.J_CORE
    );

    companion object {
        fun forCharacter(character: BartenderCharacter): OfflineVoiceSlot? =
            entries.firstOrNull { it.character == character }
    }
}

data class OfflineVoiceStatus(
    val runtimeBundled: Boolean = false,
    val defaultNeuralReady: Boolean = false,
    val barronCustomReady: Boolean = false,
    val barronVoiceLabel: String = "",
    val carlinCustomReady: Boolean = false,
    val carlinVoiceLabel: String = "",
    val installedVoices: Map<OfflineVoiceSlot, String> = emptyMap(),
    val activeDownloadSlot: OfflineVoiceSlot? = null,
    val downloadProgressPercent: Int = 0,
    val summary: String = "Checking offline neural voice engine..."
) {
    fun isSlotReady(slot: OfflineVoiceSlot): Boolean = when (slot) {
        OfflineVoiceSlot.BARRON -> barronCustomReady || installedVoices.containsKey(slot)
        OfflineVoiceSlot.CARLIN -> carlinCustomReady || installedVoices.containsKey(slot)
        else -> installedVoices.containsKey(slot)
    }

    fun labelForSlot(slot: OfflineVoiceSlot): String = when (slot) {
        OfflineVoiceSlot.BARRON -> installedVoices[slot] ?: barronVoiceLabel
        OfflineVoiceSlot.CARLIN -> installedVoices[slot] ?: carlinVoiceLabel
        else -> installedVoices[slot].orEmpty()
    }
}

data class AiGenerationOutcome(
    val text: String,
    val tierUsed: AiTier,
    val engineLabel: String,
    val latencyMs: Long = 0L,
    val fellBackFrom: String? = null,
    val blockedByHardLine: Boolean = false
)

data class DropInResult(
    val sourceLabel: String,
    val extractedPreview: String,
    val chaosPoints: Int,
    val tags: List<String>,
    val bartenderRoast: String,
    val blockedByHardLine: Boolean = false
)

data class PermissionHealth(
    val notificationListenerGranted: Boolean = false,
    val dndPolicyGranted: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val batteryWhitelisted: Boolean = false,
    val exactAlarmGranted: Boolean = true,
    val recordAudioGranted: Boolean = false,
    val callScreeningGranted: Boolean = false,
    val contactsGranted: Boolean = false
)

data class TavernUiState(
    val activeTab: TavernTab = TavernTab.THE_BAR,
    val selectedCharacter: BartenderCharacter = BartenderCharacter.UNFILTERED,
    val selectedDialect: GenerationDialect = GenerationDialect.GEN_X,
    val activeMode: TavernMode = TavernMode.OPEN_BAR,
    val activeAiTier: AiTier = AiTier.TIER_3_CORE_ENGINE,
    val homePcBridgeUrl: String = "",
    val livePreviewMessage: String = BartenderCharacter.UNFILTERED.defaultQuote,
    val chaos: ChaosSnapshot = ChaosSnapshot(),
    val vipContacts: List<String> = emptyList(),
    val safeWords: List<String> = emptyList(),
    val emergencyRepeatBypassEnabled: Boolean = true,
    val autoReplyEnabled: Boolean = true,
    val useColorLogoInNotifications: Boolean = true,
    val alarmSettings: AlarmSettings = AlarmSettings(),
    val nextAlarmLabel: String = "Off",
    val isAlarmRinging: Boolean = false,
    val confessions: List<ConfessionClip> = emptyList(),
    val isRecordingConfession: Boolean = false,
    val recordingElapsedSec: Int = 0,
    val playingConfessionId: String? = null,
    val confessionStatusMessage: String? = null,
    val permissions: PermissionHealth = PermissionHealth(),
    val dropInDraft: String = "",
    val dropInLoading: Boolean = false,
    val lastDropInResult: DropInResult? = null,
    // Take the Bullet, Wingman, Shade RemoteInput Queue & Weekly Slang Scout
    val wingmanTier: WingmanHeatTier = WingmanHeatTier.UNHINGED,
    val wingmanTargetName: String = "",
    val wingmanOutput: String = "",
    val bulletScenario: BulletScenario = BulletScenario.DRUNK_FRIEND,
    val bulletTargetName: String = "",
    val bulletOutput: String = "",
    val queuedReplies: List<QueuedReplyPreview> = emptyList(),
    val shadeReplyStatus: String? = null,
    val slangOtaUrl: String = "",
    val slangPack: SlangOtaPack = SlangOtaPack(),
    val slangSyncing: Boolean = false,
    val slangStatusMessage: String? = null,
    // The F-Tap Daily, TTS Briefing, Complaint Bin & Anti-Karen Trap
    val dailyEdition: DailyEdition = DailyEdition(),
    val ttsSpeaking: Boolean = false,
    val ttsPreparing: Boolean = false,
    val ttsMouthOpen: Boolean = false,
    val ttsStatus: String? = null,
    val ttsVoiceLabel: String = "System Default",
    val ttsEngines: List<Pair<String, String>> = emptyList(),
    val selectedTtsEngine: String = "",
    val complaintDraft: String = "",
    val lastShreddedComplaint: ComplaintShredRecord? = null,
    // 3-Tier On-Device AI Switchboard State
    val aiPreference: AiTierPreference = AiTierPreference.AUTO,
    val homePcModelName: String = "",
    val homePcApiKey: String = "",
    val neuralVoiceUrl: String = "",
    val neuralVoiceModel: String = "tts-1",
    val neuralVoiceApiKey: String = "",
    val barronVoiceId: String = "trump",
    val useCarlinForMaleBartenders: Boolean = true,
    val autoSpeakBartender: Boolean = true,
    val speakBlockedWhileUnlocked: Boolean = true,
    val offlineVoiceStatus: OfflineVoiceStatus = OfflineVoiceStatus(),
    val chipAiStatus: ChipAiStatus = ChipAiStatus(),
    val liteRtStatus: LiteRtVaultStatus = LiteRtVaultStatus(),
    val pcBridgeStatus: PcBridgeStatus = PcBridgeStatus(),
    val aiBusy: Boolean = false,
    val lastAiOutcome: AiGenerationOutcome? = null,
    // Live 60 FPS Animated Bartender Stage Reaction State
    val animationReactionNonce: Int = 0,
    val incomingAlertNonce: Long = 0L,
    val animationReactionType: com.theftap.engine.StageReactionType = com.theftap.engine.StageReactionType.TALK_ONLY,
    val legalAccepted: Boolean = false,
    val showLegalModal: Boolean = false,
    val legalInitialTab: com.theftap.engine.LegalTab = com.theftap.engine.LegalTab.TERMS,
    val caughtRedHanded: Boolean = false,
    val noSnitchMetaCount: Int = 0,
    val noSnitchCalloutText: String = ""
)
