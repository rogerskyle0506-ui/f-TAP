package com.theftap

import com.theftap.engine.AiSwitchboardCore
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
}
