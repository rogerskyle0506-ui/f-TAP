package com.theftap.engine

import android.content.Context
import android.os.Build
import com.theftap.model.ChipAiStatus

/**
 * TIER 1 ADAPTER: BUILT-IN CHIP AI (Android AICore / ML Kit GenAI Prompt API)
 * - Strictly foreground-only per Google AICore policy (never invoked by BlackoutService)
 * - Safely probes device AICore system package & optional ML Kit GenAI Prompt classes via reflection
 *   so builds stay 100% compatible on every Android phone (including non-AICore devices).
 */
class ChipAiAdapter(context: Context) {

    private val appCtx = context.applicationContext

    fun inspectStatus(inForeground: Boolean = true): ChipAiStatus {
        val aicoreInstalled = isPackageInstalled("com.google.android.aicore")
        val sdkPresent = isClassPresent("com.google.mlkit.genai.prompt.Generation") ||
            isClassPresent("com.google.mlkit.genai.prompt.Prompt")

        val summary = when {
            !inForeground -> "Phone AI pauses automatically in the background"
            aicoreInstalled && sdkPresent -> "On-device Phone AI ready"
            aicoreInstalled && !sdkPresent -> "Device AI hardware detected • Using Offline / Custom AI"
            else -> "Not available on this device — using Custom AI or Offline Engine"
        }

        return ChipAiStatus(
            aicoreInstalled = aicoreInstalled,
            promptSdkPresent = sdkPresent,
            foregroundEligible = inForeground,
            summary = summary
        )
    }

    fun isReadyForForeground(): Boolean {
        val st = inspectStatus(inForeground = true)
        return st.aicoreInstalled && st.promptSdkPresent
    }

    private fun isPackageInstalled(pkg: String): Boolean = runCatching {
        appCtx.packageManager.getPackageInfo(pkg, 0)
        true
    }.getOrDefault(false)

    private fun isClassPresent(className: String): Boolean = runCatching {
        Class.forName(className)
        true
    }.getOrDefault(false)
}
