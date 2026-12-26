package com.theftap.engine

import com.theftap.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * THE F-TAP DAILY BROADSHEET, HERALDIC TROPHY CASE, COMPLAINT BIN & ANTI-KAREN ENGINE
 * Pure Kotlin (JVM-testable). Zero disk storage of messages. Rule #1 profanity wide open.
 */
object DailyBroadsheetEngine {

    fun buildEdition(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        dialect: GenerationDialect,
        slangPack: SlangOtaPack,
        vipCount: Int,
        safeWordCount: Int,
        alarmEnabled: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): DailyEdition {
        val dateText = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.US).format(Date(nowMs)).uppercase(Locale.US)
        val (grade, verdict) = creditStanding(chaos.barCreditScore)

        val tags = buildList {
            addAll(chaos.activeTags)
            if (!contains("#cringyuncle")) add("#cringyuncle")
            slangPack.trendingHashtags.forEach { tag ->
                if (!contains(tag)) add(tag)
            }
        }.take(8)

        val headline = buildHeadline(chaos, character, dialect)
        val subHeadline = buildSubHeadline(chaos, character, grade)
        val leadStory = buildLeadStory(chaos, character, dialect, tags, grade)
        val ttsScript = buildTtsScript(chaos, character, dialect, grade, tags)
        val trophies = evaluateTrophies(chaos, vipCount, safeWordCount, alarmEnabled)

