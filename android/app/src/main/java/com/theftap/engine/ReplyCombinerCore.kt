package com.theftap.engine

import com.theftap.model.BartenderCharacter
import com.theftap.model.BulletScenario
import com.theftap.model.GenerationDialect
import com.theftap.model.SafetyVerdict
import com.theftap.model.SlangOtaPack
import com.theftap.model.WingmanHeatTier
import kotlin.random.Random

data class DialectBank(
    val openers: List<String>,
    val cores: List<String>,
    val closers: List<String>,
    val takeTheBullet: List<String>,
    val tags: List<String>
)

data class WingmanBank(
    val realistic: List<String>,
    val generic: List<String>,
    val unhinged: List<String>
)

/**
 * PHASE 4: PURE-KOTLIN 3-PART REPLY COMBINER, TAKE THE BULLET & THE WINGMAN
 * - Combines Opener + Core Body + Closer + Weekly Slang OTA injection across 4 Characters x 5 Dialects.
 * - Rule #1 enforced everywhere: profanity stays wide open; only hate speech & violence threats blocked.
 * - Zero Android framework dependency so JVM CI unit tests verify every combination cleanly.
 */
object ReplyCombinerCore {

    val DEFAULT_WINGMAN_BANK = WingmanBank(
        realistic = listOf(
            "Sorry, my phone was plugged in across the room on silent and I completely crashed out early.",
            "Just seeing this—got pulled into a shitshow at home and had my hands full all evening.",
            "My cell signal dropped completely in the basement and none of these came through till now.",
            "Battery hit 1% right before I got home and I didn't find my charger until now. My bad!"
        ),
        generic = listOf(
            "Hands are completely tied up right now—I'll hit you back as soon as I'm free.",
            "Offline for the rest of the night, catch you after coffee tomorrow.",
            "Phone's on Last Call lockdown—nothing personal, talk tomorrow.",
            "Stepping away from screens for the night. Catch you on the flip side."
        ),
        unhinged = listOf(
            "Can't talk right now, I'm currently breaking up a knife fight between two raccoons behind a Wendy's dumpster.",
            "Sorry, got trapped in a 45-minute hostage situation with a guy at the corner store explaining his alien abduction.",
            "Hands are full—a Canada goose chased me into the garage and now it's guarding the door like a feathered mob boss.",
            "Sorry I missed this, the bartender made me help wrestle a leaky keg down the basement stairs and now I smell like cheap lager."
        )
    )

    fun defaultDialectBank(dialect: GenerationDialect): DialectBank = when (dialect) {
        GenerationDialect.BOOMER -> DialectBank(
            openers = listOf("For Christ's sake, knock it off.", "Put the damn phone down and go to bed."),
            cores = listOf("This whole mess can sit on the counter till the coffee pot finishes brewing."),
            closers = listOf("Call me during normal business hours like a grown-up."),
            takeTheBullet = listOf("Hey, bartender stepping in—I locked their phone behind the counter till morning. Blame me, not them."),
            tags = listOf("#commonSense", "#cringyuncle")
        )
        GenerationDialect.GEN_X -> DialectBank(
            openers = listOf("Yeah, whatever. Nobody's reading that wall of text tonight.", "Bold of you to assume anyone gives a fuck at 2 AM."),
            cores = listOf("Filing this straight under 'things nobody asked for and nobody's answering tonight.'"),
            closers = listOf("Not my circus, not my fucking monkeys.", "Try again after coffee. Or don't. Whatever."),
            takeTheBullet = listOf("Bartender here—I confiscated their phone because Last Call kicked in. Blame me, catch 'em tomorrow."),
            tags = listOf("#whatever", "#cringyuncle")
        )
        GenerationDialect.MILLENNIAL -> DialectBank(
            openers = listOf("I literally do not have the emotional bandwidth for this bullshit tonight."),
            cores = listOf("I'm gonna need three business days and an iced coffee before I process whatever this is."),
            closers = listOf("Logging off for my fucking sanity. Goodnight."),
            takeTheBullet = listOf("Hey! Bartender jumping on the grenade here—their phone is in Last Call lockdown for sanity preservation. Catch 'em tomorrow!"),
            tags = listOf("#noBandwidth", "#cringyuncle")
        )
        GenerationDialect.GEN_Z -> DialectBank(
            openers = listOf("Bro is actually crashing out in the group chat at 2 AM.", "Ain't no fucking way you typed all that and hit send."),
            cores = listOf("You're actually cooked if you think anyone's replying to this novel right now."),
            closers = listOf("Touch grass in the morning, we're closed."),
            takeTheBullet = listOf("Yo, bartender stepping in—I locked their phone behind the bar because Last Call is live. Blame me, they'll hit you back tomorrow."),
            tags = listOf("#crashout", "#cooked")
        )
        GenerationDialect.GEN_ALPHA -> DialectBank(
            openers = listOf("Negative ten thousand aura for texting this late, bro."),
            cores = listOf("Your aura balance just crashed harder than a cheap server on launch night."),
            closers = listOf("Absolute L behavior. Try again tomorrow."),
            takeTheBullet = listOf("Yo, The F-Tap bartender taking the bullet here—I locked their phone behind the bar to protect everyone's aura. Respawn tomorrow!"),
            tags = listOf("#zeroAura", "#cooked")
        )
    }

