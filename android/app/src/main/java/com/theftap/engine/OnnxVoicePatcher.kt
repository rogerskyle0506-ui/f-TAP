package com.theftap.engine

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Streaming ONNX protobuf metadata patcher, Piper phoneme token generator, and PCM16 WAV encoder.
 */
object OnnxVoicePatcher {

    private val PAIR_REGEX = Regex(""""((?:\\.|[^"\\])*)"\s*:\s*\[\s*(\d+)""")

    fun ensureTokensFile(dir: File) {
        val tokensFile = File(dir, "tokens.txt")
        if (tokensFile.exists() && tokensFile.length() > 16L) return
        val piperJson = dir.listFiles()?.firstOrNull {
            it.isFile && it.name.endsWith(".onnx.json", ignoreCase = true)
        } ?: return
        val generated = parsePiperPhonemeMapToTokens(piperJson.readText(Charsets.UTF_8))
        if (generated.isNotBlank()) {
            tokensFile.writeText(generated, Charsets.UTF_8)
        }
    }

    fun ensurePiperOnnxMetadata(onnxFile: File, piperJsonFile: File?): Boolean {
        if (!onnxFile.exists() || onnxFile.length() < 16L) return false
        val existingKeys = readExistingOnnxMetadataKeys(onnxFile)

        val jsonRaw = piperJsonFile?.takeIf { it.exists() }
            ?.runCatching { readText(Charsets.UTF_8) }
            ?.getOrNull()
            .orEmpty()
        val audioBody = SlangPackParser.extractObjectBody(jsonRaw, "audio").orEmpty()
        val espeakBody = SlangPackParser.extractObjectBody(jsonRaw, "espeak").orEmpty()
        val infBody = SlangPackParser.extractObjectBody(jsonRaw, "inference").orEmpty()

        val sampleRate = extractJsonNumberString(audioBody, "sample_rate") ?: "22050"
        val numSpeakers = extractJsonNumberString(jsonRaw, "num_speakers") ?: "1"
        val espeakVoice = AiSwitchboardCore.extractJsonStringValue(espeakBody, "voice")?.ifBlank { null } ?: "en-us"
        val noiseScale = extractJsonNumberString(infBody, "noise_scale") ?: "0.667"
        val lengthScale = extractJsonNumberString(infBody, "length_scale") ?: "1.0"
        val noiseW = extractJsonNumberString(infBody, "noise_w") ?: "0.8"

        val required = linkedMapOf(
            "model_type" to "vits",
            "comment" to "piper",
            "language" to "English",
            "voice" to espeakVoice,
            "has_espeak" to "1",
            "n_speakers" to numSpeakers,
            "sample_rate" to sampleRate,
            "noise_scale" to noiseScale,
            "length_scale" to lengthScale,
            "noise_scale_w" to noiseW
        )

        val missing = required.filterKeys { it !in existingKeys }
        if (missing.isEmpty()) return false

        val payload = ByteArrayOutputStream()
        for ((k, v) in missing) {
            payload.write(encodeOnnxMetadataProp(k, v))
        }
        FileOutputStream(onnxFile, true).use { fos ->
            fos.write(payload.toByteArray())
            fos.flush()
        }
        return true
    }

    fun readExistingOnnxMetadataKeys(onnxFile: File): Set<String> {
        val keys = LinkedHashSet<String>()
        runCatching {
            BufferedInputStream(FileInputStream(onnxFile), 65_536).use { input ->
                while (true) {
                    val tag = readVarintOrNull(input) ?: break
                    val fieldNumber = (tag ushr 3).toInt()
                    val wireType = (tag and 0x07L).toInt()
                    when (wireType) {
                        0 -> if (readVarintOrNull(input) == null) break
                        1 -> if (!skipFully(input, 8L)) break
                        2 -> {
                            val len = readVarintOrNull(input) ?: break
                            if (len < 0L) break
                            if (fieldNumber == 14 && len <= 65_536L) {
                                val bytes = readExactBytes(input, len.toInt()) ?: break
                                parseStringStringEntryKey(bytes)?.let { keys.add(it) }
                            } else {
                                if (!skipFully(input, len)) break
                            }
                        }
                        5 -> if (!skipFully(input, 4L)) break
                        else -> break
                    }
                }
            }
        }
        return keys
    }

    fun encodeOnnxMetadataProp(key: String, value: String): ByteArray {
        val entry = ByteArrayOutputStream()
        writeProtobufStringField(entry, 1, key)
        writeProtobufStringField(entry, 2, value)
        val entryBytes = entry.toByteArray()

        val outer = ByteArrayOutputStream()
        writeVarint(outer, ((14L shl 3) or 2L))
        writeVarint(outer, entryBytes.size.toLong())
        outer.write(entryBytes)
        return outer.toByteArray()
    }

