package com.theftap.engine

import android.content.Context
import com.theftap.model.SlangOtaPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Loads the weekly ~20KB slang_ota.json pack:
 * 1. Cached OTA pack in private filesDir (if previously fetched)
 * 2. Bundled offline asset (assets/dialects/slang_ota.json)
 * 3. Optional on-demand OTA fetch over HTTPS/HTTP from your GitHub Pages / Raw JSON endpoint.
 */
class SlangOtaClient(private val context: Context) {

    private val cacheFile: File
        get() = File(context.applicationContext.filesDir, "slang_ota_cache.json")

    fun loadActivePack(): SlangOtaPack {
        if (cacheFile.exists()) {
            val cached = runCatching { cacheFile.readText(Charsets.UTF_8) }.getOrNull()
            if (cached != null) {
                SlangPackParser.parse(cached, "Cached Weekly OTA")?.let { return it }
            }
        }
        val bundled = runCatching {
            context.applicationContext.assets.open("dialects/slang_ota.json")
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }
        }.getOrNull()
        if (bundled != null) {
            SlangPackParser.parse(bundled, "Bundled Weekly Pack")?.let { return it }
        }
        return SlangOtaPack()
    }

    suspend fun syncFromUrl(urlString: String): Result<SlangOtaPack> = withContext(Dispatchers.IO) {
        val cleanUrl = urlString.trim()
        if (cleanUrl.isEmpty()) {
            return@withContext Result.success(loadActivePack())
        }
        if (!AiSwitchboardCore.isTransportAllowed(cleanUrl)) {
            return@withContext Result.failure(SecurityException("OTA URL must use HTTPS (HTTP allowed on private LAN only)"))
        }

        runCatching {
            val conn = (URL(cleanUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 6_000
                readTimeout = 6_000
                instanceFollowRedirects = false
                requestMethod = "GET"
                setRequestProperty("User-Agent", "TheFTap-Android/1.0")
            }
            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    throw IllegalStateException("OTA server returned HTTP $code")
                }
                val bytes = conn.inputStream.use { input ->
                    val buffer = ByteArray(SlangPackParser.MAX_OTA_BYTES + 1)
                    var total = 0
                    while (total < buffer.size) {
                        val read = input.read(buffer, total, buffer.size - total)
                        if (read <= 0) break
                        total += read
                    }
                    if (total > SlangPackParser.MAX_OTA_BYTES) {
                        throw IllegalStateException("OTA pack exceeds 24KB safety limit")
                    }
                    buffer.copyOf(total)
                }
                val raw = bytes.toString(Charsets.UTF_8)
                val parsed = SlangPackParser.parse(raw, "Live Weekly OTA")
                    ?: throw IllegalStateException("Invalid slang_ota.json payload")
                cacheFile.writeText(raw, Charsets.UTF_8)
                parsed
            } finally {
                conn.disconnect()
            }
        }
    }

    fun clearOtaCache(): SlangOtaPack {
        runCatching { if (cacheFile.exists()) cacheFile.delete() }
        return loadActivePack()
    }
}
