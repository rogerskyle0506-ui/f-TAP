package com.theftap.engine

import com.theftap.model.BartenderCharacter
import com.theftap.model.GenerationDialect

enum class ReOffenderIntent {
    TALKING_TO_BOT,
    IGNORING_BOT
}

enum class EscalationStage(val label: String) {
    FIRST_CUTOFF("First Cutoff"),
    REMINDER("Strike 2-5 Reminder"),
    LOSING_PATIENCE("Strike 6-15 Losing Patience"),
    FULL_BOUNCER("Strike 16-30 Full Bouncer"),
    HALL_OF_FAME("Strike 31-49 Hall of Fame"),
    FINAL_BOSS("Strike 50 Final Cutoff")
}

/**
 * 100% OFFLINE, ZERO-DISK-BLOAT 1-TO-50 RE-OFFENDER ESCALATION ENGINE
 * - Detects whether a repeat texter is bantering with the bartender bot or completely ignoring it.
 * - Escalates smoothly across every single message from 1 to 50 using distinct per-strike beats,
 *   stage-aware intent callouts, and all 11 bartender personas.
 */
object ReOffenderEscalationEngine {

    const val MAX_ESCALATION_STRIKE = 50

    private val BOT_DIRECT_REGEX = Regex(
        """\b(bot|ai|bartender|bouncer|f-?tap|auto.?reply|who\s+is\s+this|who\s+dis|who\s+r\s+u|give\s+them|put\s+them\s+on|hand\s+them|let\s+me\s+talk|shut\s+up|stop\s+replying|are\s+you\s+real|funny|hilarious|lol+|lmao+|lmfao+|haha+|rofl|wtf|bruh|bro\s+what|nice\s+try|ok\s+bot|hey\s+bot)\b""",
        RegexOption.IGNORE_CASE
    )

    private val CHARACTER_ALIAS_MAP: Map<BartenderCharacter, List<String>> = mapOf(
        BartenderCharacter.CHILL to listOf("chill", "bartender"),
        BartenderCharacter.KAREN to listOf("karen", "manager"),
        BartenderCharacter.EXECUTIVE to listOf("exec", "executive", "policy"),
        BartenderCharacter.UNFILTERED to listOf("unfiltered", "carlin"),
        BartenderCharacter.HOLY_ONE to listOf("holy", "moses", "noah"),
        BartenderCharacter.ORANGE_BARRON to listOf("barron", "baron", "trump", "orange"),
        BartenderCharacter.DONUT_DAD to listOf("donut", "7g", "homer", "dad"),
        BartenderCharacter.SLIM_LYRICIST to listOf("slim", "8-mile", "8 mile", "eminem", "shady"),
        BartenderCharacter.EL_SKATER to listOf("skater", "bart", "kickflip"),
        BartenderCharacter.B_MODE to listOf("b-mode", "bmode", "bmo", "robot", "arcade"),
        BartenderCharacter.J_CORE to listOf("j-core", "jcore", "jarvis", "hologram", "core")
    )

