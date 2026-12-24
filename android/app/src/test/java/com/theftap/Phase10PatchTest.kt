package com.theftap

import com.theftap.engine.AiSwitchboardCore
import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.engine.ReplyCombinerCore
import com.theftap.model.BartenderCharacter
import com.theftap.model.ChaosSnapshot
import com.theftap.model.GenerationDialect
import com.theftap.model.SlangOtaPack
import org.junit.Assert.*
import org.junit.Test

class Phase10PatchTest {

    @Test
    fun combinatorialEngine_exceeds5000UniqueCombinations() {
        val combos = ReplyCombinerCore.estimatedUniqueCombinations(SlangOtaPack())
        assertTrue("Expected >= 5,000 combinations, got $combos", combos >= 5_000L)
    }

    @Test
    fun dailyTtsScript_omitsInternalDialectAndDiskDebugJargon() {
        val edition = DailyBroadsheetEngine.buildEdition(
            chaos = ChaosSnapshot(),
            character = BartenderCharacter.UNFILTERED,
            dialect = GenerationDialect.GEN_X,
            slangPack = SlangOtaPack(),
            vipCount = 0,
            safeWordCount = 2,
            alarmEnabled = false
        )
        assertFalse("TTS should not announce internal dialect setting", edition.ttsBriefingScript.contains("Dialect set to"))
        assertFalse("TTS should not announce disk debug phrase", edition.ttsBriefingScript.contains("Zero evidence saved to disk"))
        assertTrue(edition.ttsBriefingScript.length > 40)
    }

    @Test
    fun byoAiSandbox_stripsScriptsCodeFencesAndHtmlTags() {
        val dirty = "Bar's closed. <script>alert(1)</script> ```sh\nrm -rf /\n``` <b>Go home.</b>"
        val clean = AiSwitchboardCore.sanitizeAiReplySandbox(dirty)
        assertFalse(clean.contains("<script>"))
        assertFalse(clean.contains("```"))
        assertFalse(clean.contains("<b>"))
        assertTrue(clean.contains("Bar's closed."))
        assertTrue(clean.contains("Go home."))
    }

    @Test
    fun systemUiBlockedScreenshotNotification_detectedAccuratelyWithoutFalsePositives() {
        assertTrue(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Couldn't save screenshot",
                body = "Taking screenshots isn't allowed by the app or your organization."
            )
        )
        assertTrue(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Can't take screenshot due to security policy",
                body = ""
            )
        )
        assertFalse(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.whatsapp",
                title = "Dave",
                body = "Couldn't save screenshot lol"
            )
        )
        assertFalse(
            BlackoutRules.isSystemScreenshotBlockedNotification(
                packageName = "com.android.systemui",
                title = "Screenshot saved",
                body = "Tap to view your screenshot"
            )
        )
    }

    @Test
    fun screenshotTrapFlash_debouncesDuplicateSignalsInside5Seconds() {
        ChaosScorer.wipeTab()
        val before = ChaosScorer.trapFlashNonce.value
        assertTrue(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 10_000L))
        assertFalse(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 11_000L))
        assertEquals(before + 1, ChaosScorer.trapFlashNonce.value)
        assertTrue(ChaosScorer.triggerScreenshotTrapFlash(nowMs = 16_000L))
        assertEquals(before + 2, ChaosScorer.trapFlashNonce.value)
        ChaosScorer.wipeTab()
    }
}
