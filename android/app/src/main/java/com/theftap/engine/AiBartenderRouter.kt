package com.theftap.engine

import android.content.Context
import com.theftap.model.*

/**
 * 3-TIER ON-DEVICE AI SWITCHBOARD:
 * - Tier 1: Built-In Chip AI (Android AICore / ML Kit GenAI Prompt API — foreground only)
 * - Tier 2: Personal Home PC Bridge (Local Wi-Fi Ollama / LM Studio) & Local LiteRT-LM Vault
 * - Tier 3: Universal Core Engine (Reply Combiner + 5 Dialects + Wingman + Weekly Slang Scout)
 *
 * Background services always execute instantaneously on Tier 3 (respecting AICore foreground rules).
 * Foreground UI requests route dynamically across Tier 1 -> Tier 2 -> Tier 3 with Rule #1 enforced everywhere.
 */
class AiBartenderRouter(context: Context) {

    private val appCtx = context.applicationContext
    private val coreEngine = ReplyCombiner(appCtx)
    private val chipAiAdapter = ChipAiAdapter(appCtx)
    private val liteRtScanner = LiteRtModelScanner(appCtx)
    private val characterPromptCache = mutableMapOf<BartenderCharacter, String>()

    @Volatile
    private var cachedChipReady: Boolean? = null

    @Volatile
    private var cachedLiteRtSdkPresent: Boolean? = null

    fun inspectChipAi(inForeground: Boolean = true): ChipAiStatus {
        val status = chipAiAdapter.inspectStatus(inForeground)
        cachedChipReady = status.aicoreInstalled && status.promptSdkPresent
        return status
    }

    fun inspectLiteRtVault(selectedModel: String): LiteRtVaultStatus {
        val status = liteRtScanner.inspectVault(selectedModel)
        cachedLiteRtSdkPresent = status.litertSdkPresent
        return status
    }

    fun importLiteRtModel(uri: android.net.Uri): Result<String> =
        liteRtScanner.importModelFromUri(uri)

    fun clearLiteRtVault() = liteRtScanner.clearVault()

    suspend fun pingHomePcBridge(baseUrl: String, apiKey: String = ""): PcBridgeStatus =
        HomePcBridgeClient.pingAndDiscoverModels(baseUrl, apiKey)

    fun detectBestAvailableTier(
        preference: AiTierPreference,
        homePcBridgeUrl: String,
        liteRtSelectedModel: String = "",
        inForeground: Boolean = true
    ): AiTier {
        val chipReady = cachedChipReady ?: false
        val pcConfigured = AiSwitchboardCore.normalizeBridgeBaseUrl(homePcBridgeUrl).isNotEmpty()
        val liteReady = liteRtSelectedModel.isNotBlank() && (cachedLiteRtSdkPresent ?: false)
        return AiSwitchboardCore.resolveEffectiveTier(
            preference = preference,
            chipAiReady = chipReady,
            pcBridgeConfigured = pcConfigured,
            liteRtReady = liteReady,
            inForeground = inForeground
        )
    }

