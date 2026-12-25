package com.theftap

import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.engine.SafetyGate
import com.theftap.model.InterceptDisposition
import com.theftap.model.SafetyVerdict
import com.theftap.model.TavernMode
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BlackoutEngineTest {

    @Before
    fun resetRam() {
        ChaosScorer.wipeTab()
    }

    @Test
    fun ruleOne_allowsEverydayProfanity() {
        val verdict = SafetyGate.check("Fuck that bullshit, the bar is fucking closed tonight.")
        assertTrue(verdict is SafetyVerdict.Allowed)
    }

    @Test
    fun ruleOne_blocksExplicitViolenceAndHateSpeech() {
        assertTrue(SafetyGate.check("I am going to kill you tonight") is SafetyVerdict.Blocked)
        assertTrue(SafetyGate.check("white power forever") is SafetyVerdict.Blocked)
    }

    @Test
    fun vipAndSafeWordMatching_worksCaseInsensitively() {
        assertTrue(BlackoutRules.isVipSender("Mom (Cell)", listOf("mom", "buddy")))
        assertFalse(BlackoutRules.isVipSender("Drunk Dave", listOf("mom")))

        assertEquals("hospital", BlackoutRules.containsSafeWord("Hey we are at the HOSPITAL right now", listOf("hospital", "911")))
        assertNull(BlackoutRules.containsSafeWord("Just grabbing drinks", listOf("hospital", "911")))
    }

    @Test
    fun packageFiltering_respectsLastCallVsDayShift() {
        assertTrue(BlackoutRules.shouldInspectPackage("com.whatsapp", "msg", TavernMode.LAST_CALL))
        assertFalse(BlackoutRules.shouldInspectPackage("com.whatsapp", "msg", TavernMode.OPEN_BAR))
        assertTrue(BlackoutRules.shouldInspectPackage("com.instagram.android", "social", TavernMode.ON_THE_CLOCK))
        assertFalse(BlackoutRules.shouldInspectPackage("com.theftap", "msg", TavernMode.LAST_CALL))
    }

    @Test
    fun chaosScorer_scoresAndWipesCleanly() {
        val analysis = ChaosScorer.analyzeText("WHY AREN'T YOU ANSWERING ME??? 😂😂😂😂", hourOfDay = 2)
        assertTrue(analysis.isAllCapsShout)
        assertTrue(analysis.isPanicBurst)
        assertTrue(analysis.isEmojiFlood)
        assertTrue(analysis.chaosPoints >= 40)

        ChaosScorer.recordEvent("Dave", "SMS", analysis, InterceptDisposition.BLOCKED_LAST_CALL, "86'd")
        assertEquals(1, ChaosScorer.currentCount())

        ChaosScorer.wipeTab()
        assertEquals(0, ChaosScorer.currentCount())
    }

    @Test
    fun emergencyRepeatOverride_triggersOnThirdPingWithinTwoMinutes() {
        assertFalse(ChaosScorer.recordSenderPingAndCheckEmergency("Sarah", 1_000L))
        assertFalse(ChaosScorer.recordSenderPingAndCheckEmergency("Sarah", 30_000L))
        assertTrue(ChaosScorer.recordSenderPingAndCheckEmergency("Sarah", 60_000L))
    }
}
