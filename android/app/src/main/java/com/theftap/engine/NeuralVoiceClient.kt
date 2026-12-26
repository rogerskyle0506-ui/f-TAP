package com.theftap.engine

import android.content.Context
import com.theftap.model.BartenderCharacter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class CadenceChunk(
    val text: String,
    val pitch: Float,
    val rate: Float,
    val pauseAfterMs: Long
)

/**
 * Neural Voice & Custom Voice-Clone Client (/v1/audio/speech).
 * - Connects to local Wi-Fi neural TTS / voice-cloning servers (Chatterbox, OpenedAI-Speech/XTTS,
 *   Kokoro-FastAPI, AllTalk) OR OpenAI-compatible HTTPS neural voice APIs.
 * - Enforces private-LAN-only HTTP / public HTTPS, disables redirects, and caps audio size at 4 MB.
 * - Also provides Donald Trump cadence chunking for realistic rhythm on local Android TTS.
 */
object NeuralVoiceClient {

    private const val CONNECT_TIMEOUT_MS = 5_000
    private const val READ_TIMEOUT_MS = 28_000
    private const val MAX_AUDIO_BYTES = 4 * 1024 * 1024 // 4 MB safety cap

    private val VERDICT_REGEX = Regex(
        """\b(sad|wrong|believe me|tremendous|total disaster|total disgrace|big league|huge win|winning|fired|fake|everybody knows it|nobody does it better)\b""",
        RegexOption.IGNORE_CASE
    )

    fun normalizeVoiceBaseUrl(rawUrl: String): String {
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
            .removeSuffix("/audio/speech")
            .removeSuffix("/speech")
            .trimEnd('/')
        return if (cleaned.endsWith("/v1", ignoreCase = true)) {
            cleaned
        } else {
            "$cleaned/v1"
        }
    }

    fun resolveVoiceId(
        character: BartenderCharacter,
        baseUrl: String,
        customBarronVoiceId: String
    ): String {
        val lowerUrl = baseUrl.lowercase()
        val isKokoro = lowerUrl.contains(":8880") || lowerUrl.contains("kokoro")
        val isOpenAi = lowerUrl.contains("api.openai.com")

        if (character == BartenderCharacter.ORANGE_BARRON) {
            val clean = customBarronVoiceId.trim()
            if (clean.isNotEmpty()) {
                // On official OpenAI API, "trump" isn't a built-in voice ID — map safely to onyx
                if (isOpenAi && clean.equals("trump", ignoreCase = true)) return "onyx"
                return clean
            }
            return when {
                isOpenAi -> "onyx"
                isKokoro -> "am_adam"
                else -> "trump"
            }
        }

        if (isKokoro) {
            return when (character) {
                BartenderCharacter.CHILL -> "am_michael"
                BartenderCharacter.KAREN -> "af_bella"
                BartenderCharacter.EXECUTIVE -> "bm_george"
                BartenderCharacter.UNFILTERED -> "am_fenrir"
                BartenderCharacter.HOLY_ONE -> "bm_lewis"
                BartenderCharacter.ORANGE_BARRON -> "am_adam"
                BartenderCharacter.DONUT_DAD -> "am_michael"
                BartenderCharacter.SLIM_LYRICIST -> "am_fenrir"
                BartenderCharacter.EL_SKATER -> "am_puck"
                BartenderCharacter.B_MODE -> "af_sky"
                BartenderCharacter.J_CORE -> "bm_george"
            }
        }

        return when (character) {
            BartenderCharacter.CHILL -> "echo"
            BartenderCharacter.KAREN -> "nova"
            BartenderCharacter.EXECUTIVE -> "ash"
            BartenderCharacter.UNFILTERED -> "onyx"
            BartenderCharacter.HOLY_ONE -> "fable"
            BartenderCharacter.ORANGE_BARRON -> "onyx"
            BartenderCharacter.DONUT_DAD -> "echo"
            BartenderCharacter.SLIM_LYRICIST -> "onyx"
            BartenderCharacter.EL_SKATER -> "alloy"
            BartenderCharacter.B_MODE -> "shimmer"
            BartenderCharacter.J_CORE -> "fable"
        }
    }