        val editionNum = 100 + chaos.blockedCount + chaos.shreddedComplaintsCount
        val finalHeadline = if (character.isCleanMode) ProfanityScrubber.scrub(headline) else headline
        val finalSub = if (character.isCleanMode) ProfanityScrubber.scrub(subHeadline) else subHeadline
        val finalLead = if (character.isCleanMode) ProfanityScrubber.scrub(leadStory) else leadStory
        val finalVerdict = if (character.isCleanMode) ProfanityScrubber.scrub(verdict) else verdict
        val finalTts = if (character.isCleanMode) ProfanityScrubber.scrub(ttsScript) else ttsScript
        val finalTags = if (character.isCleanMode) tags.map { ProfanityScrubber.scrub(it) } else tags
        return DailyEdition(
            editionCode = if (character.isCleanMode) {
                "CLEAN EDITION • NO. $editionNum • ${dialect.label.uppercase(Locale.US)} PRINT"
            } else {
                "VOL. V • NO. $editionNum • ${dialect.label.uppercase(Locale.US)} PRINT"
            },
            dateLine = "$dateText • PRIVATE EDITION",
            bannerHeadline = finalHeadline,
            subHeadline = finalSub,
            leadStory = finalLead,
            creditGrade = grade,
            creditVerdict = finalVerdict,
            frontPageTags = finalTags,
            ttsBriefingScript = finalTts,
            trophies = trophies
        )
    }

    fun creditStanding(score: Int): Pair<String, String> = when {
        score >= 800 -> "A+ REGULAR" to "Immaculate bar standing. Top-shelf pours all week."
        score >= 720 -> "B+ BARFLY" to "Minor late-night turbulence, zero permanent damage."
        score >= 620 -> "C LIABILITY" to "Your phone took some hits, but The Cover held the line."
        score >= 500 -> "D- MENACE" to "Absolute fucking circus last night. Hydrate immediately."
        else -> "F CUT OFF" to "Congratulations: the tavern officially took your keys."
    }

    fun evaluateTrophies(
        chaos: ChaosSnapshot,
        vipCount: Int,
        safeWordCount: Int,
        alarmEnabled: Boolean
    ): List<TavernTrophy> {
        val unbrokenUnlocked = chaos.barCreditScore >= 750 && (chaos.blockedCount >= 1 || chaos.bypassedCount >= 1)
        val velvetUnlocked = (vipCount >= 1 && safeWordCount >= 1) || chaos.blockedCount >= 3
        val bellUnlocked = alarmEnabled || (chaos.lastSobrietyReactionMs != null && chaos.shameFailsCount == 0)
        val antiKarenUnlocked = chaos.screenshotTrapCount >= 1 || chaos.shreddedComplaintsCount >= 1

        return listOf(
            TavernTrophy(
                id = TrophyId.UNBROKEN_GLASS,
                title = "Unbroken Glass",
                subtitle = "Keep Bar Credit >= 750 while intercepting live chaos.",
                unlocked = unbrokenUnlocked,
                progressLabel = if (unbrokenUnlocked) "EARNED • ${chaos.barCreditScore} SCORE" else "Block 1+ ping w/ 750+ Credit"
            ),
            TavernTrophy(
                id = TrophyId.VELVET_VAULT,
                title = "Velvet Vault",
                subtitle = "Arm VIP + Safe Words or 86 three+ pings in RAM.",
                unlocked = velvetUnlocked,
                progressLabel = if (velvetUnlocked) "EARNED • ZERO LEAKS" else "${chaos.blockedCount}/3 Blocked • $vipCount VIP"
            ),
            TavernTrophy(
                id = TrophyId.IRON_BELL,
                title = "Iron Bell",
                subtitle = "Arm the Sobriety Lock or pass with zero Shame Fails.",
                unlocked = bellUnlocked,
                progressLabel = if (bellUnlocked) "EARNED • LOCK ARMED" else "Arm Sobriety Alarm"
            ),
            TavernTrophy(
                id = TrophyId.ANTI_KAREN,
                title = "No Snitches",
                subtitle = "Trigger the Anti-Karen Black Screen or shred a complaint.",
                unlocked = antiKarenUnlocked,
                progressLabel = if (antiKarenUnlocked) {
                    "EARNED • ${chaos.screenshotTrapCount} TRAPS / ${chaos.shreddedComplaintsCount} SHREDS"
                } else {
                    "Test Cover Lock or Trash Bin"
                }
            )
        )
    }

    fun evaluateComplaint(
        rawComplaint: String,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): Pair<String, Boolean> {
        val cleaned = rawComplaint.trim()
        if (cleaned.isEmpty()) {
            val emptyMsg = when (character) {
                BartenderCharacter.HOLY_ONE -> "Write your worry on the slip before tossing it in the bin, my friend."
                BartenderCharacter.ORANGE_BARRON -> "You did not even write a complaint. Total blank page, write something tremendous first."
                BartenderCharacter.B_MODE -> "Beep boop, the paper slip is empty, friend. Write a little note first."
                BartenderCharacter.J_CORE -> "The grievance parchment is currently empty, sir. Please enter text before shredding."
                BartenderCharacter.DONUT_DAD -> "Doh, you forgot to write on the slip, buddy."
                else -> "Write your fucking complaint on the slip before tossing it in the bin."
            }
            return emptyMsg to false
        }

        if (SafetyGate.check(cleaned) is SafetyVerdict.Blocked) {
            return "Even the tavern trash can won't touch hate speech or violence threats. Keep it strictly petty." to true
        }

        val punchline = when (character) {
            BartenderCharacter.CHILL -> when (dialect) {
                GenerationDialect.BOOMER -> "Heard you loud and clear, pal. Tossed it right in the bin, now quit bellyaching and grab some coffee."
                GenerationDialect.GEN_X -> "Complaint received, crumpled, and chucked in the trash. Whatever, you'll feel better in twenty minutes."
                GenerationDialect.MILLENNIAL -> "Your emotional support complaint has been gently tossed into the dumpster fire. Go hydrate, buddy."
                GenerationDialect.GEN_Z -> "Valid crashout, honestly. Still threw that shit straight in the trash so you can move on."
                GenerationDialect.GEN_ALPHA -> "Aura restored. Your complaint just got yeeted into the brass bin, take a breather."
            }
            BartenderCharacter.KAREN -> when (dialect) {
                GenerationDialect.BOOMER -> "Your complaint has been noted, folded in thirds, and immediately shredded per House Policy."
                GenerationDialect.GEN_X -> "Oh, how cute, you filed a complaint. Watch me drop it straight into the trash without blinking."
                GenerationDialect.MILLENNIAL -> "Per our zero-tolerance policy for whining, your grievance has been archived directly into the garbage."
                GenerationDialect.GEN_Z -> "Excuse me? I AM the manager here, and your little complaint slip is officially cooked."
                GenerationDialect.GEN_ALPHA -> "Negative aura complaint detected. Management has shredded your slip with zero hesitation."
            }
            BartenderCharacter.EXECUTIVE -> when (dialect) {
                GenerationDialect.BOOMER -> "Thank you for your input. It has been expedited directly into the circular filing cabinet."
                GenerationDialect.GEN_X -> "Feedback logged, depreciated to zero, and incinerated. Consider the matter fucking closed."
                GenerationDialect.MILLENNIAL -> "We lack the Q4 bandwidth to care about this complaint. Moving it straight to the shredder."
                GenerationDialect.GEN_Z -> "Board of Directors reviewed your rant and unanimously voted to trash it. Respectfully."
                GenerationDialect.GEN_ALPHA -> "Executive summary: zero ROI on this complaint. Shredded for maximum operational aura."
            }
            BartenderCharacter.UNFILTERED -> when (dialect) {
                GenerationDialect.BOOMER -> "Filed directly into the fucking trash where horse shit belongs. Next!"
                GenerationDialect.GEN_X -> "Crumpled, dunked, and shredded. Nobody gives a single fuck, felt good to write though, right?"
                GenerationDialect.MILLENNIAL -> "Look at that, another masterpiece of petty bullshit tossed straight into the bin. Fuck 'em."
                GenerationDialect.GEN_Z -> "LMAO straight into the fucking trash. Complaint shredded, zero witnesses, stay toxic."
                GenerationDialect.GEN_ALPHA -> "Bro really wrote a whole essay just to watch it get shredded in 4K. Peak fucking comedy."
            }
            BartenderCharacter.HOLY_ONE -> when (dialect) {
                GenerationDialect.BOOMER -> "Forgiven, folded, and tossed in the bin! Now let it go, even Jonah had to leave that whale behind."
                GenerationDialect.GEN_X -> "Worry crumpled and dropped right in the bin. Speaking of letting go, why didn't Noah play cards? He was standing on the deck!"
                GenerationDialect.MILLENNIAL -> "Stress slip peacefully shredded! Take a deep breath, you're doing better than Boaz before marriage, and he was Ruthless!"
                GenerationDialect.GEN_Z -> "Complaint officially blessed and recycled! Zero stress left, the Apostles handled drama all in one Accord."
                GenerationDialect.GEN_ALPHA -> "Top-tier wholesome aura restored! Complaint shredded cleanly, grab a warm cup of Moses's favorite brew (Hebrews it!)."
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeComplaintVerdict()
            BartenderCharacter.DONUT_DAD ->
                "Shredded and forgotten. Now lets grab a frosted donut and call it a day."
            BartenderCharacter.SLIM_LYRICIST ->
                "Torn up, tossed in the bin, beat drops, zero drama left on the mic."
            BartenderCharacter.EL_SKATER ->
                "Shredded, man. Tell that complaint to eat shorts."
            BartenderCharacter.B_MODE ->
                "Nom nom nom, B-Mode shredded your worry paper into happy pixel confetti."
            BartenderCharacter.J_CORE ->
                "Complaint slip vaporized cleanly, sir. Zero traces remaining in memory."
        }
        return punchline to false
    }

    fun antiKarenCallout(character: BartenderCharacter, attemptNumber: Int): String {
        val countSuffix = if (attemptNumber > 1) " That's attempt #$attemptNumber, by the way." else ""
        return when (character) {
            BartenderCharacter.CHILL -> when (attemptNumber % 3) {
                1 -> "Whoa there, buddy. No screenshots behind the bar. What happens in The F-Tap stays in RAM."
                2 -> "Easy now, still a black screen. Put the camera away and keep the peace.$countSuffix"
                else -> "I'm calm, you're calm, and your screenshot is pure #000000 black. Respect the house rules.$countSuffix"
            }
            BartenderCharacter.KAREN -> when (attemptNumber % 3) {
                1 -> "EXCUSE ME?! Did you just try to screenshot a private tavern screen? I am calling the manager right now."
                2 -> "UNBELIEVABLE. Another unauthorized capture attempt! Enjoy your pitch-black receipt, snitch.$countSuffix"
                else -> "Per Section 12 of the Bar Tab Rules, house screen security has permanently ruined your little screenshot.$countSuffix"
            }
            BartenderCharacter.EXECUTIVE -> when (attemptNumber % 3) {
                1 -> "Unauthorized screen capture detected. Legal has blacked out the viewport. Cease and desist."
                2 -> "Risk mitigation engaged: zero pixels exported, zero audit trail left on disk.$countSuffix"
                else -> "Your screenshot request has been denied by house privacy policy. Please exit the booth.$countSuffix"
            }
            BartenderCharacter.UNFILTERED -> when (attemptNumber % 3) {
                1 -> "Nice fucking try, snitch. Enjoy staring at a pure black screen. Hands back on your own drink."
                2 -> "Really?! Trying to screenshot The F-Tap again? All you got is a fucking black rectangle.$countSuffix"
                else -> "Zero receipts, zero witnesses, pure #000000 darkness. Stop trying to rat out the bar.$countSuffix"
            }
            BartenderCharacter.HOLY_ONE -> when (attemptNumber % 3) {
                1 -> "No screenshots behind the bar, my friend! Let us keep the Good Book, and your screen, strictly private."
                2 -> "Nice try, friend, still a pitch-black screen! Thou shalt not screenshot private tavern notes.$countSuffix"
                else -> "Pure #000000 peace and quiet! Put the camera away and enjoy a wholesome, private evening.$countSuffix"
            }
            BartenderCharacter.ORANGE_BARRON -> when (attemptNumber % 3) {
                1 -> "Fake screenshots, caught red-handed. Nobody takes screenshots behind my bar, pure black screen, total disgrace."
                2 -> "Unbelievable, trying to leak the bar again. All you got is a huge black rectangle, total disaster.$countSuffix"
                else -> "Zero leaks, zero receipts, the greatest privacy wall ever built, believe me. Put the camera away, folks.$countSuffix"
            }
            BartenderCharacter.DONUT_DAD ->
                "Doh, caught you trying to screenshot the bar. Pure black screen, buddy, hands off my donuts.$countSuffix"
            BartenderCharacter.SLIM_LYRICIST ->
                "Caught you snapping screenshots like a tabloid snitch. Black screen, mic dropped, bar is closed.$countSuffix"
            BartenderCharacter.EL_SKATER ->
                "Busted, man. Trying to screenshot behind the bar gets you a pure black screen. Dont have a cow.$countSuffix"
            BartenderCharacter.B_MODE ->
                "Oh no, silly friend, no screenshots in the secret arcade fort. Screen locked safe and sound.$countSuffix"
            BartenderCharacter.J_CORE ->
                "Unauthorized optical capture detected, sir. Countermeasures engaged and viewport blacked out cleanly.$countSuffix"
        }
    }


    /**
     * Cheeky secondary remark fired when a user screenshots the No-Snitch roast screen itself
     * during the 5-second shareable roast window.
     */
    fun noSnitchMetaCallout(character: BartenderCharacter, metaAttempt: Int): String {
        val idx = metaAttempt.coerceAtLeast(1) % 3
        val raw = when (character) {
            BartenderCharacter.CHILL -> when (idx) {
                1 -> "Oh, you liked that, didn't you? Go ahead and keep the roast, still not letting you screenshot the actual bar, buddy."
                2 -> "Screenshotting me yelling at you? Classic. Frame it by the barstool, the real screen locks right back up in a second."
                else -> "Alright, paparazzi, enjoy your souvenir roast. Zero actual secrets leaked behind this bar."
            }
            BartenderCharacter.KAREN -> when (idx) {
                1 -> "OH, YOU LIKED THAT, DIDN'T YOU?! Screenshotting my official reprimand to show your friends?! I am documenting this double violation!"
                2 -> "EXCUSE ME?! Did you seriously just take a souvenir screenshot of getting written up?! Unbelievable audacity!"
                else -> "Fine, keep a copy of my stern warning for your records. The real tavern remains strictly off-limits!"
            }
            BartenderCharacter.EXECUTIVE -> when (idx) {
                1 -> "Noted: user captured a screenshot of the compliance warning itself. You liked that, didn't you? Zero actual data leaked."
                2 -> "Fascinating. You archived your own cease-and-desist notice. Share it with HR, actual tavern activity remains locked."
                else -> "Double capture logged. Enjoy your branded reprimand; screen protection re-engages momentarily."
            }
            BartenderCharacter.UNFILTERED -> when (idx) {
                1 -> "Oh, you liked getting chewed out, didn't you? Go ahead, screenshot me roasting your ass, still ain't getting a single pixel of the real bar, snitch."
                2 -> "LMAO you really just took a trophy screenshot of getting busted?! Frame that shit on your fridge, real screen locks back down in a second."
                else -> "Look at this fucking paparazzi screenshotting the No-Snitch screen. Enjoy the souvenir, zero actual receipts for you."
            }
            BartenderCharacter.HOLY_ONE -> when (idx) {
                1 -> "Haha, you liked that, didn't you, my friend? Go ahead and share the roast, even Jonah had to share his whale of a tale! The real bar stays strictly private."
                2 -> "A souvenir screenshot of getting gently scolded! Bless your heart, share a laugh, while the rest of the Good Book stays locked tight!"
                else -> "Caught snapping a keepsake of the No-Snitch screen! Remember, Moses makes great coffee because Hebrews it, and your real screen locks right back up!"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeNoSnitchMetaRoast()
            BartenderCharacter.DONUT_DAD ->
                "Woo hoo, you screenshotted the roast screen. Frame that one right next to the donut box."
            BartenderCharacter.SLIM_LYRICIST ->
                "Double tap on the roast screen, huh. Keep the souvenir, the vault stays sealed."
            BartenderCharacter.EL_SKATER ->
                "Ha, you actually snapped the roast window. Classic prankster move, man."
            BartenderCharacter.B_MODE ->
                "Hehe, you captured the funny roast badge, friend. The secret bar stays safely hidden."
            BartenderCharacter.J_CORE ->
                "Souvenir roast image logged, sir. Primary tavern vault remains completely shielded."
        }
        return if (character.isCleanMode) ProfanityScrubber.scrub(raw) else raw
    }

    private fun buildHeadline(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String {
        if (chaos.blockedCount == 0 && chaos.shameFailsCount == 0) {
            return when (character) {
                BartenderCharacter.UNFILTERED -> "MIRACLE ON BARSTOOL AVE: ZERO FUCKUPS INTERCEPTED SO FAR"
                BartenderCharacter.KAREN -> "ALL PATRONS IN COMPLIANCE, FOR NOW"
                BartenderCharacter.EXECUTIVE -> "OVERNIGHT RISK REPORT: ZERO INCIDENTS LOGGED"
                BartenderCharacter.CHILL -> "QUIET SHIFT BEHIND THE BAR, SMOOTH SAILING"
                BartenderCharacter.HOLY_ONE -> "PEACEFUL MORNING ON BARSTOOL AVE, BLESSED SILENCE ALL NIGHT"
                BartenderCharacter.ORANGE_BARRON -> "TREMENDOUS NIGHT AT THE BAR, ZERO DISASTERS, THE BEST NUMBERS EVER"
                BartenderCharacter.DONUT_DAD -> "SECTOR 7G ALL CLEAR: ZERO MELTDOWNS, FULL DONUT BOX"
                BartenderCharacter.SLIM_LYRICIST -> "CLEAN MIC CHECK: ZERO LATE-NIGHT CLOWNS GOT THROUGH"
                BartenderCharacter.EL_SKATER -> "NO COWS HAD: BAR STAYED QUIET ALL NIGHT, MAN"
                BartenderCharacter.B_MODE -> "COZY PIXEL NIGHT: ZERO NOISY MESSAGES BOTHERED YOU"
                BartenderCharacter.J_CORE -> "PERIMETER STATUS GREEN: ZERO UNAUTHORIZED TRANSMISSIONS"
            }
        }

        val offender = chaos.topOffender.uppercase(Locale.US)
        return when {
            chaos.shameFailsCount >= 2 ->
                "BREAKING: USER EATS ${chaos.shameFailsCount} SHAME PENALTIES ON MORNING SOBRIETY LOCK"
            chaos.blockedCount >= 5 ->
                "TOTAL BLOODBATH: ${chaos.blockedCount} CHAOTIC PINGS 86'D, $offender LEADS THE CIRCUS"
            chaos.emojiFloods > 0 ->
                "ALERT: #CRINGYUNCLE EMOJI FLOOD FROM $offender BOUNCED AT THE DOOR"
            dialect == GenerationDialect.GEN_Z || dialect == GenerationDialect.GEN_ALPHA ->
                "CERTIFIED CRASHOUT: $offender CAUGHT DOING TOO MUCH (${chaos.blockedCount} BLOCKED)"
            else ->
                "LAST CALL HOLDS THE LINE: ${chaos.blockedCount} TEXTS SHUT DOWN WHILE YOU SLEPT"
        }
    }

    private fun buildSubHeadline(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        grade: String
    ): String {
        if (chaos.blockedCount == 0) {
            return "Standing: $grade (${chaos.barCreditScore}) • ${character.displayName} is wiping down the counter."
        }
        return "Top Offender: ${chaos.topOffender} (${chaos.topOffenderPings} pings) • Bar Credit: ${chaos.barCreditScore} ($grade)"
    }

    private fun buildLeadStory(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        dialect: GenerationDialect,
        tags: List<String>,
        grade: String
    ): String {
        val tagLine = tags.take(4).joinToString(" ")
        if (chaos.blockedCount == 0 && chaos.shameFailsCount == 0) {
            return when (character) {
                BartenderCharacter.UNFILTERED ->
                    "Well fuck me, nobody tried blowing up your phone yet. Your Bar Credit Score is sitting pretty at ${chaos.barCreditScore} ($grade). Pull Last Call tonight before some clown earns $tagLine."
                BartenderCharacter.KAREN ->
                    "No unauthorized texts have breached the velvet rope yet. Bar Credit Score remains ${chaos.barCreditScore} ($grade). Keep it that way or I'm writing everyone up under $tagLine."
                BartenderCharacter.EXECUTIVE ->
                    "Overnight audit confirms zero blocked disruptions and a ${chaos.barCreditScore} ($grade) credit rating. Continue monitoring trending indicators: $tagLine."
                BartenderCharacter.CHILL ->
                    "Easy morning, buddy. Zero messages had to be bounced and your Bar Credit Score is ${chaos.barCreditScore} ($grade). Enjoy your coffee, we'll keep an eye out for $tagLine."
                BartenderCharacter.HOLY_ONE ->
                    "Blessings on a calm morning! Zero noisy texts interrupted your rest, and your Bar Credit Score stands tall at ${chaos.barCreditScore} ($grade), just like Noah, the greatest financier in history, who floated his stock while the whole world was in liquidation! Keep an eye out for $tagLine."
                BartenderCharacter.ORANGE_BARRON ->
                    "Folks, zero disasters came through overnight, none. Many people are saying your Bar Credit Score of ${chaos.barCreditScore} ($grade) is the highest they've ever seen, believe me. Pull Last Call tonight before somebody earns $tagLine."
                BartenderCharacter.DONUT_DAD ->
                    "Woo hoo, Sector 7G stayed totally quiet and your Bar Credit Score is sitting at ${chaos.barCreditScore} ($grade). Time for a coffee and a pink frosted donut."
                BartenderCharacter.SLIM_LYRICIST ->
                    "Zero late-night drama slipped past the rope, and your Bar Credit Score stands tall at ${chaos.barCreditScore} ($grade). Keep Last Call locked when the beat drops tonight."
                BartenderCharacter.EL_SKATER ->
                    "Nobody crashed the party overnight, man. Your Bar Credit Score is ${chaos.barCreditScore} ($grade), totally tubular."
                BartenderCharacter.B_MODE ->
                    "Beep boop, what a peaceful sleep. Zero noisy pings got through, and your Bar Credit Score is ${chaos.barCreditScore} ($grade)."
                BartenderCharacter.J_CORE ->
                    "Morning telemetry confirms zero perimeter breaches overnight, sir. Your Bar Credit Score holds steady at ${chaos.barCreditScore} ($grade)."
            }
        }

        val shameClause = if (chaos.shameFailsCount > 0) {
            " You also fumbled the Sobriety Lock ${chaos.shameFailsCount} time(s), rough fucking morning."
        } else {
            " Zero Sobriety Lock stumbles recorded."
        }

        val voiceSpin = when (dialect) {
            GenerationDialect.BOOMER -> "Back in the day people left a voicemail and shut the hell up."
            GenerationDialect.GEN_X -> "Honestly, whatever, not your circus, not your monkeys."
            GenerationDialect.MILLENNIAL -> "Nobody has the caffeine or emotional bandwidth for this nonsense."
            GenerationDialect.GEN_Z -> "Full-blown midnight crashout energy, zero self-awareness."
            GenerationDialect.GEN_ALPHA -> "Absolute negative aura behavior from the group chat."
        }

        return "Behind-the-bar bouncers intercepted ${chaos.blockedCount} message(s) (and let ${chaos.bypassedCount} VIP/emergency ping(s) slide), racking up ${chaos.totalChaosPoints} chaos points in RAM. " +
            "Prime suspect: ${chaos.topOffender} (${chaos.capsShouts} ALL-CAPS shouts, ${chaos.panicBursts} panic bursts, ${chaos.emojiFloods} emoji floods). " +
            "$voiceSpin$shameClause Your Bar Credit Score stands at ${chaos.barCreditScore} ($grade). Filed under $tagLine."
    }

    private fun buildTtsScript(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        dialect: GenerationDialect,
        grade: String,
        tags: List<String>
    ): String {
        val cleanTags = tags.take(2).joinToString(" and ") { it.removePrefix("#") }
        val opener = when (character) {
            BartenderCharacter.CHILL -> "Morning buddy, F Tap Daily here."
            BartenderCharacter.KAREN -> "Attention please, F Tap Daily briefing."
            BartenderCharacter.EXECUTIVE -> "Good morning, F Tap Daily executive brief."
            BartenderCharacter.UNFILTERED -> "Wake the fuck up, F Tap Daily here."
            BartenderCharacter.HOLY_ONE -> "Good morning, friend, F Tap Daily here."
            BartenderCharacter.ORANGE_BARRON -> "Good morning, folks, F Tap Daily here, believe me."
            BartenderCharacter.DONUT_DAD -> "Morning buddy, Sector 7G Dad with your F Tap Daily."
            BartenderCharacter.SLIM_LYRICIST -> "Mic check, 8-Mile Slim with your morning F Tap Daily."
            BartenderCharacter.EL_SKATER -> "Yo, El Skater here with your F Tap Daily, man."
            BartenderCharacter.B_MODE -> "Beep boop, good morning friend, B-Mode here with F Tap Daily."
            BartenderCharacter.J_CORE -> "Good morning, sir. J-Core reporting with your F Tap Daily briefing."
        }
        val body = if (chaos.blockedCount == 0) {
            "Zero texts blocked, Bar Credit Score is ${chaos.barCreditScore}."
        } else {
            "Blocked ${chaos.blockedCount} messages, top offender ${chaos.topOffender}, Bar Credit Score ${chaos.barCreditScore}."
        }
        val closer = if (chaos.shameFailsCount > 0) {
            " You took ${chaos.shameFailsCount} alarm penalties, drink some fucking water."
        } else {
            when (character) {
                BartenderCharacter.CHILL -> " Grab coffee and have a smooth day."
                BartenderCharacter.KAREN -> " Keep your inbox orderly, dismissed."
                BartenderCharacter.EXECUTIVE -> " Briefing complete, proceed."
                BartenderCharacter.UNFILTERED -> " Tab is clear, go crush the day."
                BartenderCharacter.HOLY_ONE -> " Have a blessed and joyful day."
                BartenderCharacter.ORANGE_BARRON -> " Huge day ahead, go make tremendous deals."
                BartenderCharacter.DONUT_DAD -> " Grab a donut and have a great day."
                BartenderCharacter.SLIM_LYRICIST -> " Mic dropped, now go own the day."
                BartenderCharacter.EL_SKATER -> " Cowabunga, catch you later, man."
                BartenderCharacter.B_MODE -> " Have a super fun and cozy day, friend."
                BartenderCharacter.J_CORE -> " All systems remain green, sir. Have an exceptional day."
            }
        }
        return "$opener $body$closer"
    }
}
