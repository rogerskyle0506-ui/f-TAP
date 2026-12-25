package com.theftap.service

import android.app.AutomaticZenRule
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Build
import android.service.notification.Condition
import android.service.notification.ZenPolicy
import androidx.annotation.RequiresApi
import com.theftap.MainActivity
import com.theftap.model.TavernMode

/**
 * TOTAL-SILENCE DO NOT DISTURB + RED ROPE BYPASS CONTROLLER
 * - Android 15+ (API 35+) AutomaticZenRule.Builder code is isolated inside `@RequiresApi(35)`
 *   Api35ZenBridge so ART on Android 8–14 never verifies API 35 classes even under R8 minification.
 * - All Binder IPC calls are wrapped in runCatching so OEM quirks never crash the app.
 */
object BlackoutDndManager {

    private const val PREFS_NAME = "theftap_dnd_state"
    private const val KEY_ZEN_RULE_ID = "automatic_zen_rule_id"
    private const val KEY_SAVED_FILTER = "saved_interruption_filter"
    private const val KEY_WE_ENABLED_LEGACY = "we_enabled_legacy_dnd"

    private const val RULE_NAME = "The F-Tap • Last Call"
    private val CONDITION_URI: Uri = Uri.parse("condition://com.theftap/last_call_blackout")

    fun hasDndAccess(context: Context): Boolean {
        return runCatching {
            val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.isNotificationPolicyAccessGranted == true
        }.getOrDefault(false)
    }

    fun syncDndForMode(context: Context, mode: TavernMode): Boolean {
        return runCatching {
            val appCtx = context.applicationContext
            val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return@runCatching false

            BartenderNotifier.ensureChannels(appCtx)

            if (!nm.isNotificationPolicyAccessGranted) {
                return@runCatching false
            }

            val shouldLock = (mode == TavernMode.LAST_CALL)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                Api35ZenBridge.sync(appCtx, nm, shouldLock, PREFS_NAME, KEY_ZEN_RULE_ID, RULE_NAME, CONDITION_URI)
            } else {
                syncLegacyDnd(appCtx, nm, shouldLock)
            }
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

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private object Api35ZenBridge {
    fun sync(
        appCtx: Context,
        nm: NotificationManager,
        active: Boolean,
        prefsName: String,
        keyZenRuleId: String,
        ruleName: String,
        conditionUri: Uri
    ): Boolean {
        return runCatching {
            val prefs = appCtx.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            var ruleId = prefs.getString(keyZenRuleId, null)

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
                .showInNotificationList(true)
                .showStatusBarIcons(true)
                .build()

            val rule = AutomaticZenRule.Builder(ruleName, conditionUri)
                .setType(AutomaticZenRule.TYPE_BEDTIME)
                .setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
                .setConfigurationActivity(ComponentName(appCtx, MainActivity::class.java))
                .setTriggerDescription("Silences all calls & texts while Last Call is armed; lets VIPs, Safe Words & 3x Emergencies break through.")
                .setZenPolicy(zenPolicy)
                .setEnabled(true)
                .build()

            val existingRules = runCatching { nm.automaticZenRules }.getOrDefault(emptyMap())
            if (ruleId == null || !existingRules.containsKey(ruleId)) {
                ruleId = existingRules.entries.firstOrNull { (_, r) ->
                    r != null && (r.conditionId == conditionUri || r.name == ruleName)
                }?.key
            }

            if (ruleId != null) {
                runCatching { nm.updateAutomaticZenRule(ruleId, rule) }
            } else {
                ruleId = nm.addAutomaticZenRule(rule)
            }

            if (ruleId.isNullOrBlank()) return@runCatching false
            prefs.edit().putString(keyZenRuleId, ruleId).apply()

            val condition = Condition(
                conditionUri,
                if (active) "Last Call Blackout Active (Red Rope Armed)" else "Bar Open",
                if (active) Condition.STATE_TRUE else Condition.STATE_FALSE
            )
            nm.setAutomaticZenRuleState(ruleId, condition)
            true
        }.getOrDefault(false)
    }
}
