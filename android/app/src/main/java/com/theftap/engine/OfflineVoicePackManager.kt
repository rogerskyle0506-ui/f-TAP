package com.theftap.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.theftap.model.OfflineVoiceStatus
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

/**
 * Manages 100% offline neural voice models stored privately on-device:
 * - `filesDir/voices/default_neural/`: Built-in multi-voice human neural engine unpacked from APK assets
 * - `filesDir/voices/orange_barron/`: Custom offline Donald Trump / Barron voice pack (pre-bundled or imported via .ftapvoice / .zip)
 *
 * Zero internet required once installed. Works 24/7 in Airplane Mode.
 */
object OfflineVoicePackManager {

    private const val ASSET_DEFAULT_DIR = "voices/default_neural"
    private const val ASSET_BARRON_DIR = "voices/orange_barron"
    private const val MAX_PACK_BYTES = 260L * 1024L * 1024L // 260 MB safety cap

    fun voicesRoot(context: Context): File =
        File(context.applicationContext.filesDir, "voices").apply { if (!exists()) mkdirs() }

    fun defaultNeuralDir(context: Context): File =
        File(voicesRoot(context), "default_neural")

    fun barronVoiceDir(context: Context): File =
        File(voicesRoot(context), "orange_barron")

    fun isSherpaRuntimePresent(): Boolean = runCatching {
        Class.forName("com.k2fsa.sherpa.onnx.OfflineTts")
        true
    }.getOrDefault(false)

    fun hasBundledAsset(context: Context, assetDir: String): Boolean = runCatching {
        !context.applicationContext.assets.list(assetDir).isNullOrEmpty()
    }.getOrDefault(false)

    /**
     * Copies bundled APK voice assets into private filesDir once so native ONNX/espeak can memory-map them directly.
     */
    fun ensureBundledVoicesExtracted(context: Context) {
        val appCtx = context.applicationContext
        if (hasBundledAsset(appCtx, ASSET_DEFAULT_DIR)) {
            val target = defaultNeuralDir(appCtx)
            val marker = File(target, ".extracted_v1")
            if (!marker.exists() || findOnnxFile(target) == null) {
                runCatching {
                    copyAssetTree(appCtx, ASSET_DEFAULT_DIR, target)
                    marker.writeText("ok")
                }
            }
        }
        // If a custom Barron voice was pre-injected into APK assets, extract it if user hasn't imported a custom one yet
        if (hasBundledAsset(appCtx, ASSET_BARRON_DIR)) {
            val target = barronVoiceDir(appCtx)
            val userMarker = File(target, ".user_imported")
            val bundledMarker = File(target, ".extracted_v1")
            if (!userMarker.exists() && (!bundledMarker.exists() || findOnnxFile(target) == null)) {
                runCatching {
                    copyAssetTree(appCtx, ASSET_BARRON_DIR, target)
                    ensureTokensFile(target)
                    bundledMarker.writeText("ok")
                }
            }
        }
    }

    fun inspectStatus(context: Context): OfflineVoiceStatus {
        val appCtx = context.applicationContext
        val runtimeOk = isSherpaRuntimePresent()
        val defaultReady = runtimeOk && (
            findOnnxFile(defaultNeuralDir(appCtx)) != null ||
                hasBundledAsset(appCtx, ASSET_DEFAULT_DIR)
            )
        val barronDir = barronVoiceDir(appCtx)
        val barronOnnx = findOnnxFile(barronDir)
        val barronReady = runtimeOk && (barronOnnx != null || hasBundledAsset(appCtx, ASSET_BARRON_DIR))
        val barronLabel = when {
            barronOnnx != null -> readManifestLabel(barronDir) ?: barronOnnx.nameWithoutExtension
            hasBundledAsset(appCtx, ASSET_BARRON_DIR) -> "Built-In Barron Custom Voice"
            else -> ""
        }

        val summary = when {
            barronReady && defaultReady ->
                "100% Offline Neural Voices Active • Custom Barron Voice ($barronLabel) Ready"
            barronReady ->
                "Custom Barron Offline Voice ($barronLabel) Ready"
            defaultReady ->
                "Built-In Offline Human Voices Active (All 6 Bartenders • Works in Airplane Mode)"
            else ->
                "Using Phone System Voice • Import a .ftapvoice pack or install offline voice engine"
        }

        return OfflineVoiceStatus(
            runtimeBundled = runtimeOk,
            defaultNeuralReady = defaultReady,
            barronCustomReady = barronReady,
            barronVoiceLabel = barronLabel,
            summary = summary
        )
    }

