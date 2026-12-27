package com.theftap.engine

import android.content.Context
import com.theftap.model.BartenderCharacter
import com.theftap.model.BulletScenario
import com.theftap.model.GenerationDialect
import com.theftap.model.SafetyVerdict
import com.theftap.model.SlangOtaPack
import com.theftap.model.WingmanHeatTier

/**
 * Tier 3 Universal Core Engine (Full Reply Combiner, Take the Bullet,
 * The Wingman & Weekly Slang Scout OTA integration).
 */
class ReplyCombiner(context: Context) {

    private val appCtx = context.applicationContext
    private val slangClient = SlangOtaClient(appCtx)
    private val dialectCache = mutableMapOf<GenerationDialect, DialectBank>()
    private var wingmanCache: WingmanBank? = null

    @Volatile
    private var activeSlangPack: SlangOtaPack = SlangOtaPack()

    init {
        // Load JSON packs off the main thread so app startup & background services never stall on disk I/O
        Thread {
            runCatching { activeSlangPack = slangClient.loadActivePack() }
            runCatching {
                val raw = appCtx.assets.open("dialects/orange_barron_pack.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
                OrangeBarronSpeechEngine.loadFromJson(raw)
            }
        }.apply {
            isDaemon = true
            name = "ftap-pack-loader"
            start()
        }
    }

    fun getSlangPack(): SlangOtaPack = activeSlangPack

    suspend fun syncWeeklySlang(url: String): Result<SlangOtaPack> {
        val result = slangClient.syncFromUrl(url)
        result.getOrNull()?.let { activeSlangPack = it }
        return result
    }

    fun resetSlangCache(): SlangOtaPack {
        val bundled = slangClient.clearOtaCache()
        activeSlangPack = bundled
        return bundled
    }

    fun generatePreviewLine(
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String {
        if (CharacterLibraryEngine.ensureLoaded(appCtx, character)) {
            CharacterLibraryEngine.dealBarLine(character)?.let { return it }
        }
        return ReplyCombinerCore.composeThreePartLine(
            character = character,
            dialect = dialect,
            bank = loadDialectBank(dialect),
            slangPack = activeSlangPack
        )
    }

    fun generateTakeTheBullet(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        senderName: String = "",
        scenario: BulletScenario = BulletScenario.DRUNK_FRIEND
    ): String {
        if (CharacterLibraryEngine.ensureLoaded(appCtx, character)) {
            CharacterLibraryEngine.dealTakeTheBullet(character, scenario, senderName)?.let { return it }
        }
        return ReplyCombinerCore.composeTakeTheBullet(
            character = character,
            dialect = dialect,
            bank = loadDialectBank(dialect),
            senderName = senderName,
            scenario = scenario,
            slangPack = activeSlangPack
        )
    }

    fun generateWingmanExcuse(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        tier: WingmanHeatTier,
        targetName: String = ""
    ): String {
        if (CharacterLibraryEngine.ensureLoaded(appCtx, character)) {
            CharacterLibraryEngine.dealWingmanExcuse(character, tier, targetName)?.let { return it }
        }
        return ReplyCombinerCore.composeWingmanExcuse(
            character = character,
            dialect = dialect,
            wingmanBank = loadWingmanBank(),
            tier = tier,
            targetName = targetName,
            slangPack = activeSlangPack
        )
    }

    fun generateInterceptQuip(
        sender: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String {
        if (CharacterLibraryEngine.ensureLoaded(appCtx, character)) {
            CharacterLibraryEngine.dealInterceptQuip(character, sender)?.let { return it }
        }
        return ReplyCombinerCore.composeInterceptQuip(
            sender = sender,
            analysis = analysis,
            character = character,
            bank = loadDialectBank(dialect)
        )
    }

    fun generateDropInRoast(
        rawText: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): Pair<String, Boolean> {
        if (SafetyGate.check(rawText) is SafetyVerdict.Blocked) {
            return Pair(
                "Rule #1 Hard Line triggered: profanity is always welcome here, but explicit hate speech or threats of murder/harm get shut down immediately.",
                true
            )
        }
        if (CharacterLibraryEngine.ensureLoaded(appCtx, character)) {
            CharacterLibraryEngine.dealDropInRoast(character, analysis.chaosPoints)?.let {
                return Pair(it, false)
            }
        }
        return ReplyCombinerCore.composeDropInRoast(
            rawText = rawText,
            analysis = analysis,
            character = character,
            bank = loadDialectBank(dialect)
        )
    }

    private fun loadDialectBank(dialect: GenerationDialect): DialectBank {
        dialectCache[dialect]?.let { return it }
        val fallback = ReplyCombinerCore.defaultDialectBank(dialect)
        val raw = runCatching {
            appCtx.assets.open("dialects/${dialect.id}.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return fallback

        val bank = DialectBank(
            openers = SlangPackParser.extractStringArray(raw, "openers").ifEmpty { fallback.openers },
            cores = SlangPackParser.extractStringArray(raw, "cores").ifEmpty { fallback.cores },
            closers = SlangPackParser.extractStringArray(raw, "closers").ifEmpty { fallback.closers },
            takeTheBullet = SlangPackParser.extractStringArray(raw, "take_the_bullet").ifEmpty { fallback.takeTheBullet },
            tags = SlangPackParser.extractStringArray(raw, "tags").ifEmpty { fallback.tags }
        )
        dialectCache[dialect] = bank
        return bank
    }

    private fun loadWingmanBank(): WingmanBank {
        wingmanCache?.let { return it }
        val fallback = ReplyCombinerCore.DEFAULT_WINGMAN_BANK
        val raw = runCatching {
            appCtx.assets.open("dialects/wingman_bank.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
        }.getOrNull() ?: return fallback

        val tiersBody = SlangPackParser.extractObjectBody(raw, "tiers") ?: raw
        val bank = WingmanBank(
            realistic = SlangPackParser.extractStringArray(tiersBody, "realistic").ifEmpty { fallback.realistic },
            generic = SlangPackParser.extractStringArray(tiersBody, "generic").ifEmpty { fallback.generic },
            unhinged = SlangPackParser.extractStringArray(tiersBody, "unhinged").ifEmpty { fallback.unhinged }
        )
        wingmanCache = bank
        return bank
    }
}
