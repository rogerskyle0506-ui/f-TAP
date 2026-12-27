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
 * HIGH-VARIETY COMBINATORIAL SAYINGS ENGINE (5,000+ UNIQUE LINES)
 *, Multi-axis assembly (persona x prefix x opener/base x scenario x twist x closer x OTA slang)
 *, Rule #1 enforced everywhere: profanity wide open; only hate speech & violence threats blocked.
 */
object ReplyCombinerCore {

    val DEFAULT_WINGMAN_BANK = WingmanBank(
        realistic = listOf(
            "Sorry, my phone was plugged in across the room on silent and I completely crashed out early.",
            "Just seeing this, got pulled into a shitshow at home and had my hands full all evening.",
            "My cell signal dropped completely in the basement and none of these came through till now.",
            "Battery hit 1% right before I got home and I didn't find my charger until now. My bad!",
            "Got stuck in a brutal errand loop with zero reception, just digging out now.",
            "Passed out way earlier than planned and my phone went into overnight lockdown.",
            "Left my phone in the other room while cooking and forgot it existed till now.",
            "Had Do Not Disturb locked on for a headache, just surfacing now."
        ),
        generic = listOf(
            "Hands are completely tied up right now, I'll hit you back as soon as I'm free.",
            "Offline for the rest of the night, catch you after coffee tomorrow.",
            "Phone's on Last Call lockdown, nothing personal, talk tomorrow.",
            "Stepping away from screens for the night. Catch you on the flip side.",
            "Swamped right now, let's pick this up when I've actually got two spare minutes.",
            "Clocked out from screens till morning. Hit me up after breakfast.",
            "Battery and social meter are both at zero. Tomorrow works way better.",
            "Doing a full phone detox tonight, I'll circle back once I'm human again."
        ),
        unhinged = listOf(
            "Can't talk right now, I'm currently breaking up a knife fight between two raccoons behind a Wendy's dumpster.",
            "Sorry, got trapped in a 45-minute hostage situation with a guy at the corner store explaining his alien abduction.",
            "Hands are full, a Canada goose chased me into the garage and now it's guarding the door like a feathered mob boss.",
            "Sorry I missed this, the bartender made me help wrestle a leaky keg down the basement stairs and now I smell like cheap lager.",
            "Trying to convince a feral squirrel that my barbecue grill is not a rent-controlled condo.",
            "Accidentally got drafted into helping a stranger push a 1998 Buick uphill in sideways rain.",
            "My neighbor's escaped rooster just broke onto the porch and we're negotiating terms of surrender.",
            "Currently mediating a custody battle between two stray cats over a half-eaten slice of pizza."
        )
    )

    private val TWISTS = listOf(
        "No refunds on midnight energy.",
        "House tab is officially frozen.",
        "Even the ice machine gave up on this.",
        "Zero managers are coming to save this.",
        "Take a sip of tap water and reconsider.",
        "That's a bold draft to send sober, let alone now.",
        "Your group chat deserves hazard pay.",
        "Barstool #4 just groaned out loud.",
        "Nobody asked for the director's cut.",
        "Save that speech for the morning shift.",
        "Consider this message officially 86'd.",
        "The jukebox stopped playing out of secondhand embarrassment."
    )

    private val BULLET_PREFIXES = listOf(
        "Bar intercom:",
        "Bouncer desk:",
        "Last Call intercept:",
        "Tap #2 speaking:",
        "House security:",
        "Night shift bartender:",
        "Velvet rope update:",
        "After-hours desk:"
    )

    private val BULLET_EXTRAS = listOf(
        "I slid their phone under a coaster until sunrise.",
        "They handed me their keys and their notifications for the night.",
        "Management put this whole thread on ice until coffee kicks in.",
        "Blame the house rules, not them, they're off duty.",
        "Leave a message with the morning shift if it's actually urgent.",
        "No late-night spirals get past this counter."
    )