    // 49 completely distinct escalation beats mapped 1-to-1 for strikes 2..50 (zero generic repeats!)
    private val UNIQUE_STRIKE_BEATS: List<String> = listOf(
        // Strikes 2..5: The Reminder
        "We literally just went over this one message ago. Phone is still locked behind the bar.",
        "Three texts deep and the pillow is still undefeated. Give your thumbs a break.",
        "Four messages already. The velvet rope did not magically open in the last minute.",
        "Five strikes in, and you just earned a complimentary coaster for persistence.",
        // Strikes 6..15: Losing Patience
        "Six messages. You are officially double-texting a locked tavern door.",
        "Lucky number seven, except nobody is winning this round tonight.",
        "Eight texts. At this point my tip jar is fuller than your patience.",
        "Nine messages deep. Even the neon bar sign is blinking slower out of embarrassment.",
        "Ten texts. Double digits! Do you want a trophy or a nap?",
        "Eleven messages. I am starting to think your keyboard is stuck on send.",
        "Twelve texts, a full dozen. Still zero humans reading this until sunrise.",
        "Thirteen messages. Unlucky for you, the phone stays parked behind the oak rail.",
        "Fourteen texts. You have typed more tonight than most people write all week.",
        "Fifteen messages. Quarter-hour of pure unanswered dedication, impressive and tragic.",
        // Strikes 16..30: Full Bouncer Mode
        "Sixteen texts. I am officially confiscating your imaginary VIP wristband.",
        "Seventeen messages. The bouncer shift just voted you Most Determined Night Owl.",
        "Eighteen texts. You are arguing with an offline bouncer while they snore peacefully.",
        "Nineteen messages. One more and I am putting your name on the bar chalkboard.",
        "Twenty texts! Welcome to the Twenty-Text Club, population: just you.",
        "Twenty-one messages. Old enough to drink, still not getting past the velvet rope.",
        "Twenty-two texts. Even the espresso machine went to sleep before you did.",
        "Twenty-three messages. Jordan's jersey number, zero points scored on this inbox.",
        "Twenty-four texts, one for every hour in the day. Still closed.",
        "Twenty-five messages. Halfway to fifty and not a single read receipt in sight.",
        "Twenty-six texts. One for every letter of the alphabet, and the word is still NO.",
        "Twenty-seven messages. Your phone battery is begging you to put it on the charger.",
        "Twenty-eight texts. If persistence paid rent, you would own the whole tavern.",
        "Twenty-nine messages. Knocking louder does not wake up a locked vault.",
        "Thirty texts. Thirty! I have seen bar tabs shorter than your message history tonight.",
        // Strikes 31..49: Hall of Fame Chaos
        "Thirty-one messages. You just passed a full calendar month of texts in one sitting.",
        "Thirty-two texts. Freezing point in Fahrenheit, which matches your odds of a reply.",
        "Thirty-three messages. Spinning like a vinyl record stuck on the same chorus.",
        "Thirty-four texts. Hall of Fame stubbornness, zero chance of waking the owner.",
        "Thirty-five messages. Fifteen left until the permanent nightly lockout drops.",
        "Thirty-six texts. Three dozen unanswered pings and counting.",
        "Thirty-seven messages. Scientists should study how fast your thumbs are moving.",
        "Thirty-eight texts. The sunrise is literally going to beat you to a reply.",
        "Thirty-nine messages. Eleven strikes left before I bolt the steel shutters.",
        "Forty texts! Forty! This is going straight on the front page of The F-Tap Daily.",
        "Forty-one messages. Single digits left until the grand finale cutoff.",
        "Forty-two texts. The answer to life, the universe, and everything is still go to sleep.",
        "Forty-three messages. Seven left before I unplug the neon sign on this thread.",
        "Forty-four texts. You are six messages away from the ultimate bouncer shutdown.",
        "Forty-five messages. Five more and you unlock the final boss curtain call.",
        "Forty-six texts. Four left. Even the barstools are leaning away from your notifications.",
        "Forty-seven messages. Three left before the velvet rope turns into a brick wall.",
        "Forty-eight texts. Two left. Make them count because the vault seals at fifty.",
        "Forty-nine messages. Penultimate warning. One more text triggers the final cutoff.",
        // Strike 50: Final Boss Cutoff
        "Message fifty! Grand finale reached. You are officially crowned Most Persistent Patron of the Night. The tavern shutters are bolted tight until morning, no more replies tonight."
    )

    fun stageForStrike(strike: Int): EscalationStage = when {
        strike <= 1 -> EscalationStage.FIRST_CUTOFF
        strike <= 5 -> EscalationStage.REMINDER
        strike <= 15 -> EscalationStage.LOSING_PATIENCE
        strike <= 30 -> EscalationStage.FULL_BOUNCER
        strike < MAX_ESCALATION_STRIKE -> EscalationStage.HALL_OF_FAME
        else -> EscalationStage.FINAL_BOSS
    }

    fun detectIntent(messageBody: String, character: BartenderCharacter): ReOffenderIntent {
        val text = messageBody.trim()
        if (text.isEmpty()) return ReOffenderIntent.IGNORING_BOT
        if (BOT_DIRECT_REGEX.containsMatchIn(text)) {
            return ReOffenderIntent.TALKING_TO_BOT
        }
        val lower = text.lowercase()
        val aliases = CHARACTER_ALIAS_MAP[character].orEmpty()
        if (aliases.any { alias -> Regex("""\b${Regex.escape(alias)}\b""").containsMatchIn(lower) }) {
            return ReOffenderIntent.TALKING_TO_BOT
        }
        return ReOffenderIntent.IGNORING_BOT
    }