    fun composeThreePartLine(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        bank: DialectBank,
        slangPack: SlangOtaPack = SlangOtaPack(),
        rng: Random = Random.Default
    ): String {
        val opener = pick(bank.openers, rng, character.defaultQuote)
        val core = pick(bank.cores, rng, "The bar's closed for the night.")
        val closer = pick(bank.closers, rng, "Catch you after coffee.")

        val slangList = slangPack.slangInjections[dialect.id].orEmpty()
        val slangTag = if (slangList.isNotEmpty()) {
            val phrase = slangList[rng.nextInt(slangList.size)]
            " (Certified $phrase.)"
        } else {
            ""
        }

        val raw = when (character) {
            BartenderCharacter.CHILL -> "Easy does it. $opener $core$slangTag $closer"
            BartenderCharacter.KAREN -> "Per house policy: $opener $core$slangTag $closer"
            BartenderCharacter.EXECUTIVE -> "Notice of Cutoff: $opener $core$slangTag $closer"
            BartenderCharacter.UNFILTERED -> "$opener $core$slangTag $closer"
        }
        return enforceRuleOne(raw)
    }

    fun composeTakeTheBullet(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        bank: DialectBank,
        senderName: String = "",
        scenario: BulletScenario = BulletScenario.DRUNK_FRIEND,
        slangPack: SlangOtaPack = SlangOtaPack(),
        rng: Random = Random.Default
    ): String {
        val greeting = senderName.trim().takeIf { it.isNotEmpty() }?.let { "Hey $it— " } ?: ""
        val baseLine = pick(bank.takeTheBullet, rng, "Bartender stepping in—phone's locked behind the bar till morning.")
        val scenarioAddon = when (scenario) {
            BulletScenario.DRUNK_FRIEND -> "No 2 AM regrets on my watch."
            BulletScenario.NEEDY_COWORKER -> "Nobody's answering work shit off the clock."
            BulletScenario.CHAOTIC_GROUP_CHAT -> "The whole group chat is officially on timeout."
            BulletScenario.EX_TEXTING -> "Trust me, locking this thread down is doing everyone a favor."
        }
        val tag = slangPack.trendingHashtags.firstOrNull()?.let { " $it" } ?: ""

        val combined = when (character) {
            BartenderCharacter.CHILL -> "${greeting}Chill Bartender behind The F-Tap here. $baseLine $scenarioAddon"
            BartenderCharacter.KAREN -> "${greeting}House Policy Officer at The F-Tap speaking. $baseLine $scenarioAddon Please respect posted hours."
            BartenderCharacter.EXECUTIVE -> "${greeting}Automated Risk Desk (The F-Tap): $baseLine $scenarioAddon Ticket deferred to 0900."
            BartenderCharacter.UNFILTERED -> "${greeting}The F-Tap bartender taking the bullet here: $baseLine $scenarioAddon Fuck the drama—talk tomorrow.$tag"
        }
        return enforceRuleOne(combined)
    }

