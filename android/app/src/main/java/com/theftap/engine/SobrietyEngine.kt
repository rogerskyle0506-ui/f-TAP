package com.theftap.engine

import com.theftap.model.BartenderCharacter
import com.theftap.model.SobrietyDifficulty
import kotlin.math.abs
import kotlin.random.Random

/**
 * SOBRIETY LOCK & SHAME MODE ENGINE
 * Pure Kotlin logic—fully unit-tested in CI.
 * Rule #1: Natural profanity stays wide open in Shame Mode roasts.
 */
object SobrietyEngine {

    data class ReverseMathPuzzle(
        val expression: String,
        val rawAnswer: Int,
        val expectedReversed: String
    )

    data class ShamePenalty(
        val failNumber: Int,
        val cooldownSeconds: Int,
        val roast: String
    )

    fun generateReverseMath(
        difficulty: SobrietyDifficulty,
        rng: Random = Random.Default
    ): ReverseMathPuzzle {
        val (expr, answer) = when (difficulty) {
            SobrietyDifficulty.STANDARD -> {
                // Always yields a non-palindromic 2-digit answer (12..98) so reversing actually matters
                var a: Int
                var b: Int
                var ans: Int
                do {
                    a = rng.nextInt(12, 55)
                    b = rng.nextInt(11, 44)
                    ans = a + b
                } while (ans.toString() == ans.toString().reversed())
                "$a + $b" to ans
            }
            SobrietyDifficulty.BRUTAL -> {
                var a: Int
                var b: Int
                var c: Int
                var ans: Int
                do {
                    a = rng.nextInt(6, 15)
                    b = rng.nextInt(5, 12)
                    c = rng.nextInt(4, 19)
                    ans = (a * b) + c
                } while (ans < 20 || ans.toString() == ans.toString().reversed())
                "($a × $b) + $c" to ans
            }
        }

        return ReverseMathPuzzle(
            expression = expr,
            rawAnswer = answer,
            expectedReversed = answer.toString().reversed()
        )
    }

    fun isReverseMathCorrect(puzzle: ReverseMathPuzzle, userInput: String): Boolean {
        val cleaned = userInput.trim()
        return cleaned.isNotEmpty() && cleaned == puzzle.expectedReversed
    }

    fun isReactionPassing(reactionMs: Long, difficulty: SobrietyDifficulty): Boolean {
        return reactionMs in 100L..difficulty.reactionLimitMs
    }

    /**
     * Checks if accelerometer tilt (x, y in m/s^2) is reasonably level within tavern balance tolerance.
     */
    fun isDeviceLevel(accelX: Float, accelY: Float, maxTilt: Float = 2.8f): Boolean {
        return abs(accelX) <= maxTilt && abs(accelY) <= maxTilt
    }

    /**
     * Computes Shame Mode cooldown penalty & escalating bartender roast on a failed sobriety step.
     */
    fun computeShamePenalty(
        failCount: Int,
        character: BartenderCharacter,
        shameModeEnabled: Boolean
    ): ShamePenalty {
        val safeFail = failCount.coerceAtLeast(1)
        val cooldown = if (!shameModeEnabled) {
            3
        } else {
            when (safeFail) {
                1 -> 10
                2 -> 15
                3 -> 20
                else -> 25
            }
        }

        val roast = when (character) {
            BartenderCharacter.CHILL -> when (safeFail) {
                1 -> "Oof, rough morning, pal. Take $cooldown seconds, drink some water, and try that shit again."
                2 -> "Still foggy, huh? Easy does it—sit with the alarm for $cooldown seconds and wake your brain up."
                else -> "Alright buddy, you're clearly still half-asleep. $cooldown more seconds on the clock—breathe and focus."
            }
            BartenderCharacter.KAREN -> when (safeFail) {
                1 -> "EXCUSE ME? That answer was completely wrong. I am issuing a $cooldown-second Shame Penalty immediately."
                2 -> "Unacceptable! Two failed sobriety checks in a row? Enjoy $cooldown seconds of reflection."
                else -> "I am documenting this whole fucking disaster in your permanent file. Wait $cooldown seconds and do it right!"
            }
            BartenderCharacter.EXECUTIVE -> when (safeFail) {
                1 -> "Cognitive audit failed. Initiating mandatory $cooldown-second Shame Mode lockout."
                2 -> "Strike two. Your morning performance metrics are absolute dogshit. Standby for $cooldown seconds."
                else -> "Critical operational failure detected. Re-run sobriety compliance after $cooldown seconds."
            }
            BartenderCharacter.UNFILTERED -> when (safeFail) {
                1 -> "Holy fuck, you blew that one badly. Sit in Shame Mode for $cooldown seconds and try again, genius."
                2 -> "Strike two?! Your brain is still marinating in last night's bad decisions. $cooldown-second penalty."
                else -> "Absolute fucking trainwreck. The alarm stays loud for $cooldown more seconds until you prove you're awake."
            }
            BartenderCharacter.HOLY_ONE -> when (safeFail) {
                1 -> "Oops! Close, my friend—take $cooldown seconds to wake up. By the way, how does Moses make coffee? Hebrews it!"
                2 -> "Second miss! Patience is a virtue—give it $cooldown seconds. Even Noah waited 40 days for the rain to stop!"
                else -> "Still sleepy! Take $cooldown seconds and try again—remember, the Apostles got through tough mornings all in one Accord!"
            }
            BartenderCharacter.ORANGE_BARRON ->
                OrangeBarronSpeechEngine.composeShameRoast(cooldown)
            BartenderCharacter.DONUT_DAD ->
                "Doh, missed that one, buddy. Wait $cooldown seconds, dream of donuts, and try again."
            BartenderCharacter.SLIM_LYRICIST ->
                "Choked on the mic, genius. Sit through $cooldown seconds of Shame Mode and come back sharp."
            BartenderCharacter.EL_SKATER ->
                "Wipeout, man. Wait $cooldown seconds and land the trick clean next time."
            BartenderCharacter.B_MODE ->
                "Oopsie, sleepy fingers. Wait $cooldown cozy seconds and give it another try, friend."
            BartenderCharacter.J_CORE ->
                "Calibration check incomplete, sir. Standing by for $cooldown seconds before next cognitive retry."
        }

        return ShamePenalty(
            failNumber = safeFail,
            cooldownSeconds = cooldown,
            roast = roast
        )
    }
}
