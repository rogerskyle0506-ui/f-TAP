package com.theftap.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.theftap.model.OfflineVoiceSlot
import com.theftap.model.OfflineVoiceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

/**
 * Manages 100% offline neural voice models stored privately on-device:
 * - `filesDir/voices/default_neural/`: Built-in multi-voice human neural engine unpacked from APK assets
 * - `filesDir/voices/orange_barron/`: Custom offline Orange Barron (Trump) Piper VITS voice pack
 * - `filesDir/voices/george_carlin/`: Custom offline George Carlin Piper VITS voice pack for male bartenders
 *
 * Includes a pure-Kotlin ONNX protobuf metadata patcher so raw Piper `.onnx` + `.onnx.json` zips
 * work immediately inside sherpa-onnx without crashing.
 */
object OfflineVoicePackManager {

    private const val ASSET_DEFAULT_DIR = "voices/default_neural"
    private const val ASSET_BARRON_DIR = "voices/orange_barron"
    private const val ASSET_CARLIN_DIR = "voices/george_carlin"
    private const val MAX_PACK_BYTES = 260L * 1024L * 1024L // 260 MB safety cap
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 12_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 35_000
    private const val MAX_REDIRECTS = 5

    const val DEFAULT_BARRON_PACK_URL =
        "https://github.com/rogerskyle0506-ui/f-TAP/releases/download/Voices/OrangeBarronVoice.zip"
    const val DEFAULT_CARLIN_PACK_URL =
        "https://github.com/rogerskyle0506-ui/f-TAP/releases/download/Voices/GeorgeCarlinVoice.zip"

    private val ALLOWED_DOWNLOAD_HOST_SUFFIXES = listOf(
        "github.com",
        "githubusercontent.com"
    )

    fun defaultUrlForSlot(slot: OfflineVoiceSlot): String = when (slot) {
        OfflineVoiceSlot.BARRON -> DEFAULT_BARRON_PACK_URL
        OfflineVoiceSlot.CARLIN -> DEFAULT_CARLIN_PACK_URL
    }

    fun isTrustedHttpsVoiceUrl(rawUrl: String): Boolean {
        val parsed = runCatching { URL(rawUrl.trim()) }.getOrNull() ?: return false
        if (!parsed.protocol.equals("https", ignoreCase = true)) return false
        val host = parsed.host.orEmpty().lowercase()
        if (host.isEmpty()) return false
        return ALLOWED_DOWNLOAD_HOST_SUFFIXES.any { suffix ->
            host == suffix || host.endsWith(".$suffix")
        }
    }

    fun voicesRoot(context: Context): File =
        File(context.applicationContext.filesDir, "voices").apply { if (!exists()) mkdirs() }

    fun defaultNeuralDir(context: Context): File =
        File(voicesRoot(context), "default_neural")

    fun barronVoiceDir(context: Context): File =
        File(voicesRoot(context), "orange_barron")

    fun carlinVoiceDir(context: Context): File =
        File(voicesRoot(context), "george_carlin")