    /**
     * Foreground 3-Tier Async Switchboard call with automatic Rule #1 enforcement and Tier 3 fallback.
     */
    suspend fun generateWithSwitchboard(
        preference: AiTierPreference,
        kind: AiRequestKind,
        character: BartenderCharacter,
        dialect: GenerationDialect,
        userPrompt: String,
        homePcBridgeUrl: String,
        homePcModelName: String,
        homePcApiKey: String = "",
        fallbackText: String
    ): AiGenerationOutcome {
        val startMs = System.currentTimeMillis()

        // Rule #1 input check first
        if (SafetyGate.check(userPrompt) is SafetyVerdict.Blocked) {
            return AiGenerationOutcome(
                text = "Rule #1 Hard Line triggered: profanity is always welcome here, but explicit hate speech or threats of murder/harm get shut down immediately.",
                tierUsed = AiTier.TIER_3_CORE_ENGINE,
                engineLabel = "Rule #1 SafetyGate",
                latencyMs = 1L,
                blockedByHardLine = true
            )
        }

        val normalizedPcUrl = AiSwitchboardCore.normalizeBridgeBaseUrl(homePcBridgeUrl)
        val systemPrompt = AiSwitchboardCore.buildSystemPrompt(
            character = character,
            baseCharacterPrompt = loadCharacterSystemPrompt(character),
            dialect = dialect,
            slangPack = coreEngine.getSlangPack(),
            kind = kind
        )

        var fallbackNote: String? = null

        // Tier 1 attempt (only if AUTO or FORCE_TIER_1)
        if (preference == AiTierPreference.AUTO || preference == AiTierPreference.FORCE_TIER_1) {
            if (!chipAiAdapter.isReadyForForeground()) {
                if (preference == AiTierPreference.FORCE_TIER_1) {
                    fallbackNote = "Tier 1 Chip AI unavailable on this device"
                }
            }
        }

        // Tier 2 Home PC Bridge attempt (Ollama / LM Studio on local Wi-Fi)
        val shouldTryPc = (preference == AiTierPreference.AUTO || preference == AiTierPreference.FORCE_TIER_2_PC) &&
            normalizedPcUrl.isNotEmpty()

        if (shouldTryPc) {
            val pcResult = HomePcBridgeClient.generateReply(
                rawBaseUrl = normalizedPcUrl,
                modelName = homePcModelName,
                systemPrompt = systemPrompt,
                userPrompt = userPrompt,
                apiKey = homePcApiKey
            )
            pcResult.onSuccess { (rawText, latencyMs) ->
                val (guarded, tripped) = AiSwitchboardCore.guardOutputWithRuleOne(rawText, fallbackText, cleanMode = character.isCleanMode)
                val modelLabel = homePcModelName.ifBlank { "Home PC LLM" }
                return AiGenerationOutcome(
                    text = guarded,
                    tierUsed = AiTier.TIER_2_LOCAL_OR_PC,
                    engineLabel = "Home PC Bridge ($modelLabel)",
                    latencyMs = latencyMs,
                    fellBackFrom = null,
                    blockedByHardLine = tripped
                )
            }.onFailure { err ->
                fallbackNote = "Home PC Bridge offline (${err.localizedMessage ?: "timeout"})"
            }
        } else if (preference == AiTierPreference.FORCE_TIER_2_PC) {
            fallbackNote = "No Home PC Bridge URL configured"
        }

        // Tier 3 Universal Core Engine (Always ready, zero network required)
        val elapsed = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val (guardedCore, trippedCore) = AiSwitchboardCore.guardOutputWithRuleOne(fallbackText, character.defaultQuote, cleanMode = character.isCleanMode)
        return AiGenerationOutcome(
            text = guardedCore,
            tierUsed = AiTier.TIER_3_CORE_ENGINE,
            engineLabel = "Core Tavern Engine (${dialect.label})",
            latencyMs = elapsed,
            fellBackFrom = fallbackNote,
            blockedByHardLine = trippedCore
        )
    }

    // --- Synchronous Tier 3 helpers (used by background BlackoutService, ShadeReplyReceiver & instant fallbacks) ---

    fun getActiveSlangPack(): SlangOtaPack = coreEngine.getSlangPack()

    suspend fun syncWeeklySlang(url: String): Result<SlangOtaPack> = coreEngine.syncWeeklySlang(url)

    fun resetSlangCache(): SlangOtaPack = coreEngine.resetSlangCache()

    fun generateBarkeeperLine(
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String = coreEngine.generatePreviewLine(character, dialect)

    fun generateTakeTheBullet(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        senderName: String = "",
        scenario: BulletScenario = BulletScenario.DRUNK_FRIEND
    ): String = coreEngine.generateTakeTheBullet(character, dialect, senderName, scenario)

    fun generateWingmanExcuse(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        tier: WingmanHeatTier,
        targetName: String = ""
    ): String = coreEngine.generateWingmanExcuse(character, dialect, tier, targetName)

    fun generateInterceptQuip(
        sender: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String = coreEngine.generateInterceptQuip(sender, analysis, character, dialect)

    fun roastDropIn(
        rawText: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): Pair<String, Boolean> = coreEngine.generateDropInRoast(rawText, analysis, character, dialect)

    private fun loadCharacterSystemPrompt(character: BartenderCharacter): String? {
        characterPromptCache[character]?.let { return it }
        val raw = runCatching {
            appCtx.assets.open("character_prompts/${character.id}.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }.getOrNull() ?: return null
        val prompt = AiSwitchboardCore.extractJsonStringValue(raw, "system_prompt") ?: return null
        characterPromptCache[character] = prompt
        return prompt
    }
}
