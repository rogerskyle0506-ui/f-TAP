package com.theftap

import com.theftap.engine.AlarmTimeCalculator
import com.theftap.engine.ChaosScorer
import com.theftap.engine.SafetyGate
import com.theftap.engine.SobrietyEngine
import com.theftap.model.BartenderCharacter
import com.theftap.model.SafetyVerdict
import com.theftap.model.SobrietyDifficulty
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.random.Random

class Phase3AlarmAndSobrietyTest {

    @Before
    fun resetRam() {
        ChaosScorer.wipeTab()
    }

    @Test
    fun reverseMath_generatesNonPalindromeAndValidatesReversedDigits() {
        val puzzle = SobrietyEngine.generateReverseMath(SobrietyDifficulty.STANDARD, Random(42))
        assertNotEquals(puzzle.rawAnswer.toString(), puzzle.expectedReversed)
        assertTrue(SobrietyEngine.isReverseMathCorrect(puzzle, puzzle.expectedReversed))
        assertFalse(SobrietyEngine.isReverseMathCorrect(puzzle, puzzle.rawAnswer.toString()))
    }

    @Test
    fun reactionAndBalanceChecks_enforceDifficultyThresholds() {
        assertTrue(SobrietyEngine.isReactionPassing(420L, SobrietyDifficulty.STANDARD))
        assertFalse(SobrietyEngine.isReactionPassing(1200L, SobrietyDifficulty.STANDARD))
        assertFalse(SobrietyEngine.isReactionPassing(750L, SobrietyDifficulty.BRUTAL))

        assertTrue(SobrietyEngine.isDeviceLevel(0.5f, -0.8f))
        assertFalse(SobrietyEngine.isDeviceLevel(5.2f, 0.1f))
    }

    @Test
    fun shameMode_escalatesCooldownAndPassesRuleOne() {
        val p1 = SobrietyEngine.computeShamePenalty(1, BartenderCharacter.UNFILTERED, shameModeEnabled = true)
        val p2 = SobrietyEngine.computeShamePenalty(2, BartenderCharacter.UNFILTERED, shameModeEnabled = true)
        val pOff = SobrietyEngine.computeShamePenalty(2, BartenderCharacter.CHILL, shameModeEnabled = false)

        assertTrue(p2.cooldownSeconds > p1.cooldownSeconds)
        assertEquals(3, pOff.cooldownSeconds)
        assertTrue(SafetyGate.check(p1.roast) is SafetyVerdict.Allowed)
        assertTrue(SafetyGate.check(p2.roast) is SafetyVerdict.Allowed)
    }

    @Test
    fun alarmCalculator_rollsOverToNextDayWhenTimeAlreadyPassed() {
        val tz = TimeZone.getTimeZone("UTC")
        val now = Calendar.getInstance(tz).apply {
            set(2026, Calendar.DECEMBER, 23, 10, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val next8Am = AlarmTimeCalculator.computeNextTriggerMillis(8, 0, now, tz)
        val targetCal = Calendar.getInstance(tz).apply { timeInMillis = next8Am }
        assertEquals(24, targetCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(8, targetCal.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun chaosScorer_recordsShameFailsInRamAndWipesCleanly() {
        ChaosScorer.recordSobrietyOutcome(shameFails = 2, reactionMs = 510L)
        assertEquals(2, ChaosScorer.snapshot.value.shameFailsCount)
        assertEquals(510L, ChaosScorer.snapshot.value.lastSobrietyReactionMs)

        ChaosScorer.wipeTab()
        assertEquals(0, ChaosScorer.snapshot.value.shameFailsCount)
        assertNull(ChaosScorer.snapshot.value.lastSobrietyReactionMs)
    }
}
