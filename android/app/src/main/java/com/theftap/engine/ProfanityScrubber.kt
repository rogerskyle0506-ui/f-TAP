package com.theftap.engine

/**
 * ANTI-PROFANITY CLEAN MODE SCRUBBER (ACTIVE WHEN "THE HOLY ONE" IS SELECTED)
 * - Keeps Rule #1 untouched for all other bartenders (profanity stays wide open there).
 * - When The Holy One is active, scrubs any stray profanity from headlines, credit verdicts,
 *   dialect pools, Slang OTA tags, Wingman excuses, TTS morning briefings, and external AI replies
 *   so faith-friendly / family-friendly users get a 100% clean experience.
 */
object ProfanityScrubber {

    private val replacements: List<Pair<Regex, String>> = listOf(
        Regex("""\b(motherfuckers?|motherfucking|motherfucker)\b""", RegexOption.IGNORE_CASE) to "troublemakers",
        Regex("""\bfuckups?\b""", RegexOption.IGNORE_CASE) to "mishaps",
        Regex("""\bfucking\b""", RegexOption.IGNORE_CASE) to "mighty",
        Regex("""\bfucked\b""", RegexOption.IGNORE_CASE) to "tangled",
        Regex("""\bfucks?\b""", RegexOption.IGNORE_CASE) to "fudge",
        Regex("""\bhorse\s*shit\b""", RegexOption.IGNORE_CASE) to "baloney",
        Regex("""\bdogshit\b""", RegexOption.IGNORE_CASE) to "nonsense",
        Regex("""\bbullshit\b""", RegexOption.IGNORE_CASE) to "nonsense",
        Regex("""\bshitshow\b""", RegexOption.IGNORE_CASE) to "commotion",
        Regex("""\bshitty\b""", RegexOption.IGNORE_CASE) to "messy",
        Regex("""\bshits?\b""", RegexOption.IGNORE_CASE) to "stuff",
        Regex("""\bassholes?\b""", RegexOption.IGNORE_CASE) to "rascals",
        Regex("""\bdumbass(es)?\b""", RegexOption.IGNORE_CASE) to "goofball",
        Regex("""\bjackass(es)?\b""", RegexOption.IGNORE_CASE) to "rascal",
        Regex("""\bass\b""", RegexOption.IGNORE_CASE) to "tail",
        Regex("""\bbitch(es|ing|y)?\b""", RegexOption.IGNORE_CASE) to "grumbling",
        Regex("""\bbastards?\b""", RegexOption.IGNORE_CASE) to "scoundrel",
        Regex("""\bdamnit\b|\bdammit\b|\bgoddamn(ed)?\b|\bdamn(ed)?\b""", RegexOption.IGNORE_CASE) to "darn",
        Regex("""\bhell\b""", RegexOption.IGNORE_CASE) to "heck",
        Regex("""\bcrap(py)?\b""", RegexOption.IGNORE_CASE) to "junk",
        Regex("""\bpissed\b""", RegexOption.IGNORE_CASE) to "miffed",
        Regex("""\bpiss\b""", RegexOption.IGNORE_CASE) to "fuss"
    )

    private val profanityDetector = Regex(
        """\b(fuck\w*|shit\w*|bullshit|dogshit|horse\s*shit|bitch\w*|asshole\w*|bastard\w*|goddamn\w*|damnit|dammit|damn|hell)\b""",
        RegexOption.IGNORE_CASE
    )

    fun scrub(text: String): String {
        var result = text
        for ((regex, replacement) in replacements) {
            result = regex.replace(result) { match ->
                val src = match.value
                when {
                    src.all { !it.isLetter() || it.isUpperCase() } -> replacement.uppercase()
                    src.firstOrNull()?.isUpperCase() == true -> replacement.replaceFirstChar { it.uppercaseChar() }
                    else -> replacement
                }
            }
        }
        return result
    }

    fun containsProfanity(text: String): Boolean = profanityDetector.containsMatchIn(text)
}
