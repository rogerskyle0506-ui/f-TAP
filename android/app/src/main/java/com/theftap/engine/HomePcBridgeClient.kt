package com.theftap.engine

import com.theftap.model.PcBridgeStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * PHASE 6 & 8 (HARDENED) — TIER 2B: PERSONAL HOME PC BRIDGE (LOCAL WI-FI OLLAMA & LM STUDIO)
 * - Enforces cleartext HTTP strictly to private LAN/loopback IPs (public endpoints require HTTPS)
 * - Caps HTTP response reads at 128 KB to prevent memory exhaustion / OOM from misconfigured servers
 * - Zero cloud servers, zero API subscriptions, snappy timeouts for instant Tier 3 fallback
 */
object HomePcBridgeClient {

    private const val PING_TIMEOUT_MS = 3_500
    private const val CHAT_CONNECT_TIMEOUT_MS = 4_000
    private const val CHAT_READ_TIMEOUT_MS = 18_000
    private const val MAX_RESPONSE_BYTES = 131_072 // 128 KB safety cap

    suspend fun pingAndDiscoverModels(rawBaseUrl: String, apiKey: String = "ollama"): PcBridgeStatus =
        withContext(Dispatchers.IO) {
            val base = AiSwitchboardCore.normalizeBridgeBaseUrl(rawBaseUrl)
            if (base.isEmpty()) {
                return@withContext PcBridgeStatus(
                    normalizedUrl = "",
                    reachable = false,
                    summary = "Enter your Home PC Ollama (:11434) or LM Studio (:1234) LAN URL"
                )
            }
            if (!AiSwitchboardCore.isTransportAllowed(base)) {
                return@withContext PcBridgeStatus(
                    normalizedUrl = base,
                    reachable = false,
                    summary = "Security block: HTTP only allowed on local Wi-Fi LAN (use HTTPS for public hosts)"
                )
            }

            val startMs = System.currentTimeMillis()
            val modelsResult = fetchJson("$base/models", apiKey, PING_TIMEOUT_MS)
            val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)

            modelsResult.fold(
                onSuccess = { body ->
                    val models = AiSwitchboardCore.extractModelIds(body)
                    PcBridgeStatus(
                        normalizedUrl = base,
                        reachable = true,
                        lastLatencyMs = latency,
                        discoveredModels = models,
                        summary = if (models.isNotEmpty()) {
                            "Connected in ${latency}ms • Found ${models.size} model(s)"
                        } else {
                            "Connected in ${latency}ms • Server live (type your model tag below)"
                        }
                    )
                },
                onFailure = { err ->
                    val rootBase = base.removeSuffix("/v1")
                    val ollamaTags = fetchJson("$rootBase/api/tags", apiKey, PING_TIMEOUT_MS)
                    val tagLatency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                    ollamaTags.fold(
                        onSuccess = { tagBody ->
                            val models = AiSwitchboardCore.extractModelIds(tagBody)
                            PcBridgeStatus(
                                normalizedUrl = base,
                                reachable = true,
                                lastLatencyMs = tagLatency,
                                discoveredModels = models,
                                summary = "Ollama live (${tagLatency}ms) • ${models.size} model(s) ready"
                            )
                        },
                        onFailure = {
                            PcBridgeStatus(
                                normalizedUrl = base,
                                reachable = false,
                                lastLatencyMs = latency,
                                discoveredModels = emptyList(),
                                summary = "Unreachable (${err.localizedMessage ?: "check PC IP & firewall"}) — using Tier 3 fallback"
                            )
                        }
                    )
                }
            )
        }

    suspend fun generateReply(
        rawBaseUrl: String,
        modelName: String,
        systemPrompt: String,
        userPrompt: String,
        apiKey: String = "ollama"
    ): Result<Pair<String, Long>> = withContext(Dispatchers.IO) {
        val base = AiSwitchboardCore.normalizeBridgeBaseUrl(rawBaseUrl)
        if (base.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Home PC Bridge URL is blank."))
        }
        if (!AiSwitchboardCore.isTransportAllowed(base)) {
            return@withContext Result.failure(SecurityException("Cleartext HTTP blocked for non-LAN host."))
        }

        val startMs = System.currentTimeMillis()
        runCatching {
            val payload = AiSwitchboardCore.buildOpenAiChatRequestJson(
                model = modelName.ifBlank { "llama3.2" },
                systemPrompt = systemPrompt,
                userPrompt = userPrompt
            )
            val conn = (URL("$base/chat/completions").openConnection() as HttpURLConnection).apply {
                connectTimeout = CHAT_CONNECT_TIMEOUT_MS
                readTimeout = CHAT_READ_TIMEOUT_MS
                instanceFollowRedirects = false
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Authorization", "Bearer ${apiKey.ifBlank { "ollama" }}")
                setRequestProperty("User-Agent", "TheFTap-Android/0.8")
            }
            try {
                conn.outputStream.use { out ->
                    out.write(payload.toByteArray(Charsets.UTF_8))
                }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val responseBody = stream?.use { readBoundedUtf8(it, MAX_RESPONSE_BYTES) }.orEmpty()

                if (code !in 200..299) {
                    throw IllegalStateException("HTTP $code from Home PC Bridge")
                }

                val parsed = AiSwitchboardCore.extractOpenAiReplyText(responseBody)
                    ?: throw IllegalStateException("Empty completion from Home PC Bridge")
                val latency = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                parsed to latency
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun fetchJson(urlStr: String, apiKey: String, timeoutMs: Int): Result<String> = runCatching {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = false
            requestMethod = "GET"
            setRequestProperty("Authorization", "Bearer ${apiKey.ifBlank { "ollama" }}")
            setRequestProperty("User-Agent", "TheFTap-Android/0.8")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.use { readBoundedUtf8(it, MAX_RESPONSE_BYTES) }
        } finally {
            conn.disconnect()
        }
    }

    private fun readBoundedUtf8(input: InputStream, maxBytes: Int): String {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4_096)
        var total = 0
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            total += n
            if (total > maxBytes) {
                throw IllegalStateException("Response exceeded ${maxBytes / 1024}KB safety cap")
            }
            out.write(buf, 0, n)
        }
        return out.toString(Charsets.UTF_8.name())
    }
}
