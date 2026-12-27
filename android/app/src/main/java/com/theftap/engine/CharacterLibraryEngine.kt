package com.theftap.engine

import android.content.Context
import com.theftap.model.BartenderCharacter
import com.theftap.model.BulletScenario
import com.theftap.model.WingmanHeatTier
import kotlin.random.Random

/**
 * 100% OFFLINE PER-CHARACTER CATCHPHRASE & LORE LIBRARY ENGINE
 * - Loads each character's dedicated 1,200+ line JSON library lazily from app assets
 *   (`assets/character_libraries/<id>.json`) so startup stays instant and RAM stays lean.
 * - Deals lines from a per-(character, category) no-repeat shuffle bag so tapping Roll
 *   never repeats a line back-to-back or cycles the same phrase until the entire deck is dealt.
 * - Enforces Rule #1 SafetyGate & Clean Mode scrubbing on every dealt line.
 */
object CharacterLibraryEngine {

    const val CAT_BAR = "bar"
    const val CAT_BULLET_DRUNK = "bullet_drunk_friend"
    const val CAT_BULLET_WORK = "bullet_needy_coworker"
    const val CAT_BULLET_GROUP = "bullet_group_chat"
    const val CAT_BULLET_EX = "bullet_ex_texting"
    const val CAT_WINGMAN_REALISTIC = "wingman_realistic"
    const val CAT_WINGMAN_GENERIC = "wingman_generic"
    const val CAT_WINGMAN_UNHINGED = "wingman_unhinged"
    const val CAT_INTERCEPT = "intercept"
    const val CAT_DROPIN = "dropin"

    private val ALL_CATEGORIES = listOf(
        CAT_BAR,
        CAT_BULLET_DRUNK,
        CAT_BULLET_WORK,
        CAT_BULLET_GROUP,
        CAT_BULLET_EX,
        CAT_WINGMAN_REALISTIC,
        CAT_WINGMAN_GENERIC,
        CAT_WINGMAN_UNHINGED,
        CAT_INTERCEPT,
        CAT_DROPIN
    )

    private val lock = Any()
    private val libraries = mutableMapOf<BartenderCharacter, Map<String, List<String>>>()
    private val decks = mutableMapOf<String, ArrayDeque<Int>>()
    private val lastDealtIndex = mutableMapOf<String, Int>()

    private val RE_COMMA_TARGET_PUNCT = Regex(""",\s*\{target\}\s*([,!?.])""")
    private val RE_AND_TARGET = Regex("""\s+and\s+\{target\}\b""")
    private val RE_SPACE_TARGET_PUNCT = Regex("""\s+\{target\}\s*([,!?.])""")
    private val RE_TARGET_COMMA = Regex("""\{target\},\s*""")
    private val RE_ANY_TARGET = Regex("""\s*\{target\}\s*""")
    private val RE_SPACE_PUNCT = Regex("""\s+([,!?.])""")
    private val RE_PUNCT_COMMA = Regex("""([!?.])\s*,""")
    private val RE_MULTI_SPACE = Regex("""\s{2,}""")