    private val DONUT_DAD_BULLET_INTROS = listOf(
        "Sector 7G Dad covering the phone right now.",
        "Safety Inspector on the night shift here.",
        "Mmm, Sector 7G Dad stepping in behind the counter.",
        "Doh! Your friend handed me their phone and a box of donuts.",
        "Hold up, buddy, Sector 7G Dad is guarding the inbox tonight.",
        "Night shift safety check from Sector 7G Dad."
    )
    private val DONUT_DAD_BULLET_CLOSERS = listOf(
        "I hid their phone behind the pink frosted donut box till morning.",
        "Woo hoo, they are snoozing and I am guarding the snacks.",
        "Try again after coffee and a fresh glaze donut tomorrow.",
        "If it is not an emergency or free bacon, it waits till sunrise.",
        "I put their phone on lockdown right next to my cold mug.",
        "Catch them tomorrow once Sector 7G opens back up."
    )

    private val SLIM_BULLET_INTROS = listOf(
        "8-Mile Slim stepping to the mic for them.",
        "Mic check, 8-Mile Slim running security on this thread.",
        "Yo, Slim grabbed their phone before two AM drama could hit.",
        "Hold up, 8-Mile Slim on the night shift.",
        "Listen up, Slim put this whole inbox on mute.",
        "Real quick from 8-Mile Slim behind the bar."
    )
    private val SLIM_BULLET_CLOSERS = listOf(
        "Phone is locked in the vault, catch them at sunrise.",
        "Zero bars leaving this chat till morning coffee drops.",
        "Save the encore for daylight, mic dropped.",
        "They are off the grid resting, hit them up tomorrow.",
        "Beat paused, notifications iced, talk in the morning.",
        "No late-night spirals getting past the velvet rope tonight."
    )

    private val SKATER_BULLET_INTROS = listOf(
        "El Skater guarding the bar, man.",
        "Yo, El Skater took over the phone for the night.",
        "Ay caramba, El Skater is running the bouncer desk right now.",
        "Heads up, El Skater kicked this phone into sleep mode.",
        "Cowabunga, El Skater holding down the inbox till sunrise.",
        "Whoa there, El Skater on duty behind the oak rail."
    )
    private val SKATER_BULLET_CLOSERS = listOf(
        "Dont have a cow, they will text back tomorrow.",
        "Tell the group chat to eat shorts till morning coffee, man.",
        "Kickflipped their notifications straight into tomorrow.",
        "Catch them on the flip side after breakfast, man.",
        "Bar is totally closed till sunrise, skate back tomorrow.",
        "Zero replies leaving the ramp tonight, catch you in daylight."
    )

    private val BMODE_BULLET_INTROS = listOf(
        "Beep boop, B-Mode is watching their phone while they recharge.",
        "Hello friend! B-Mode is on cozy night-watch duty.",
        "Boop! B-Mode tucked their phone into the pixel sleep box.",
        "Friendly arcade alert from B-Mode behind the counter.",
        "B-Mode here! Your friend pressed pause on notifications for bedtime.",
        "Cozy update from B-Mode guarding the screen tonight."
    )
    private val BMODE_BULLET_CLOSERS = listOf(
        "See you after breakfast, friend!",
        "B-Mode saved your message in a neat little pixel folder for morning.",
        "Sweet dreams mode is active, talk to them at sunrise!",
        "Try again once their battery bar is back to 100 percent tomorrow!",
        "No noisy pings allowed in the cozy fort tonight, catch you tomorrow!",
        "Have a super chill night and chat with them after coffee!"
    )

    private val JCORE_BULLET_INTROS = listOf(
        "J-Core automated butler speaking.",
        "Good evening. J-Core has assumed control of incoming communications.",
        "Perimeter notice from J-Core behind the bar.",
        "Pardon the interruption. J-Core is managing the owner's inbox tonight.",
        "J-Core telemetry desk online and guarding this handset.",
        "Automated concierge J-Core reporting from Last Call duty."
    )
    private val JCORE_BULLET_CLOSERS = listOf(
        "The owner is offline under perimeter shield protocol until morning.",
        "Your transmission has been politely queued for the morning briefing.",
        "All non-essential communications remain deflected until sunrise.",
        "The owner is resting; I shall notify them once shields stand down.",
        "Standing by until 0900 hours. Have a pleasant evening.",
        "Perimeter status remains green and silent until morning coffee."
    )

    private val WINGMAN_PREFIXES = listOf(
        "Quick update:",
        "Real talk:",
        "Heads-up:",
        "Side quest report:",
        "Status check:",
        "Don't ask how:",
        "Wild timing:",
        "Not even kidding:"
    )