    fun resolveStyleInstructions(character: BartenderCharacter): String = when (character) {
        BartenderCharacter.ORANGE_BARRON ->
            "Speak in a confident, gravelly New York tycoon cadence: short punchy bursts, brief dramatic pauses before punchlines, warm emphasis on superlatives, and a crisp drop on closing verdicts."
        BartenderCharacter.KAREN ->
            "Speak in an exasperated, clipped, rule-enforcing manager tone with sharp emphasis."
        BartenderCharacter.EXECUTIVE ->
            "Speak in a calm, dry, authoritative boardroom executive voice."
        BartenderCharacter.CHILL ->
            "Speak in a warm, relaxed, friendly late-night bartender voice."
        BartenderCharacter.UNFILTERED ->
            "Speak in a gravelly, blunt, amused neighborhood dive-bar veteran voice."
        BartenderCharacter.HOLY_ONE ->
            "Speak in a gentle, warm, cheerful, grandfatherly voice with lighthearted timing on jokes."
        BartenderCharacter.DONUT_DAD ->
            "Speak in a lovable, goofy, snack-obsessed middle-aged dad voice with warm comedic timing."
        BartenderCharacter.SLIM_LYRICIST ->
            "Speak in a fast, sharp, rhythmic Detroit underground hip-hop lyricist cadence with punchy delivery."
        BartenderCharacter.EL_SKATER ->
            "Speak in a cheeky, energetic mischievous skater prankster voice."
        BartenderCharacter.B_MODE ->
            "Speak in an adorable, cheerful, upbeat little retro handheld arcade companion voice."
        BartenderCharacter.J_CORE ->
            "Speak in a calm, refined, witty British holographic AI butler voice with crisp articulation."
    }

    fun buildSpeechRequestJson(
        model: String,
        voice: String,
        inputText: String,
        speed: Double = 1.0,
        instructions: String = ""
    ): String {
        val safeModel = AiSwitchboardCore.escapeJson(model.ifBlank { "tts-1" })
        val safeVoice = AiSwitchboardCore.escapeJson(voice.ifBlank { "onyx" })
        val safeInput = AiSwitchboardCore.escapeJson(inputText.take(1_200))
        val clampedSpeed = speed.coerceIn(0.75, 1.35)
        val instrPart = if (instructions.isNotBlank() && safeModel.contains("gpt-4o", ignoreCase = true)) {
            ""","instructions":"${AiSwitchboardCore.escapeJson(instructions)}""""
        } else {
            ""
        }
        return """{"model":"$safeModel","input":"$safeInput","voice":"$safeVoice","response_format":"mp3","speed":$clampedSpeed$instrPart}"""
    }

