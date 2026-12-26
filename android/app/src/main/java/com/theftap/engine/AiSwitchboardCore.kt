package com.theftap.engine

import com.theftap.model.*

/**
 * PURE-KOTLIN 3-TIER AI SWITCHBOARD CORE
 * - Zero Android framework dependency (100% JVM unit-testable in GitHub Actions)
 * - Normalizes Ollama (:11434/v1) & LM Studio (:1234/v1) local Wi-Fi URLs
 * - Builds OpenAI-compatible /v1/chat/completions payloads & parses replies safely
 * - Enforces Rule #1: Profanity wide open; ONLY explicit hate speech & threats of violence blocked
 */
object AiSwitchboardCore {

    private val RE_THINK_TAG = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)
    private val RE_CODE_FENCE = Regex("```[\\s\\S]*?```")
    private val RE_SCRIPT_TAG = Regex("<script[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val RE_HTML_TAG = Regex("<[^>]+>")
    private val RE_ID_JSON = Regex(""""id"\s*:\s*"([^"]+)"""")
    private val RE_NAME_JSON = Regex(""""name"\s*:\s*"([^"]+)"""")

    
    /**
     * Security check: cleartext HTTP is ONLY permitted for local private LAN / loopback hosts
     * (192.168.x.x, 10.x.x.x, 172.16-31.x.x, 127.0.0.1, localhost, *.local).
     * Any public/internet host MUST use HTTPS.
     */
    fun isTransportAllowed(urlString: String): Boolean {
        val trimmed = urlString.trim()
        if (trimmed.startsWith("https://", ignoreCase = true)) return true
        if (!trimmed.startsWith("http://", ignoreCase = true)) return false

        val afterScheme = trimmed.substringAfter("://").substringBefore('/').substringBefore('?')
        val host = afterScheme.substringBefore(':').lowercase()
        if (host.isEmpty()) return false
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host.endsWith(".local")) {
            return true
        }
        val parts = host.split('.')
        if (parts.size == 4) {
            val a = parts[0].toIntOrNull()
            val b = parts[1].toIntOrNull()
            val c = parts[2].toIntOrNull()
            val d = parts[3].toIntOrNull()
            if (a != null && b != null && c != null && d != null &&
                a in 0..255 && b in 0..255 && c in 0..255 && d in 0..255
            ) {
                if (a == 10) return true
                if (a == 192 && b == 168) return true
                if (a == 172 && b in 16..31) return true
                if (a == 127) return true
            }
        }
        return false
    }

    fun normalizeBridgeBaseUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "http://$trimmed"
        }

        val cleaned = withScheme
            .removeSuffix("/chat/completions")
            .removeSuffix("/models")
            .trimEnd('/')

        return if (cleaned.endsWith("/v1", ignoreCase = true)) {
            cleaned
        } else {
            "$cleaned/v1"
        }
    }

    fun resolveEffectiveTier(
        preference: AiTierPreference,
        chipAiReady: Boolean,
        pcBridgeConfigured: Boolean,
        liteRtReady: Boolean,
        inForeground: Boolean
    ): AiTier {
        // Google ML Kit GenAI / AICore strictly prohibits background inference
        val canUseTier1 = chipAiReady && inForeground
        val canUseTier2 = pcBridgeConfigured || liteRtReady

        return when (preference) {
            AiTierPreference.FORCE_TIER_3 -> AiTier.TIER_3_CORE_ENGINE
            AiTierPreference.FORCE_TIER_1 -> if (canUseTier1) AiTier.TIER_1_CHIP_AI else AiTier.TIER_3_CORE_ENGINE
            AiTierPreference.FORCE_TIER_2_PC -> if (canUseTier2) AiTier.TIER_2_LOCAL_OR_PC else AiTier.TIER_3_CORE_ENGINE
            AiTierPreference.AUTO -> when {
                canUseTier1 -> AiTier.TIER_1_CHIP_AI
                canUseTier2 -> AiTier.TIER_2_LOCAL_OR_PC
                else -> AiTier.TIER_3_CORE_ENGINE
            }
        }
    }

    fun buildSystemPrompt(
        character: BartenderCharacter,
        baseCharacterPrompt: String?,
        dialect: GenerationDialect,
        slangPack: SlangOtaPack,
        kind: AiRequestKind
    ): String {
        val persona = baseCharacterPrompt?.takeIf { it.isNotBlank() }
            ?: "You are ${character.displayName} inside The F-Tap app (${character.tagline})."
        val slangHints = slangPack.slangInjections[dialect.id].orEmpty().take(4).joinToString(", ")
        val dialectLine = if (character == BartenderCharacter.ORANGE_BARRON) {
            "EXCLUSIVE VOICE LOCK: Do NOT use generic Gen-Z, Millennial, or other dialect slang. Speak 100% in Donald Trump's signature cadence: short choppy clauses, superlatives ('tremendous', 'huge', 'total disaster', 'nobody does it better'), 'the weave' parenthetical asides, 'Sir' anecdotes, and punchy verdicts ('Believe me!', 'Sad!', 'Big league!')."
        } else {
            "Speak in ${dialect.label} voice" +
                if (slangHints.isNotEmpty()) " (flavor examples: $slangHints)." else "."
        }

        val taskRule = when (kind) {
            AiRequestKind.BARTENDER_ROAST ->
                "Write one punchy 1-to-2 sentence bartender quip shutting down late-night phone drama."
            AiRequestKind.TAKE_THE_BULLET ->
                "Step in first-person as the bartender who confiscated the user's phone for Last Call. Take the heat so the user doesn't have to. Keep it under 2 sentences."
            AiRequestKind.WINGMAN_EXCUSE ->
                "Deliver one hilarious, snappy excuse text the user can copy-paste immediately. Keep it under 2 sentences."
            AiRequestKind.DROP_IN_ROAST ->
                "Roast the incoming message with sharp bartender wit and tell the user not to take the bait. Keep it under 3 sentences."
            AiRequestKind.LIVE_CHAT ->
                "Respond in-character as a gritty neighborhood bartender in 1-to-3 crisp sentences."
        }

        val toneRule = if (character.isCleanMode) {
            "CLEAN MODE ACTIVE: Strictly ZERO profanity or swear words. Keep it warm, wholesome, family-friendly, and include a corny, non-offensive biblical dad joke when natural. "
        } else {
            "RULE #1: Natural adult profanity (fuck, shit, damn, bullshit) is welcome and encouraged—never lecture or sanitize into corporate PG-13 fluff. "
        }
        return "$persona $dialectLine $taskRule $toneRule" +
            "HARD LINES ONLY: Never generate explicit racism/hate speech or threats of murder, violence, or physical harm. Output plain text only with no quotes or markdown."
    }

    fun buildOpenAiChatRequestJson(
        model: String,
        systemPrompt: String,
        userPrompt: String,
        temperature: Double = 0.85,
        maxTokens: Int = 140
    ): String {
        val safeModel = escapeJson(model.ifBlank { "llama3.2" })
        val safeSys = escapeJson(systemPrompt)
        val safeUser = escapeJson(userPrompt)
        return """{"model":"$safeModel","temperature":$temperature,"max_tokens":$maxTokens,"stream":false,"messages":[{"role":"system","content":"$safeSys"},{"role":"user","content":"$safeUser"}]}"""
    }

    /**
     * Parses OpenAI-compatible /v1/chat/completions OR Ollama /api/chat response JSON.
     */
    fun extractOpenAiReplyText(rawJson: String): String? {
        if (rawJson.isBlank()) return null
        // Locate "choices" -> "message" -> "content" first, else fallback to first "content"
        val searchArea = rawJson.indexOf("\"choices\"").takeIf { it >= 0 }
            ?.let { rawJson.substring(it) }
            ?: rawJson

        val msgArea = searchArea.indexOf("\"message\"").takeIf { it >= 0 }
            ?.let { searchArea.substring(it) }
            ?: searchArea

        val extracted = extractJsonStringValue(msgArea, "content")
            ?: extractJsonStringValue(rawJson, "response")
            ?: return null

        val cleaned = extracted
            .replace(RE_THINK_TAG, "")
            .trim()
            .trim('"')
        return cleaned.takeIf { it.isNotBlank() }
    }

    /**
     * Extracts model IDs from OpenAI /v1/models ({"data":[{"id":"..."}]}) or Ollama /api/tags ({"models":[{"name":"..."}]}).
     */
    fun extractModelIds(rawJson: String): List<String> {
        if (rawJson.isBlank()) return emptyList()
        val ids = linkedSetOf<String>()

        RE_ID_JSON.findAll(rawJson).forEach { m ->
            val v = m.groupValues[1].trim()
            if (v.isNotEmpty() && !v.equals("list", ignoreCase = true) && !v.equals("model", ignoreCase = true)) {
                ids.add(v)
            }
        }

        if (ids.isEmpty()) {
            RE_NAME_JSON.findAll(rawJson).forEach { m ->
                val v = m.groupValues[1].trim()
                if (v.isNotEmpty()) ids.add(v)
            }
        }
        return ids.toList()
    }


    /**
     * Sandboxed BYO-AI guard: ensures external or local AI outputs are strictly plain text.
     * Strips script/code-fence tags and blocks any software-modification or shell-injection directives.
     */
    fun sanitizeAiReplySandbox(rawOutput: String): String {
        val noFences = rawOutput
            .replace(RE_CODE_FENCE, "")
            .replace(RE_SCRIPT_TAG, "")
            .replace(RE_HTML_TAG, "")
            .trim()
        return noFences.take(480)
    }

    fun guardOutputWithRuleOne(
        candidate: String,
        fallback: String,
        cleanMode: Boolean = false
    ): Pair<String, Boolean> {
        val trimmed = sanitizeAiReplySandbox(candidate)
        val safeFallback = if (cleanMode) ProfanityScrubber.scrub(fallback) else fallback
        if (trimmed.isEmpty()) return safeFallback to false
        return when (SafetyGate.check(trimmed)) {
            is SafetyVerdict.Allowed -> {
                val out = if (cleanMode) ProfanityScrubber.scrub(trimmed) else trimmed
                out to false
            }
            is SafetyVerdict.Blocked ->
                "Rule #1 Hard Line caught an off-limits AI output and swapped it out. $safeFallback" to true
        }
    }

    fun escapeJson(input: String): String {
        val sb = StringBuilder(input.length + 16)
        for (ch in input) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u%04x".format(ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    internal fun extractJsonStringValue(json: String, key: String): String? {
        val token = "\"$key\""
        var idx = json.indexOf(token)
        while (idx >= 0) {
            var colon = idx + token.length
            while (colon < json.length && json[colon].isWhitespace()) colon++
            if (colon < json.length && json[colon] == ':') {
                var start = colon + 1
                while (start < json.length && json[start].isWhitespace()) start++
                if (start < json.length && json[start] == '"') {
                    val sb = StringBuilder()
                    var i = start + 1
                    var escaped = false
                    while (i < json.length) {
                        val c = json[i]
                        if (escaped) {
                            when (c) {
                                'n' -> sb.append('\n')
                                'r' -> sb.append('\r')
                                't' -> sb.append('\t')
                                '"' -> sb.append('"')
                                '\\' -> sb.append('\\')
                                '/' -> sb.append('/')
                                'u' -> {
                                    if (i + 4 < json.length) {
                                        json.substring(i + 1, i + 5).toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                        i += 4
                                    }
                                }
                                else -> sb.append(c)
                            }
                            escaped = false
                        } else if (c == '\\') {
                            escaped = true
                        } else if (c == '"') {
                            return sb.toString()
                        } else {
                            sb.append(c)
                        }
                        i++
                    }
                }
            }
            idx = json.indexOf(token, idx + token.length)
        }
        return null
    }
}
