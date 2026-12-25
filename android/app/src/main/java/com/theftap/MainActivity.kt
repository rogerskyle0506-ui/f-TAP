package com.theftap

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.theftap.engine.BartenderShareMedia
import com.theftap.engine.ChaosScorer
import com.theftap.engine.ReplyCombinerCore
import com.theftap.model.BartenderCharacter
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.engine.LegalTab
import com.theftap.model.OfflineVoiceSlot
import com.theftap.ui.screens.CaughtRedHandedOverlay
import com.theftap.ui.screens.LegalDocumentScreen
import com.theftap.service.SobrietyAlarmController
import com.theftap.ui.screens.TavernMasterLayout
import com.theftap.ui.theme.TheFTapTheme
import com.theftap.viewmodel.TavernViewModel
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val viewModel: TavernViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TavernViewModel(application) as T
            }
        }
    }
    private var screenCaptureCallback: Any? = null
    private var captureCallbackRegistered: Boolean = false
    private var screenRecordingCallback: java.util.function.Consumer<Int>? = null
    private var lastVolDownAtMs: Long = 0L
    private var lastThreeFingerAtMs: Long = 0L

    private val notificationPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshPermissions()
        }

    private val recordAudioPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            viewModel.refreshPermissions()
            if (granted) {
                viewModel.toggleRecordConfession()
            }
        }

    private val contactsPermLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            viewModel.refreshPermissions()
        }

    private val callScreeningRoleLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.refreshPermissions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // HARD PRIVACY LOCK: Pure black screen on screenshots, recordings, & recent apps peek
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            screenCaptureCallback = Api34ScreenCaptureBridge.createCallback {
                handleScreenshotSignal()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            screenRecordingCallback = Api35ScreenRecordBridge.createCallback {
                ChaosScorer.triggerScreenshotTrapFlash()
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotifPerm = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotifPerm) {
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        handleShareIntent(intent)

        setContent {
            TheFTapTheme {
                val state by viewModel.uiState.collectAsState()

                // Leak-proof shareable No-Snitch roast window:
                // Only clear FLAG_SECURE AFTER the pure #000000 roast overlay is fully committed on screen,
                // and ALWAYS re-lock FLAG_SECURE before the real app is revealed again!
                LaunchedEffect(state.caughtRedHanded) {
                    if (state.caughtRedHanded) {
                        delay(220L)
                        if (viewModel.uiState.value.caughtRedHanded) {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        }
                    } else {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }

                val photoPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia()
                ) { uri ->
                    if (uri != null) {
                        viewModel.processDropInScreenshot(uri, "Uploaded Screenshot")
                    }
                }
                val modelPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importLiteRtModel(uri)
                    }
                }
                var pendingVoiceSlot by remember { mutableStateOf(OfflineVoiceSlot.BARRON) }
                val voicePackPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importVoicePack(pendingVoiceSlot, uri)
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                if (!state.legalAccepted || state.showLegalModal) {
                    LegalDocumentScreen(
                        isFirstLaunchGate = !state.legalAccepted,
                        initialTab = state.legalInitialTab,
                        onAccept = viewModel::acceptLegalTerms,
                        onClose = viewModel::closeLegalSheet
                    )
                } else {
                TavernMasterLayout(
                    state = state,
                    mouthOpenFlow = viewModel.voiceMouthOpen,
                    onSelectTab = viewModel::selectTab,
                    onSelectCharacter = viewModel::selectCharacter,
                    onSelectDialect = viewModel::selectDialect,
                    onToggleLastCall = viewModel::cycleLastCallMode,
                    onPourFreshLine = viewModel::pourFreshLine,
                    onAddVip = viewModel::addVip,
                    onRemoveVip = viewModel::removeVip,
                    onAddSafeWord = viewModel::addSafeWord,
                    onRemoveSafeWord = viewModel::removeSafeWord,
                    onToggleEmergencyRepeat = viewModel::setEmergencyRepeatBypass,
                    onToggleAutoReply = viewModel::setAutoReplyEnabled,
                    onToggleNotifColorLogo = viewModel::setUseColorLogoInNotifications,
                    onWipeTab = viewModel::wipeRamTab,
                    onOpenListenerSettings = {
                        runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                    },
                    onOpenDndSettings = {
                        runCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)) }
                    },
                    onRequestBatteryWhitelist = { requestBatteryOptimizationBypass() },
                    onRequestCallScreeningRole = { requestCallScreeningRole() },
                    onRequestContactsPermission = {
                        contactsPermLauncher.launch(Manifest.permission.READ_CONTACTS)
                    },
                    onToggleAlarmEnabled = viewModel::setAlarmEnabled,
                    onAdjustAlarmTime = viewModel::adjustAlarmTime,
                    onSetPresetAlarmTime = viewModel::setPresetAlarmTime,
                    onSelectDifficulty = viewModel::setSobrietyDifficulty,
                    onToggleShameMode = viewModel::setShameModeEnabled,
                    onToggleAutoOpenBar = viewModel::setAutoOpenBarOnPass,
                    onReturnToActiveAlarm = {
                        if (SobrietyAlarmController.isRinging.value) {
                            startActivity(SobrietyAlarmController.buildReturnIntent(this@MainActivity))
                        }
                    },
                    onOpenExactAlarmSettings = { openExactAlarmSettings() },
                    onToggleRecordConfession = { handleConfessionMicTap() },
                    onPlayOrStopConfession = viewModel::togglePlayConfession,
                    onDeleteConfession = viewModel::deleteConfession,
                    onBurnAllConfessions = viewModel::burnAllConfessions,
                    onDropInDraftChange = viewModel::updateDropInDraft,
                    onAnalyzeDropIn = {
                        viewModel.processDropInText(state.dropInDraft, "Manual Drop-In")
                    },
                    onPickScreenshot = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSelectBulletScenario = viewModel::selectBulletScenario,
                    onBulletTargetChange = viewModel::updateBulletTarget,
                    onRollTakeTheBullet = viewModel::rollTakeTheBullet,
                    onSelectWingmanTier = viewModel::selectWingmanTier,
                    onWingmanTargetChange = viewModel::updateWingmanTarget,
                    onRollWingman = viewModel::rollWingmanExcuse,
                    onCopyText = { copyToClipboard(it) },
                    onShareText = { shareWithBartenderCard(it, state.selectedCharacter) },
                    onSendDirectShadeReply = viewModel::sendDirectShadeReply,
                    onSlangUrlChange = viewModel::updateSlangOtaUrl,
                    onSyncWeeklySlang = viewModel::syncWeeklySlang,
                    onResetSlangCache = viewModel::resetSlangCache,
                    onToggleMorningBriefingTts = viewModel::toggleMorningBriefingTts,
                    onComplaintDraftChange = viewModel::updateComplaintDraft,
                    onShredComplaint = viewModel::shredComplaint,
                    onSelectAiPreference = viewModel::selectAiPreference,
                    onHomePcUrlChange = viewModel::updateHomePcBridgeUrl,
                    onHomePcModelChange = viewModel::updateHomePcModelName,
                    onHomePcApiKeyChange = viewModel::updateHomePcApiKey,
                    onApplyBridgePreset = viewModel::applyBridgePreset,
                    onPingHomePcBridge = viewModel::pingHomePcBridge,
                    onRefreshDeviceAi = viewModel::refreshDeviceAiHardware,
                    onImportLiteRtModel = { modelPicker.launch(arrayOf("*/*")) },
                    onSelectLiteRtModel = viewModel::selectLiteRtModel,
                    onClearLiteRtVault = viewModel::clearLiteRtVault,
                    onTapBartenderStage = viewModel::onTapBartenderStage,
                    onOpenTerms = { viewModel.openLegalSheet(LegalTab.TERMS) },
                    onOpenPrivacy = { viewModel.openLegalSheet(LegalTab.PRIVACY) },
                    onSelectTtsEngine = viewModel::selectTtsEngine,
                    onOpenSystemVoices = viewModel::openSystemVoiceSettings,
                    onToggleSpeakBarLine = viewModel::toggleSpeakCurrentBarLine,
                    onNeuralVoiceUrlChange = viewModel::updateNeuralVoiceUrl,
                    onNeuralVoiceModelChange = viewModel::updateNeuralVoiceModel,
                    onNeuralVoiceApiKeyChange = viewModel::updateNeuralVoiceApiKey,
                    onBarronVoiceIdChange = viewModel::updateBarronVoiceId,
                    onApplyVoicePreset = viewModel::applyVoicePreset,
                    onTestBartenderVoice = viewModel::testBartenderVoiceNow,
                    onAutoInstallVoicePack = viewModel::autoDownloadVoicePack,
                    onImportVoicePack = { slot ->
                        pendingVoiceSlot = slot
                        voicePackPicker.launch(arrayOf("*/*"))
                    },
                    onClearVoicePack = viewModel::clearVoicePack,
                    onToggleUseCarlinForMale = viewModel::setUseCarlinForMaleBartenders,
                    onToggleAutoSpeakBartender = viewModel::setAutoSpeakBartender,
                    onToggleSpeakBlockedWhileUnlocked = viewModel::setSpeakBlockedWhileUnlocked
                )
                }

                // Automatic 5-second pure #000000 No-Snitching overlay (shareable roast window!)
                if (state.caughtRedHanded) {
                    val attempt = state.chaos.screenshotTrapCount.coerceAtLeast(1)
                    val callout = state.noSnitchCalloutText.ifBlank {
                        DailyBroadsheetEngine.antiKarenCallout(state.selectedCharacter, attempt)
                    }
                    CaughtRedHandedOverlay(
                        character = state.selectedCharacter,
                        attemptNumber = attempt,
                        metaCaptureCount = state.noSnitchMetaCount,
                        calloutText = callout,
                        isTtsSpeaking = state.ttsSpeaking,
                        mouthOpenFlow = viewModel.voiceMouthOpen,
                        durationMs = 5_000L,
                        onBeforeDismiss = {
                            // Re-lock FLAG_SECURE BEFORE dismissing the opaque black overlay!
                            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                        },
                        onDismiss = viewModel::dismissCaughtRedHanded
                    )
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleScreenshotSignal(nowMs: Long = System.currentTimeMillis()) {
        if (viewModel.uiState.value.caughtRedHanded) {
            // User snapped a screenshot OF the No-Snitch screen! Fire cheeky secondary remark!
            ChaosScorer.triggerNoSnitchMetaCapture(nowMs)
        } else {
            ChaosScorer.triggerScreenshotTrapFlash(nowMs)
        }
    }

    override fun onResume() {
        super.onResume()
        if (!viewModel.uiState.value.caughtRedHanded) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        ChaosScorer.setAppForeground(true)
        viewModel.refreshPermissions()
        viewModel.reloadConfessions()
        // If an alarm is actively ringing, bounce straight back to the Sobriety Lock screen!
        if (SobrietyAlarmController.isRinging.value) {
            startActivity(SobrietyAlarmController.buildReturnIntent(this))
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!viewModel.uiState.value.caughtRedHanded) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    override fun onPause() {
        // Always re-lock FLAG_SECURE immediately when leaving the app so Recents never leaks!
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (viewModel.uiState.value.caughtRedHanded) {
            viewModel.dismissCaughtRedHanded()
        }
        viewModel.stopVoiceOnLockOrBackground()
        ChaosScorer.setAppForeground(false)
        super.onPause()
    }

    /**
     * Layer 2 Anti-Karen Trap: Catches hardware screenshot shortcuts even when FLAG_SECURE
     * suppresses Android 14+ ScreenCaptureCallback (SYSRQ or OS-canceled Power + Volume Down).
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val now = System.currentTimeMillis()
        when (event.keyCode) {
            KeyEvent.KEYCODE_SYSRQ -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    handleScreenshotSignal(now)
                }
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                    lastVolDownAtMs = now
                } else if (event.action == KeyEvent.ACTION_UP && event.isCanceled && (now - lastVolDownAtMs) in 0L..2_000L) {
                    // Normal volume-down release has isCanceled=false; OS sets FLAG_CANCELED when intercepting Power+VolDown!
                    lastVolDownAtMs = 0L
                    handleScreenshotSignal(now)
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    /**
     * Layer 3 Anti-Karen Trap: Catches OEM 3-finger screenshot swipe gestures (e.g. Ulefone / MediaTek)
     * where the OS steals a 3-pointer touch stream with ACTION_CANCEL before FLAG_SECURE blocks capture.
     */
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        val now = System.currentTimeMillis()
        when (ev.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (ev.pointerCount >= 3) {
                    lastThreeFingerAtMs = now
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                if (lastThreeFingerAtMs > 0L && (now - lastThreeFingerAtMs) in 0L..1_200L) {
                    lastThreeFingerAtMs = 0L
                    handleScreenshotSignal(now)
                }
            }
            MotionEvent.ACTION_UP -> {
                lastThreeFingerAtMs = 0L
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun syncScreenCaptureRegistration(shouldRegister: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return
        val cb = screenCaptureCallback ?: return
        if (shouldRegister && !captureCallbackRegistered) {
            if (Api34ScreenCaptureBridge.register(this, cb)) {
                captureCallbackRegistered = true
            }
        } else if (!shouldRegister && captureCallbackRegistered) {
            Api34ScreenCaptureBridge.unregister(this, cb)
            captureCallbackRegistered = false
        }
    }

    override fun onStart() {
        super.onStart()
        syncScreenCaptureRegistration(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            screenRecordingCallback?.let { cb ->
                if (Api35ScreenRecordBridge.registerAndCheckVisible(this, cb)) {
                    ChaosScorer.triggerScreenshotTrapFlash()
                }
            }
        }
    }

    override fun onStop() {
        syncScreenCaptureRegistration(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            screenRecordingCallback?.let { cb ->
                Api35ScreenRecordBridge.unregister(this, cb)
            }
        }
        super.onStop()
    }

    private fun copyToClipboard(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("The F-Tap Reply", text))
        Toast.makeText(this, "Copied to clipboard!", Toast.LENGTH_SHORT).show()
    }

    private fun shareWithBartenderCard(text: String, character: BartenderCharacter) {
        val brandedText = ReplyCombinerCore.formatOutgoingBartenderMessage(
            character = character,
            senderName = "",
            bodyText = text,
            isAutoReply = false
        )
        val pngUri = BartenderShareMedia.getCompactBartenderPngUri(this, character)
        val intent = if (pngUri != null) {
            Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, pngUri)
                putExtra(Intent.EXTRA_TEXT, brandedText)
                clipData = ClipData.newRawUri(character.displayName, pngUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, brandedText)
            }
        }
        runCatching { startActivity(Intent.createChooser(intent, "Send via ${character.displayName}")) }
    }

    private fun handleConfessionMicTap() {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            viewModel.toggleRecordConfession()
        } else {
            recordAudioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:$packageName")
                })
            }
        }
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_SEND) return
        val mime = intent.type.orEmpty()
        when {
            mime.startsWith("text/") -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.take(4_000)
                if (!sharedText.isNullOrBlank()) {
                    viewModel.processDropInText(sharedText, "Shared Text Drop-In")
                }
            }
            mime.startsWith("image/") -> {
                val imageUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val safeScheme = imageUri?.scheme?.lowercase()
                if (imageUri != null && (safeScheme == "content" || safeScheme == "android.resource")) {
                    viewModel.processDropInScreenshot(imageUri, "Shared Screenshot OCR")
                }
            }
        }
    }


    private fun requestCallScreeningRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = getSystemService(Context.ROLE_SERVICE) as? RoleManager
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) && !rm.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
                runCatching {
                    callScreeningRoleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                }.onFailure {
                    Toast.makeText(this, "Open Android Default Apps -> Caller ID & spam app -> The F-Tap", Toast.LENGTH_LONG).show()
                }
                return
            }
        }
        Toast.makeText(this, "Call Screening is active or requires Android 10+.", Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryOptimizationBypass() {
        runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private object Api34ScreenCaptureBridge {
    fun createCallback(onCaptured: () -> Unit): Any =
        Activity.ScreenCaptureCallback { onCaptured() }

    fun register(activity: Activity, callback: Any): Boolean = runCatching {
        val cb = callback as? Activity.ScreenCaptureCallback ?: return false
        activity.registerScreenCaptureCallback(activity.mainExecutor, cb)
        true
    }.getOrDefault(false)

    fun unregister(activity: Activity, callback: Any) {
        runCatching {
            val cb = callback as? Activity.ScreenCaptureCallback ?: return
            activity.unregisterScreenCaptureCallback(cb)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private object Api35ScreenRecordBridge {
    fun createCallback(onVisible: () -> Unit): java.util.function.Consumer<Int> =
        java.util.function.Consumer { state ->
            if (state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE) {
                onVisible()
            }
        }

    fun registerAndCheckVisible(activity: Activity, callback: java.util.function.Consumer<Int>): Boolean = runCatching {
        val state = activity.windowManager.addScreenRecordingCallback(activity.mainExecutor, callback)
        state == WindowManager.SCREEN_RECORDING_STATE_VISIBLE
    }.getOrDefault(false)

    fun unregister(activity: Activity, callback: java.util.function.Consumer<Int>) {
        runCatching { activity.windowManager.removeScreenRecordingCallback(callback) }
    }
}
