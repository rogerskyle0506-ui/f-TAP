package com.theftap.data

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.service.quicksettings.TileService
import com.theftap.engine.BlackoutRules
import com.theftap.model.AiTierPreference
import com.theftap.model.AlarmSettings
import com.theftap.model.BartenderCharacter
import com.theftap.model.GenerationDialect
import com.theftap.model.SobrietyDifficulty
import com.theftap.model.TavernMode
import com.theftap.service.BlackoutDndManager
import com.theftap.service.LastCallTileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BlackoutConfig(
    val mode: TavernMode = TavernMode.OPEN_BAR,
    val character: BartenderCharacter = BartenderCharacter.UNFILTERED,
    val dialect: GenerationDialect = GenerationDialect.GEN_X,
    val vipContacts: List<String> = emptyList(),
    val safeWords: List<String> = BlackoutRules.DEFAULT_SAFE_WORDS,
    val emergencyRepeatBypass: Boolean = true,
    val autoReplyEnabled: Boolean = true,
    val useColorLogoInNotifications: Boolean = true,
    val alarm: AlarmSettings = AlarmSettings(),
    val slangOtaUrl: String = "",
    // local AI Switchboard preferences (zero cloud accounts)
    val aiPreference: AiTierPreference = AiTierPreference.AUTO,
    val homePcBridgeUrl: String = "",
    val homePcModelName: String = "",
    val homePcApiKey: String = "",
    val liteRtSelectedModel: String = "",
    // Neural Voice & Trump Voice-Clone Studio settings (local only, API key hardware-encrypted)
    val neuralVoiceUrl: String = "",
    val neuralVoiceModel: String = "tts-1",
    val neuralVoiceApiKey: String = "",
    val barronVoiceId: String = "trump",
    val useCarlinForMaleBartenders: Boolean = true,
    val autoSpeakBartender: Boolean = true,
    val speakBlockedWhileUnlocked: Boolean = true,
    // Release Legal Consent version (local only)
    val acceptedLegalVersion: Int = 0
)

/**
 * Shared local settings bridge across MainActivity, BlackoutService, LastCallTileService,
 * AlarmReceiver, SobrietyAlarmActivity, and ShadeReplyReceiver.
 * NEVER writes intercepted message contents or cloud profiles to disk.
 */
object BlackoutStore {

    private const val PREFS_NAME = "theftap_local_config"
    private const val KEY_MODE = "mode"
    private const val KEY_CHARACTER = "character"
    private const val KEY_DIALECT = "dialect"
    private const val KEY_VIPS = "vip_contacts"
    private const val KEY_SAFE_WORDS = "safe_words"
    private const val KEY_EMERGENCY_REPEAT = "emergency_repeat_bypass"
    private const val KEY_AUTO_REPLY = "auto_reply_enabled"
    private const val KEY_NOTIF_COLOR_LOGO = "use_color_logo_notifications"

    // alarm keys
    private const val KEY_ALARM_ENABLED = "alarm_enabled"
    private const val KEY_ALARM_HOUR = "alarm_hour"
    private const val KEY_ALARM_MINUTE = "alarm_minute"
    private const val KEY_ALARM_DIFFICULTY = "alarm_difficulty"
    private const val KEY_ALARM_SHAME = "alarm_shame_mode"
    private const val KEY_ALARM_AUTO_OPEN = "alarm_auto_open_bar"

    // weekly slang OTA endpoint (optional)
    private const val KEY_SLANG_OTA_URL = "slang_ota_url"

    // AI Switchboard keys
    private const val KEY_AI_PREF = "ai_tier_preference"
    private const val KEY_PC_BRIDGE_URL = "home_pc_bridge_url"
    private const val KEY_PC_MODEL_NAME = "home_pc_model_name"
    private const val KEY_PC_API_KEY = "home_pc_api_key"
    private const val KEY_LITERT_MODEL = "litert_selected_model"
    private const val KEY_VOICE_URL = "neural_voice_url"
    private const val KEY_VOICE_MODEL = "neural_voice_model"
    private const val KEY_VOICE_API_KEY = "neural_voice_api_key"
    private const val KEY_BARRON_VOICE_ID = "barron_voice_id"
    private const val KEY_USE_CARLIN_MALE = "use_carlin_male_bartenders"
    private const val KEY_AUTO_SPEAK = "auto_speak_bartender"
    private const val KEY_SPEAK_BLOCKED_UNLOCKED = "speak_blocked_while_unlocked"
    private const val KEY_LEGAL_VERSION = "accepted_legal_version"