    fun composeWingmanExcuse(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        wingmanBank: WingmanBank = DEFAULT_WINGMAN_BANK,
        tier: WingmanHeatTier = WingmanHeatTier.UNHINGED,
        targetName: String = "",
        slangPack: SlangOtaPack = SlangOtaPack(),
        rng: Random = Random.Default
    ): String {
        val pool = when (tier) {
            WingmanHeatTier.REALISTIC -> wingmanBank.realistic
            WingmanHeatTier.GENERIC -> wingmanBank.generic
            WingmanHeatTier.UNHINGED -> wingmanBank.unhinged + slangPack.bonusUnhingedExcuses
        }.ifEmpty { DEFAULT_WINGMAN_BANK.unhinged }

        val excuse = pool[rng.nextInt(pool.size)]
        val prefix = targetName.trim().takeIf { it.isNotEmpty() }?.let { "Yo $it — " } ?: ""

        val dressed = when (character) {
            BartenderCharacter.CHILL -> "$prefix$excuse Catch you once things calm down."
            BartenderCharacter.KAREN -> "${prefix}For the record: $excuse I expect full understanding here."
            BartenderCharacter.EXECUTIVE -> "${prefix}Quick status update: $excuse Will circle back next business window."
            BartenderCharacter.UNFILTERED -> "$prefix$excuse Swear to fuck I'm not making this up—talk later."
        }
        return enforceRuleOne(dressed)
    }

    fun composeInterceptQuip(
        sender: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        bank: DialectBank,
        rng: Random = Random.Default
    ): String {
        val who = sender.trim().ifEmpty { "Someone" }
        val closer = pick(bank.closers, rng, "Bar's closed.")
        val vibeNote = when {
            analysis.isAllCapsShout -> "$who is screaming in ALL CAPS like a maniac."
            analysis.isPanicBurst -> "$who is full-blown crashing out in your notifications."
            analysis.isEmojiFlood -> "$who dropped an embarrassing wall of emojis."
            else -> "$who tried sliding into your peace and quiet."
        }

        val quip = when (character) {
            BartenderCharacter.CHILL -> "Got your back—$vibeNote Bounced 'em at the door. $closer"
            BartenderCharacter.KAREN -> "Excuse me, $vibeNote That is a direct Last Call violation. $closer"
            BartenderCharacter.EXECUTIVE -> "Incident logged: $vibeNote Liability neutralized. $closer"
            BartenderCharacter.UNFILTERED -> "Fuck that—$vibeNote 86'd their ass straight to the curb. $closer"
        }
        return enforceRuleOne(quip)
    }

    fun composeDropInRoast(
        rawText: String,
        analysis: ChaosScorer.MessageAnalysis,
        character: BartenderCharacter,
        bank: DialectBank,
        rng: Random = Random.Default
    ): Pair<String, Boolean> {
        if (SafetyGate.check(rawText) is SafetyVerdict.Blocked) {
            return Pair(
                "Rule #1 Hard Line triggered: profanity is always welcome here, but explicit hate speech or threats of murder/harm get shut down immediately.",
                true
            )
        }
        val opener = pick(bank.openers, rng, character.defaultQuote)
        val core = pick(bank.cores, rng, "Nobody asked for this chaos.")
        val closer = pick(bank.closers, rng, "Bar's closed.")
        val scoreSummary = "Chaos Score: ${analysis.chaosPoints} (${analysis.tags.joinToString(" ")})."

        val roast = when (character) {
            BartenderCharacter.CHILL -> "$scoreSummary Look, $opener $core Don't take the bait—$closer"
            BartenderCharacter.KAREN -> "$scoreSummary Unacceptable! $opener $core I'm filing this under 'not your problem.' $closer"
            BartenderCharacter.EXECUTIVE -> "$scoreSummary Risk Assessment Complete. $opener $core Recommendation: do not engage. $closer"
            BartenderCharacter.UNFILTERED -> "$scoreSummary $opener $core Tell 'em to take it up with the morning shift—$closer"
        }
        return Pair(enforceRuleOne(roast), false)
    }

    fun enforceRuleOne(text: String): String {
        return when (SafetyGate.check(text)) {
            is SafetyVerdict.Allowed -> text
            is SafetyVerdict.Blocked -> "House rules: swearing's fine, crossing the two hard lines isn't. Bar's closed."
        }
    }

    private fun pick(list: List<String>, rng: Random, fallback: String): String {
        if (list.isEmpty()) return fallback
        return list[rng.nextInt(list.size)]
    }
}
