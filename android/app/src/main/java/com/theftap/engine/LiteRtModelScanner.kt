package com.theftap.engine

import android.app.ActivityManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.theftap.model.LiteRtVaultStatus
import java.io.File

/**
 * PHASE 6 — TIER 2A: ON-DEVICE LITERT-LM MODEL VAULT
 * - Models live strictly in private filesDir/models/ (NEVER bundled in APK assets)
 * - Checks device RAM headroom (>= 6 GB recommended for 2B–4B quantized weights)
 * - Supports importing user-supplied .litertlm / .task / .bin weights cleanly via SAF
 */
class LiteRtModelScanner(context: Context) {

    private val appCtx = context.applicationContext
    private val allowedExt = setOf("litertlm", "task", "bin", "tflite")

    private fun modelsDir(): File {
        val dir = File(appCtx.filesDir, "models")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun inspectVault(selectedModel: String): LiteRtVaultStatus {
        val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val totalGb = mi.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
        val ramOk = totalGb >= 5.5

        val sdkPresent = runCatching {
            Class.forName("com.google.ai.edge.litertlm.Engine")
            true
        }.getOrDefault(false)

        val files = modelsDir().listFiles()
            ?.filter { it.isFile && it.extension.lowercase() in allowedExt && it.length() > 0L }
            ?.sortedBy { it.name.lowercase() }
            ?.map { it.name }
            .orEmpty()

        val active = when {
            selectedModel in files -> selectedModel
            files.isNotEmpty() -> files.first()
            else -> ""
        }

        val summary = when {
            files.isNotEmpty() && sdkPresent -> "Local model ready: $active (${"%.1f".format(totalGb)} GB RAM)"
            files.isNotEmpty() -> "Staged $active (${"%.1f".format(totalGb)} GB RAM) • Enable litertlm-android when ready"
            ramOk -> "${"%.1f".format(totalGb)} GB RAM available • Import a .litertlm / .task file or use Home PC Bridge"
            else -> "${"%.1f".format(totalGb)} GB RAM detected • Recommend Home PC Bridge (Tier 2) or Core Engine (Tier 3)"
        }

        return LiteRtVaultStatus(
            totalRamGb = totalGb,
            ramEligible = ramOk,
            litertSdkPresent = sdkPresent,
            installedModels = files,
            selectedModelFile = active,
            summary = summary
        )
    }

    fun importModelFromUri(uri: Uri): Result<String> = runCatching {
        val rawName = File(resolveDisplayName(uri)).name
        val ext = rawName.substringAfterLast('.', "").lowercase()
        val safeName = if (ext in allowedExt) {
            rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_").trimStart('.')
        } else {
            "local_model_${System.currentTimeMillis()}.litertlm"
        }.ifBlank { "local_model_${System.currentTimeMillis()}.litertlm" }

        val dir = modelsDir()
        val target = File(dir, safeName)
        if (!target.canonicalPath.startsWith(dir.canonicalPath + File.separator)) {
            throw SecurityException("Invalid model destination path")
        }
        try {
            appCtx.contentResolver.openInputStream(uri)?.use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output, bufferSize = 65_536)
                }
            } ?: throw IllegalStateException("Couldn't open selected model file.")
        } catch (t: Throwable) {
            runCatching { target.delete() }
            throw t
        }

        if (target.length() <= 0L) {
            target.delete()
            throw IllegalStateException("Selected model file was empty.")
        }
        safeName
    }

    fun clearVault() {
        modelsDir().listFiles()?.forEach { it.delete() }
    }

    private fun resolveDisplayName(uri: Uri): String {
        return runCatching {
            appCtx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "custom_model.litertlm"
    }
}