    fun composeEscalationReply(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        senderName: String,
        strike: Int,
        intent: ReOffenderIntent
    ): String {
        val safeStrike = strike.coerceIn(2, MAX_ESCALATION_STRIKE)
        val stage = stageForStrike(safeStrike)
        val firstName = BlackoutRules.friendlyFirstName(senderName)
        val nameTag = if (firstName.isNotEmpty()) firstName else "pal"

        val intentCallout = buildIntentCallout(character, intent, stage, nameTag, safeStrike)
        val uniqueBeat = UNIQUE_STRIKE_BEATS[(safeStrike - 2).coerceIn(0, UNIQUE_STRIKE_BEATS.lastIndex)]
        val personaTag = buildPersonaCloser(character, dialect, stage, safeStrike)

        val core = ReplyCombinerCore.finalizeForCharacter(
            "$intentCallout $uniqueBeat $personaTag",
            character
        )
        val footer = if (safeStrike >= MAX_ESCALATION_STRIKE) {
            "— Final auto-reply by The F-Tap (50/50 cutoff reached)"
        } else {
            "— Auto-reply by The F-Tap (they didn't type this)"
        }
        val header = "[The F-Tap • ${character.displayName} • Msg #$safeStrike/50]"
        return ReplyCombinerCore.finalizeForCharacter("$header\n$core\n\n$footer", character)
    }

