package com.theftap.engine

import com.theftap.model.SafetyVerdict
import com.theftap.model.SlangOtaPack

/**
 * Pure-Kotlin parser for weekly slang_ota.json packs (~20KB max).
 * Enforces Rule #1 via SafetyGate on every imported hashtag, slang phrase, and bonus excuse:
 * profanity stays wide open, while explicit hate speech or threats of violence are stripped.
 */
object SlangPackParser {

    const val MAX_OTA_BYTES = 24_576

    private val versionRegex = Regex(""""version"\s*:\s*(\d+)""")
    private val updatedRegex = Regex(""""updated_utc"\s*:\s*"([^"]*)"""")

    fun parse(rawJson: String, sourceLabel: String): SlangOtaPack? {
        if (rawJson.isBlank() || rawJson.toByteArray(Charsets.UTF_8).size > MAX_OTA_BYTES) {
            return null
        }

        val version = versionRegex.find(rawJson)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 1
        val updatedUtc = updatedRegex.find(rawJson)?.groupValues?.getOrNull(1)?.ifBlank { "Unknown" } ?: "Unknown"

        val hashtags = extractStringArray(rawJson, "trending_hashtags")
            .map { it.trim() }
            .filter { it.startsWith("#") && it.length in 2..32 && SafetyGate.check(it) is SafetyVerdict.Allowed }
            .distinct()

        val injectionsObj = extractObjectBody(rawJson, "slang_injections")
        val slangMap = mutableMapOf<String, List<String>>()
        if (injectionsObj != null) {
            for (dialectKey in listOf("boomer", "genx", "millennial", "genz", "alpha")) {
                val items = extractStringArray(injectionsObj, dialectKey)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && SafetyGate.check(it) is SafetyVerdict.Allowed }
                    .distinct()
                if (items.isNotEmpty()) {
                    slangMap[dialectKey] = items
                }
            }
        }

        val bonusExcuses = extractStringArray(rawJson, "bonus_unhinged_excuses")
            .map { it.trim() }
            .filter { it.isNotEmpty() && SafetyGate.check(it) is SafetyVerdict.Allowed }
            .distinct()

        if (hashtags.isEmpty() && slangMap.isEmpty() && bonusExcuses.isEmpty()) {
            return null
        }

        val fallback = SlangOtaPack()
        return SlangOtaPack(
            version = version,
            updatedUtc = updatedUtc,
            trendingHashtags = hashtags.ifEmpty { fallback.trendingHashtags },
            slangInjections = if (slangMap.isEmpty()) fallback.slangInjections else slangMap,
            bonusUnhingedExcuses = bonusExcuses,
            sourceLabel = sourceLabel
        )
    }

    internal fun extractObjectBody(json: String, key: String): String? {
        val keyToken = "\"$key\""
        val keyIdx = json.indexOf(keyToken)
        if (keyIdx < 0) return null
        val braceStart = json.indexOf('{', keyIdx + keyToken.length)
        if (braceStart < 0) return null

        var depth = 0
        var inString = false
        var escaped = false
        for (i in braceStart until json.length) {
            val ch = json[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            return json.substring(braceStart + 1, i)
                        }
                    }
                }
            }
        }
        return null
    }

    internal fun extractStringArray(json: String, key: String): List<String> {
        val keyToken = "\"$key\""
        val keyIdx = json.indexOf(keyToken)
        if (keyIdx < 0) return emptyList()
        val bracketStart = json.indexOf('[', keyIdx + keyToken.length)
        if (bracketStart < 0) return emptyList()

        val result = mutableListOf<String>()
        var i = bracketStart + 1
        while (i < json.length) {
            val ch = json[i]
            if (ch == ']') break
            if (ch == '"') {
                val sb = StringBuilder()
                i++
                var escaped = false
                while (i < json.length) {
                    val c = json[i]
                    if (escaped) {
                        when (c) {
                            'n' -> sb.append('\n')
                            't' -> sb.append('\t')
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            'u' -> {
                                if (i + 4 < json.length) {
                                    val hex = json.substring(i + 1, i + 5)
                                    hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                                    i += 4
                                }
                            }
                            else -> sb.append(c)
                        }
                        escaped = false
                    } else if (c == '\\') {
                        escaped = true
                    } else if (c == '"') {
                        break
                    } else {
                        sb.append(c)
                    }
                    i++
                }
                result.add(sb.toString())
            }
            i++
        }
        return result
    }
}