    /**
     * Breaks text into expressive breath-paced phrases for Android's local TTS engine.
     * For The Orange Barron, mimics Donald Trump's signature cadence:
     * - Lower authoritative opener drawl
     * - Slightly brisker parenthetical "weave" tangents
     * - Brief dramatic beats before punchlines and lowered emphatic verdicts
     */
    fun splitIntoCadenceChunks(
        script: String,
        character: BartenderCharacter
    ): List<CadenceChunk> {
        val cleaned = script.trim()
        if (cleaned.isEmpty()) return emptyList()

        // Split into natural spoken clauses on em-dash, exclamation, question, or sentence end
        val rawParts = Regex("""[^.!?\u2014]+[.!?]?""")
            .findAll(cleaned)
            .map { it.value.trim().trimStart('\u2014', '-', ' ') }
            .filter { it.isNotEmpty() }
            .toList()
            .ifEmpty { listOf(cleaned) }

        if (character != BartenderCharacter.ORANGE_BARRON) {
            val (basePitch, baseRate) = when (character) {
                BartenderCharacter.CHILL -> 0.94f to 0.95f
                BartenderCharacter.KAREN -> 1.08f to 1.04f
                BartenderCharacter.EXECUTIVE -> 0.89f to 0.96f
                BartenderCharacter.UNFILTERED -> 0.92f to 1.01f
                BartenderCharacter.HOLY_ONE -> 0.92f to 0.91f
                BartenderCharacter.ORANGE_BARRON -> 0.84f to 0.90f
                BartenderCharacter.DONUT_DAD -> 0.91f to 0.94f
                BartenderCharacter.SLIM_LYRICIST -> 0.95f to 1.09f
                BartenderCharacter.EL_SKATER -> 1.12f to 1.06f
                BartenderCharacter.B_MODE -> 1.18f to 1.02f
                BartenderCharacter.J_CORE -> 0.94f to 0.97f
            }
            return rawParts.mapIndexed { idx, part ->
                val pause = when {
                    idx == rawParts.lastIndex -> 0L
                    part.endsWith("!") || part.endsWith("?") -> 220L
                    else -> 160L
                }
                CadenceChunk(part, basePitch, baseRate, pause)
            }
        }

        // Donald Trump / Orange Barron signature cadence curve
        return rawParts.mapIndexed { idx, part ->
            val isVerdict = VERDICT_REGEX.containsMatchIn(part) && part.length <= 58
            val isWeaveAside = idx > 0 && idx < rawParts.lastIndex && (
                part.startsWith("by the way", ignoreCase = true) ||
                    part.startsWith("true story", ignoreCase = true) ||
                    part.startsWith("a big", ignoreCase = true) ||
                    part.startsWith("and ", ignoreCase = true) ||
                    part.startsWith("frankly", ignoreCase = true) ||
                    part.length > 70
                )
            val (pitch, rate, pause) = when {
                isVerdict -> Triple(0.79f, 0.84f, 290L)
                idx == 0 -> Triple(0.84f, 0.89f, 210L)
                isWeaveAside -> Triple(0.89f, 0.99f, 240L)
                part.endsWith("!") -> Triple(0.82f, 0.88f, 260L)
                else -> Triple(0.84f, 0.91f, 190L)
            }
            CadenceChunk(
                text = part,
                pitch = pitch,
                rate = rate,
                pauseAfterMs = if (idx == rawParts.lastIndex) 0L else pause
            )
        }
    }

    suspend fun synthesizeToCacheFile(
        context: Context,
        rawBaseUrl: String,
        model: String,
        apiKey: String,
        character: BartenderCharacter,
        customBarronVoiceId: String,
        text: String
    ): Result<Pair<File, String>> = withContext(Dispatchers.IO) {
        val base = normalizeVoiceBaseUrl(rawBaseUrl)
        if (base.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Neural Voice URL is blank."))
        }
        if (!AiSwitchboardCore.isTransportAllowed(base)) {
            return@withContext Result.failure(SecurityException("HTTP only allowed on private home Wi-Fi (use HTTPS for public servers)."))
        }

        val voiceId = resolveVoiceId(character, base, customBarronVoiceId)
        val instructions = resolveStyleInstructions(character)
        val speed = if (character == BartenderCharacter.ORANGE_BARRON) 0.94 else 1.0
        val payload = buildSpeechRequestJson(
            model = model,
            voice = voiceId,
            inputText = text,
            speed = speed,
            instructions = instructions
        )

        runCatching {
            val conn = (URL("$base/audio/speech").openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "audio/mpeg, audio/wav, audio/*")
                if (apiKey.isNotBlank()) {
                    setRequestProperty("Authorization", "Bearer $apiKey")
                }
                setRequestProperty("User-Agent", "TheFTap-Android/1.2")
            }
            try {
                conn.outputStream.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("Voice server returned HTTP $code")
                }
                val ext = when {
                    conn.contentType.orEmpty().contains("wav", ignoreCase = true) -> "wav"
                    conn.contentType.orEmpty().contains("ogg", ignoreCase = true) -> "ogg"
                    else -> "mp3"
                }
                val outFile = File(context.applicationContext.cacheDir, "ftap_neural_voice.$ext")
                conn.inputStream.use { input ->
                    FileOutputStream(outFile).use { fos ->
                        val buf = ByteArray(8_192)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > MAX_AUDIO_BYTES) {
                                throw IllegalStateException("Voice audio exceeded 4MB safety limit")
                            }
                            fos.write(buf, 0, n)
                        }
                    }
                }
                if (outFile.length() < 256L) {
                    runCatching { outFile.delete() }
                    throw IllegalStateException("Voice server returned empty audio")
                }
                outFile to voiceId
            } finally {
                conn.disconnect()
            }
        }
    }
}
