package com.theftap.viewmodel

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.app.role.RoleManager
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
import com.theftap.engine.DeviceHealthInspector
import com.theftap.engine.LegalDocuments
import com.theftap.engine.LegalTab
import com.theftap.engine.MorningBriefingSpeaker
import com.theftap.engine.NeuralVoiceRequestConfig
import com.theftap.engine.OfflineVoicePackManager
import com.theftap.engine.ReplyCombinerCore
import com.theftap.engine.SafetyGate
import com.theftap.engine.ScreenshotOcrEngine
import com.theftap.engine.StageReactionType
import com.theftap.model.*
import com.theftap.service.AlarmScheduler
import com.theftap.service.BartenderNotifier
import com.theftap.service.BlackoutDndManager
import com.theftap.service.DirectReplyQueue
import com.theftap.service.SobrietyAlarmController
import kotlinx.coroutines.Dispatchers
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
    private var lastAutoReadDailyFingerprint: String = ""
    private var recordingTimerJob: Job? = null

    private val _uiState = MutableStateFlow(TavernUiState())
    val uiState: StateFlow<TavernUiState> = _uiState.asStateFlow()

    // Exposed separately so 20 Hz lip-sync updates ONLY recompose the bartender sprite, never full screens!
    val voiceMouthOpen: StateFlow<Boolean> = briefingSpeaker.isMouthOpen

    init {
        BlackoutStore.init(appCtx)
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
        val initTier = router.detectBestAvailableTier(
            preference = initCfg.aiPreference,
            homePcBridgeUrl = initCfg.homePcBridgeUrl,
            liteRtSelectedModel = initCfg.liteRtSelectedModel,
            inForeground = true
        )

        _uiState.update {
            it.copy(
                selectedCharacter = initCfg.character,
                selectedDialect = initCfg.dialect,
                livePreviewMessage = initCfg.character.defaultQuote,
                isAlarmRinging = SobrietyAlarmController.isRinging.value,
                activeAiTier = initTier,
                aiPreference = initCfg.aiPreference,
                homePcBridgeUrl = initCfg.homePcBridgeUrl,
                homePcModelName = initCfg.homePcModelName,
                homePcApiKey = initCfg.homePcApiKey,
                neuralVoiceUrl = initCfg.neuralVoiceUrl,
                neuralVoiceModel = initCfg.neuralVoiceModel,
                neuralVoiceApiKey = initCfg.neuralVoiceApiKey,
                barronVoiceId = initCfg.barronVoiceId,
                useCarlinForMaleBartenders = initCfg.useCarlinForMaleBartenders,
                autoSpeakBartender = initCfg.autoSpeakBartender,
                speakBlockedWhileUnlocked = initCfg.speakBlockedWhileUnlocked,
                slangPack = initSlang,
                slangOtaUrl = initCfg.slangOtaUrl,
                dailyEdition = initDaily,
                legalAccepted = !LegalDocuments.needsConsent(initCfg.acceptedLegalVersion),
                bulletOutput = router.generateTakeTheBullet(
                    initCfg.character, initCfg.dialect, "", BulletScenario.DRUNK_FRIEND
                ),
                wingmanOutput = router.generateWingmanExcuse(
                    initCfg.character, initCfg.dialect, WingmanHeatTier.UNHINGED, ""
                )
            )
        }

        // Run all hardware/permission/disk scans asynchronously off the main thread
        refreshPermissions()
        reloadConfessions()
        refreshDeviceAiHardware()

        // If Auto-Speak is ON and legal is accepted, speak greeting directly (which loads & warms the model in one pass);
        // otherwise pre-warm silently in the background so the first manual Play tap is snappy!
        val shouldAutoGreet = !LegalDocuments.needsConsent(initCfg.acceptedLegalVersion) &&
            initCfg.autoSpeakBartender &&
            briefingSpeaker.isDeviceAwakeAndUnlocked()
        if (shouldAutoGreet) {
            // Initialize Android TTS discovery silently + greet directly via offline voice (single worker pass)
            briefingSpeaker.initSystemTtsOnly()
            autoSpeakIfAllowed(initCfg.character.defaultQuote, initCfg.character)
        } else {
            briefingSpeaker.warmUp(initCfg.character, initCfg.useCarlinForMaleBartenders)
        }

        viewModelScope.launch {
            SobrietyAlarmController.isRinging.collect { ringing ->
                _uiState.update { it.copy(isAlarmRinging = ringing) }
            }
        }

        viewModelScope.launch {
            var lastSeenTrapNonce = ChaosScorer.trapFlashNonce.value
            ChaosScorer.trapFlashNonce.collect { nonce ->
                if (nonce > lastSeenTrapNonce) {
                    lastSeenTrapNonce = nonce
                    briefingSpeaker.stop()
                    ChaosScorer.setNoSnitchOverlayActive(true)
                    val cur = _uiState.value
                    val attempt = ChaosScorer.snapshot.value.screenshotTrapCount.coerceAtLeast(1)
                    val callout = DailyBroadsheetEngine.antiKarenCallout(cur.selectedCharacter, attempt)
                    _uiState.update {
                        it.copy(
                            caughtRedHanded = true,
                            noSnitchMetaCount = 0,
                            noSnitchCalloutText = callout
                        )
                    }
                    autoSpeakIfAllowed(callout, cur.selectedCharacter)
                }
            }
        }

        viewModelScope.launch {
            var lastSeenMetaNonce = ChaosScorer.metaCaptureNonce.value
            ChaosScorer.metaCaptureNonce.collect { nonce ->
                if (nonce > lastSeenMetaNonce) {
                    lastSeenMetaNonce = nonce
                    val cur = _uiState.value
                    if (cur.caughtRedHanded) {
                        val nextMeta = cur.noSnitchMetaCount + 1
                        val cheeky = DailyBroadsheetEngine.noSnitchMetaCallout(cur.selectedCharacter, nextMeta)
                        _uiState.update {
                            it.copy(
                                noSnitchMetaCount = nextMeta,
                                noSnitchCalloutText = cheeky
                            )
                        }
                        autoSpeakIfAllowed(cheeky, cur.selectedCharacter)
                    }
                }
            }
        }

        // Live Blocked-Notification Assistant Voice:
        // Speaks blocked message quips ONLY when the phone screen is ON and UNLOCKED
        // (and either f-TAP is open in foreground or "Speak While Unlocked" is enabled).
        // When locked / sleeping, NEVER makes a single sound!
        viewModelScope.launch {
            var lastSeenBlockedNonce = ChaosScorer.liveInterceptVoiceEvent.value.nonce
            ChaosScorer.liveInterceptVoiceEvent.collect { ev ->
                if (ev.nonce > lastSeenBlockedNonce && ev.spokenLine.isNotBlank()) {
                    lastSeenBlockedNonce = ev.nonce
                    _uiState.update { it.copy(incomingAlertNonce = ev.nonce) }
                    val cur = _uiState.value
                    val allowedContext = ChaosScorer.isAppStrictlyInForeground() || cur.speakBlockedWhileUnlocked
                    if (cur.autoSpeakBartender && allowedContext && briefingSpeaker.isDeviceAwakeAndUnlocked()) {
                        // Keep live notification voice alerts short & snappy (~60-90 chars) for fast response!
                        val shortAlert = buildFastBlockedVoiceAlert(ev.sender, ev.sourceApp, ev.spokenLine)
                        briefingSpeaker.speakAutomatic(
                            script = shortAlert,
                            character = cur.selectedCharacter,
                            neuralConfig = buildVoiceConfig(cur)
                        )
                    }
                }
            }
        }

        // Dedicated lightweight collector for voice state (lip-sync ticks flow separately via voiceMouthOpen)
        viewModelScope.launch {
            combine(
                briefingSpeaker.isSpeaking,
                briefingSpeaker.isPreparing,
                briefingSpeaker.status,
                briefingSpeaker.activeVoiceLabel
            ) { speaking, preparing, status, voiceLabel ->
                VoiceStateTick(speaking, preparing, status, voiceLabel)
            }.collect { v ->
                _uiState.update { cur ->
                    cur.copy(
                        ttsSpeaking = v.speaking,
                        ttsPreparing = v.preparing,
                        ttsStatus = v.status,
                        ttsVoiceLabel = v.voiceLabel
                    )
                }
            }
        }

        viewModelScope.launch {
            briefingSpeaker.availableEngines.collect { engines ->
                _uiState.update { it.copy(ttsEngines = engines) }
            }
        }

        viewModelScope.launch {
            combine(
                BlackoutStore.config,
                ChaosScorer.snapshot,
                DirectReplyQueue.previews
            ) { cfg, chaos, replies ->
                CoreStateBundle(cfg, chaos, replies)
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
                        neuralVoiceUrl = cfg.neuralVoiceUrl,
                        neuralVoiceModel = cfg.neuralVoiceModel,
                        neuralVoiceApiKey = cfg.neuralVoiceApiKey,
                        barronVoiceId = cfg.barronVoiceId,
                        useCarlinForMaleBartenders = cfg.useCarlinForMaleBartenders,
                        autoSpeakBartender = cfg.autoSpeakBartender,
                        speakBlockedWhileUnlocked = cfg.speakBlockedWhileUnlocked,
                        vipContacts = cfg.vipContacts,
                        safeWords = cfg.safeWords,
                        emergencyRepeatBypassEnabled = cfg.emergencyRepeatBypass,
                        autoReplyEnabled = cfg.autoReplyEnabled,
                        useColorLogoInNotifications = cfg.useColorLogoInNotifications,
                        alarmSettings = cfg.alarm,
                        nextAlarmLabel = nextLabel,
                        chaos = chaos,
                        queuedReplies = combined.replies,
                        dailyEdition = edition,
                        legalAccepted = !LegalDocuments.needsConsent(cfg.acceptedLegalVersion)
                    )
                }
            }
        }
    }

    private data class VoiceStateTick(
        val speaking: Boolean,
        val preparing: Boolean,
        val status: String?,
        val voiceLabel: String
    )

    private data class CoreStateBundle(
        val cfg: com.theftap.data.BlackoutConfig,
        val chaos: ChaosSnapshot,
        val replies: List<QueuedReplyPreview>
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
        val prevTab = _uiState.value.activeTab
        _uiState.update { it.copy(activeTab = tab) }
        if (tab == TavernTab.DAILY && prevTab != TavernTab.DAILY) {
            val s = _uiState.value
            // Opening the morning Daily report automatically clears overnight re-offender RAM & stale reply handles (zero bloat!)
            ChaosScorer.clearReOffenderMemory()
            DirectReplyQueue.wipeAll()
            val fingerprint = "${s.selectedCharacter.id}:${s.dailyEdition.bannerHeadline}:${s.chaos.blockedCount}"
            if (fingerprint != lastAutoReadDailyFingerprint) {
                lastAutoReadDailyFingerprint = fingerprint
                autoSpeakIfAllowed(s.dailyEdition.ttsBriefingScript, s.selectedCharacter)
            }
        } else if (prevTab == TavernTab.DAILY && tab != TavernTab.DAILY && (_uiState.value.ttsSpeaking || _uiState.value.ttsPreparing)) {
            // If user left Daily before the briefing finished loading, allow it to auto-read next time they return
            if (_uiState.value.ttsPreparing) {
                lastAutoReadDailyFingerprint = ""
            }
            briefingSpeaker.stop()
        }
    }

    fun refreshPermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val health = DeviceHealthInspector.inspectPermissions(appCtx)
            if (health.dndPolicyGranted && BlackoutStore.config.value.mode == TavernMode.LAST_CALL) {
                runCatching { BlackoutDndManager.syncDndForMode(appCtx, TavernMode.LAST_CALL) }
            }
            _uiState.update { it.copy(permissions = health) }
        }
    }

    fun selectCharacter(character: BartenderCharacter) {
        BlackoutStore.setCharacter(appCtx, character)
        val s = _uiState.value
        val freshLine = router.generateBarkeeperLine(character, s.selectedDialect)
        _uiState.update {
            it.copy(
                livePreviewMessage = freshLine,
                bulletOutput = router.generateTakeTheBullet(character, s.selectedDialect, s.bulletTargetName, s.bulletScenario),
                wingmanOutput = router.generateWingmanExcuse(character, s.selectedDialect, s.wingmanTier, s.wingmanTargetName)
            )
        }
        if (s.autoSpeakBartender && briefingSpeaker.isDeviceAwakeAndUnlocked()) {
            autoSpeakIfAllowed(freshLine, character)
        } else {
            briefingSpeaker.preWarmForCharacter(character, s.useCarlinForMaleBartenders)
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
            BartenderCharacter.CHILL, BartenderCharacter.DONUT_DAD -> StageReactionType.POUR_DRINK_SLIDE
            else -> StageReactionType.LAST_CALL_ACTION
        }
        triggerStageReaction(reaction)
        autoSpeakIfAllowed(s.livePreviewMessage, s.selectedCharacter)
    }

    fun cycleLastCallMode() {
        val nextMode = BlackoutStore.cycleMode(appCtx)
        if (nextMode == TavernMode.OPEN_BAR) {
            ChaosScorer.clearReOffenderMemory()
            DirectReplyQueue.wipeAll()
        }
        val line = when (nextMode) {
            TavernMode.LAST_CALL -> "Last Call is live. Phone's locked down, fuck the midnight drama."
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
        autoSpeakIfAllowed(line, _uiState.value.selectedCharacter)
    }

    fun pourFreshLine() {
        val s = _uiState.value
        var fallback = router.generateBarkeeperLine(s.selectedCharacter, s.selectedDialect)
        var guard = 0
        while (fallback == s.livePreviewMessage && guard < 6) {
            fallback = router.generateBarkeeperLine(s.selectedCharacter, s.selectedDialect)
            guard++
        }
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update {
                it.copy(
                    livePreviewMessage = fallback,
                    animationReactionNonce = it.animationReactionNonce + 1,
                    animationReactionType = StageReactionType.POUR_DRINK_SLIDE
                )
            }
            autoSpeakIfAllowed(fallback, s.selectedCharacter)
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
            autoSpeakIfAllowed(outcome.text, s.selectedCharacter)
        }
    }

    // --- 3-TIER ON-DEVICE AI SWITCHBOARD CONTROLS ---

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
        viewModelScope.launch(Dispatchers.IO) {
            val cfg = BlackoutStore.config.value
            val chip = router.inspectChipAi(inForeground = true)
            val lite = router.inspectLiteRtVault(cfg.liteRtSelectedModel)
            val offlineVoice = OfflineVoicePackManager.inspectStatus(appCtx)
            val tier = router.detectBestAvailableTier(
                preference = cfg.aiPreference,
                homePcBridgeUrl = cfg.homePcBridgeUrl,
                liteRtSelectedModel = lite.selectedModelFile,
                inForeground = true
            )
            _uiState.update {
                it.copy(
                    activeAiTier = tier,
                    chipAiStatus = chip,
                    liteRtStatus = lite,
                    offlineVoiceStatus = if (it.offlineVoiceStatus.activeDownloadSlot != null) {
                        it.offlineVoiceStatus
                    } else {
                        offlineVoice
                    }
                )
            }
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

    // --- THE F-TAP DAILY, TTS BRIEFING, COMPLAINT SHREDDER & ANTI-KAREN TRAP ---

    fun selectTtsEngine(packageName: String) {
        briefingSpeaker.setPreferredEngine(packageName.ifBlank { null })
        _uiState.update { it.copy(selectedTtsEngine = packageName) }
    }

    fun openSystemVoiceSettings() {
        briefingSpeaker.openSystemTtsSettings(appCtx)
    }

    private fun buildVoiceConfig(s: TavernUiState): NeuralVoiceRequestConfig {
        val effectiveKey = s.neuralVoiceApiKey.ifBlank {
            if (s.neuralVoiceUrl.contains("api.openai.com", ignoreCase = true)) s.homePcApiKey else ""
        }
        return NeuralVoiceRequestConfig(
            baseUrl = s.neuralVoiceUrl,
            model = s.neuralVoiceModel,
            apiKey = effectiveKey,
            barronVoiceId = s.barronVoiceId,
            useCarlinForMaleBartenders = s.useCarlinForMaleBartenders
        )
    }

    fun toggleMorningBriefingTts() {
        val s = _uiState.value
        briefingSpeaker.toggleSpeak(s.dailyEdition.ttsBriefingScript, s.selectedCharacter, buildVoiceConfig(s))
    }

    fun toggleSpeakCurrentBarLine() {
        val s = _uiState.value
        briefingSpeaker.toggleSpeak(s.livePreviewMessage, s.selectedCharacter, buildVoiceConfig(s))
    }

    fun testBartenderVoiceNow() {
        val s = _uiState.value
        val sample = if (s.selectedCharacter == BartenderCharacter.ORANGE_BARRON) {
            "Listen, folks, nobody locks a phone like me. Bar is closed."
        } else {
            s.livePreviewMessage.ifBlank { s.selectedCharacter.defaultQuote }.take(95)
        }
        briefingSpeaker.toggleSpeak(sample, s.selectedCharacter, buildVoiceConfig(s))
    }

    fun updateNeuralVoiceUrl(url: String) = BlackoutStore.setNeuralVoiceUrl(appCtx, url)
    fun updateNeuralVoiceModel(model: String) = BlackoutStore.setNeuralVoiceModel(appCtx, model)
    fun updateNeuralVoiceApiKey(apiKey: String) = BlackoutStore.setNeuralVoiceApiKey(appCtx, apiKey)
    fun updateBarronVoiceId(voiceId: String) = BlackoutStore.setBarronVoiceId(appCtx, voiceId)

    fun applyVoicePreset(url: String, model: String, barronVoiceId: String) {
        BlackoutStore.setNeuralVoiceUrl(appCtx, url)
        BlackoutStore.setNeuralVoiceModel(appCtx, model)
        BlackoutStore.setBarronVoiceId(appCtx, barronVoiceId)
    }

    private var voiceDownloadJob: Job? = null

    private fun buildFastBlockedVoiceAlert(sender: String, sourceApp: String, rawQuip: String): String {
        val who = sender.trim().ifBlank { sourceApp.ifBlank { "someone" } }
        if (rawQuip.startsWith("Auto-replied to", ignoreCase = true)) {
            return "Blocked $who on $sourceApp, and sent a bartender reply."
        }
        val firstSentence = rawQuip.substringBefore(". ").trim()
        return if (firstSentence.length in 12..95) {
            "$firstSentence."
        } else {
            "Blocked $who on $sourceApp. Bar is closed."
        }
    }

    private fun autoSpeakIfAllowed(script: String, character: BartenderCharacter) {
        val s = _uiState.value
        if (!s.autoSpeakBartender) return
        if (!briefingSpeaker.isDeviceAwakeAndUnlocked()) return
        briefingSpeaker.speakAutomatic(script, character, buildVoiceConfig(s))
    }

    fun stopVoiceOnLockOrBackground() {
        if (!briefingSpeaker.isDeviceAwakeAndUnlocked()) {
            briefingSpeaker.stop()
        }
    }

    fun setAutoSpeakBartender(enabled: Boolean) {
        BlackoutStore.setAutoSpeakBartender(appCtx, enabled)
        if (!enabled) {
            briefingSpeaker.stop()
        }
    }

    fun setSpeakBlockedWhileUnlocked(enabled: Boolean) {
        BlackoutStore.setSpeakBlockedWhileUnlocked(appCtx, enabled)
    }

    fun setUseCarlinForMaleBartenders(enabled: Boolean) {
        BlackoutStore.setUseCarlinForMaleBartenders(appCtx, enabled)
        briefingSpeaker.preWarmForCharacter(_uiState.value.selectedCharacter, enabled)
    }

    fun autoDownloadVoicePack(slot: OfflineVoiceSlot) {
        if (voiceDownloadJob?.isActive == true) return
        voiceDownloadJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    offlineVoiceStatus = it.offlineVoiceStatus.copy(
                        activeDownloadSlot = slot,
                        downloadProgressPercent = 1,
                        summary = "Starting ${slot.displayName} download..."
                    )
                )
            }
            val res = OfflineVoicePackManager.downloadAndInstallVoicePack(
                context = appCtx,
                slot = slot,
                onProgress = { pct, label ->
                    _uiState.update {
                        it.copy(
                            offlineVoiceStatus = it.offlineVoiceStatus.copy(
                                activeDownloadSlot = slot,
                                downloadProgressPercent = pct,
                                summary = label
                            )
                        )
                    }
                }
            )
            briefingSpeaker.invalidateOfflineVoiceCache()
            val refreshed = OfflineVoicePackManager.inspectStatus(appCtx)
            if (res.isSuccess) {
                val cur = _uiState.value
                briefingSpeaker.preWarmForCharacter(cur.selectedCharacter, cur.useCarlinForMaleBartenders)
            }
            _uiState.update {
                it.copy(
                    offlineVoiceStatus = res.fold(
                        onSuccess = { name ->
                            refreshed.copy(summary = "Installed ${slot.displayName}: $name (warming up offline voice!)")
                        },
                        onFailure = { err ->
                            refreshed.copy(summary = "${slot.displayName} download failed: ${err.localizedMessage ?: "check Wi-Fi"}")
                        }
                    )
                )
            }
        }
    }

    fun importVoicePack(slot: OfflineVoiceSlot, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    offlineVoiceStatus = it.offlineVoiceStatus.copy(
                        activeDownloadSlot = slot,
                        downloadProgressPercent = 65,
                        summary = "Importing & patching ${slot.displayName}..."
                    )
                )
            }
            val res = OfflineVoicePackManager.importVoicePackFromUri(appCtx, slot, uri)
            briefingSpeaker.invalidateOfflineVoiceCache()
            val refreshed = OfflineVoicePackManager.inspectStatus(appCtx)
            _uiState.update {
                it.copy(
                    offlineVoiceStatus = res.fold(
                        onSuccess = { name ->
                            refreshed.copy(summary = "Installed ${slot.displayName}: $name (100% offline!)")
                        },
                        onFailure = { err ->
                            refreshed.copy(summary = "Import failed: ${err.localizedMessage ?: "invalid voice pack"}")
                        }
                    )
                )
            }
        }
    }

    fun clearVoicePack(slot: OfflineVoiceSlot) {
        viewModelScope.launch(Dispatchers.IO) {
            OfflineVoicePackManager.clearVoicePack(appCtx, slot)
            briefingSpeaker.invalidateOfflineVoiceCache()
            val refreshed = OfflineVoicePackManager.inspectStatus(appCtx)
            _uiState.update { it.copy(offlineVoiceStatus = refreshed) }
        }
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
        autoSpeakIfAllowed(verdict, s.selectedCharacter)
    }

    fun recordScreenshotTrap(): Int {
        briefingSpeaker.stop()
        return ChaosScorer.recordScreenshotTrapAttempt()
    }

    // --- TAKE THE BULLET, THE WINGMAN, REMOTEINPUT & WEEKLY SLANG SCOUT ---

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
        var fallback = router.generateTakeTheBullet(
            s.selectedCharacter, s.selectedDialect, s.bulletTargetName, s.bulletScenario
        )
        var guard = 0
        while (fallback == s.bulletOutput && guard < 6) {
            fallback = router.generateTakeTheBullet(
                s.selectedCharacter, s.selectedDialect, s.bulletTargetName, s.bulletScenario
            )
            guard++
        }
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update { it.copy(bulletOutput = fallback) }
            autoSpeakIfAllowed(fallback, s.selectedCharacter)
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
            autoSpeakIfAllowed(outcome.text, s.selectedCharacter)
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
        var fallback = router.generateWingmanExcuse(
            s.selectedCharacter, s.selectedDialect, s.wingmanTier, s.wingmanTargetName
        )
        var guard = 0
        while (fallback == s.wingmanOutput && guard < 6) {
            fallback = router.generateWingmanExcuse(
                s.selectedCharacter, s.selectedDialect, s.wingmanTier, s.wingmanTargetName
            )
            guard++
        }
        if (s.activeAiTier == AiTier.TIER_3_CORE_ENGINE) {
            _uiState.update { it.copy(wingmanOutput = fallback) }
            autoSpeakIfAllowed(fallback, s.selectedCharacter)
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
            autoSpeakIfAllowed(outcome.text, s.selectedCharacter)
        }
    }

    fun sendDirectShadeReply(slotId: String, replyText: String) {
        val s = _uiState.value
        val sender = DirectReplyQueue.getSenderForSlot(slotId).orEmpty()
        val branded = ReplyCombinerCore.formatOutgoingBartenderMessage(
            character = s.selectedCharacter,
            senderName = sender,
            bodyText = replyText,
            isAutoReply = true
        )
        val res = DirectReplyQueue.sendReply(appCtx, slotId, branded, s.selectedCharacter)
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

    // --- VIPs, Safe Words, Emergency Override & Tab Wipe ---

    fun addVip(name: String) = BlackoutStore.addVip(appCtx, name)
    fun removeVip(name: String) = BlackoutStore.removeVip(appCtx, name)
    fun addSafeWord(word: String) = BlackoutStore.addSafeWord(appCtx, word)
    fun removeSafeWord(word: String) = BlackoutStore.removeSafeWord(appCtx, word)
    fun setEmergencyRepeatBypass(enabled: Boolean) = BlackoutStore.setEmergencyRepeatBypass(appCtx, enabled)
    fun setAutoReplyEnabled(enabled: Boolean) = BlackoutStore.setAutoReplyEnabled(appCtx, enabled)
    fun setUseColorLogoInNotifications(enabled: Boolean) = BlackoutStore.setUseColorLogoInNotifications(appCtx, enabled)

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
                livePreviewMessage = "Session tab cleared. Clean slate."
            )
        }
    }

    // --- ALARM & SOBRIETY LOCK CONTROLS ---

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

    // --- BARSTOOL CONFESSIONS ---

    fun reloadConfessions() {
        viewModelScope.launch(Dispatchers.IO) {
            val clips = runCatching { confessionVault.listConfessions() }.getOrDefault(emptyList())
            val playing = confessionVault.currentPlayingId()
            _uiState.update {
                it.copy(
                    confessions = clips,
                    playingConfessionId = playing
                )
            }
        }
    }

    fun toggleRecordConfession() {
        if (_uiState.value.isRecordingConfession) {
            recordingTimerJob?.cancel()
            val saved = confessionVault.stopRecording()
            reloadConfessions()
            val reaction = if (saved != null) {
                when (_uiState.value.selectedCharacter) {
                    BartenderCharacter.CHILL -> "Locked behind the bar. Listen to it after coffee."
                    BartenderCharacter.KAREN -> "Recorded and logged. Tomorrow-you is gonna have questions."
                    BartenderCharacter.EXECUTIVE -> "Voice memo archived privately on your device. Zero cloud copies."
                    BartenderCharacter.UNFILTERED -> "Oh fuck yeah, morning-you is gonna cringe hard listening to that."
                    BartenderCharacter.HOLY_ONE -> "Confession safely tucked away on your device. Rest easy, even Jonah slept better after getting things off his chest."
                    BartenderCharacter.ORANGE_BARRON -> "Tremendous confession, folks. Honestly the greatest voice memo ever recorded. Stored locally, zero leaks, believe me."
                    BartenderCharacter.DONUT_DAD -> "Saved behind the bar, buddy. Your secret is safer than my emergency donut stash."
                    BartenderCharacter.SLIM_LYRICIST -> "Voice note locked on the beat. Zero cloud copies, strictly on your device."
                    BartenderCharacter.EL_SKATER -> "Recorded and stashed, man. Tomorrow you is gonna laugh hard at that one."
                    BartenderCharacter.B_MODE -> "Beep boop, voice diary saved safely inside B-Mode's cozy local memory."
                    BartenderCharacter.J_CORE -> "Audio log encrypted locally on device, sir. Zero external transmission."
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
        if (_uiState.value.confessions.isEmpty()) {
            _uiState.update { it.copy(confessionStatusMessage = null) }
        }
    }

    fun burnAllConfessions() {
        recordingTimerJob?.cancel()
        confessionVault.burnAllConfessions()
        reloadConfessions()
        _uiState.update {
            it.copy(
                isRecordingConfession = false,
                recordingElapsedSec = 0,
                playingConfessionId = null,
                confessionStatusMessage = "All Barstool Confessions incinerated. Zero witnesses."
            )
        }
    }

    // --- DROP-IN & OCR ---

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
        autoSpeakIfAllowed(roast, s.selectedCharacter)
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
        ChaosScorer.setNoSnitchOverlayActive(true)
        val cur = _uiState.value
        val attempt = ChaosScorer.snapshot.value.screenshotTrapCount.coerceAtLeast(1)
        val callout = DailyBroadsheetEngine.antiKarenCallout(cur.selectedCharacter, attempt)
        _uiState.update {
            it.copy(
                caughtRedHanded = true,
                noSnitchMetaCount = 0,
                noSnitchCalloutText = callout
            )
        }
    }

    fun dismissCaughtRedHanded() {
        ChaosScorer.setNoSnitchOverlayActive(false)
        _uiState.update {
            it.copy(
                caughtRedHanded = false,
                noSnitchMetaCount = 0,
                noSnitchCalloutText = ""
            )
        }
    }

    override fun onCleared() {
        recordingTimerJob?.cancel()
        confessionVault.release()
        briefingSpeaker.shutdown()
        super.onCleared()
    }
}