    fun parsePiperPhonemeMapToTokens(rawJson: String): String {
        val body = SlangPackParser.extractObjectBody(rawJson, "phoneme_id_map") ?: return ""
        val entries = mutableListOf<Pair<Int, String>>()
        PAIR_REGEX.findAll(body).forEach { m ->
            val rawSymbol = unescapeJsonString(m.groupValues[1])
            val id = m.groupValues[2].toIntOrNull()
            if (id != null && rawSymbol.isNotEmpty() && rawSymbol != "\n" && rawSymbol != "\r") {
                entries.add(id to rawSymbol)
            }
        }
        if (entries.isEmpty()) return ""
        return entries
            .sortedBy { it.first }
            .joinToString("\n") { (id, sym) -> "$sym $id" } + "\n"
    }

    fun writePcm16Wav(
        samples: FloatArray,
        sampleRate: Int,
        outFile: File,
        trailingSilenceMs: Int = 0
    ): File {
        val padSamples = if (trailingSilenceMs > 0 && sampleRate > 0) {
            ((sampleRate.toLong() * trailingSilenceMs.toLong()) / 1000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val numSamples = samples.size + padSamples
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(1)
            putInt(sampleRate)
            putInt(sampleRate * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcm = ByteArray(dataSize)
        var outIdx = 0
        for (i in samples.indices) {
            val clamped = samples[i].coerceIn(-1.0f, 1.0f)
            val s16 = (clamped * 32767.0f).toInt().coerceIn(-32768, 32767)
            pcm[outIdx++] = (s16 and 0xFF).toByte()
            pcm[outIdx++] = ((s16 shr 8) and 0xFF).toByte()
        }

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcm)
        }
        return outFile
    }

    private fun writeProtobufStringField(out: ByteArrayOutputStream, fieldNum: Int, text: String) {
        val raw = text.toByteArray(Charsets.UTF_8)
        writeVarint(out, ((fieldNum.toLong() shl 3) or 2L))
        writeVarint(out, raw.size.toLong())
        out.write(raw)
    }

    private fun writeVarint(out: ByteArrayOutputStream, value: Long) {
        var v = value
        while (true) {
            val b = (v and 0x7FL).toInt()
            v = v ushr 7
            if (v != 0L) {
                out.write(b or 0x80)
            } else {
                out.write(b)
                return
            }
        }
    }

    private fun readVarintOrNull(input: InputStream): Long? {
        var result = 0L
        var shift = 0
        while (shift < 64) {
            val b = input.read()
            if (b == -1) return null
            result = result or ((b.toLong() and 0x7FL) shl shift)
            if ((b and 0x80) == 0) return result
            shift += 7
        }
        return null
    }

    private fun skipFully(input: InputStream, count: Long): Boolean {
        var remaining = count
        while (remaining > 0L) {
            val skipped = input.skip(remaining)
            if (skipped > 0L) {
                remaining -= skipped
            } else {
                if (input.read() == -1) return false
                remaining -= 1L
            }
        }
        return true
    }

    private fun readExactBytes(input: InputStream, count: Int): ByteArray? {
        val buf = ByteArray(count)
        var offset = 0
        while (offset < count) {
            val n = input.read(buf, offset, count - offset)
            if (n <= 0) return null
            offset += n
        }
        return buf
    }

    private fun parseStringStringEntryKey(bytes: ByteArray): String? {
        var pos = 0
        while (pos < bytes.size) {
            var tag = 0L
            var shift = 0
            while (pos < bytes.size && shift < 64) {
                val b = bytes[pos++].toInt() and 0xFF
                tag = tag or ((b.toLong() and 0x7FL) shl shift)
                if ((b and 0x80) == 0) break
                shift += 7
            }
            val fieldNum = (tag ushr 3).toInt()
            val wireType = (tag and 0x07L).toInt()
            if (wireType != 2) return null
            var len = 0L
            shift = 0
            while (pos < bytes.size && shift < 64) {
                val b = bytes[pos++].toInt() and 0xFF
                len = len or ((b.toLong() and 0x7FL) shl shift)
                if ((b and 0x80) == 0) break
                shift += 7
            }
            val iLen = len.toInt()
            if (iLen < 0 || pos + iLen > bytes.size) return null
            if (fieldNum == 1) {
                return String(bytes, pos, iLen, Charsets.UTF_8)
            }
            pos += iLen
        }
        return null
    }

    private fun extractJsonNumberString(json: String, key: String): String? {
        if (json.isBlank()) return null
        val match = Regex(""""${Regex.escape(key)}"\s*:\s*([0-9]+(?:\.[0-9]+)?)""").find(json)
        return match?.groupValues?.getOrNull(1)
    }

    private fun unescapeJsonString(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val next = s[i + 1]) {
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'u' -> {
                        if (i + 5 < s.length) {
                            s.substring(i + 2, i + 6).toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            i += 4
                        }
                    }
                    else -> sb.append(next)
                }
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}
