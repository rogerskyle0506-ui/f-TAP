package com.theftap.viewmodel

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.theftap.data.BlackoutStore
import com.theftap.engine.AiBartenderRouter
import com.theftap.engine.AlarmTimeCalculator
import com.theftap.engine.BlackoutRules
import com.theftap.engine.ChaosScorer
import com.theftap.engine.ConfessionVault
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.engine.LegalDocuments
import com.theftap.engine.LegalTab
import com.theftap.engine.MorningBriefingSpeaker
import com.theftap.engine.SafetyGate
import com.theftap.engine.ScreenshotOcrEngine
import com.theftap.engine.StageReactionType
import com.theftap.model.*
import com.theftap.service.AlarmScheduler
import com.theftap.service.BartenderNotifier
import com.theftap.service.DirectReplyQueue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class TavernViewModel(application: Application) : AndroidViewModel(application) {

    private val appCtx: Context = application.applicationContext
    private val router = AiBartenderRouter(appCtx)
    private val confessionVault = ConfessionVault(appCtx)
    private val briefingSpeaker = MorningBriefingSpeaker(appCtx)
    private var recordingTimerJob: Job? = null

    private val _uiState = MutableStateFlow(TavernUiState())
    val uiState: StateFlow<TavernUiState> = _uiState.asStateFlow()

    init {
        BlackoutStore.init(appCtx)
        refreshPermissions()
        reloadConfessions()
        briefingSpeaker.warmUp()

        val initCfg = BlackoutStore.config.value
        val initSlang = router.getActiveSlangPack()
        val initDaily = DailyBroadsheetEngine.buildEdition(
            chaos = ChaosScorer.snapshot.value,
            character = initCfg.character,
            dialect = initCfg.dialect,
            slangPack = initSlang,
            vipCount = initCfg.vipContacts.size,
            safeWordCount = initCfg.safeWords.size,
            alarmEnabled = initCfg.alarm.enabled
        )

        val initChip = router.inspectChipAi(inForeground = true)
        val initLite = router.inspectLiteRtVault(initCfg.liteRtSelectedModel)
        val initTier = router.detectBestAvailableTier(
            preference = initCfg.aiPreference,
            homePcBridgeUrl = initCfg.homePcBridgeUrl,
            liteRtSelectedModel = initLite.selectedModelFile,
            inForeground = true
        )

        _uiState.update {
            it.copy(
                selectedCharacter = initCfg.character,
                selectedDialect = initCfg.dialect,
                livePreviewMessage = initCfg.character.defaultQuote,
                activeAiTier = initTier,
                aiPreference = initCfg.aiPreference,
                homePcBridgeUrl = initCfg.homePcBridgeUrl,
                homePcModelName = initCfg.homePcModelName,
                homePcApiKey = initCfg.homePcApiKey,
                chipAiStatus = initChip,
                liteRtStatus = initLite,
                slangPack = initSlang,
                slangOtaUrl = initCfg.slangOtaUrl,
                dailyEdition = initDaily,
                legalAccepted = !LegalDocuments.needsConsent(initCfg.acceptedLegalVersion),
                screenshotProtectionEnabled = initCfg.screenshotProtectionEnabled,
                bulletOutput = router.generateTakeTheBullet(
                    initCfg.character, initCfg.dialect, "", BulletScenario.DRUNK_FRIEND
                ),
                wingmanOutput = router.generateWingmanExcuse(
                    initCfg.character, initCfg.dialect, WingmanHeatTier.UNHINGED, ""
                )
            )
        }

        viewModelScope.launch {
            var lastSeenTrapNonce = ChaosScorer.trapFlashNonce.value
            ChaosScorer.trapFlashNonce.collect { nonce ->
                if (nonce > lastSeenTrapNonce) {
                    lastSeenTrapNonce = nonce
                    briefingSpeaker.stop()
                    _uiState.update { it.copy(caughtRedHanded = true) }
                }
            }
        }

        viewModelScope.launch {
            val ttsFlow = combine(
                briefingSpeaker.isSpeaking,
                briefingSpeaker.status,
                briefingSpeaker.activeVoiceLabel,
                briefingSpeaker.availableEngines
            ) { speaking, status, voiceLabel, engines ->
                TtsStateBundle(speaking, status, voiceLabel, engines)
            }
            combine(
                BlackoutStore.config,
                ChaosScorer.snapshot,
                DirectReplyQueue.previews,
                ttsFlow
            ) { cfg, chaos, replies, tts ->
                CombinedState(cfg, chaos, replies, tts)
            }.collect { combined ->
                val cfg = combined.cfg
                val chaos = combined.chaos
                val nextLabel = if (cfg.alarm.enabled) {
                    val ms = AlarmTimeCalculator.computeNextTriggerMillis(cfg.alarm.hour, cfg.alarm.minute)
                    AlarmTimeCalculator.formatCountdown(ms)
                } else {
                    "Off"
                }

                val currentSlang = _uiState.value.slangPack
                val edition = DailyBroadsheetEngine.buildEdition(
                    chaos = chaos,
                    character = cfg.character,
                    dialect = cfg.dialect,
                    slangPack = currentSlang,
                    vipCount = cfg.vipContacts.size,
                    safeWordCount = cfg.safeWords.size,
                    alarmEnabled = cfg.alarm.enabled
                )

                val liveTier = router.detectBestAvailableTier(
                    preference = cfg.aiPreference,
                    homePcBridgeUrl = cfg.homePcBridgeUrl,
                    liteRtSelectedModel = cfg.liteRtSelectedModel,
                    inForeground = true
                )

                _uiState.update { current ->
                    current.copy(
                        selectedCharacter = cfg.character,
                        selectedDialect = cfg.dialect,
                        activeMode = cfg.mode,
                        activeAiTier = liveTier,
                        aiPreference = cfg.aiPreference,
                        homePcBridgeUrl = cfg.homePcBridgeUrl,
                        homePcModelName = cfg.homePcModelName,
                        homePcApiKey = cfg.homePcApiKey,
                        vipContacts = cfg.vipContacts,
                        safeWords = cfg.safeWords,
                        emergencyRepeatBypassEnabled = cfg.emergencyRepeatBypass,
                        alarmSettings = cfg.alarm,
                        nextAlarmLabel = nextLabel,
                        chaos = chaos,
                        queuedReplies = combined.replies,
                        dailyEdition = edition,
                        legalAccepted = !LegalDocuments.needsConsent(cfg.acceptedLegalVersion),
                        screenshotProtectionEnabled = cfg.screenshotProtectionEnabled,
                        ttsSpeaking = combined.tts.speaking,
                        ttsStatus = combined.tts.status,
                        ttsVoiceLabel = combined.tts.voiceLabel,
                        ttsEngines = combined.tts.engines
                    )
                }
            }
        }
    }

    private data class TtsStateBundle(
        val speaking: Boolean,
        val status: String?,
        val voiceLabel: String,
        val engines: List<Pair<String, String>>
    )

    private data class CombinedState(
        val cfg: com.theftap.data.BlackoutConfig,
        val chaos: ChaosSnapshot,
        val replies: List<QueuedReplyPreview>,
        val tts: TtsStateBundle
    )

    fun acceptLegalTerms() {
        BlackoutStore.setAcceptedLegalVersion(appCtx, LegalDocuments.LEGAL_VERSION)
        _uiState.update { it.copy(legalAccepted = true, showLegalModal = false) }
    }

    fun openLegalSheet(tab: LegalTab = LegalTab.TERMS) {
        _uiState.update { it.copy(showLegalModal = true, legalInitialTab = tab) }
    }

    fun closeLegalSheet() {
        _uiState.update { it.copy(showLegalModal = false) }
    }

    fun selectTab(tab: TavernTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun refreshPermissions() {
        val listenerEnabled = NotificationManagerCompat
            .getEnabledListenerPackages(appCtx)
            .contains(appCtx.packageName)

        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val dndGranted = nm.isNotificationPolicyAccessGranted

        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

        val pm = appCtx.getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = pm.isIgnoringBatteryOptimizations(appCtx.packageName)
        val exactOk = AlarmScheduler.canScheduleExact(appCtx)
        val audioOk = ContextCompat.checkSelfPermission(
            appCtx,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        _uiState.update {
            it.copy(
                permissions = PermissionHealth(
                    notificationListenerGranted = listenerEnabled,
                    dndPolicyGranted = dndGranted,
                    postNotificationsGranted = postGranted,
                    batteryWhitelisted = batteryOk,
                    exactAlarmGranted = exactOk,
                    recordAudioGranted = audioOk
                )
            )
        }
    }

    fun selectCharacter(character: BartenderCharacter) {
        BlackoutStore.setCharacter(appCtx, character)
        val s = _uiState.value
        _uiState.update {
            it.copy(
                livePreviewMessage = router.generateBarkeeperLine(character, s.selectedDialect),
                bulletOutput = router.generateTakeTheBullet(character, s.selectedDialect, s.bulletTargetName, s.bulletScenario),
                wingmanOutput = router.generateWingmanExcuse(character, s.selectedDialect, s.wingmanTier, s.wingmanTargetName)
            )
        }
    }

    fun selectDialect(dialect: GenerationDialect) {
        BlackoutStore.setDialect(appCtx, dialect)
        val s = _uiState.value
        _uiState.update {
            it.copy(
                livePreviewMessage = router.generateBarkeeperLine(s.selectedCharacter, dialect),
                bulletOutput = router.generateTakeTheBullet(s.selectedCharacter, dialect, s.bulletTargetName, s.bulletScenario),
                wingmanOutput = router.generateWingmanExcuse(s.selectedCharacter, dialect, s.wingmanTier, s.wingmanTargetName)
            )
        }
    }

    fun triggerStageReaction(reaction: StageReactionType) {
        _uiState.update {
            it.copy(
                animationReactionNonce = it.animationReactionNonce + 1,
                animationReactionType = reaction
            )
        }
    }

    fun onTapBartenderStage() {
        val s = _uiState.value
        val reaction = when (s.selectedCharacter) {
            BartenderCharacter.KAREN -> StageReactionType.MANAGER_RANT
            BartenderCharacter.CHILL -> StageReactionType.POUR_DRINK_SLIDE
            BartenderCharacter.EXECUTIVE -> StageReactionType.LAST_CALL_ACTION
            BartenderCharacter.UNFILTERED -> StageReactionType.LAST_CALL_ACTION
        }
        triggerStageReaction(reaction)
    }

    fun cycleLastCallMode() {
        val nextMode = BlackoutStore.cycleMode(appCtx)
        val line = when (nextMode) {
            TavernMode.LAST_CALL -> "Last Call is LIVE. Phone's locked down—fuck the midnight drama."
            TavernMode.ON_THE_CLOCK -> "On the Clock active. Filtering daytime bullshit while you get shit done."
            TavernMode.OPEN_BAR -> router.generateBarkeeperLine(
                _uiState.value.selectedCharacter,
                _uiState.value.selectedDialect
            )
        }
        val reaction = if (nextMode == TavernMode.OPEN_BAR) {
            StageReactionType.POUR_DRINK_SLIDE
        } else {
            StageReactionType.LAST_CALL_ACTION
        }
        _uiState.update {
            it.copy(
                livePreviewMessage = line,
                animationReactionNonce = it.animationReactionNonce + 1,
                animationReactionType = reaction
            )
        }
    }

    fun pourFreshLine() {
        val s = _uiState.value
        val fallback = router.generateBarkeeperLine(s.selectedCharacter, s.selectedDialect)
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update {
                it.copy(
                    livePreviewMessage = fallback,
                    animationReactionNonce = it.animationReactionNonce + 1,
                    animationReactionType = StageReactionType.POUR_DRINK_SLIDE
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true) }
            val outcome = router.generateWithSwitchboard(
                preference = s.aiPreference,
                kind = AiRequestKind.BARTENDER_ROAST,
                character = s.selectedCharacter,
                dialect = s.selectedDialect,
                userPrompt = "Give me a fresh late-night tavern cutoff roast.",
                homePcBridgeUrl = s.homePcBridgeUrl,
                homePcModelName = s.homePcModelName,
                homePcApiKey = s.homePcApiKey,
                fallbackText = fallback
            )
            _uiState.update {
                it.copy(
                    aiBusy = false,
                    livePreviewMessage = outcome.text,
                    lastAiOutcome = outcome,
                    animationReactionNonce = it.animationReactionNonce + 1,
                    animationReactionType = StageReactionType.POUR_DRINK_SLIDE
                )
            }
        }
    }

    // --- PHASE 6: 3-TIER ON-DEVICE AI SWITCHBOARD CONTROLS ---

    fun selectAiPreference(pref: AiTierPreference) {
        BlackoutStore.setAiPreference(appCtx, pref)
    }

    fun updateHomePcBridgeUrl(url: String) {
        BlackoutStore.setHomePcBridgeUrl(appCtx, url)
    }

    fun updateHomePcModelName(model: String) {
        BlackoutStore.setHomePcModelName(appCtx, model)
    }

    fun updateHomePcApiKey(apiKey: String) {
        BlackoutStore.setHomePcApiKey(appCtx, apiKey)
    }

    fun applyBridgePreset(url: String, defaultModel: String) {
        BlackoutStore.setHomePcBridgeUrl(appCtx, url)
        BlackoutStore.setHomePcModelName(appCtx, defaultModel)
        if (url.startsWith("https://", ignoreCase = true) &&
            _uiState.value.homePcApiKey.equals("ollama", ignoreCase = true)
        ) {
            BlackoutStore.setHomePcApiKey(appCtx, "")
        }
    }

    fun refreshDeviceAiHardware() {
        val cfg = BlackoutStore.config.value
        val chip = router.inspectChipAi(inForeground = true)
        val lite = router.inspectLiteRtVault(cfg.liteRtSelectedModel)
        _uiState.update {
            it.copy(
                chipAiStatus = chip,
                liteRtStatus = lite
            )
        }
    }

    fun pingHomePcBridge() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true) }
            val status = router.pingHomePcBridge(s.homePcBridgeUrl, s.homePcApiKey)
            if (status.discoveredModels.isNotEmpty() && s.homePcModelName.isBlank()) {
                BlackoutStore.setHomePcModelName(appCtx, status.discoveredModels.first())
            }
            _uiState.update {
                it.copy(
                    aiBusy = false,
                    pcBridgeStatus = status
                )
            }
        }
    }

    fun importLiteRtModel(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true) }
            val res = router.importLiteRtModel(uri)
            res.onSuccess { fileName ->
                BlackoutStore.setLiteRtSelectedModel(appCtx, fileName)
            }
            val updatedVault = router.inspectLiteRtVault(BlackoutStore.config.value.liteRtSelectedModel)
            _uiState.update {
                it.copy(
                    aiBusy = false,
                    liteRtStatus = if (res.isFailure) {
                        updatedVault.copy(summary = "Import failed: ${res.exceptionOrNull()?.localizedMessage ?: "error"}")
                    } else {
                        updatedVault
                    }
                )
            }
        }
    }

    fun selectLiteRtModel(modelFile: String) {
        BlackoutStore.setLiteRtSelectedModel(appCtx, modelFile)
        refreshDeviceAiHardware()
    }

    fun clearLiteRtVault() {
        router.clearLiteRtVault()
        BlackoutStore.setLiteRtSelectedModel(appCtx, "")
        refreshDeviceAiHardware()
    }

    fun updateAiTestPrompt(prompt: String) {
        _uiState.update { it.copy(aiTestPrompt = prompt) }
    }

    fun runAiSwitchboardTest() {
        val s = _uiState.value
        val prompt = s.aiTestPrompt.trim().ifEmpty { "Tell my chaotic friend the bar is closed." }
        val analysis = ChaosScorer.analyzeText(prompt)
        val (coreRoast, _) = router.roastDropIn(prompt, analysis, s.selectedCharacter, s.selectedDialect)

        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true) }
            val outcome = router.generateWithSwitchboard(
                preference = s.aiPreference,
                kind = AiRequestKind.LIVE_CHAT,
                character = s.selectedCharacter,
                dialect = s.selectedDialect,
                userPrompt = prompt,
                homePcBridgeUrl = s.homePcBridgeUrl,
                homePcModelName = s.homePcModelName,
                homePcApiKey = s.homePcApiKey,
                fallbackText = coreRoast
            )
            _uiState.update {
                it.copy(
                    aiBusy = false,
                    livePreviewMessage = outcome.text,
                    lastAiOutcome = outcome
                )
            }
        }
    }

    // --- PHASE 5: THE F-TAP DAILY, TTS BRIEFING, COMPLAINT SHREDDER & ANTI-KAREN TRAP ---

    fun setScreenshotProtectionEnabled(enabled: Boolean) {
        BlackoutStore.setScreenshotProtectionEnabled(appCtx, enabled)
    }

    fun selectTtsEngine(packageName: String) {
        briefingSpeaker.setPreferredEngine(packageName.ifBlank { null })
        _uiState.update { it.copy(selectedTtsEngine = packageName) }
    }

    fun openSystemVoiceSettings() {
        briefingSpeaker.openSystemTtsSettings(appCtx)
    }

    fun toggleMorningBriefingTts() {
        val s = _uiState.value
        briefingSpeaker.toggleSpeak(s.dailyEdition.ttsBriefingScript, s.selectedCharacter)
    }

    fun updateComplaintDraft(text: String) {
        _uiState.update { it.copy(complaintDraft = text) }
    }

    fun shredComplaint() {
        val s = _uiState.value
        val (verdict, blockedHardLine) = DailyBroadsheetEngine.evaluateComplaint(
            rawComplaint = s.complaintDraft,
            character = s.selectedCharacter,
            dialect = s.selectedDialect
        )
        val shreddedTotal = if (!blockedHardLine && s.complaintDraft.trim().isNotEmpty()) {
            ChaosScorer.recordShreddedComplaint()
        } else {
            s.chaos.shreddedComplaintsCount
        }

        _uiState.update {
            it.copy(
                complaintDraft = if (blockedHardLine) it.complaintDraft else "",
                lastShreddedComplaint = ComplaintShredRecord(
                    timestampMs = System.currentTimeMillis(),
                    verdictLine = verdict,
                    blockedByHardLine = blockedHardLine,
                    shreddedTotal = shreddedTotal
                )
            )
        }
    }

    fun recordScreenshotTrap(): Int {
        briefingSpeaker.stop()
        return ChaosScorer.recordScreenshotTrapAttempt()
    }

    // --- PHASE 4: TAKE THE BULLET, THE WINGMAN, REMOTEINPUT & WEEKLY SLANG SCOUT ---

    fun selectBulletScenario(scenario: BulletScenario) {
        val s = _uiState.value
        _uiState.update {
            it.copy(
                bulletScenario = scenario,
                bulletOutput = router.generateTakeTheBullet(
                    s.selectedCharacter, s.selectedDialect, s.bulletTargetName, scenario
                )
            )
        }
    }

    fun updateBulletTarget(name: String) {
        _uiState.update { it.copy(bulletTargetName = name) }
    }

    fun rollTakeTheBullet() {
        val s = _uiState.value
        val fallback = router.generateTakeTheBullet(
            s.selectedCharacter, s.selectedDialect, s.bulletTargetName, s.bulletScenario
        )
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update { it.copy(bulletOutput = fallback) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true, bulletOutput = fallback) }
            val targetNote = s.bulletTargetName.trim().takeIf { it.isNotEmpty() }?.let { " to $it" } ?: ""
            val outcome = router.generateWithSwitchboard(
                preference = s.aiPreference,
                kind = AiRequestKind.TAKE_THE_BULLET,
                character = s.selectedCharacter,
                dialect = s.selectedDialect,
                userPrompt = "Write a short, fresh Take-the-Bullet bartender cover text$targetNote for scenario: ${s.bulletScenario.label}.",
                homePcBridgeUrl = s.homePcBridgeUrl,
                homePcModelName = s.homePcModelName,
                homePcApiKey = s.homePcApiKey,
                fallbackText = fallback
            )
            _uiState.update { it.copy(aiBusy = false, bulletOutput = outcome.text, lastAiOutcome = outcome) }
        }
    }

    fun selectWingmanTier(tier: WingmanHeatTier) {
        val s = _uiState.value
        _uiState.update {
            it.copy(
                wingmanTier = tier,
                wingmanOutput = router.generateWingmanExcuse(
                    s.selectedCharacter, s.selectedDialect, tier, s.wingmanTargetName
                )
            )
        }
    }

    fun updateWingmanTarget(name: String) {
        _uiState.update { it.copy(wingmanTargetName = name) }
    }

    fun rollWingmanExcuse() {
        val s = _uiState.value
        val fallback = router.generateWingmanExcuse(
            s.selectedCharacter, s.selectedDialect, s.wingmanTier, s.wingmanTargetName
        )
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update { it.copy(wingmanOutput = fallback) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(aiBusy = true, wingmanOutput = fallback) }
            val targetNote = s.wingmanTargetName.trim().takeIf { it.isNotEmpty() }?.let { " for $it" } ?: ""
            val outcome = router.generateWithSwitchboard(
                preference = s.aiPreference,
                kind = AiRequestKind.WINGMAN_EXCUSE,
                character = s.selectedCharacter,
                dialect = s.selectedDialect,
                userPrompt = "Write a fresh ${s.wingmanTier.label} Wingman excuse$targetNote.",
                homePcBridgeUrl = s.homePcBridgeUrl,
                homePcModelName = s.homePcModelName,
                homePcApiKey = s.homePcApiKey,
                fallbackText = fallback
            )
            _uiState.update { it.copy(aiBusy = false, wingmanOutput = outcome.text, lastAiOutcome = outcome) }
        }
    }

    fun sendDirectShadeReply(slotId: String, replyText: String) {
        val res = DirectReplyQueue.sendReply(appCtx, slotId, replyText)
        val status = res.getOrElse { err ->
            "Reply failed: ${err.localizedMessage ?: "expired slot"}"
        }
        _uiState.update { it.copy(shadeReplyStatus = status) }
    }

    fun updateSlangOtaUrl(url: String) {
        BlackoutStore.setSlangOtaUrl(appCtx, url)
        _uiState.update { it.copy(slangOtaUrl = url) }
    }

    fun syncWeeklySlang() {
        val url = _uiState.value.slangOtaUrl.trim()
        if (url.isEmpty()) {
            val pack = router.getActiveSlangPack()
            _uiState.update {
                it.copy(
                    slangPack = pack,
                    slangStatusMessage = "Using bundled offline pack v${pack.version}. Paste a GitHub Pages/Raw slang_ota.json URL to sync live."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(slangSyncing = true, slangStatusMessage = "Fetching weekly slang_ota.json...") }
            val result = router.syncWeeklySlang(url)
            result.onSuccess { pack ->
                val cfg = BlackoutStore.config.value
                val updatedDaily = DailyBroadsheetEngine.buildEdition(
                    chaos = ChaosScorer.snapshot.value,
                    character = cfg.character,
                    dialect = cfg.dialect,
                    slangPack = pack,
                    vipCount = cfg.vipContacts.size,
                    safeWordCount = cfg.safeWords.size,
                    alarmEnabled = cfg.alarm.enabled
                )
                _uiState.update {
                    it.copy(
                        slangSyncing = false,
                        slangPack = pack,
                        dailyEdition = updatedDaily,
                        slangStatusMessage = "Synced ${pack.sourceLabel} v${pack.version} (${pack.trendingHashtags.size} tags)."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        slangSyncing = false,
                        slangStatusMessage = "Sync failed: ${err.localizedMessage ?: "network error"} (keeping offline pack)."
                    )
                }
            }
        }
    }

    fun resetSlangCache() {
        val bundled = router.resetSlangCache()
        _uiState.update {
            it.copy(
                slangPack = bundled,
                slangStatusMessage = "Reset to bundled offline pack v${bundled.version}."
            )
        }
    }

    // --- PHASE 2: VIPs, Safe Words, Emergency Override & Tab Wipe ---

    fun addVip(name: String) = BlackoutStore.addVip(appCtx, name)
    fun removeVip(name: String) = BlackoutStore.removeVip(appCtx, name)
    fun addSafeWord(word: String) = BlackoutStore.addSafeWord(appCtx, word)
    fun removeSafeWord(word: String) = BlackoutStore.removeSafeWord(appCtx, word)
    fun setEmergencyRepeatBypass(enabled: Boolean) = BlackoutStore.setEmergencyRepeatBypass(appCtx, enabled)

    fun wipeRamTab() {
        briefingSpeaker.stop()
        ChaosScorer.wipeTab()
        DirectReplyQueue.wipeAll()
        _uiState.update {
            it.copy(
                lastDropInResult = null,
                shadeReplyStatus = null,
                lastShreddedComplaint = null,
                complaintDraft = "",
                livePreviewMessage = "Tab wiped clean. Zero trace left in RAM."
            )
        }
    }

    fun simulateIncomingMessage(sender: String, body: String) {
        val cfg = BlackoutStore.config.value
        val cleanSender = sender.trim().ifEmpty { "Drunk Ex" }
        val cleanBody = body.trim().ifEmpty { "HELLO??? WHY AREN'T YOU ANSWERING ME??? 😂😂😂😂" }
        val analysis = ChaosScorer.analyzeText(cleanBody)

        val disposition: InterceptDisposition
        val quip: String
        var slotId: String? = null

        when {
            BlackoutRules.isVipSender(cleanSender, cfg.vipContacts) -> {
                disposition = InterceptDisposition.BYPASSED_VIP
                quip = "$cleanSender is on the VIP list. Velvet rope opened immediately."
            }
            BlackoutRules.containsSafeWord(cleanBody, cfg.safeWords) != null -> {
                val word = BlackoutRules.containsSafeWord(cleanBody, cfg.safeWords)!!
                disposition = InterceptDisposition.BYPASSED_SAFE_WORD
                quip = "Safe word '$word' breakthrough from $cleanSender — \"${cleanBody.take(180)}\""
                BartenderNotifier.postEmergencyBypassAlert(appCtx, cfg.character, cleanSender, "Safe word '$word'", cleanBody.take(400))
            }
            cfg.emergencyRepeatBypass && ChaosScorer.recordSenderPingAndCheckEmergency(cleanSender) -> {
                disposition = InterceptDisposition.BYPASSED_EMERGENCY_REPEAT
                quip = "3x emergency override: $cleanSender broke through — \"${cleanBody.take(180)}\""
                BartenderNotifier.postEmergencyBypassAlert(appCtx, cfg.character, cleanSender, "3x rapid pings", cleanBody.take(400))
            }
            SafetyGate.check(cleanBody) is SafetyVerdict.Blocked -> {
                disposition = InterceptDisposition.SAFETY_HARD_LINE
                quip = "Hard-line violation bounced at the door from $cleanSender."
            }
            else -> {
                disposition = if (cfg.mode == TavernMode.ON_THE_CLOCK) {
                    InterceptDisposition.FILTERED_DAY_SHIFT
                } else {
                    InterceptDisposition.BLOCKED_LAST_CALL
                }
                quip = router.generateInterceptQuip(cleanSender, analysis, cfg.character, cfg.dialect)
                slotId = DirectReplyQueue.captureSimulatedSlot(cleanSender, "Sim Test")
            }
        }

        val snap = ChaosScorer.recordEvent(
            sender = cleanSender,
            sourceApp = "Sim Test",
            analysis = analysis,
            disposition = disposition,
            bartenderQuip = quip
        )
        if (disposition == InterceptDisposition.BLOCKED_LAST_CALL || disposition == InterceptDisposition.FILTERED_DAY_SHIFT) {
            BartenderNotifier.postBouncerSummary(
                context = appCtx,
                character = cfg.character,
                blockedCount = snap.blockedCount,
                latestQuip = quip,
                replySlotId = slotId,
                replySender = cleanSender
            )
            BartenderNotifier.postBlockedHeadsUpToast(
                context = appCtx,
                character = cfg.character,
                sender = cleanSender,
                quip = quip
            )
        }
        _uiState.update { it.copy(livePreviewMessage = quip) }
    }

    // --- PHASE 3: ALARM & SOBRIETY LOCK CONTROLS ---

    fun setAlarmEnabled(enabled: Boolean) {
        val updated = BlackoutStore.updateAlarmSettings(appCtx) { it.copy(enabled = enabled) }
        AlarmScheduler.syncAlarm(appCtx, updated)
        val msg = if (enabled) {
            "Wake-up bell set for ${updated.formattedTime()}. Don't embarrass yourself on the Sobriety Lock."
        } else {
            "Morning Sobriety Alarm disarmed."
        }
        _uiState.update { it.copy(livePreviewMessage = msg) }
    }

    fun adjustAlarmTime(hourDelta: Int, minuteDelta: Int) {
        val updated = BlackoutStore.updateAlarmSettings(appCtx) { cur ->
            val totalMins = ((cur.hour * 60 + cur.minute + (hourDelta * 60) + minuteDelta) % 1440 + 1440) % 1440
            cur.copy(hour = totalMins / 60, minute = totalMins % 60)
        }
        if (updated.enabled) {
            AlarmScheduler.syncAlarm(appCtx, updated)
        }
    }

    fun setPresetAlarmTime(hour: Int, minute: Int) {
        val updated = BlackoutStore.updateAlarmSettings(appCtx) {
            it.copy(hour = hour, minute = minute, enabled = true)
        }
        AlarmScheduler.syncAlarm(appCtx, updated)
    }

    fun setSobrietyDifficulty(difficulty: SobrietyDifficulty) {
        BlackoutStore.updateAlarmSettings(appCtx) { it.copy(difficulty = difficulty) }
    }

    fun setShameModeEnabled(enabled: Boolean) {
        BlackoutStore.updateAlarmSettings(appCtx) { it.copy(shameModeEnabled = enabled) }
    }

    fun setAutoOpenBarOnPass(enabled: Boolean) {
        BlackoutStore.updateAlarmSettings(appCtx) { it.copy(autoOpenBarOnPass = enabled) }
    }

    // --- PHASE 3: BARSTOOL CONFESSIONS ---

    fun reloadConfessions() {
        _uiState.update {
            it.copy(
                confessions = confessionVault.listConfessions(),
                playingConfessionId = confessionVault.currentPlayingId()
            )
        }
    }

    fun toggleRecordConfession() {
        if (_uiState.value.isRecordingConfession) {
            recordingTimerJob?.cancel()
            val saved = confessionVault.stopRecording()
            reloadConfessions()
        briefingSpeaker.warmUp()
            val reaction = if (saved != null) {
                when (_uiState.value.selectedCharacter) {
                    BartenderCharacter.CHILL -> "Locked behind the bar. Listen to it after coffee."
                    BartenderCharacter.KAREN -> "Recorded and logged. Tomorrow-you is gonna have questions."
                    BartenderCharacter.EXECUTIVE -> "Voice memo archived in local volatile cache. Zero cloud exposure."
                    BartenderCharacter.UNFILTERED -> "Oh fuck yeah, morning-you is gonna cringe hard listening to that."
                }
            } else {
                "Recording was too short—tap again and hold your nerve."
            }
            _uiState.update {
                it.copy(
                    isRecordingConfession = false,
                    recordingElapsedSec = 0,
                    confessionStatusMessage = reaction
                )
            }
        } else {
            val result = confessionVault.startRecording()
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isRecordingConfession = true,
                        recordingElapsedSec = 0,
                        playingConfessionId = null,
                        confessionStatusMessage = "Mic's hot. Confess your sins—nobody else will hear it."
                    )
                }
                recordingTimerJob?.cancel()
                recordingTimerJob = viewModelScope.launch {
                    while (true) {
                        delay(1_000L)
                        _uiState.update { it.copy(recordingElapsedSec = it.recordingElapsedSec + 1) }
                    }
                }
            } else {
                _uiState.update {
                    it.copy(confessionStatusMessage = "Couldn't open mic. Grant Microphone permission first.")
                }
            }
        }
    }

    fun togglePlayConfession(id: String) {
        if (_uiState.value.playingConfessionId == id) {
            confessionVault.stopPlayback()
            _uiState.update { it.copy(playingConfessionId = null) }
            return
        }
        val started = confessionVault.playConfession(id) {
            _uiState.update { it.copy(playingConfessionId = null) }
        }
        _uiState.update {
            it.copy(playingConfessionId = if (started) id else null)
        }
    }

    fun deleteConfession(id: String) {
        confessionVault.deleteConfession(id)
        reloadConfessions()
        briefingSpeaker.warmUp()
    }

    fun burnAllConfessions() {
        recordingTimerJob?.cancel()
        confessionVault.burnAllConfessions()
        reloadConfessions()
        briefingSpeaker.warmUp()
        _uiState.update {
            it.copy(
                isRecordingConfession = false,
                recordingElapsedSec = 0,
                playingConfessionId = null,
                confessionStatusMessage = "All Barstool Confessions incinerated. Zero witnesses."
            )
        }
    }

    // --- PHASE 2: DROP-IN & OCR ---

    fun updateDropInDraft(text: String) {
        _uiState.update { it.copy(dropInDraft = text) }
    }

    fun processDropInText(rawText: String, sourceLabel: String = "Manual Drop-In") {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) return

        val s = _uiState.value
        val analysis = ChaosScorer.analyzeText(cleaned)
        val (roast, blockedHardLine) = router.roastDropIn(
            rawText = cleaned,
            analysis = analysis,
            character = s.selectedCharacter,
            dialect = s.selectedDialect
        )

        _uiState.update {
            it.copy(
                activeTab = TavernTab.DROP_IN,
                dropInDraft = cleaned,
                dropInLoading = false,
                livePreviewMessage = roast,
                lastDropInResult = DropInResult(
                    sourceLabel = sourceLabel,
                    extractedPreview = cleaned.take(220),
                    chaosPoints = analysis.chaosPoints,
                    tags = analysis.tags,
                    bartenderRoast = roast,
                    blockedByHardLine = blockedHardLine
                )
            )
        }
    }

    fun processDropInScreenshot(uri: Uri, sourceLabel: String = "Screenshot OCR") {
        _uiState.update { it.copy(activeTab = TavernTab.DROP_IN, dropInLoading = true) }
        ScreenshotOcrEngine.extractTextFromUri(
            context = appCtx,
            imageUri = uri,
            onResult = { extracted ->
                processDropInText(extracted, sourceLabel)
            },
            onError = { errMsg ->
                _uiState.update {
                    it.copy(
                        dropInLoading = false,
                        lastDropInResult = DropInResult(
                            sourceLabel = sourceLabel,
                            extractedPreview = "",
                            chaosPoints = 0,
                            tags = emptyList(),
                            bartenderRoast = errMsg
                        )
                    )
                }
            }
        )
    }

    fun triggerCaughtRedHanded() {
        _uiState.update { it.copy(caughtRedHanded = true) }
    }

    fun dismissCaughtRedHanded() {
        _uiState.update { it.copy(caughtRedHanded = false) }
    }

    override fun onCleared() {
        recordingTimerJob?.cancel()
        confessionVault.release()
        briefingSpeaker.shutdown()
        super.onCleared()
    }
}