    private val WINGMAN_SIGN_OFFS = listOf(
        "Catch you once the dust settles.",
        "I'll text you when I survive this.",
        "Owe you a coffee tomorrow.",
        "Don't wait up, this is gonna take a minute.",
        "Wish me luck, talk in the morning.",
        "Send snacks if I don't reply by noon."
    )


    private val HOLY_BIBLE_JOKES = listOf(
        "How does Moses make his morning coffee? Hebrews it!",
        "Even Noah couldn't go fishing on the Ark, he only had two worms!",
        "The Apostles kept the peace because they all traveled in one Accord!",
        "What kind of man was Boaz before he got married? Ruthless!",
        "Why didn't they play cards on Noah's Ark? Because Noah was standing on the deck!",
        "Who was the smartest man in the Bible? Abraham, he knew a Lot!",
        "What did Adam say the day before Christmas? 'It's Christmas, Eve!'",
        "Noah was the greatest financier in history: he floated his stock while the whole world was in liquidation!",
        "Why did Samson try to avoid arguments? He didn't want to bring the house down!",
        "What is the best tennis serve in the Bible? Joseph served in Pharaoh's court!"
    )

    private val HOLY_BULLET_INTROS = listOf(
        "The Holy One here keeping the peace! Your friend's phone is resting peacefully till sunrise.",
        "Blessings from behind the bar! I tucked your friend's phone safely away for the night.",
        "Peace be with your chat! The Holy One has placed this phone on quiet sabbath until morning.",
        "Good evening, friend! Your buddy's screen is resting in quiet stillness till coffee time."
    )

    fun estimatedUniqueCombinations(slangPack: SlangOtaPack = SlangOtaPack()): Long {
        val dialectAvg = 5L
        val slangTotal = (slangPack.slangInjections.values.sumOf { it.size }.coerceAtLeast(12)).toLong()
        val roastCombos = 4L * 5L * dialectAvg * dialectAvg * dialectAvg * TWISTS.size.toLong() * slangTotal
        val bulletCombos = 4L * 5L * 4L * BULLET_PREFIXES.size.toLong() * BULLET_EXTRAS.size.toLong() * TWISTS.size.toLong()
        val wingmanCombos = 4L * 5L * 3L * WINGMAN_PREFIXES.size.toLong() *
            (DEFAULT_WINGMAN_BANK.unhinged.size + slangPack.bonusUnhingedExcuses.size).toLong() *
            WINGMAN_SIGN_OFFS.size.toLong()
        return roastCombos + bulletCombos + wingmanCombos
    }

