package com.theftap.engine

import android.content.Context
import android.os.Build
import com.theftap.model.ChipAiStatus

/**
 * PHASE 6 — TIER 1 ADAPTER: BUILT-IN CHIP AI (Android AICore / ML Kit GenAI Prompt API)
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
            !inForeground -> "Tier 1 paused in background (AICore foreground-only rule)"
            aicoreInstalled && sdkPresent -> "Android AICore & GenAI Prompt SDK ready (Foreground)"
            aicoreInstalled && !sdkPresent -> "Android AICore detected on chip • Enable genai-prompt in Gradle to activate"
            else -> "No AICore NPU service on this phone (API ${Build.VERSION.SDK_INT}) — Auto-routing to Tier 2 / Tier 3"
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