    /**
     * Imports a user-selected .ftapvoice / .zip archive (or standalone .onnx file) into The Orange Barron's
     * private offline voice slot with strict zip-slip containment checks.
     */
    fun importBarronVoicePack(context: Context, uri: Uri): Result<String> = runCatching {
        val appCtx = context.applicationContext
        val rawName = File(resolveDisplayName(appCtx, uri)).name
        val ext = rawName.substringAfterLast('.', "").lowercase()

        val targetDir = barronVoiceDir(appCtx)
        val stagingDir = File(voicesRoot(appCtx), "orange_barron_staging_${System.currentTimeMillis()}")
        stagingDir.mkdirs()

        try {
            if (ext == "onnx") {
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "barron.onnx" }
                val dest = File(stagingDir, safeName)
                appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    copyBounded(input, dest, MAX_PACK_BYTES)
                } ?: throw IllegalStateException("Could not open selected voice file.")
            } else {
                // Treat .ftapvoice / .zip as ZIP archive
                val canonicalRoot = stagingDir.canonicalPath + File.separator
                var totalBytes = 0L
                appCtx.contentResolver.openInputStream(uri)?.use { rawIn ->
                    ZipInputStream(rawIn).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            val cleanEntry = entry.name.replace('\\', '/').trimStart('/')
                            if (cleanEntry.isEmpty() || cleanEntry.contains("__MACOSX")) {
                                zis.closeEntry()
                                continue
                            }
                            val outFile = File(stagingDir, cleanEntry)
                            if (!outFile.canonicalPath.startsWith(canonicalRoot)) {
                                throw SecurityException("Blocked unsafe path in voice archive: $cleanEntry")
                            }
                            if (entry.isDirectory) {
                                outFile.mkdirs()
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    val buf = ByteArray(16_384)
                                    while (true) {
                                        val n = zis.read(buf)
                                        if (n <= 0) break
                                        totalBytes += n
                                        if (totalBytes > MAX_PACK_BYTES) {
                                            throw IllegalStateException("Voice pack exceeds 260MB limit.")
                                        }
                                        fos.write(buf, 0, n)
                                    }
                                }
                            }
                            zis.closeEntry()
                        }
                    }
                } ?: throw IllegalStateException("Could not open selected voice pack.")

                // Flatten single top-level wrapper folder if the zip was zipped from a directory
                flattenSingleRootDir(stagingDir)
            }

            val onnx = findOnnxFile(stagingDir)
                ?: throw IllegalStateException("No .onnx voice model found inside $rawName.")
            ensureTokensFile(stagingDir)
            val tokensFile = File(stagingDir, "tokens.txt")
            if (!tokensFile.exists() || tokensFile.length() == 0L) {
                throw IllegalStateException("Missing tokens.txt (or Piper .onnx.json) inside voice pack.")
            }

            File(stagingDir, ".user_imported").writeText(rawName)

            // Atomically swap into orange_barron/
            if (targetDir.exists()) targetDir.deleteRecursively()
            if (!stagingDir.renameTo(targetDir)) {
                stagingDir.copyRecursively(targetDir, overwrite = true)
                stagingDir.deleteRecursively()
            }

            readManifestLabel(targetDir) ?: onnx.nameWithoutExtension
        } catch (t: Throwable) {
            runCatching { stagingDir.deleteRecursively() }
            throw t
        }
    }

    fun clearBarronVoicePack(context: Context) {
        val dir = barronVoiceDir(context)
        runCatching { if (dir.exists()) dir.deleteRecursively() }
    }

    fun findOnnxFile(dir: File): File? {
        if (!dir.exists() || !dir.isDirectory) return null
        val files = dir.listFiles()?.filter { it.isFile && it.extension.equals("onnx", ignoreCase = true) && it.length() > 1024L }.orEmpty()
        return files.firstOrNull { it.name.contains("fp16", ignoreCase = true) || it.name.contains("int8", ignoreCase = true) }
            ?: files.firstOrNull()
    }

    fun findEspeakDataDir(context: Context, primaryDir: File): File? {
        val local = File(primaryDir, "espeak-ng-data")
        if (local.exists() && local.isDirectory) return local
        val shared = File(defaultNeuralDir(context), "espeak-ng-data")
        if (shared.exists() && shared.isDirectory) return shared
        return null
    }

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

    /**
     * Pure-Kotlin converter: extracts Piper `.onnx.json` `"phoneme_id_map"` into `tokens.txt` lines (`<symbol> <id>`).
     */
    fun parsePiperPhonemeMapToTokens(rawJson: String): String {
        val body = SlangPackParser.extractObjectBody(rawJson, "phoneme_id_map") ?: return ""
        val entries = mutableListOf<Pair<Int, String>>()
        val pairRegex = Regex(""""((?:\\.|[^"\\])*)"\s*:\s*\[\s*(\d+)""")
        pairRegex.findAll(body).forEach { m ->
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

    /**
     * Pure-Kotlin 16-bit mono PCM WAV encoder for crisp MediaPlayer playback across all Android devices.
     */
    fun writePcm16Wav(samples: FloatArray, sampleRate: Int, outFile: File): File {
        val numSamples = samples.size
        val dataSize = numSamples * 2
        val totalSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = 1 (PCM)
            putShort(1) // NumChannels = 1 (Mono)
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcm = ByteArray(dataSize)
        var outIdx = 0
        for (i in 0 until numSamples) {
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

    private fun readManifestLabel(dir: File): String? {
        val manifest = File(dir, "voice_manifest.json")
        if (!manifest.exists()) return null
        val raw = runCatching { manifest.readText(Charsets.UTF_8) }.getOrNull() ?: return null
        return AiSwitchboardCore.extractJsonStringValue(raw, "name")?.takeIf { it.isNotBlank() }
    }

    private fun flattenSingleRootDir(stagingDir: File) {
        val children = stagingDir.listFiles()?.filterNot { it.name.startsWith(".") }.orEmpty()
        if (children.size == 1 && children[0].isDirectory) {
            val inner = children[0]
            inner.listFiles()?.forEach { f ->
                val dest = File(stagingDir, f.name)
                if (!f.renameTo(dest)) {
                    f.copyRecursively(dest, overwrite = true)
                    f.deleteRecursively()
                }
            }
            inner.deleteRecursively()
        }
    }

    private fun copyAssetTree(context: Context, assetPath: String, outDir: File) {
        val children = context.assets.list(assetPath).orEmpty()
        if (children.isEmpty()) {
            outDir.parentFile?.mkdirs()
            context.assets.open(assetPath).use { input ->
                FileOutputStream(outDir).use { fos -> input.copyTo(fos, 16_384) }
            }
        } else {
            outDir.mkdirs()
            for (child in children) {
                copyAssetTree(context, "$assetPath/$child", File(outDir, child))
            }
        }
    }

    private fun copyBounded(input: java.io.InputStream, dest: File, maxBytes: Long) {
        var total = 0L
        FileOutputStream(dest).use { fos ->
            val buf = ByteArray(16_384)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                total += n
                if (total > maxBytes) {
                    throw IllegalStateException("File exceeds ${maxBytes / (1024 * 1024)}MB safety cap.")
                }
                fos.write(buf, 0, n)
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_voice.ftapvoice"

    private fun unescapeJsonString(s: String): String {
        val sb = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                val next = s[i + 1]
                when (next) {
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
