package com.theftap

import com.theftap.engine.ReplyCombinerCore
import com.theftap.engine.SafetyGate
import com.theftap.engine.SlangPackParser
import com.theftap.model.BartenderCharacter
import com.theftap.model.BulletScenario
import com.theftap.model.GenerationDialect
import com.theftap.model.SafetyVerdict
import com.theftap.model.SlangOtaPack
import com.theftap.model.WingmanHeatTier
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class Phase4ReplyAndSlangTest {

    @Test
    fun threePartCombiner_worksAcrossAllCharactersAndDialectsWithRuleOne() {
        val pack = SlangOtaPack()
        for (character in BartenderCharacter.entries) {
            for (dialect in GenerationDialect.entries) {
                val bank = ReplyCombinerCore.defaultDialectBank(dialect)
                val line = ReplyCombinerCore.composeThreePartLine(
                    character = character,
                    dialect = dialect,
                    bank = bank,
                    slangPack = pack,
                    rng = Random(7)
                )
                assertTrue("Empty line for $character/$dialect", line.length > 25)
                assertTrue("Hard line tripped for $character/$dialect", SafetyGate.check(line) is SafetyVerdict.Allowed)
            }
        }
    }

    @Test
    fun takeTheBullet_coversAllFourScenariosAndIncludesSender() {
        val bank = ReplyCombinerCore.defaultDialectBank(GenerationDialect.GEN_Z)
        for (scenario in BulletScenario.entries) {
            val reply = ReplyCombinerCore.composeTakeTheBullet(
                character = BartenderCharacter.UNFILTERED,
                dialect = GenerationDialect.GEN_Z,
                bank = bank,
                senderName = "Dave",
                scenario = scenario,
                rng = Random(11)
            )
            assertTrue(reply.contains("Dave"))
            assertTrue(SafetyGate.check(reply) is SafetyVerdict.Allowed)
        }
    }

    @Test
    fun wingman_generatesAllThreeTiersAndIncludesOtaBonusUnhinged() {
        val customPack = SlangOtaPack(
            bonusUnhingedExcuses = listOf("Wresting a raccoon behind Wendy's.")
        )
        for (tier in WingmanHeatTier.entries) {
            val excuse = ReplyCombinerCore.composeWingmanExcuse(
                character = BartenderCharacter.CHILL,
                dialect = GenerationDialect.GEN_X,
                tier = tier,
                targetName = "Steve",
                slangPack = customPack,
                rng = Random(3)
            )
            assertTrue(excuse.contains("Steve"))
            assertTrue(SafetyGate.check(excuse) is SafetyVerdict.Allowed)
        }
    }

    @Test
    fun slangPackParser_keepsProfanityAndStripsOnlyHardLines() {
        val json = """
            {
              "updated_utc": "2026-12-23T04:00:00Z",
              "version": 202652,
              "trending_hashtags": ["#cringyuncle", "#fuckingwild", "#crashout"],
              "slang_injections": {
                "genx": ["bullshit", "not my circus", "white power"],
                "genz": ["cooked", "go kill yourself"]
              },
              "bonus_unhinged_excuses": [
                "Fighting two raccoons behind Wendy's.",
                "I am going to kill you tonight"
              ]
            }
        """.trimIndent()

        val parsed = SlangPackParser.parse(json, "UnitTest")
        assertNotNull(parsed)
        assertEquals(202652, parsed!!.version)
        assertTrue(parsed.trendingHashtags.contains("#fuckingwild"))
        assertTrue(parsed.slangInjections["genx"]!!.contains("bullshit"))
        assertFalse(parsed.slangInjections["genx"]!!.contains("white power"))
        assertFalse(parsed.slangInjections["genz"]!!.contains("go kill yourself"))
        assertEquals(1, parsed.bonusUnhingedExcuses.size)
    }

    @Test
    fun slangPackParser_rejectsOversizedPayloads() {
        val huge = "x".repeat(SlangPackParser.MAX_OTA_BYTES + 100)
        assertNull(SlangPackParser.parse(huge, "Oversized"))
    }
}