    fun slotDir(context: Context, slot: OfflineVoiceSlot): File = when (slot) {
        OfflineVoiceSlot.BARRON -> barronVoiceDir(context)
        OfflineVoiceSlot.CARLIN -> carlinVoiceDir(context)
    }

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
            val espeakCheck = File(target, "espeak-ng-data/phontab")
            if (!marker.exists() || findOnnxFile(target) == null || !espeakCheck.exists()) {
                runCatching {
                    copyAssetTree(appCtx, ASSET_DEFAULT_DIR, target)
                    marker.writeText("ok")
                }
            }
        }
        extractOptionalBundledSlot(appCtx, ASSET_BARRON_DIR, barronVoiceDir(appCtx))
        extractOptionalBundledSlot(appCtx, ASSET_CARLIN_DIR, carlinVoiceDir(appCtx))
    }

    private fun extractOptionalBundledSlot(appCtx: Context, assetDir: String, target: File) {
        if (!hasBundledAsset(appCtx, assetDir)) return
        val userMarker = File(target, ".user_imported")
        val bundledMarker = File(target, ".extracted_v1")
        if (!userMarker.exists() && (!bundledMarker.exists() || findOnnxFile(target) == null)) {
            runCatching {
                copyAssetTree(appCtx, assetDir, target)
                prepareVoiceDirectoryForSherpa(target)
                bundledMarker.writeText("ok")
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
            hasBundledAsset(appCtx, ASSET_BARRON_DIR) -> "Built-In Barron Voice"
            else -> ""
        }

        val carlinDir = carlinVoiceDir(appCtx)
        val carlinOnnx = findOnnxFile(carlinDir)
        val carlinReady = runtimeOk && (carlinOnnx != null || hasBundledAsset(appCtx, ASSET_CARLIN_DIR))
        val carlinLabel = when {
            carlinOnnx != null -> readManifestLabel(carlinDir) ?: carlinOnnx.nameWithoutExtension
            hasBundledAsset(appCtx, ASSET_CARLIN_DIR) -> "Built-In Carlin Voice"
            else -> ""
        }

        val summary = when {
            barronReady && carlinReady ->
                "100% Offline Voices Active • Barron + George Carlin Loaded"
            barronReady ->
                "100% Offline Active • Barron Loaded (Add Carlin for Male Cast)"
            carlinReady ->
                "100% Offline Active • George Carlin Loaded (Add Barron Voice)"
            defaultReady ->
                "Built-In Offline Human Voices Active • Auto-Install Barron & Carlin Below"
            else ->
                "Using Phone System Voice • Tap Auto-Install or Import ZIP"
        }

        return OfflineVoiceStatus(
            runtimeBundled = runtimeOk,
            defaultNeuralReady = defaultReady,
            barronCustomReady = barronReady,
            barronVoiceLabel = barronLabel,
            carlinCustomReady = carlinReady,
            carlinVoiceLabel = carlinLabel,
            summary = summary
        )
    }

    /**
     * Automated 1-tap background downloader for official GitHub Release voice packs.
     * Follows HTTPS redirects strictly across GitHub's official release hosts, verifies size caps,
     * unpacks, patches Piper ONNX metadata, and deletes the temporary archive automatically.
     */
    suspend fun downloadAndInstallVoicePack(
        context: Context,
        slot: OfflineVoiceSlot,
        rawUrl: String = defaultUrlForSlot(slot),
        onProgress: (percent: Int, statusText: String) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val startUrl = rawUrl.trim()
        if (!isTrustedHttpsVoiceUrl(startUrl)) {
            return@withContext Result.failure(SecurityException("Only official HTTPS GitHub voice URLs are allowed."))
        }

        val tempZip = File(appCtx.cacheDir, "ftap_dl_${slot.id}_${System.currentTimeMillis()}.zip")
        try {
            onProgress(1, "Connecting to Rabbit Productions Voices release...")
            val conn = openFollowedHttpsConnection(startUrl)
            try {
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                var lastReportedPct = -1
                conn.inputStream.use { input ->
                    FileOutputStream(tempZip).use { fos ->
                        val buf = ByteArray(32_768)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            downloaded += n
                            if (downloaded > MAX_PACK_BYTES) {
                                throw IllegalStateException("Download exceeded 260MB safety cap.")
                            }
                            fos.write(buf, 0, n)
                            val dlMb = downloaded / (1024.0 * 1024.0)
                            val pct = if (totalBytes > 0L) {
                                ((downloaded * 90L) / totalBytes).toInt().coerceIn(2, 90)
                            } else {
                                ((dlMb / 110.0) * 85.0).toInt().coerceIn(5, 85)
                            }
                            if (pct != lastReportedPct) {
                                lastReportedPct = pct
                                val label = if (totalBytes > 0L) {
                                    val totMb = totalBytes / (1024.0 * 1024.0)
                                    "Downloading ${slot.displayName}... %.1f / %.1f MB".format(dlMb, totMb)
                                } else {
                                    "Downloading ${slot.displayName}... %.1f MB".format(dlMb)
                                }
                                onProgress(pct, label)
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            onProgress(93, "Unpacking & patching ${slot.displayName} for offline speech...")
            val installedName = FileInputStream(tempZip).use { fis ->
                installFromZipStream(
                    context = appCtx,
                    slot = slot,
                    rawIn = fis,
                    displayName = "${slot.displayName} (Offline)"
                )
            }
            onProgress(100, "${slot.displayName} ready 100% offline!")
            Result.success(installedName)
        } catch (t: Throwable) {
            Result.failure(t)
        } finally {
            runCatching { tempZip.delete() }
        }
    }

    fun importVoicePackFromUri(context: Context, slot: OfflineVoiceSlot, uri: Uri): Result<String> = runCatching {
        val appCtx = context.applicationContext
        val rawName = File(resolveDisplayName(appCtx, uri)).name
        val ext = rawName.substringAfterLast('.', "").lowercase()

        if (ext == "onnx") {
            val stagingDir = File(voicesRoot(appCtx), "${slot.id}_staging_${System.currentTimeMillis()}")
            stagingDir.mkdirs()
            try {
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "${slot.id}.onnx" }
                val dest = File(stagingDir, safeName)
                appCtx.contentResolver.openInputStream(uri)?.use { input ->
                    copyBounded(input, dest, MAX_PACK_BYTES)
                } ?: throw IllegalStateException("Could not open selected voice file.")
                finalizeStagedVoiceDir(appCtx, slot, stagingDir, rawName)
            } catch (t: Throwable) {
                runCatching { stagingDir.deleteRecursively() }
                throw t
            }
        } else {
            appCtx.contentResolver.openInputStream(uri)?.use { rawIn ->
                installFromZipStream(appCtx, slot, rawIn, rawName)
            } ?: throw IllegalStateException("Could not open selected voice archive.")
        }
    }

    // Legacy compatibility wrappers
    fun importBarronVoicePack(context: Context, uri: Uri): Result<String> =
        importVoicePackFromUri(context, OfflineVoiceSlot.BARRON, uri)

    fun clearVoicePack(context: Context, slot: OfflineVoiceSlot) {
        val dir = slotDir(context, slot)
        runCatching { if (dir.exists()) dir.deleteRecursively() }
    }

    fun clearBarronVoicePack(context: Context) = clearVoicePack(context, OfflineVoiceSlot.BARRON)

    private fun installFromZipStream(
        context: Context,
        slot: OfflineVoiceSlot,
        rawIn: InputStream,
        displayName: String
    ): String {
        val stagingDir = File(voicesRoot(context), "${slot.id}_staging_${System.currentTimeMillis()}")
        stagingDir.mkdirs()
        try {
            val canonicalRoot = stagingDir.canonicalPath + File.separator
            var totalBytes = 0L
            ZipInputStream(BufferedInputStream(rawIn, 32_768)).use { zis ->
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
                            val buf = ByteArray(32_768)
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
            flattenSingleRootDir(stagingDir)
            return finalizeStagedVoiceDir(context, slot, stagingDir, displayName)
        } catch (t: Throwable) {
            runCatching { stagingDir.deleteRecursively() }
            throw t
        }
    }

    private fun finalizeStagedVoiceDir(
        context: Context,
        slot: OfflineVoiceSlot,
        stagingDir: File,
        sourceLabel: String
    ): String {
        val onnx = findOnnxFile(stagingDir)
            ?: throw IllegalStateException("No .onnx voice model found inside $sourceLabel.")

        // Auto-generate tokens.txt AND auto-patch missing sherpa-onnx Piper metadata_props directly in .onnx!
        prepareVoiceDirectoryForSherpa(stagingDir)

        val tokensFile = File(stagingDir, "tokens.txt")
        if (!tokensFile.exists() || tokensFile.length() == 0L) {
            throw IllegalStateException("Missing tokens.txt (or Piper .onnx.json) inside voice pack.")
        }

        File(stagingDir, ".user_imported").writeText(sourceLabel)

        val targetDir = slotDir(context, slot)
        if (targetDir.exists()) targetDir.deleteRecursively()
        if (!stagingDir.renameTo(targetDir)) {
            stagingDir.copyRecursively(targetDir, overwrite = true)
            stagingDir.deleteRecursively()
        }

        return readManifestLabel(targetDir) ?: onnx.nameWithoutExtension
    }

    /**
     * Ensures BOTH `tokens.txt` AND sherpa-onnx required VITS ONNX `metadata_props` exist in [dir].
     * Uses a fast `.sherpa_ready_v1` fingerprint so already-patched 100 MB `.onnx` models return in <1ms!
     */
    fun prepareVoiceDirectoryForSherpa(dir: File) {
        val onnx = findOnnxFile(dir) ?: return
        val tokensFile = File(dir, "tokens.txt")
        val marker = File(dir, ".sherpa_ready_v1")
        val expectedStamp = "${onnx.name}:${onnx.length()}:${onnx.lastModified()}"

        if (tokensFile.exists() && tokensFile.length() > 16L &&
            marker.exists() && runCatching { marker.readText(Charsets.UTF_8).trim() }.getOrNull() == expectedStamp
        ) {
            return
        }

        ensureTokensFile(dir)
        // Only patch VITS/Piper models (skip KittenTTS multi-speaker models which have voices.bin)
        if (!File(dir, "voices.bin").exists()) {
            val piperJson = dir.listFiles()?.firstOrNull {
                it.isFile && it.name.endsWith(".onnx.json", ignoreCase = true)
            }
            ensurePiperOnnxMetadata(onnx, piperJson)
        }

        val updatedStamp = "${onnx.name}:${onnx.length()}:${onnx.lastModified()}"
        runCatching { marker.writeText(updatedStamp, Charsets.UTF_8) }
    }

    fun findOnnxFile(dir: File): File? {
        if (!dir.exists() || !dir.isDirectory) return null
        val files = dir.listFiles()?.filter {
            it.isFile && it.extension.equals("onnx", ignoreCase = true) && it.length() > 1024L
        }.orEmpty()
        return files.firstOrNull { it.name.contains("fp16", ignoreCase = true) || it.name.contains("int8", ignoreCase = true) }
            ?: files.firstOrNull()
    }

    fun findEspeakDataDir(context: Context, primaryDir: File): File? {
        val local = File(primaryDir, "espeak-ng-data")
        if (File(local, "phontab").exists()) return local
        val shared = File(defaultNeuralDir(context), "espeak-ng-data")
        if (File(shared, "phontab").exists()) return shared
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
     * Pure-Kotlin ONNX Protobuf Metadata Patcher:
     * Raw Piper `.onnx` files do not include sherpa-onnx's required `metadata_props` (field 14 of `ModelProto`),
     * causing `sherpa-onnx` C++ to exit natively with "sample_rate does not exist in the metadata".
     *
     * This method streams through top-level protobuf fields in O(1) RAM, checks which keys already exist,
     * and appends ONLY the missing `metadata_props` entries in valid Protobuf wire format.
     */
    fun ensurePiperOnnxMetadata(onnxFile: File, piperJsonFile: File?): Boolean {
        if (!onnxFile.exists() || onnxFile.length() < 16L) return false
        val existingKeys = readExistingOnnxMetadataKeys(onnxFile)

        val jsonRaw = piperJsonFile?.takeIf { it.exists() }?.runCatching { readText(Charsets.UTF_8) }?.getOrNull().orEmpty()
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

    /**
     * Streams top-level fields of an ONNX ModelProto file using a tiny 64 KB buffer to collect all
     * existing `metadata_props` (field 14, wire type 2) keys without loading the model into RAM.
     */
    fun readExistingOnnxMetadataKeys(onnxFile: File): Set<String> {
        val keys = LinkedHashSet<String>()
        runCatching {
            BufferedInputStream(FileInputStream(onnxFile), 65_536).use { input ->
                while (true) {
                    val tag = readVarintOrNull(input) ?: break
                    val fieldNumber = (tag ushr 3).toInt()
                    val wireType = (tag and 0x07L).toInt()
                    when (wireType) {
                        0 -> {
                            // Varint
                            if (readVarintOrNull(input) == null) break
                        }
                        1 -> {
                            // 64-bit fixed
                            if (!skipFully(input, 8L)) break
                        }
                        2 -> {
                            // Length-delimited
                            val len = readVarintOrNull(input) ?: break
                            if (len < 0L) break
                            if (fieldNumber == 14 && len <= 65_536L) {
                                val bytes = readExactBytes(input, len.toInt()) ?: break
                                parseStringStringEntryKey(bytes)?.let { keys.add(it) }
                            } else {
                                if (!skipFully(input, len)) break
                            }
                        }
                        5 -> {
                            // 32-bit fixed
                            if (!skipFully(input, 4L)) break
                        }
                        else -> break // Invalid/unsupported wire type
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
        writeVarint(outer, ((14L shl 3) or 2L)) // ModelProto.metadata_props = field 14, wire type 2 (0x72)
        writeVarint(outer, entryBytes.size.toLong())
        outer.write(entryBytes)
        return outer.toByteArray()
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
            if (b == -1) return if (shift == 0) null else null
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

    private fun openFollowedHttpsConnection(initialUrl: String): HttpURLConnection {
        var currentUrl = initialUrl
        for (hop in 0..MAX_REDIRECTS) {
            if (!isTrustedHttpsVoiceUrl(currentUrl)) {
                throw SecurityException("Blocked redirect to untrusted host.")
            }
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = DOWNLOAD_CONNECT_TIMEOUT_MS
                readTimeout = DOWNLOAD_READ_TIMEOUT_MS
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "TheFTap-Android/1.2")
                setRequestProperty("Accept", "application/octet-stream, */*")
            }
            val code = conn.responseCode
            if (code in listOf(301, 302, 303, 307, 308)) {
                val loc = conn.getHeaderField("Location").orEmpty().trim()
                conn.disconnect()
                if (loc.isEmpty()) throw IllegalStateException("Empty redirect from voice host.")
                currentUrl = URL(URL(currentUrl), loc).toString()
                continue
            }
            if (code !in 200..299) {
                conn.disconnect()
                throw IllegalStateException("Download failed (HTTP $code).")
            }
            return conn
        }
        throw IllegalStateException("Too many redirects while downloading voice pack.")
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
     * Pure-Kotlin 16-bit mono PCM WAV encoder with optional trailing silence padding so Android's
     * audio mixer never clips the final words at the end of a sentence.
     */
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
        // Remaining bytes in `pcm` are already 0x00 (clean silence tail)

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

    private fun copyBounded(input: InputStream, dest: File, maxBytes: Long) {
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
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_voice.zip"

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