    fun ensureLoaded(context: Context, character: BartenderCharacter): Boolean {
        synchronized(lock) {
            if (libraries.containsKey(character)) return true
        }
        val raw = runCatching {
            context.applicationContext.assets
                .open("character_libraries/${character.id}.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }.getOrNull() ?: return false
        return loadFromJson(character, raw) > 0
    }

    /**
     * Parses a character library JSON string into RAM. Safe for pure JVM unit tests.
     * Returns total number of lines loaded across all categories.
     */
    fun loadFromJson(character: BartenderCharacter, rawJson: String): Int {
        val parsed = LinkedHashMap<String, List<String>>()
        var total = 0
        for (cat in ALL_CATEGORIES) {
            val items = SlangPackParser.extractStringArray(rawJson, cat)
            if (items.isNotEmpty()) {
                parsed[cat] = items
                total += items.size
            }
        }
        if (total > 0) {
            synchronized(lock) {
                libraries[character] = parsed
            }
        }
        return total
    }

    fun loadedLineCount(character: BartenderCharacter): Int = synchronized(lock) {
        libraries[character]?.values?.sumOf { it.size } ?: 0
    }

    fun bulletCategoryFor(scenario: BulletScenario): String = when (scenario) {
        BulletScenario.DRUNK_FRIEND -> CAT_BULLET_DRUNK
        BulletScenario.NEEDY_COWORKER -> CAT_BULLET_WORK
        BulletScenario.CHAOTIC_GROUP_CHAT -> CAT_BULLET_GROUP
        BulletScenario.EX_TEXTING -> CAT_BULLET_EX
    }

    fun wingmanCategoryFor(tier: WingmanHeatTier): String = when (tier) {
        WingmanHeatTier.REALISTIC -> CAT_WINGMAN_REALISTIC
        WingmanHeatTier.GENERIC -> CAT_WINGMAN_GENERIC
        WingmanHeatTier.UNHINGED -> CAT_WINGMAN_UNHINGED
    }

    fun dealBarLine(character: BartenderCharacter, rng: Random = Random.Default): String? {
        val raw = dealRaw(character, CAT_BAR, rng) ?: return null
        return ReplyCombinerCore.finalizeForCharacter(raw, character)
    }

    fun dealTakeTheBullet(
        character: BartenderCharacter,
        scenario: BulletScenario,
        senderName: String = "",
        rng: Random = Random.Default
    ): String? {
        val raw = dealRaw(character, bulletCategoryFor(scenario), rng) ?: return null
        val rendered = renderTarget(raw, senderName)
        return ReplyCombinerCore.finalizeForCharacter(rendered, character)
    }

    fun dealWingmanExcuse(
        character: BartenderCharacter,
        tier: WingmanHeatTier,
        targetName: String = "",
        rng: Random = Random.Default
    ): String? {
        val raw = dealRaw(character, wingmanCategoryFor(tier), rng) ?: return null
        val rendered = renderTarget(raw, targetName)
        return ReplyCombinerCore.finalizeForCharacter(rendered, character)
    }

    fun dealInterceptQuip(
        character: BartenderCharacter,
        senderName: String,
        rng: Random = Random.Default
    ): String? {
        val raw = dealRaw(character, CAT_INTERCEPT, rng) ?: return null
        val who = senderName.trim().ifEmpty { "Someone" }
        return ReplyCombinerCore.finalizeForCharacter(raw.replace("{who}", who), character)
    }

    fun dealDropInRoast(
        character: BartenderCharacter,
        chaosScore: Int,
        rng: Random = Random.Default
    ): String? {
        val raw = dealRaw(character, CAT_DROPIN, rng) ?: return null
        return ReplyCombinerCore.finalizeForCharacter(raw.replace("{score}", chaosScore.toString()), character)
    }

    fun renderTarget(template: String, targetName: String): String {
        val clean = targetName.trim()
        if (clean.isNotEmpty()) {
            return template.replace("{target}", clean)
        }
        var s = template
        s = RE_COMMA_TARGET_PUNCT.replace(s, "$1")
        s = RE_AND_TARGET.replace(s, "")
        s = RE_SPACE_TARGET_PUNCT.replace(s, "$1")
        s = RE_TARGET_COMMA.replace(s, "")
        s = RE_ANY_TARGET.replace(s, " ")
        s = RE_SPACE_PUNCT.replace(s, "$1")
        s = RE_PUNCT_COMMA.replace(s, "$1")
        return RE_MULTI_SPACE.replace(s, " ").trim()
    }

    /**
     * Clears active shuffle-bag tracking (called automatically during morning memory wipe / Wipe Tab)
     * so overnight RAM stays completely lean with zero bloat.
     */
    fun clearSessionDecks() {
        synchronized(lock) {
            decks.clear()
            lastDealtIndex.clear()
        }
    }

    fun clearAllForTest() {
        synchronized(lock) {
            libraries.clear()
            decks.clear()
            lastDealtIndex.clear()
        }
    }

    private fun dealRaw(character: BartenderCharacter, category: String, rng: Random): String? {
        synchronized(lock) {
            val pool = libraries[character]?.get(category) ?: return null
            if (pool.isEmpty()) return null
            if (pool.size == 1) return pool[0]

            val deckKey = "${character.id}:$category"
            val deck = decks.getOrPut(deckKey) { ArrayDeque(pool.size) }
            if (deck.isEmpty()) {
                val indices = MutableList(pool.size) { it }
                indices.shuffle(rng)
                val prev = lastDealtIndex[deckKey]
                if (prev != null && indices.first() == prev && indices.size > 1) {
                    val swap = indices[1]
                    indices[1] = indices[0]
                    indices[0] = swap
                }
                for (idx in indices) {
                    deck.addLast(idx)
                }
            }
            val nextIdx = deck.removeFirst()
            lastDealtIndex[deckKey] = nextIdx
            return pool[nextIdx]
        }
    }
}