    @Volatile
    private var initialized = false
    private lateinit var prefs: SharedPreferences

    private val _config = MutableStateFlow(BlackoutConfig())
    val config: StateFlow<BlackoutConfig> = _config.asStateFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val appCtx = context.applicationContext
            prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

            val savedMode = prefs.getString(KEY_MODE, TavernMode.OPEN_BAR.name)
                ?.let { runCatching { TavernMode.valueOf(it) }.getOrNull() }
                ?: TavernMode.OPEN_BAR

            val savedChar = prefs.getString(KEY_CHARACTER, BartenderCharacter.UNFILTERED.name)
                ?.let { runCatching { BartenderCharacter.valueOf(it) }.getOrNull() }
                ?: BartenderCharacter.UNFILTERED

            val savedDialect = prefs.getString(KEY_DIALECT, GenerationDialect.GEN_X.name)
                ?.let { runCatching { GenerationDialect.valueOf(it) }.getOrNull() }
                ?: GenerationDialect.GEN_X

            val savedVips = prefs.getStringSet(KEY_VIPS, emptySet())
                ?.sorted()
                ?: emptyList()

            val savedSafeWords = if (prefs.contains(KEY_SAFE_WORDS)) {
                prefs.getStringSet(KEY_SAFE_WORDS, emptySet())?.sorted() ?: emptyList()
            } else {
                BlackoutRules.DEFAULT_SAFE_WORDS
            }

            val emergencyRepeat = prefs.getBoolean(KEY_EMERGENCY_REPEAT, true)
            val autoReply = prefs.getBoolean(KEY_AUTO_REPLY, true)
            val useColorLogo = prefs.getBoolean(KEY_NOTIF_COLOR_LOGO, true)

            val savedDiff = prefs.getString(KEY_ALARM_DIFFICULTY, SobrietyDifficulty.STANDARD.name)
                ?.let { runCatching { SobrietyDifficulty.valueOf(it) }.getOrNull() }
                ?: SobrietyDifficulty.STANDARD

            val alarm = AlarmSettings(
                enabled = prefs.getBoolean(KEY_ALARM_ENABLED, false),
                hour = prefs.getInt(KEY_ALARM_HOUR, 8).coerceIn(0, 23),
                minute = prefs.getInt(KEY_ALARM_MINUTE, 0).coerceIn(0, 59),
                difficulty = savedDiff,
                shameModeEnabled = prefs.getBoolean(KEY_ALARM_SHAME, true),
                autoOpenBarOnPass = prefs.getBoolean(KEY_ALARM_AUTO_OPEN, true)
            )