    private fun buildIntentCallout(
        character: BartenderCharacter,
        intent: ReOffenderIntent,
        stage: EscalationStage,
        nameTag: String,
        strike: Int
    ): String {
        val talkingToBot = intent == ReOffenderIntent.TALKING_TO_BOT
        val v = (strike - 2).coerceAtLeast(0)
        return when (character) {
            BartenderCharacter.ORANGE_BARRON -> if (talkingToBot) {
                when (stage) {
                    EscalationStage.REMINDER -> "Oh, talking right back to Barron, $nameTag? Tremendous nerve."
                    EscalationStage.LOSING_PATIENCE -> "Still debating the greatest bouncer in history on text #$strike, $nameTag?"
                    EscalationStage.FULL_BOUNCER -> "Look at $nameTag trying to negotiate with Barron on message #$strike. Bad deal!"
                    EscalationStage.HALL_OF_FAME -> "Folks, $nameTag is still arguing with me at #$strike. Total spectacle!"
                    else -> "Final word from Barron, $nameTag. You debated me fifty times and lost every round!"
                }
            } else {
                when (stage) {
                    EscalationStage.REMINDER -> "Excuse me, $nameTag, did you just ignore Barron and keep texting them?"
                    EscalationStage.LOSING_PATIENCE -> "Talking right past Barron on message #$strike, $nameTag? Very disrespectful, folks."
                    EscalationStage.FULL_BOUNCER -> "Unbelievable, $nameTag is acting like Barron is not standing right here on text #$strike."
                    EscalationStage.HALL_OF_FAME -> "Nobody ignores Barron $strike times in a row, $nameTag. Nobody!"
                    else -> "Fifty ignored warnings, $nameTag. Huge record, total disaster. You are fired from this chat!"
                }
            }
            BartenderCharacter.DONUT_DAD -> if (talkingToBot) {
                listOf(
                    "Hehe, chatting with Sector 7G Dad on message #$strike, $nameTag?",
                    "Whoa $nameTag, still hanging out at the donut counter on text #$strike?",
                    "Mmm, nice comeback $nameTag, but Sector 7G stays locked on message #$strike.",
                    "Alright $nameTag, you got jokes on text #$strike, still not getting the phone."
                )[v % 4]
            } else {
                listOf(
                    "Doh! Hey $nameTag, you walked right past me again on text #$strike. They are asleep!",
                    "Whoa there $nameTag, pretending Sector 7G Dad is invisible on message #$strike?",
                    "Hey $nameTag, talking past the safety inspector on text #$strike does not unlock the phone."
                )[v % 3]
            }
            BartenderCharacter.SLIM_LYRICIST -> if (talkingToBot) {
                listOf(
                    "Yo $nameTag, stepping back to the mic to banter with Slim on text #$strike?",
                    "Look at $nameTag dropping bars back at the bouncer on message #$strike.",
                    "Nice try $nameTag, trading verses with 8-Mile Slim on text #$strike will not open the vault.",
                    "Alright $nameTag, round #$strike on the mic, still zero chance they are waking up."
                )[v % 4]
            } else {
                listOf(
                    "Hold up $nameTag, ignoring the bouncer on message #$strike? They are off the grid, not reading this.",
                    "Yo $nameTag, texting right past 8-Mile Slim on text #$strike? Vault stays shut.",
                    "Stop right there $nameTag, acting like I am not holding the mic on message #$strike?"
                )[v % 3]
            }
            BartenderCharacter.EL_SKATER -> if (talkingToBot) {
                listOf(
                    "Haha, trying to roast El Skater back on message #$strike, $nameTag?",
                    "Whoa $nameTag, got jokes for the skateboard bouncer on text #$strike?",
                    "Nice prank energy $nameTag, still not handing over the phone on message #$strike.",
                    "Look at $nameTag trying to hustle El Skater on text #$strike, classic move.",
                    "Alright $nameTag, solid banter on message #$strike, I almost laughed while locking the door."
                )[v % 5]
            } else {
                listOf(
                    "Ay caramba $nameTag, stop ignoring me on text #$strike, man. Phone is still locked up!",
                    "Hey $nameTag, skating right past El Skater on message #$strike? Nobody is reading this till sunrise.",
                    "Whoa $nameTag, pretending I am not guarding the bar on text #$strike? Bold move, man."
                )[v % 3]
            }
            BartenderCharacter.B_MODE -> if (talkingToBot) {
                listOf(
                    "Beep boop! Hello again $nameTag, B-Mode loves chatting, even on message #$strike!",
                    "Hehe $nameTag, B-Mode appreciates your fun reply on text #$strike!",
                    "Boop! Playing text tag with B-Mode on message #$strike, $nameTag? So cozy!"
                )[v % 3]
            } else {
                listOf(
                    "Oopsie $nameTag, you zoomed right past B-Mode on text #$strike. Your friend is recharging!",
                    "Beep boop $nameTag, B-Mode is still guarding the phone on message #$strike while they snooze!"
                )[v % 2]
            }
            BartenderCharacter.J_CORE -> if (talkingToBot) {
                listOf(
                    "Acknowledged, $nameTag. Engaging direct dialogue protocol on transmission #$strike.",
                    "Noted, $nameTag. Your wit on message #$strike has been logged in temporary memory.",
                    "Indeed, $nameTag. Continuing automated banter on transmission #$strike while the owner rests."
                )[v % 3]
            } else {
                listOf(
                    "Pardon the interruption, $nameTag. You appear to be bypassing J-Core on transmission #$strike.",
                    "Advisory, $nameTag. Speaking past the holographic perimeter on message #$strike will not wake the owner."
                )[v % 2]
            }
            BartenderCharacter.HOLY_ONE -> if (talkingToBot) {
                listOf(
                    "Bless your heart $nameTag, still chatting with The Holy One on message #$strike!",
                    "Good spirits, $nameTag! Friendly fellowship on text #$strike while your friend rests."
                )[v % 2]
            } else {
                listOf(
                    "Peace be with you $nameTag, we just spoke about this, and your friend is still resting on text #$strike.",
                    "Gentle reminder $nameTag, the phone stays safely tucked away on message #$strike."
                )[v % 2]
            }
            BartenderCharacter.KAREN -> if (talkingToBot) {
                listOf(
                    "Excuse me, $nameTag? Talking back to management on message #$strike is going in your file.",
                    "Oh, we have a comedian on text #$strike, $nameTag? I am writing this up immediately."
                )[v % 2]
            } else {
                listOf(
                    "Hello, $nameTag?! Completely ignoring House Policy on message #$strike is unacceptable!",
                    "Excuse me $nameTag, bypassing the front desk on text #$strike will not be tolerated!"
                )[v % 2]
            }
            BartenderCharacter.EXECUTIVE -> if (talkingToBot) {
                listOf(
                    "Noted, $nameTag. Direct correspondence with the bouncer logged at ping #$strike.",
                    "Acknowledged, $nameTag. Your follow-up remarks on ping #$strike have been tabled."
                )[v % 2]
            } else {
                listOf(
                    "Advisory for $nameTag: bypassing the cutoff desk on ping #$strike yields zero response.",
                    "Compliance notice for $nameTag: message #$strike remains queued until business hours."
                )[v % 2]
            }
            BartenderCharacter.CHILL -> if (talkingToBot) {
                listOf(
                    "Haha alright $nameTag, I respect the banter on text #$strike, buddy.",
                    "Fair play $nameTag, good vibes on message #$strike, still holding the door though."
                )[v % 2]
            } else {
                listOf(
                    "Easy does it $nameTag, we already talked about this on the last ping. Still holding their phone.",
                    "Hey $nameTag, no rush buddy, texting past me on message #$strike still waits till morning."
                )[v % 2]
            }
            BartenderCharacter.UNFILTERED -> if (talkingToBot) {
                listOf(
                    "Oh, so you want smoke with the bartender on text #$strike, $nameTag?",
                    "Look at $nameTag chirping back at the bouncer on message #$strike. Bold."
                )[v % 2]
            } else {
                listOf(
                    "Hey $nameTag, are you deaf or just ignoring me on message #$strike? They ain't answering!",
                    "Seriously $nameTag, talking right past me on text #$strike? The bar is locked tight."
                )[v % 2]
            }
        }
    }

