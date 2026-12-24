package com.theftap.service

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.core.content.ContextCompat
import com.theftap.data.BlackoutStore
import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.model.InterceptDisposition
import com.theftap.model.TavernMode

/**
 * PHASE 10.9: RED ROPE CALL BOUNCER (Android CallScreeningService)
 * - Active during LAST_CALL (Overnight Blackout).
 * - Checks VIP Velvet Rope (by contact name OR phone digits) & 3x Rapid Emergency Repeat (within 2 mins).
 * - Blocks & silences everyone else cleanly with ZERO ring, ZERO vibration, ZERO notification wake.
 * - For VIP & 3x Emergency callers: allows the call AND fires a DND-bypassing Red Rope Call Alert
 *   so their call rings right through Android's Do Not Disturb mode!
 */
class BlackoutCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        BlackoutStore.init(applicationContext)
        val config = BlackoutStore.config.value

        // Only screen incoming calls while Last Call (Blackout) is armed
        val isIncoming = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            callDetails.callDirection == Call.Details.DIRECTION_INCOMING
        } else {
            true
        }
        if (!isIncoming || config.mode != TavernMode.LAST_CALL) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty().trim()
        val displayName = resolveCallerName(callDetails, rawNumber)
        val callerLabel = displayName.ifBlank { rawNumber.ifBlank { "Private Caller" } }
        val repeatKey = BlackoutRules.normalizePhoneDigits(rawNumber).ifBlank { callerLabel }
        val analysis = ChaosScorer.analyzeText("Incoming phone call from $callerLabel")

        // 1. VIP Velvet Rope Whitelist (Name OR Phone Number match)
        if (BlackoutRules.isVipCaller(displayName, rawNumber, config.vipContacts)) {
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(false)
                    .setSilenceCall(false)
                    .build()
            )
            ChaosScorer.recordEvent(
                sender = callerLabel,
                sourceApp = "Phone Call",
                analysis = analysis,
                disposition = InterceptDisposition.BYPASSED_VIP,
                bartenderQuip = "VIP Call from $callerLabel — velvet rope opened & pierced DND!"
            )
            BartenderNotifier.postRedRopeCallAlert(
                context = applicationContext,
                character = config.character,
                caller = callerLabel,
                reason = "VIP Velvet Rope Call"
            )
            return
        }

        // 2. 3x Rapid Emergency Repeat Override (3 calls/pings in 2 minutes)
        val isEmergencyBurst = ChaosScorer.recordSenderPingAndCheckEmergency(repeatKey)
        if (config.emergencyRepeatBypass && isEmergencyBurst) {
            respondToCall(
                callDetails,
                CallResponse.Builder()
                    .setDisallowCall(false)
                    .setSilenceCall(false)
                    .build()
            )
            ChaosScorer.recordEvent(
                sender = callerLabel,
                sourceApp = "Phone Call",
                analysis = analysis,
                disposition = InterceptDisposition.BYPASSED_EMERGENCY_REPEAT,
                bartenderQuip = "3x emergency call override: $callerLabel broke through the red rope!"
            )
            BartenderNotifier.postRedRopeCallAlert(
                context = applicationContext,
                character = config.character,
                caller = callerLabel,
                reason = "3x Emergency Repeat Call"
            )
            return
        }

        // 3. BLOCK & SILENCE COMPLETELY — Zero ring, zero vibration, zero popup wake!
        val blockResponse = CallResponse.Builder()
            .setDisallowCall(true)
            .setRejectCall(true)
            .setSilenceCall(true)
            .setSkipNotification(true)
            .setSkipCallLog(false)
            .build()
        respondToCall(callDetails, blockResponse)

        ChaosScorer.recordEvent(
            sender = callerLabel,
            sourceApp = "Phone Call",
            analysis = analysis,
            disposition = InterceptDisposition.BLOCKED_LAST_CALL,
            bartenderQuip = "Silently bounced incoming call from $callerLabel behind the bar."
        )
        // Update silent collapsed summary ONLY (zero sound, zero vibration, zero wake)
        BartenderNotifier.postBouncerSummary(
            context = applicationContext,
            character = config.character,
            blockedCount = ChaosScorer.currentCount(),
            latestQuip = "Silently blocked call from $callerLabel."
        )
    }

    private fun resolveCallerName(callDetails: Call.Details, rawNumber: String): String {
        val fromTelecom = callDetails.callerDisplayName?.trim().orEmpty()
        if (fromTelecom.isNotEmpty()) return fromTelecom
        if (rawNumber.isBlank()) return ""

        val hasContactsPerm = ContextCompat.checkSelfPermission(
            applicationContext,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasContactsPerm) return ""

        return runCatching {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(rawNumber)
            )
            contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0).orEmpty().trim() else ""
            }.orEmpty()
        }.getOrDefault("")
    }
}
