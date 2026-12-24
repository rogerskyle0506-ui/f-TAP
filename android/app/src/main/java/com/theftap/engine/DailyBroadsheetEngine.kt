package com.theftap.engine

import com.theftap.model.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * PHASE 5: THE F-TAP DAILY BROADSHEET, HERALDIC TROPHY CASE, COMPLAINT BIN & ANTI-KAREN ENGINE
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
        return DailyEdition(
            editionCode = "VOL. V • NO. $editionNum • ${dialect.label.uppercase(Locale.US)} PRINT",
            dateLine = "$dateText • TOTAL LOCKDOWN • ZERO SCREENSHOTS",
            bannerHeadline = headline,
            subHeadline = subHeadline,
            leadStory = leadStory,
            creditGrade = grade,
            creditVerdict = verdict,
            frontPageTags = tags,
            ttsBriefingScript = ttsScript,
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
            return "Write your fucking complaint on the slip before tossing it in the bin." to false
        }

        if (SafetyGate.check(cleaned) is SafetyVerdict.Blocked) {
            return "Even the tavern trash can won't touch hate speech or violence threats. Keep it strictly petty." to true
        }

        val punchline = when (character) {
            BartenderCharacter.CHILL -> when (dialect) {
                GenerationDialect.BOOMER -> "Heard you loud and clear, pal. Tossed it right in the bin—now quit bellyaching and grab some coffee."
                GenerationDialect.GEN_X -> "Complaint received, crumpled, and chucked in the trash. Whatever—you'll feel better in twenty minutes."
                GenerationDialect.MILLENNIAL -> "Your emotional support complaint has been gently tossed into the dumpster fire. Go hydrate, buddy."
                GenerationDialect.GEN_Z -> "Valid crashout, honestly. Still threw that shit straight in the trash so you can move on."
                GenerationDialect.GEN_ALPHA -> "Aura restored. Your complaint just got yeeted into the brass bin—take a breather."
            }
            BartenderCharacter.KAREN -> when (dialect) {
                GenerationDialect.BOOMER -> "Your complaint has been noted, folded in thirds, and immediately shredded per House Policy."
                GenerationDialect.GEN_X -> "Oh, how cute—you filed a complaint. Watch me drop it straight into the trash without blinking."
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
                GenerationDialect.GEN_X -> "Crumpled, dunked, and shredded. Nobody gives a single fuck—felt good to write though, right?"
                GenerationDialect.MILLENNIAL -> "Look at that—another masterpiece of petty bullshit tossed straight into the bin. Fuck 'em."
                GenerationDialect.GEN_Z -> "LMAO straight into the fucking trash. Complaint shredded, zero witnesses, stay toxic."
                GenerationDialect.GEN_ALPHA -> "Bro really wrote a whole essay just to watch it get shredded in 4K. Peak fucking comedy."
            }
        }
        return punchline to false
    }

    fun antiKarenCallout(character: BartenderCharacter, attemptNumber: Int): String {
        val countSuffix = if (attemptNumber > 1) " That's attempt #$attemptNumber, by the way." else ""
        return when (character) {
            BartenderCharacter.CHILL -> when (attemptNumber % 3) {
                1 -> "Whoa there, buddy. No screenshots behind the bar. What happens in The F-Tap stays in RAM."
                2 -> "Easy now—still a black screen. Put the camera away and keep the peace.$countSuffix"
                else -> "I'm calm, you're calm, and your screenshot is pure #000000 black. Respect the house rules.$countSuffix"
            }
            BartenderCharacter.KAREN -> when (attemptNumber % 3) {
                1 -> "EXCUSE ME?! Did you just try to screenshot a private tavern screen? I am calling the manager right now."
                2 -> "UNBELIEVABLE. Another unauthorized capture attempt! Enjoy your pitch-black receipt, snitch.$countSuffix"
                else -> "Per Section 12 of the Bar Tab Rules, FLAG_SECURE has permanently ruined your little screenshot.$countSuffix"
            }
            BartenderCharacter.EXECUTIVE -> when (attemptNumber % 3) {
                1 -> "Unauthorized screen capture detected. Legal has blacked out the viewport. Cease and desist."
                2 -> "Risk mitigation engaged: zero pixels exported, zero audit trail left on disk.$countSuffix"
                else -> "Your screenshot request has been denied by FLAG_SECURE compliance. Please exit the booth.$countSuffix"
            }
            BartenderCharacter.UNFILTERED -> when (attemptNumber % 3) {
                1 -> "Nice fucking try, snitch. Enjoy staring at a pure black screen. Hands back on your own drink."
                2 -> "Really?! Trying to screenshot The F-Tap again? All you got is a fucking black rectangle.$countSuffix"
                else -> "Zero receipts, zero witnesses, pure #000000 darkness. Stop trying to rat out the bar.$countSuffix"
            }
        }
    }

    private fun buildHeadline(
        chaos: ChaosSnapshot,
        character: BartenderCharacter,
        dialect: GenerationDialect
    ): String {
        if (chaos.blockedCount == 0 && chaos.shameFailsCount == 0) {
            return when (character) {
                BartenderCharacter.UNFILTERED -> "MIRACLE ON BARSTOOL AVE: ZERO FUCKUPS INTERCEPTED SO FAR"
                BartenderCharacter.KAREN -> "ALL PATRONS IN COMPLIANCE — FOR NOW"
                BartenderCharacter.EXECUTIVE -> "OVERNIGHT RISK REPORT: ZERO INCIDENTS LOGGED"
                BartenderCharacter.CHILL -> "QUIET SHIFT BEHIND THE BAR — SMOOTH SAILING"
            }
        }

        val offender = chaos.topOffender.uppercase(Locale.US)
        return when {
            chaos.shameFailsCount >= 2 ->
                "BREAKING: USER EATS ${chaos.shameFailsCount} SHAME PENALTIES ON MORNING SOBRIETY LOCK"
            chaos.blockedCount >= 5 ->
                "TOTAL BLOODBATH: ${chaos.blockedCount} CHAOTIC PINGS 86'D — $offender LEADS THE CIRCUS"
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
                    "Volatile RAM telemetry confirms zero blocked disruptions and a ${chaos.barCreditScore} ($grade) credit rating. Continue monitoring trending liability indicators: $tagLine."
                BartenderCharacter.CHILL ->
                    "Easy morning, buddy. Zero messages had to be bounced and your Bar Credit Score is ${chaos.barCreditScore} ($grade). Enjoy your coffee—we'll keep an eye out for $tagLine."
            }
        }

        val shameClause = if (chaos.shameFailsCount > 0) {
            " You also fumbled the Sobriety Lock ${chaos.shameFailsCount} time(s)—rough fucking morning."
        } else {
            " Zero Sobriety Lock stumbles recorded."
        }

        val voiceSpin = when (dialect) {
            GenerationDialect.BOOMER -> "Back in the day people left a voicemail and shut the hell up."
            GenerationDialect.GEN_X -> "Honestly, whatever—not your circus, not your monkeys."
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
            BartenderCharacter.CHILL -> "Morning buddy, your Chill Bartender here with The F-Tap Daily."
            BartenderCharacter.KAREN -> "Attention please. This is The Karen with your mandatory F-Tap Daily briefing."
            BartenderCharacter.EXECUTIVE -> "Good morning. Executive briefing from The F-Tap Daily."
            BartenderCharacter.UNFILTERED -> "Wake the fuck up, it's The F-Tap Daily morning roast."
        }
        val body = if (chaos.blockedCount == 0) {
            "All quiet behind the bar—zero chaotic texts blocked so far. Your Bar Credit Score is ${chaos.barCreditScore}, grade $grade."
        } else {
            "While The Cover held the door, we eighty-sixed ${chaos.blockedCount} messages, led by ${chaos.topOffender} with ${chaos.topOffenderPings} pings. " +
                "Chaos meter hit ${chaos.chaosMeter} percent, tagged $cleanTags. Your Bar Credit Score is ${chaos.barCreditScore}, grade $grade."
        }
        val closer = if (chaos.shameFailsCount > 0) {
            " Oh, and you ate ${chaos.shameFailsCount} Shame Mode penalties on the alarm. Drink some fucking water."
        } else {
            when (character) {
                BartenderCharacter.CHILL -> " Grab a coffee and have a smooth day, buddy."
                BartenderCharacter.KAREN -> " Keep your inbox orderly today. Dismissed."
                BartenderCharacter.EXECUTIVE -> " Briefing complete. Proceed with your schedule."
                BartenderCharacter.UNFILTERED -> " Bar's clean, tab's clear. Now go crush the day."
            }
        }
        return "$opener $body$closer"
    }
}