    private fun buildPersonaCloser(
        character: BartenderCharacter,
        dialect: GenerationDialect,
        stage: EscalationStage,
        strike: Int
    ): String {
        val v = (strike - 2).coerceAtLeast(0)
        val slang = when (dialect) {
            GenerationDialect.BOOMER -> "Quit bellyaching till morning."
            GenerationDialect.GEN_X -> "Whatever, catch them tomorrow."
            GenerationDialect.MILLENNIAL -> "Zero bandwidth till coffee."
            GenerationDialect.GEN_Z -> "No cap, wait till sunrise."
            GenerationDialect.GEN_ALPHA -> "Aura debt rising, wait till morning."
        }
        return when (character) {
            BartenderCharacter.ORANGE_BARRON -> if (stage == EscalationStage.FINAL_BOSS) {
                "Believe me, total lockdown!"
            } else {
                listOf("Believe me!", "Everybody knows it!", "Total lockdown, folks!", "Huge boundary, the best!")[v % 4]
            }
            BartenderCharacter.DONUT_DAD -> listOf(
                "Gonna grab another pink donut while you wait.",
                "Woo hoo, Sector 7G holds the line.",
                "Catch you after breakfast and coffee, buddy."
            )[v % 3]
            BartenderCharacter.SLIM_LYRICIST -> listOf(
                "Mic dropped, catch them at sunrise.",
                "Vault stays sealed till the morning beat hits.",
                "Save the encore for daylight."
            )[v % 3]
            BartenderCharacter.EL_SKATER -> listOf(
                "Dont have a cow, man.",
                "Catch you on the flip side after sunrise.",
                "Eat shorts till morning coffee, man.",
                "Kickflipped this ping straight to tomorrow."
            )[v % 4]
            BartenderCharacter.B_MODE -> listOf(
                "Sweet pixel dreams until breakfast!",
                "B-Mode is saving your chat for morning playtime!",
                "Sleep mode stays cozy and active!"
            )[v % 3]
            BartenderCharacter.J_CORE -> listOf(
                "Perimeter shield status remains secure, sir.",
                "Standing by until morning briefing.",
                "All non-essential transmissions remain deflected."
            )[v % 3]
            BartenderCharacter.HOLY_ONE -> listOf(
                "Rest easy, friend, morning comes soon!",
                "Wishing you a peaceful night until sunrise!"
            )[v % 2]
            BartenderCharacter.KAREN -> listOf(
                "Respect posted hours, dismissed.",
                "House Policy stands firm until morning."
            )[v % 2]
            BartenderCharacter.EXECUTIVE -> listOf(
                "Tabled until 0900 hours.",
                "No further action until morning stand-up."
            )[v % 2]
            BartenderCharacter.CHILL -> listOf(
                "Drink some water and chill till morning.",
                "Catch you after coffee, pal."
            )[v % 2]
            BartenderCharacter.UNFILTERED -> slang
        }
    }
}