    fun defaultDialectBank(dialect: GenerationDialect): DialectBank = when (dialect) {
        GenerationDialect.BOOMER -> DialectBank(
            openers = listOf(
                "For Christ's sake, knock it off.",
                "Put the damn phone down and go to bed.",
                "Listen here, pal, nobody gives a damn at this hour.",
                "What in God's name are you texting about this late?"
            ),
            cores = listOf(
                "This whole mess can sit on the counter till the coffee pot finishes brewing.",
                "You're burning daylight and it's not even daylight yet.",
                "Back in my day we waited till morning and forgot half of it."
            ),
            closers = listOf(
                "Call me during normal business hours like a grown-up.",
                "Don't make me tap the sign again.",
                "Go hit the sack before you embarrass yourself."
            ),
            takeTheBullet = listOf(
                "Hey, bartender stepping in, I locked their phone behind the counter till morning. Blame me, not them.",
                "Night shift here, their phone is sitting in the tip jar till sunrise. Try again after breakfast."
            ),
            tags = listOf("#commonSense", "#cringyuncle")
        )
        GenerationDialect.GEN_X -> DialectBank(
            openers = listOf(
                "Yeah, whatever. Nobody's reading that wall of text tonight.",
                "Bold of you to assume anyone gives a fuck at 2 AM.",
                "Cool story. Take it up with the morning shift.",
                "Hard pass on whatever spiral is happening here."
            ),
            cores = listOf(
                "Filing this straight under 'things nobody asked for and nobody's answering tonight.'",
                "You're pouring gasoline on a dumpster fire nobody wanted to look at.",
                "Zero chance anyone's unlocking their screen for this masterpiece."
            ),
            closers = listOf(
                "Not my circus, not my fucking monkeys.",
                "Try again after coffee. Or don't. Whatever.",
                "Bar's closed. Deal with it."
            ),
            takeTheBullet = listOf(
                "Bartender here, I confiscated their phone because Last Call kicked in. Blame me, catch 'em tomorrow.",
                "House bouncer stepping in, they're clocked out for the night and I'm holding the door."
            ),
            tags = listOf("#whatever", "#cringyuncle")
        )
        GenerationDialect.MILLENNIAL -> DialectBank(
            openers = listOf(
                "I literally do not have the emotional bandwidth for this bullshit tonight.",
                "Bestie, my battery is at 4% and my patience is at zero.",
                "We are not unpacking this trauma spiral at 2 AM.",
                "Respectfully, my nervous system cannot process this right now."
            ),
            cores = listOf(
                "I'm gonna need three business days and an iced coffee before I process whatever this is.",
                "This thread has strong 'could have been a Tuesday email' energy.",
                "We are protecting our peace and letting this sit on read till morning."
            ),
            closers = listOf(
                "Logging off for my fucking sanity. Goodnight.",
                "Drink water, take an Advil, talk tomorrow.",
                "Circle back after caffeine, thanks."
            ),
            takeTheBullet = listOf(
                "Hey! Bartender jumping on the grenade here, their phone is in Last Call lockdown for sanity preservation.",
                "Quick cover from behind the bar, they're offline protecting their peace until morning."
            ),
            tags = listOf("#noBandwidth", "#cringyuncle")
        )
        GenerationDialect.GEN_Z -> DialectBank(
            openers = listOf(
                "Bro is actually crashing out in the group chat at 2 AM.",
                "Ain't no fucking way you typed all that and hit send.",
                "Nah, this message is genuinely diabolical.",
                "Be so for real right now, who are you texting at this hour?"
            ),
            cores = listOf(
                "You're actually cooked if you think anyone's replying to this novel right now.",
                "Doing way too much for zero payoff, literally fighting ghosts.",
                "This whole notification is pure unhinged delulu energy."
            ),
            closers = listOf(
                "Touch grass in the morning, we're closed.",
                "Take the L quietly and go to sleep, bro.",
                "Pack it up, the bar is officially dead."
            ),
            takeTheBullet = listOf(
                "Yo, bartender stepping in, I locked their phone behind the bar because Last Call is live.",
                "Bouncer check, they're off the grid till sunrise, blame me if you're mad."
            ),
            tags = listOf("#crashout", "#cooked")
        )
        GenerationDialect.GEN_ALPHA -> DialectBank(
            openers = listOf(
                "Negative ten thousand aura for texting this late, bro.",
                "What in the absolute brainrot is happening in these messages?",
                "Bro really woke up and chose maximum aura debt.",
                "Zero motion detected, put the screen face down immediately."
            ),
            cores = listOf(
                "Your aura balance just crashed harder than a cheap server on launch night.",
                "Zero motion, zero chill, hundred percent late-night brainrot.",
                "That message just deducted fifty points from everyone's sleep score."
            ),
            closers = listOf(
                "Absolute L behavior. Try again tomorrow.",
                "Aura debt is officially maxed out. Bar's closed.",
                "Log off and respawn after breakfast."
            ),
            takeTheBullet = listOf(
                "Yo, The F-Tap bartender taking the bullet here, I locked their phone behind the bar to protect everyone's aura.",
                "House bouncer stepping in, their phone is vaulted until morning so nobody takes an L tonight."
            ),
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
        val twist = TWISTS[rng.nextInt(TWISTS.size)]

        val raw = when (character) {
            BartenderCharacter.CHILL -> "Easy does it. $opener $core $closer"
            BartenderCharacter.KAREN -> "Per house policy, $opener $core $closer"
            BartenderCharacter.EXECUTIVE -> "Notice of cutoff. $opener $core $closer"
            BartenderCharacter.UNFILTERED -> "$opener $core $twist $closer"
            BartenderCharacter.HOLY_ONE -> {
                val joke = HOLY_BIBLE_JOKES[rng.nextInt(HOLY_BIBLE_JOKES.size)]
                "Peace be with your phone. $opener $joke $closer"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeBarLine(rng = rng)
            BartenderCharacter.DONUT_DAD ->
                "Mmm, quiet time. $opener Grab a pink frosted donut and let Sector 7G hold the door. $closer"
            BartenderCharacter.SLIM_LYRICIST ->
                "Mic check, two AM texts get wrecked. $opener $core Bar is locked, mic dropped."
            BartenderCharacter.EL_SKATER ->
                "Ay caramba, $opener Tell them to eat shorts, man. $closer"
            BartenderCharacter.B_MODE ->
                "Beep boop, friend. $opener B-Mode put the noisy pings in the cozy pixel box. $closer"
            BartenderCharacter.J_CORE ->
                "Perimeter telemetry nominal, sir. $opener All non-essential transmissions are deflected. $closer"
        }
        return finalizeForCharacter(raw, character)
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
        val greeting = senderName.trim().takeIf { it.isNotEmpty() }?.let { "Hey $it, " } ?: ""
        val prefix = BULLET_PREFIXES[rng.nextInt(BULLET_PREFIXES.size)]
        val baseLine = pick(bank.takeTheBullet, rng, "Bartender stepping in, phone's locked behind the bar till morning.")
        val extra = BULLET_EXTRAS[rng.nextInt(BULLET_EXTRAS.size)]
        val scenarioAddon = when (scenario) {
            BulletScenario.DRUNK_FRIEND -> "No 2 AM regrets on my watch."
            BulletScenario.NEEDY_COWORKER -> "Nobody's answering work shit off the clock."
            BulletScenario.CHAOTIC_GROUP_CHAT -> "The whole group chat is officially on timeout."
            BulletScenario.EX_TEXTING -> "Trust me, locking this thread down is doing everyone a favor."
        }
        val twist = TWISTS[rng.nextInt(TWISTS.size)]
        val combined = when (character) {
            BartenderCharacter.CHILL -> "$greeting$prefix $baseLine $scenarioAddon"
            BartenderCharacter.KAREN -> "$greeting$prefix $baseLine $scenarioAddon Please respect posted hours."
            BartenderCharacter.EXECUTIVE -> "$greeting$prefix $baseLine $scenarioAddon $twist"
            BartenderCharacter.UNFILTERED -> "$greeting$prefix $baseLine $extra $scenarioAddon"
            BartenderCharacter.HOLY_ONE -> {
                val intro = HOLY_BULLET_INTROS[rng.nextInt(HOLY_BULLET_INTROS.size)]
                val joke = HOLY_BIBLE_JOKES[rng.nextInt(HOLY_BIBLE_JOKES.size)]
                "$greeting$intro $scenarioAddon $joke"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeTakeTheBullet(
                    senderName = senderName,
                    scenario = scenario,
                    rng = rng
                )
            BartenderCharacter.DONUT_DAD -> {
                val intro = DONUT_DAD_BULLET_INTROS[rng.nextInt(DONUT_DAD_BULLET_INTROS.size)]
                val close = DONUT_DAD_BULLET_CLOSERS[rng.nextInt(DONUT_DAD_BULLET_CLOSERS.size)]
                "$greeting$intro $baseLine $scenarioAddon $close"
            }
            BartenderCharacter.SLIM_LYRICIST -> {
                val intro = SLIM_BULLET_INTROS[rng.nextInt(SLIM_BULLET_INTROS.size)]
                val close = SLIM_BULLET_CLOSERS[rng.nextInt(SLIM_BULLET_CLOSERS.size)]
                "$greeting$intro $baseLine $scenarioAddon $close"
            }
            BartenderCharacter.EL_SKATER -> {
                val intro = SKATER_BULLET_INTROS[rng.nextInt(SKATER_BULLET_INTROS.size)]
                val close = SKATER_BULLET_CLOSERS[rng.nextInt(SKATER_BULLET_CLOSERS.size)]
                "$greeting$intro $baseLine $scenarioAddon $close"
            }
            BartenderCharacter.B_MODE -> {
                val intro = BMODE_BULLET_INTROS[rng.nextInt(BMODE_BULLET_INTROS.size)]
                val close = BMODE_BULLET_CLOSERS[rng.nextInt(BMODE_BULLET_CLOSERS.size)]
                "$greeting$intro $scenarioAddon $close"
            }
            BartenderCharacter.J_CORE -> {
                val intro = JCORE_BULLET_INTROS[rng.nextInt(JCORE_BULLET_INTROS.size)]
                val close = JCORE_BULLET_CLOSERS[rng.nextInt(JCORE_BULLET_CLOSERS.size)]
                "$greeting$intro $scenarioAddon $close"
            }
        }
        return finalizeForCharacter(combined, character)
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
        val prefix = targetName.trim().takeIf { it.isNotEmpty() }?.let { "Yo $it, " } ?: ""
        val lead = WINGMAN_PREFIXES[rng.nextInt(WINGMAN_PREFIXES.size)]
        val signOff = WINGMAN_SIGN_OFFS[rng.nextInt(WINGMAN_SIGN_OFFS.size)]

        val dressed = when (character) {
            BartenderCharacter.CHILL -> "$prefix$lead $excuse $signOff"
            BartenderCharacter.KAREN -> "$prefix$lead $excuse I expect full understanding here."
            BartenderCharacter.EXECUTIVE -> "$prefix$lead $excuse $signOff"
            BartenderCharacter.UNFILTERED -> "$prefix$lead $excuse $signOff"
            BartenderCharacter.HOLY_ONE -> {
                val joke = HOLY_BIBLE_JOKES[rng.nextInt(HOLY_BIBLE_JOKES.size)]
                "${prefix}Blessings! $excuse Catch you tomorrow, also, $joke"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeWingmanExcuse(
                    tier = tier,
                    targetName = targetName,
                    rng = rng
                )
            BartenderCharacter.DONUT_DAD -> {
                val open = listOf("Doh, quick heads up.", "Mmm, sorry buddy.", "Whoa, quick update from Sector 7G.")[rng.nextInt(3)]
                val close = DONUT_DAD_BULLET_CLOSERS[rng.nextInt(DONUT_DAD_BULLET_CLOSERS.size)]
                "$prefix$open $excuse $close"
            }
            BartenderCharacter.SLIM_LYRICIST -> {
                val open = listOf("Listen up, real quick.", "Yo, straight up.", "Mic check, quick heads up.")[rng.nextInt(3)]
                val close = SLIM_BULLET_CLOSERS[rng.nextInt(SLIM_BULLET_CLOSERS.size)]
                "$prefix$open $excuse $close"
            }
            BartenderCharacter.EL_SKATER -> {
                val open = listOf("Yo, dont have a cow, man.", "Ay caramba, quick heads up.", "Hey man, real quick.")[rng.nextInt(3)]
                val close = SKATER_BULLET_CLOSERS[rng.nextInt(SKATER_BULLET_CLOSERS.size)]
                "$prefix$open $excuse $close"
            }
            BartenderCharacter.B_MODE -> {
                val open = listOf("Beep boop, friendly update!", "Hello friend!", "Boop, quick cozy note!")[rng.nextInt(3)]
                val close = BMODE_BULLET_CLOSERS[rng.nextInt(BMODE_BULLET_CLOSERS.size)]
                "$prefix$open $excuse $close"
            }
            BartenderCharacter.J_CORE -> {
                val open = listOf("Apologies for the brief delay.", "Pardon the interruption.", "Courtesy update from J-Core.")[rng.nextInt(3)]
                val close = JCORE_BULLET_CLOSERS[rng.nextInt(JCORE_BULLET_CLOSERS.size)]
                "$prefix$open $excuse $close"
            }
        }
        return finalizeForCharacter(dressed, character)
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
            BartenderCharacter.CHILL -> "Got your back, $vibeNote Bounced 'em at the door. $closer"
            BartenderCharacter.KAREN -> "Excuse me, $vibeNote That is a direct Last Call violation. $closer"
            BartenderCharacter.EXECUTIVE -> "Incident logged: $vibeNote Liability neutralized. $closer"
            BartenderCharacter.UNFILTERED -> "Fuck that, $vibeNote 86'd their ass straight to the curb. $closer"
            BartenderCharacter.HOLY_ONE -> {
                val joke = HOLY_BIBLE_JOKES[rng.nextInt(HOLY_BIBLE_JOKES.size)]
                "Peacefully held at the door, $vibeNote Rest easy! $joke"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeInterceptQuip(
                    sender = sender,
                    analysis = analysis,
                    rng = rng
                )
            BartenderCharacter.DONUT_DAD ->
                "Doh, $vibeNote Sector 7G blocked it while I finished my donut. $closer"
            BartenderCharacter.SLIM_LYRICIST ->
                "Step back, $vibeNote Shut down at the door, mic dropped. $closer"
            BartenderCharacter.EL_SKATER ->
                "Ay caramba, $vibeNote Kickflipped that message straight into the vault. $closer"
            BartenderCharacter.B_MODE ->
                "Beep boop, $vibeNote B-Mode tucked that ping away safely so you can rest."
            BartenderCharacter.J_CORE ->
                "Incoming transmission intercepted, sir. $vibeNote Shield matrix remains secure."
        }
        return finalizeForCharacter(quip, character)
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
        val scoreSummary = "Chaos Score ${analysis.chaosPoints}."
        val roast = when (character) {
            BartenderCharacter.CHILL -> "$scoreSummary Look, $opener $core Don't take the bait, $closer"
            BartenderCharacter.KAREN -> "$scoreSummary Unacceptable! $opener $core Marking this strictly 'not your problem.' $closer"
            BartenderCharacter.EXECUTIVE -> "$scoreSummary Risk Assessment Complete. $opener $core Recommendation: do not engage. $closer"
            BartenderCharacter.UNFILTERED -> "$scoreSummary $opener $core Tell 'em to take it up with the morning shift, $closer"
            BartenderCharacter.HOLY_ONE -> {
                val joke = HOLY_BIBLE_JOKES[rng.nextInt(HOLY_BIBLE_JOKES.size)]
                "$scoreSummary Take the high road, friend! $core Leave this drama for tomorrow, and remember: $joke"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeDropInRoast(
                    analysis = analysis,
                    rng = rng
                )
            BartenderCharacter.DONUT_DAD ->
                "$scoreSummary Doh, $opener $core Forget that mess, grab a snack and sleep. $closer"
            BartenderCharacter.SLIM_LYRICIST ->
                "$scoreSummary $opener $core Two AM drama gets zero bars back from me. $closer"
            BartenderCharacter.EL_SKATER ->
                "$scoreSummary Ay caramba, $opener $core Tell them to eat shorts, man. $closer"
            BartenderCharacter.B_MODE ->
                "$scoreSummary Beep boop, $opener B-Mode says skip the drama and play a cozy game tomorrow."
            BartenderCharacter.J_CORE ->
                "$scoreSummary Telemetry scan complete, sir. $opener $core Recommend zero engagement until morning."
        }
        return Pair(finalizeForCharacter(roast, character), false)
    }

    /**
     * Wraps an outgoing bartender message (auto-reply, direct shade reply, or shared card)
     * with an unmistakable header, friendly character intro, and auto-reply footer so the
     * recipient knows immediately it is the bartender holding the phone—not the user typing.
     */
    fun formatOutgoingBartenderMessage(
        character: BartenderCharacter,
        senderName: String = "",
        bodyText: String,
        isAutoReply: Boolean = true,
        includeCardLink: Boolean = false
    ): String {
        val cleanBody = finalizeForCharacter(bodyText.trim(), character)
        if (cleanBody.isEmpty()) return ""
        if (cleanBody.contains("[The F-Tap", ignoreCase = true)) return cleanBody

        val firstName = BlackoutRules.friendlyFirstName(senderName)
        val greetingTarget = if (firstName.isNotEmpty()) "Hey $firstName," else "Hey there,"
        val intro = when (character) {
            BartenderCharacter.J_CORE ->
                "$greetingTarget ${character.displayName} here. I am currently holding their phone behind the bar."
            BartenderCharacter.B_MODE ->
                "$greetingTarget ${character.displayName} here! I am watching their phone behind the bar while they rest."
            BartenderCharacter.HOLY_ONE ->
                "$greetingTarget ${character.displayName} here. I have their phone safely behind the bar for now."
            else ->
                "$greetingTarget ${character.displayName} here. I have their phone locked behind the bar."
        }
        val cardLine = if (includeCardLink) {
            "\nBartender on duty: ${character.bartenderCardUrl()}"
        } else {
            ""
        }
        val footer = if (isAutoReply) {
            "— Auto-reply by The F-Tap (they didn't type this)"
        } else {
            "— Sent via The F-Tap"
        }
        val composed = "[The F-Tap • ${character.displayName}]\n$intro\n\n$cleanBody$cardLine\n\n$footer"
        return finalizeForCharacter(composed, character)
    }

    fun finalizeForCharacter(text: String, character: BartenderCharacter): String {
        val guarded = enforceRuleOne(text)
        return if (character.isCleanMode) ProfanityScrubber.scrub(guarded) else guarded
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