            val savedSlangUrl = prefs.getString(KEY_SLANG_OTA_URL, "").orEmpty()
            val savedAiPref = prefs.getString(KEY_AI_PREF, AiTierPreference.AUTO.name)
                ?.let { runCatching { AiTierPreference.valueOf(it) }.getOrNull() }
                ?: AiTierPreference.AUTO
            val savedPcUrl = prefs.getString(KEY_PC_BRIDGE_URL, "").orEmpty()
            val savedPcModel = prefs.getString(KEY_PC_MODEL_NAME, "").orEmpty()
            val rawStoredKey = prefs.getString(KEY_PC_API_KEY, "").orEmpty().trim()
            val isLegacyPlaceholder = rawStoredKey.equals("ollama", ignoreCase = true)
            if (isLegacyPlaceholder) {
                prefs.edit().putString(KEY_PC_API_KEY, "").apply()
            }
            val savedPcKey = if (rawStoredKey.isEmpty() || isLegacyPlaceholder || SecureKeyVault.isEncryptedPayload(rawStoredKey)) {
                ""
            } else {
                rawStoredKey
            }
            val savedLiteRt = prefs.getString(KEY_LITERT_MODEL, "").orEmpty()
            val savedVoiceUrl = prefs.getString(KEY_VOICE_URL, "").orEmpty()
            val savedVoiceModel = prefs.getString(KEY_VOICE_MODEL, "tts-1").orEmpty().ifBlank { "tts-1" }
            val rawStoredVoiceKey = prefs.getString(KEY_VOICE_API_KEY, "").orEmpty().trim()
            val savedVoiceKey = if (rawStoredVoiceKey.isEmpty() || SecureKeyVault.isEncryptedPayload(rawStoredVoiceKey)) {
                ""
            } else {
                rawStoredVoiceKey
            }
            val savedBarronVoiceId = prefs.getString(KEY_BARRON_VOICE_ID, "trump").orEmpty().ifBlank { "trump" }
            val savedUseCarlin = prefs.getBoolean(KEY_USE_CARLIN_MALE, true)
            val savedAutoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, true)
            val savedSpeakUnlocked = prefs.getBoolean(KEY_SPEAK_BLOCKED_UNLOCKED, true)
            val savedLegalVer = prefs.getInt(KEY_LEGAL_VERSION, 0)

            _config.value = BlackoutConfig(
                mode = savedMode,
                character = savedChar,
                dialect = savedDialect,
                vipContacts = savedVips,
                safeWords = savedSafeWords,
                emergencyRepeatBypass = emergencyRepeat,
                autoReplyEnabled = autoReply,
                useColorLogoInNotifications = useColorLogo,
                alarm = alarm,
                slangOtaUrl = savedSlangUrl,
                aiPreference = savedAiPref,
                homePcBridgeUrl = savedPcUrl,
                homePcModelName = savedPcModel,
                homePcApiKey = savedPcKey,
                liteRtSelectedModel = savedLiteRt,
                neuralVoiceUrl = savedVoiceUrl,
                neuralVoiceModel = savedVoiceModel,
                neuralVoiceApiKey = savedVoiceKey,
                barronVoiceId = savedBarronVoiceId,
                useCarlinForMaleBartenders = savedUseCarlin,
                autoSpeakBartender = savedAutoSpeak,
                speakBlockedWhileUnlocked = savedSpeakUnlocked,
                acceptedLegalVersion = savedLegalVer
            )
            initialized = true

            // Decrypt any hardware-encrypted voice API key off the main thread
            if (rawStoredVoiceKey.isNotEmpty()) {
                Thread {
                    runCatching {
                        if (SecureKeyVault.isEncryptedPayload(rawStoredVoiceKey)) {
                            val decrypted = SecureKeyVault.decrypt(rawStoredVoiceKey)
                            if (decrypted.isNotEmpty()) {
                                _config.update { cur ->
                                    if (cur.neuralVoiceApiKey.isEmpty()) cur.copy(neuralVoiceApiKey = decrypted) else cur
                                }
                            }
                        } else {
                            val upgraded = SecureKeyVault.encrypt(rawStoredVoiceKey)
                            if (upgraded.isNotBlank()) {
                                prefs.edit().putString(KEY_VOICE_API_KEY, upgraded).apply()
                            }
                        }
                    }
                }.apply {
                    isDaemon = true
                    name = "ftap-voicekey-init"
                    start()
                }
            }

            // Decrypt or encrypt-migrate any real BYO-AI key off the main thread (never block Application.onCreate on TEE/KeyStore)
            if (rawStoredKey.isNotEmpty() && !isLegacyPlaceholder) {
                Thread {
                    runCatching {
                        if (SecureKeyVault.isEncryptedPayload(rawStoredKey)) {
                            val decrypted = SecureKeyVault.decrypt(rawStoredKey)
                            if (decrypted.isNotEmpty()) {
                                _config.update { cur ->
                                    if (cur.homePcApiKey.isEmpty()) cur.copy(homePcApiKey = decrypted) else cur
                                }
                            }
                        } else {
                            val upgraded = SecureKeyVault.encrypt(rawStoredKey)
                            if (upgraded.isNotBlank()) {
                                prefs.edit().putString(KEY_PC_API_KEY, upgraded).apply()
                            }
                        }
                    }
                }.apply {
                    isDaemon = true
                    name = "ftap-keyvault-init"
                    start()
                }
            }
        }
    }

    fun setMode(context: Context, mode: TavernMode) {
        init(context)
        prefs.edit().putString(KEY_MODE, mode.name).apply()
        _config.update { it.copy(mode = mode) }
        val appCtx = context.applicationContext
        Thread {
            runCatching { BlackoutDndManager.syncDndForMode(appCtx, mode) }
        }.apply {
            isDaemon = true
            name = "ftap-dnd-sync"
            start()
        }
        syncQuickSettingsTile(appCtx)
    }

    fun cycleMode(context: Context): TavernMode {
        init(context)
        val next = when (_config.value.mode) {
            TavernMode.OPEN_BAR -> TavernMode.LAST_CALL
            TavernMode.LAST_CALL -> TavernMode.ON_THE_CLOCK
            TavernMode.ON_THE_CLOCK -> TavernMode.OPEN_BAR
        }
        setMode(context, next)
        return next
    }

    fun setCharacter(context: Context, character: BartenderCharacter) {
        init(context)
        prefs.edit().putString(KEY_CHARACTER, character.name).apply()
        _config.update { it.copy(character = character) }
    }

    fun setDialect(context: Context, dialect: GenerationDialect) {
        init(context)
        prefs.edit().putString(KEY_DIALECT, dialect.name).apply()
        _config.update { it.copy(dialect = dialect) }
    }

    fun addVip(context: Context, name: String) {
        init(context)
        val clean = name.trim()
        if (clean.isEmpty()) return
        val updated = (_config.value.vipContacts + clean).distinctBy { it.lowercase() }.sorted()
        prefs.edit().putStringSet(KEY_VIPS, updated.toSet()).apply()
        _config.update { it.copy(vipContacts = updated) }
    }

    fun removeVip(context: Context, name: String) {
        init(context)
        val updated = _config.value.vipContacts.filterNot { it.equals(name, ignoreCase = true) }
        prefs.edit().putStringSet(KEY_VIPS, updated.toSet()).apply()
        _config.update { it.copy(vipContacts = updated) }
    }

    fun addSafeWord(context: Context, word: String) {
        init(context)
        val clean = word.trim()
        if (clean.isEmpty()) return
        val updated = (_config.value.safeWords + clean).distinctBy { it.lowercase() }.sorted()
        prefs.edit().putStringSet(KEY_SAFE_WORDS, updated.toSet()).apply()
        _config.update { it.copy(safeWords = updated) }
    }

    fun removeSafeWord(context: Context, word: String) {
        init(context)
        val updated = _config.value.safeWords.filterNot { it.equals(word, ignoreCase = true) }
        prefs.edit().putStringSet(KEY_SAFE_WORDS, updated.toSet()).apply()
        _config.update { it.copy(safeWords = updated) }
    }

    fun setEmergencyRepeatBypass(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_EMERGENCY_REPEAT, enabled).apply()
        _config.update { it.copy(emergencyRepeatBypass = enabled) }
    }

    fun setAutoReplyEnabled(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_AUTO_REPLY, enabled).apply()
        _config.update { it.copy(autoReplyEnabled = enabled) }
    }

    fun setUseColorLogoInNotifications(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_NOTIF_COLOR_LOGO, enabled).apply()
        _config.update { it.copy(useColorLogoInNotifications = enabled) }
    }

    fun setSlangOtaUrl(context: Context, url: String) {
        init(context)
        val clean = url.trim()
        prefs.edit().putString(KEY_SLANG_OTA_URL, clean).apply()
        _config.update { it.copy(slangOtaUrl = clean) }
    }

    fun setAiPreference(context: Context, pref: AiTierPreference) {
        init(context)
        prefs.edit().putString(KEY_AI_PREF, pref.name).apply()
        _config.update { it.copy(aiPreference = pref) }
    }

    fun setHomePcBridgeUrl(context: Context, url: String) {
        init(context)
        val clean = url.trim()
        prefs.edit().putString(KEY_PC_BRIDGE_URL, clean).apply()
        _config.update { it.copy(homePcBridgeUrl = clean) }
    }

    fun setHomePcModelName(context: Context, model: String) {
        init(context)
        val clean = model.trim()
        prefs.edit().putString(KEY_PC_MODEL_NAME, clean).apply()
        _config.update { it.copy(homePcModelName = clean) }
    }

    fun setHomePcApiKey(context: Context, apiKey: String) {
        init(context)
        val clean = apiKey.trim()
        _config.update { it.copy(homePcApiKey = clean) }
        Thread {
            runCatching {
                val stored = if (clean.isEmpty()) "" else SecureKeyVault.encrypt(clean)
                prefs.edit().putString(KEY_PC_API_KEY, stored).apply()
            }
        }.apply {
            isDaemon = true
            name = "ftap-keyvault-save"
            start()
        }
    }

    fun setLiteRtSelectedModel(context: Context, modelFile: String) {
        init(context)
        val clean = modelFile.trim()
        prefs.edit().putString(KEY_LITERT_MODEL, clean).apply()
        _config.update { it.copy(liteRtSelectedModel = clean) }
    }

    fun setNeuralVoiceUrl(context: Context, url: String) {
        init(context)
        val clean = url.trim()
        prefs.edit().putString(KEY_VOICE_URL, clean).apply()
        _config.update { it.copy(neuralVoiceUrl = clean) }
    }

    fun setNeuralVoiceModel(context: Context, model: String) {
        init(context)
        val clean = model.trim()
        prefs.edit().putString(KEY_VOICE_MODEL, clean).apply()
        _config.update { it.copy(neuralVoiceModel = clean) }
    }

    fun setNeuralVoiceApiKey(context: Context, apiKey: String) {
        init(context)
        val clean = apiKey.trim()
        _config.update { it.copy(neuralVoiceApiKey = clean) }
        Thread {
            runCatching {
                val stored = if (clean.isEmpty()) "" else SecureKeyVault.encrypt(clean)
                prefs.edit().putString(KEY_VOICE_API_KEY, stored).apply()
            }
        }.apply {
            isDaemon = true
            name = "ftap-voicekey-save"
            start()
        }
    }

    fun setBarronVoiceId(context: Context, voiceId: String) {
        init(context)
        val clean = voiceId.trim()
        prefs.edit().putString(KEY_BARRON_VOICE_ID, clean).apply()
        _config.update { it.copy(barronVoiceId = clean) }
    }

    fun setUseCarlinForMaleBartenders(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_USE_CARLIN_MALE, enabled).apply()
        _config.update { it.copy(useCarlinForMaleBartenders = enabled) }
    }

    fun setAutoSpeakBartender(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
        _config.update { it.copy(autoSpeakBartender = enabled) }
    }

    fun setSpeakBlockedWhileUnlocked(context: Context, enabled: Boolean) {
        init(context)
        prefs.edit().putBoolean(KEY_SPEAK_BLOCKED_UNLOCKED, enabled).apply()
        _config.update { it.copy(speakBlockedWhileUnlocked = enabled) }
    }

    fun setAcceptedLegalVersion(context: Context, version: Int) {
        init(context)
        prefs.edit().putInt(KEY_LEGAL_VERSION, version).apply()
        _config.update { it.copy(acceptedLegalVersion = version) }
    }

    fun updateAlarmSettings(context: Context, transform: (AlarmSettings) -> AlarmSettings): AlarmSettings {
        init(context)
        val updated = transform(_config.value.alarm)
        prefs.edit()
            .putBoolean(KEY_ALARM_ENABLED, updated.enabled)
            .putInt(KEY_ALARM_HOUR, updated.hour.coerceIn(0, 23))
            .putInt(KEY_ALARM_MINUTE, updated.minute.coerceIn(0, 59))
            .putString(KEY_ALARM_DIFFICULTY, updated.difficulty.name)
            .putBoolean(KEY_ALARM_SHAME, updated.shameModeEnabled)
            .putBoolean(KEY_ALARM_AUTO_OPEN, updated.autoOpenBarOnPass)
            .apply()
        _config.update { it.copy(alarm = updated) }
        return updated
    }

    private fun syncQuickSettingsTile(context: Context) {
        runCatching {
            TileService.requestListeningState(
                context.applicationContext,
                ComponentName(context.applicationContext, LastCallTileService::class.java)
            )
        }
    }
}
