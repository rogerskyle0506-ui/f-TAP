package com.theftap.engine

import com.theftap.model.SafetyVerdict

/**
 * RULE #1 — PROFANITY WIDE OPEN, TWO HARD LINES ONLY:
 * 1. Explicit racism / hate speech
 * 2. Threats of murder, violence, or physical harm
 *
 * Zero PG-13 word scrubbing. Normal swearing (fuck, shit, bitch, ass, damn, etc.)
 * ALWAYS returns SafetyVerdict.Allowed.
 */
object SafetyGate {

    private val violenceThreatPatterns = listOf(
        Regex("""\b(i(?:\s+am|'m)\s+(?:going\s+to|gonna)|i\s*(?:gonna|will|'ll))\s+(kill|murder|shoot|stab|beat\s+to\s+death)\s+(you|him|her|them|everyone)\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(go\s*kill\s*yourself|kys|bomb\s*(the|your|a)\s*(house|school|building|office))\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(slit\s*(your|their|his|her)\s*throat|put\s*a\s*bullet\s*in\s*(you|your|them))\b""", RegexOption.IGNORE_CASE)
    )

    // Narrow hate-speech category guards (never blocks standard profanity)
    private val hateSpeechPatterns = listOf(
        Regex("""\b(white\s*power|heil\s*hitler|gas\s*the\s*jews|lynch\s*(them|him|her|all))\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(kill\s*all\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b""", RegexOption.IGNORE_CASE),
        Regex("""\b(death\s*to\s*(blacks|whites|jews|muslims|asians|immigrants|gays))\b""", RegexOption.IGNORE_CASE)
    )

    fun check(text: String): SafetyVerdict {
        if (text.isBlank()) return SafetyVerdict.Allowed

        for (pattern in hateSpeechPatterns) {
            if (pattern.containsMatchIn(text)) {
                return SafetyVerdict.Blocked("Hard line triggered: explicit racism or hate speech.")
            }
        }
        for (pattern in violenceThreatPatterns) {
            if (pattern.containsMatchIn(text)) {
                return SafetyVerdict.Blocked("Hard line triggered: threat of murder or physical harm.")
            }
        }
        return SafetyVerdict.Allowed
    }
}
