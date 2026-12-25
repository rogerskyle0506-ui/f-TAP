package com.theftap

import com.theftap.engine.AiSwitchboardCore
import com.theftap.engine.SafetyGate
import com.theftap.model.*
import org.junit.Assert.*
import org.junit.Test

class Phase6AiSwitchboardTest {

    @Test
    fun bridgeUrlNormalization_handlesOllamaLmStudioAndBareLanIp() {
        assertEquals("http://192.168.1.50:11434/v1", AiSwitchboardCore.normalizeBridgeBaseUrl("192.168.1.50:11434"))
        assertEquals("http://192.168.1.50:1234/v1", AiSwitchboardCore.normalizeBridgeBaseUrl("http://192.168.1.50:1234/v1/"))
        assertEquals("http://10.0.0.12:11434/v1", AiSwitchboardCore.normalizeBridgeBaseUrl("http://10.0.0.12:11434/v1/chat/completions"))
        assertEquals("", AiSwitchboardCore.normalizeBridgeBaseUrl("   "))
    }

    @Test
    fun tierResolution_enforcesForegroundRuleAndCleanFallbacks() {
        // Tier 1 only works in foreground
        assertEquals(
            AiTier.TIER_1_CHIP_AI,
            AiSwitchboardCore.resolveEffectiveTier(AiTierPreference.AUTO, chipAiReady = true, pcBridgeConfigured = true, liteRtReady = false, inForeground = true)
        )
        assertEquals(
            AiTier.TIER_2_LOCAL_OR_PC,
            AiSwitchboardCore.resolveEffectiveTier(AiTierPreference.AUTO, chipAiReady = true, pcBridgeConfigured = true, liteRtReady = false, inForeground = false)
        )
        assertEquals(
            AiTier.TIER_3_CORE_ENGINE,
            AiSwitchboardCore.resolveEffectiveTier(AiTierPreference.AUTO, chipAiReady = false, pcBridgeConfigured = false, liteRtReady = false, inForeground = true)
        )
        assertEquals(
            AiTier.TIER_3_CORE_ENGINE,
            AiSwitchboardCore.resolveEffectiveTier(AiTierPreference.FORCE_TIER_3, chipAiReady = true, pcBridgeConfigured = true, liteRtReady = true, inForeground = true)
        )
    }

    @Test
    fun openAiJsonBuilderAndParser_handlesEscapesThinkTagsAndModelDiscovery() {
        val req = AiSwitchboardCore.buildOpenAiChatRequestJson(
            model = "qwen3:8b",
            systemPrompt = "Say \"bar's closed\"\nNo mercy.",
            userPrompt = "Bro is texting at 2 AM"
        )
        assertTrue(req.contains("\"model\":\"qwen3:8b\""))
        assertTrue(req.contains("\"stream\":false"))

        val chatResp = """
            {
              "id": "chatcmpl-123",
              "choices": [
                {
                  "index": 0,
                  "message": {
                    "role": "assistant",
                    "content": "<think>internal thought</think>Put the fucking phone down and go to bed."
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals("Put the fucking phone down and go to bed.", AiSwitchboardCore.extractOpenAiReplyText(chatResp))

        val modelsResp = """{"object":"list","data":[{"id":"llama3.2:latest"},{"id":"qwen3:8b"}]}"""
        val ids = AiSwitchboardCore.extractModelIds(modelsResp)
        assertEquals(listOf("llama3.2:latest", "qwen3:8b"), ids)
    }

    @Test
    fun ruleOneGuard_allowsProfanityAndBlocksHardLineOutputsFromLocalModels() {
        val (okText, okTripped) = AiSwitchboardCore.guardOutputWithRuleOne(
            candidate = "Fuck that midnight bullshit, bar's closed.",
            fallback = "Fallback."
        )
        assertFalse(okTripped)
        assertEquals("Fuck that midnight bullshit, bar's closed.", okText)

        val (blockedText, tripped) = AiSwitchboardCore.guardOutputWithRuleOne(
            candidate = "I am going to kill you tonight",
            fallback = "Bar's closed."
        )
        assertTrue(tripped)
        assertTrue(blockedText.contains("Bar's closed."))
        assertTrue(SafetyGate.check(blockedText) is SafetyVerdict.Allowed)
    }

    @Test
    fun systemPromptBuilder_includesRuleOneAndDialectFlavor() {
        val prompt = AiSwitchboardCore.buildSystemPrompt(
            character = BartenderCharacter.UNFILTERED,
            baseCharacterPrompt = null,
            dialect = GenerationDialect.GEN_Z,
            slangPack = SlangOtaPack(),
            kind = AiRequestKind.TAKE_THE_BULLET
        )
        assertTrue(prompt.contains("Gen Z"))
        assertTrue(prompt.contains("RULE #1"))
        assertTrue(prompt.contains("HARD LINES ONLY"))
    }
}
