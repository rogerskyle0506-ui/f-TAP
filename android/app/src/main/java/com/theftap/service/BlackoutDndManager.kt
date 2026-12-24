package com.theftap.service

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import com.theftap.MainActivity
import com.theftap.model.TavernMode

/**
 * PHASE 10.9: TOTAL-SILENCE DO NOT DISTURB + RED ROPE BYPASS CONTROLLER
 * - When Last Call (Blackout) is armed:
 *   1. Locks Android Do Not Disturb so NO third-party texts, calls, or chimes can wake the user.
 *   2. Explicitly whitelists f-TAP's Red Rope Priority Channels (VIP, Safe Word, 3x Emergency,
 *      and Morning Sobriety Alarm) via `allowPriorityChannels(true)` (API 35+) and
 *      `setBypassDnd(true)` so ONLY people past the velvet rope can break through!
 * - When switching back to Open Bar or On the Clock:
 *   Cleanly disengages f-TAP's DND rule (or restores the prior interruption filter on API < 35).
 */
object BlackoutDndManager {

    private const val PREFS_NAME = "theftap_dnd_state"
    private const val KEY_ZEN_RULE_ID = "automatic_zen_rule_id"
    private const val KEY_SAVED_FILTER = "saved_interruption_filter"
    private const val KEY_WE_ENABLED_LEGACY = "we_enabled_legacy_dnd"

    private const val RULE_NAME = "The F-Tap • Last Call"
    private val CONDITION_URI: Uri = Uri.parse("condition://com.theftap/last_call_blackout")

    fun hasDndAccess(context: Context): Boolean {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        return nm.isNotificationPolicyAccessGranted
    }

    /**
     * Synchronizes Android Do Not Disturb with the active TavernMode.
     * Safe to call from MainActivity, LastCallTileService, SobrietyAlarmActivity, or BlackoutStore.
     */
    fun syncDndForMode(context: Context, mode: TavernMode): Boolean {
        val appCtx = context.applicationContext
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false

        // Always make sure Red Rope DND-bypass channels exist with setBypassDnd(true)
        BartenderNotifier.ensureChannels(appCtx)

        if (!nm.isNotificationPolicyAccessGranted) {
            return false
        }

        val shouldLock = (mode == TavernMode.LAST_CALL)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            syncAutomaticZenRuleApi35(appCtx, nm, shouldLock)
        } else {
            syncLegacyDnd(appCtx, nm, shouldLock)
        }
    }

    private fun syncAutomaticZenRuleApi35(
        appCtx: Context,
        nm: NotificationManager,
        active: Boolean
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return false
        return runCatching {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var ruleId = prefs.getString(KEY_ZEN_RULE_ID, null)

            // Build strict silence ZenPolicy with ONLY Alarms + f-TAP Red Rope Priority Channels allowed
            val zenPolicy = ZenPolicy.Builder()
                .disallowAllSounds()
                .allowAlarms(true)
                .allowCalls(ZenPolicy.PEOPLE_TYPE_NONE)
                .allowMessages(ZenPolicy.PEOPLE_TYPE_NONE)
                .allowRepeatCallers(false)
                .allowReminders(false)
                .allowEvents(false)
                .allowSystem(false)
                .allowPriorityChannels(true)
                .hideAllVisualEffects()
                .showFullScreenIntent(true)
                .build()

            val rule = AutomaticZenRule.Builder(RULE_NAME, CONDITION_URI)
                .setType(AutomaticZenRule.TYPE_BEDTIME)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setConfigurationActivity(ComponentName(appCtx, MainActivity::class.java))
                .setTriggerDescription("Silences all calls & texts while Last Call is armed; lets VIPs, Safe Words & 3x Emergencies break through.")
                .setZenPolicy(zenPolicy)
                .setEnabled(true)
                .build()

            // Reuse existing rule if present (check both saved ID and existing rules map)
            val existingRules = runCatching { nm.automaticZenRules }.getOrDefault(emptyMap())
            if (ruleId == null || !existingRules.containsKey(ruleId)) {
                ruleId = existingRules.entries.firstOrNull { (_, r) ->
                    r != null && (r.conditionId == CONDITION_URI || r.name == RULE_NAME)
                }?.key
            }

            if (ruleId != null) {
                runCatching { nm.updateAutomaticZenRule(ruleId, rule) }
            } else {
                ruleId = nm.addAutomaticZenRule(rule)
            }

            if (ruleId.isNullOrBlank()) return@runCatching false
            prefs.edit().putString(KEY_ZEN_RULE_ID, ruleId).apply()

            val condition = Condition(
                CONDITION_URI,
                if (active) "Last Call Blackout Active (Red Rope Armed)" else "Bar Open",
                if (active) Condition.STATE_TRUE else Condition.STATE_FALSE
            )
            nm.setAutomaticZenRuleState(ruleId, condition)
            true
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    private fun syncLegacyDnd(
        appCtx: Context,
        nm: NotificationManager,
        active: Boolean
    ): Boolean {
        return runCatching {
            val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (active) {
                if (!prefs.getBoolean(KEY_WE_ENABLED_LEGACY, false)) {
                    prefs.edit()
                        .putInt(KEY_SAVED_FILTER, nm.currentInterruptionFilter)
                        .putBoolean(KEY_WE_ENABLED_LEGACY, true)
                        .apply()
                }
                // Allow only alarms + channels with setBypassDnd(true) (Red Rope VIP/SafeWord/3x)
                val strictPolicy = NotificationManager.Policy(
                    NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS,
                    0,
                    0
                )
                runCatching { nm.setNotificationPolicy(strictPolicy) }
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
            } else if (prefs.getBoolean(KEY_WE_ENABLED_LEGACY, false)) {
                val restoreFilter = prefs.getInt(
                    KEY_SAVED_FILTER,
                    NotificationManager.INTERRUPTION_FILTER_ALL
                )
                nm.setInterruptionFilter(restoreFilter)
                prefs.edit().putBoolean(KEY_WE_ENABLED_LEGACY, false).apply()
            }
            true
        }.getOrDefault(false)
    }
}
