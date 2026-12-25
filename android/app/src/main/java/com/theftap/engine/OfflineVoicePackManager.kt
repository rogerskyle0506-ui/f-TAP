package com.theftap.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.theftap.model.OfflineVoiceSlot
import com.theftap.model.OfflineVoiceStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Manages offline voice packs in private device storage (`filesDir/voices/`):
 * built-in multi-speaker voices, Orange Barron voice pack, and George Carlin voice pack.
 */
object OfflineVoicePackManager {

    private const val ASSET_DEFAULT_DIR = "voices/default_neural"
    private const val ASSET_BARRON_DIR = "voices/orange_barron"
    private const val ASSET_CARLIN_DIR = "voices/george_carlin"
    private const val MAX_PACK_BYTES = 260L * 1024L * 1024L
    private const val DOWNLOAD_CONNECT_TIMEOUT_MS = 12_000
    private const val DOWNLOAD_READ_TIMEOUT_MS = 35_000
    private const val MAX_REDIRECTS = 5

    const val DEFAULT_BARRON_PACK_URL =
        "https://github.com/rogerskyle0506-ui/f-TAP/releases/download/Voices/OrangeBarronVoice.zip"
    const val DEFAULT_CARLIN_PACK_URL =
        "https://github.com/rogerskyle0506-ui/f-TAP/releases/download/Voices/GeorgeCarlinVoice.zip"

    private val ALLOWED_DOWNLOAD_HOST_SUFFIXES = listOf("github.com", "githubusercontent.com")
    private val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._-]")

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

    fun defaultNeuralDir(context: Context): File = File(voicesRoot(context), "default_neural")
    fun barronVoiceDir(context: Context): File = File(voicesRoot(context), "orange_barron")
    fun carlinVoiceDir(context: Context): File = File(voicesRoot(context), "george_carlin")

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
            barronReady && carlinReady -> "100% Offline Voices Active • Barron + George Carlin Loaded"
            barronReady -> "100% Offline Active • Barron Loaded (Add Carlin for Male Cast)"
            carlinReady -> "100% Offline Active • George Carlin Loaded (Add Barron Voice)"
            defaultReady -> "Built-In Offline Human Voices Active • Auto-Install Barron & Carlin Below"
            else -> "Using Phone System Voice • Tap Auto-Install or Import ZIP"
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
            onProgress(1, "Connecting to Voices release...")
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

            onProgress(93, "Unpacking & preparing ${slot.displayName} for offline speech...")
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
                val safeName = rawName.replace(SAFE_FILENAME_REGEX, "_").ifBlank { "${slot.id}.onnx" }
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

    fun clearVoicePack(context: Context, slot: OfflineVoiceSlot) {
        val dir = slotDir(context, slot)
        runCatching { if (dir.exists()) dir.deleteRecursively() }
    }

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

        OnnxVoicePatcher.ensureTokensFile(dir)
        if (!File(dir, "voices.bin").exists()) {
            val piperJson = dir.listFiles()?.firstOrNull {
                it.isFile && it.name.endsWith(".onnx.json", ignoreCase = true)
            }
            OnnxVoicePatcher.ensurePiperOnnxMetadata(onnx, piperJson)
        }

        val updatedStamp = "${onnx.name}:${onnx.length()}:${onnx.lastModified()}"
        runCatching { marker.writeText(updatedStamp, Charsets.UTF_8) }
    }

    fun findOnnxFile(dir: File): File? {
        if (!dir.exists() || !dir.isDirectory) return null
        val files = dir.listFiles()?.filter {
            it.isFile && it.extension.equals("onnx", ignoreCase = true) && it.length() > 1024L
        }.orEmpty()
        return files.firstOrNull { it.name.contains("int8", ignoreCase = true) || it.name.contains("fp16", ignoreCase = true) }
            ?: files.firstOrNull()
    }

    fun findEspeakDataDir(context: Context, primaryDir: File): File? {
        val local = File(primaryDir, "espeak-ng-data")
        if (File(local, "phontab").exists()) return local
        val shared = File(defaultNeuralDir(context), "espeak-ng-data")
        if (File(shared, "phontab").exists()) return shared
        return null
    }

    // Delegated helpers preserving full API compatibility
    fun ensureTokensFile(dir: File) = OnnxVoicePatcher.ensureTokensFile(dir)
    fun ensurePiperOnnxMetadata(onnxFile: File, piperJsonFile: File?): Boolean =
        OnnxVoicePatcher.ensurePiperOnnxMetadata(onnxFile, piperJsonFile)
    fun readExistingOnnxMetadataKeys(onnxFile: File): Set<String> =
        OnnxVoicePatcher.readExistingOnnxMetadataKeys(onnxFile)
    fun parsePiperPhonemeMapToTokens(rawJson: String): String =
        OnnxVoicePatcher.parsePiperPhonemeMapToTokens(rawJson)
    fun writePcm16Wav(samples: FloatArray, sampleRate: Int, outFile: File, trailingSilenceMs: Int = 0): File =
        OnnxVoicePatcher.writePcm16Wav(samples, sampleRate, outFile, trailingSilenceMs)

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
}
