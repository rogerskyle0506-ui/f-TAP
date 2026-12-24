package com.theftap

import com.theftap.engine.ChaosScorer
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.engine.SafetyGate
import com.theftap.model.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class Phase5DailyAndComplaintTest {

    @Before
    fun resetRam() {
        ChaosScorer.wipeTab()
    }

    @Test
    fun dailyBroadsheet_buildsAcrossAllCharactersAndDialectsWithCringyUncleTag() {
        val chaos = ChaosSnapshot(
            blockedCount = 4,
            bypassedCount = 1,
            totalChaosPoints = 64,
            chaosMeter = 64,
            barCreditScore = 742,
            capsShouts = 2,
            panicBursts = 1,
            emojiFloods = 1,
            topOffender = "Uncle Gary",
            topOffenderPings = 4,
            activeTags = listOf("#allcaps", "#2amchaos")
        )
        val slang = SlangOtaPack()

        for (c in BartenderCharacter.entries) {
            for (d in GenerationDialect.entries) {
                val edition = DailyBroadsheetEngine.buildEdition(
                    chaos = chaos,
                    character = c,
                    dialect = d,
                    slangPack = slang,
                    vipCount = 1,
                    safeWordCount = 3,
                    alarmEnabled = true
                )
                assertTrue("Headline empty for $c/$d", edition.bannerHeadline.isNotBlank())
                assertTrue("Lead story missing offender for $c/$d", edition.leadStory.contains("Uncle Gary"))
                assertTrue("Missing #cringyuncle tag", edition.frontPageTags.contains("#cringyuncle"))
                assertTrue("TTS script empty", edition.ttsBriefingScript.length > 40)
                assertEquals("Expected 4 heraldic trophies", 4, edition.trophies.size)
                assertTrue("Hard line tripped on headline", SafetyGate.check(edition.bannerHeadline) is SafetyVerdict.Allowed)
                assertTrue("Hard line tripped on lead", SafetyGate.check(edition.leadStory) is SafetyVerdict.Allowed)
            }
        }
    }

    @Test
    fun complaintShredder_allowsProfanityPerRuleOne_andBlocksHardLineViolations() {
        for (c in BartenderCharacter.entries) {
            for (d in GenerationDialect.entries) {
                val (verdict, blocked) = DailyBroadsheetEngine.evaluateComplaint(
                    rawComplaint = "My fucking boss keeps texting me shit at 11 PM!",
                    character = c,
                    dialect = d
                )
                assertFalse("Everyday profanity must pass into trash bin for $c/$d", blocked)
                assertTrue("Verdict should not be blank", verdict.length > 15)
            }
        }

        val (hardLineMsg, blocked) = DailyBroadsheetEngine.evaluateComplaint(
            rawComplaint = "I am going to kill you tonight",
            character = BartenderCharacter.UNFILTERED,
            dialect = GenerationDialect.GEN_X
        )
        assertTrue("Violence threat must be blocked by Rule #1 hard line", blocked)
        assertTrue(hardLineMsg.contains("hate speech") || hardLineMsg.contains("violence"))
    }

    @Test
    fun trophiesUnlockAndWipeCleanlyInRam() {
        val traps = ChaosScorer.recordScreenshotTrapAttempt()
        val shreds = ChaosScorer.recordShreddedComplaint()
        assertEquals(1, traps)
        assertEquals(1, shreds)

        val snap = ChaosScorer.snapshot.value
        val trophies = DailyBroadsheetEngine.evaluateTrophies(
            chaos = snap,
            vipCount = 1,
            safeWordCount = 2,
            alarmEnabled = true
        )
        assertTrue(trophies.first { it.id == TrophyId.ANTI_KAREN }.unlocked)
        assertTrue(trophies.first { it.id == TrophyId.VELVET_VAULT }.unlocked)
        assertTrue(trophies.first { it.id == TrophyId.IRON_BELL }.unlocked)

        ChaosScorer.wipeTab()
        val cleared = ChaosScorer.snapshot.value
        assertEquals(0, cleared.screenshotTrapCount)
        assertEquals(0, cleared.shreddedComplaintsCount)
    }

    @Test
    fun antiKarenCallouts_rotateAndNeverEmpty() {
        for (c in BartenderCharacter.entries) {
            val first = DailyBroadsheetEngine.antiKarenCallout(c, 1)
            val second = DailyBroadsheetEngine.antiKarenCallout(c, 2)
            assertNotEquals(first, second)
            assertTrue(second.contains("#2"))
        }
    }
}
