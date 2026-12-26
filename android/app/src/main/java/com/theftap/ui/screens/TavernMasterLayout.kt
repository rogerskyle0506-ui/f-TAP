package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.*
import com.theftap.ui.components.*
import com.theftap.ui.theme.*

private val TAVERN_SCRIM_BRUSH = Brush.verticalGradient(
    listOf(
        Color(0xC2120C08),
        Color(0xA8120C08),
        Color(0xEE120C08)
    )
)

@Composable
fun TavernMasterLayout(
    state: TavernUiState,
    mouthOpenFlow: StateFlow<Boolean> = MutableStateFlow(false),
    onSelectTab: (TavernTab) -> Unit,
    onSelectCharacter: (BartenderCharacter) -> Unit,
    onSelectDialect: (GenerationDialect) -> Unit,
    onToggleLastCall: () -> Unit,
    onPourFreshLine: () -> Unit,
    onAddVip: (String) -> Unit,
    onRemoveVip: (String) -> Unit,
    onAddSafeWord: (String) -> Unit,
    onRemoveSafeWord: (String) -> Unit,
    onToggleEmergencyRepeat: (Boolean) -> Unit,
    onToggleAutoReply: (Boolean) -> Unit,
    onToggleNotifColorLogo: (Boolean) -> Unit,
    onWipeTab: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onRequestBatteryWhitelist: () -> Unit,
    onRequestCallScreeningRole: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onToggleAlarmEnabled: (Boolean) -> Unit,
    onAdjustAlarmTime: (Int, Int) -> Unit,
    onSetPresetAlarmTime: (Int, Int) -> Unit,
    onSelectDifficulty: (SobrietyDifficulty) -> Unit,
    onToggleShameMode: (Boolean) -> Unit,
    onToggleAutoOpenBar: (Boolean) -> Unit,
    onReturnToActiveAlarm: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onToggleRecordConfession: () -> Unit,
    onPlayOrStopConfession: (String) -> Unit,
    onDeleteConfession: (String) -> Unit,
    onBurnAllConfessions: () -> Unit,
    onDropInDraftChange: (String) -> Unit,
    onAnalyzeDropIn: () -> Unit,
    onPickScreenshot: () -> Unit,
    // callbacks
    onSelectBulletScenario: (BulletScenario) -> Unit,
    onBulletTargetChange: (String) -> Unit,
    onRollTakeTheBullet: () -> Unit,
    onSelectWingmanTier: (WingmanHeatTier) -> Unit,
    onWingmanTargetChange: (String) -> Unit,
    onRollWingman: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onSendDirectShadeReply: (String, String) -> Unit,
    onSlangUrlChange: (String) -> Unit,
    onSyncWeeklySlang: () -> Unit,
    onResetSlangCache: () -> Unit,
    // callbacks
    onToggleMorningBriefingTts: () -> Unit,
    onComplaintDraftChange: (String) -> Unit,
    onShredComplaint: () -> Unit,
    // callbacks
    onSelectAiPreference: (AiTierPreference) -> Unit,
    onHomePcUrlChange: (String) -> Unit,
    onHomePcModelChange: (String) -> Unit,
    onHomePcApiKeyChange: (String) -> Unit,
    onApplyBridgePreset: (String, String) -> Unit,
    onPingHomePcBridge: () -> Unit,
    onRefreshDeviceAi: () -> Unit,
    onImportLiteRtModel: () -> Unit,
    onSelectLiteRtModel: (String) -> Unit,
    onClearLiteRtVault: () -> Unit,
    // & Release Legal callbacks
    onTapBartenderStage: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSelectTtsEngine: (String) -> Unit,
    onOpenSystemVoices: () -> Unit,
    onToggleSpeakBarLine: () -> Unit,
    onNeuralVoiceUrlChange: (String) -> Unit,
    onNeuralVoiceModelChange: (String) -> Unit,
    onNeuralVoiceApiKeyChange: (String) -> Unit,
    onBarronVoiceIdChange: (String) -> Unit,
    onApplyVoicePreset: (String, String, String) -> Unit,
    onTestBartenderVoice: () -> Unit,
    onAutoInstallVoicePack: (OfflineVoiceSlot) -> Unit,
    onImportVoicePack: (OfflineVoiceSlot) -> Unit,
    onClearVoicePack: (OfflineVoiceSlot) -> Unit,
    onToggleUseCarlinForMale: (Boolean) -> Unit,
    onToggleAutoSpeakBartender: (Boolean) -> Unit,
    onToggleSpeakBlockedWhileUnlocked: (Boolean) -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().background(CharredOak)) {
        Image(
            painter = painterResource(id = R.drawable.bg_tavern_splash),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TAVERN_SCRIM_BRUSH)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_the_f_tap),
                        contentDescription = "The F-Tap Logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "THE F-TAP",
                            color = BrightBrass,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "PRIVATE • ON-DEVICE",
                            color = SmokeMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x991C120C))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    CoverBadge(size = 32.dp)
                    Text(
                        text = "LOCKED",
                        color = BrightBrass,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 6-Tab Horizontally Scrollable Brass Navigation Strip (never clips on narrow screens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC18100A))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TavernTab.entries.forEach { tab ->
                    val active = tab == state.activeTab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) BrightBrass else Color.Transparent)
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 10.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label.uppercase(),
                            color = if (active) CharredOak else BroadsheetCream,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.activeTab) {
                    TavernTab.THE_BAR -> {
                        // Seamless In-Scene Photorealistic Bartender behind the Oak Bar Rail
                        AnimatedBartenderStage(
                            character = state.selectedCharacter,
                            spokenText = state.livePreviewMessage,
                            isTtsSpeaking = state.ttsSpeaking,
                            isTtsPreparing = state.ttsPreparing,
                            mouthOpenFlow = mouthOpenFlow,
                            autoSpeakEnabled = state.autoSpeakBartender,
                            activeMode = state.activeMode,
                            alertPulseNonce = state.incomingAlertNonce,
                            reactionNonce = state.animationReactionNonce,
                            reactionType = state.animationReactionType,
                            stageHeight = 252.dp,
                            showBarLedge = true,
                            onTapBartender = onTapBartenderStage
                        )

                        CharacterSpeechBubble(
                            character = state.selectedCharacter,
                            message = state.livePreviewMessage,
                            isSpeaking = state.ttsSpeaking,
                            isPreparing = state.ttsPreparing,
                            voiceStatusText = state.ttsStatus,
                            autoSpeakEnabled = state.autoSpeakBartender,
                            onToggleAutoSpeak = onToggleAutoSpeakBartender,
                            onToggleSpeak = onToggleSpeakBarLine
                        )

                        TavernLeatherCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "HOUSE STATUS",
                                            color = SmokeMuted,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 1.2.sp
                                        )
                                        InfoTipIcon(
                                            title = "House Status & Last Call",
                                            message = "Switch between Open Bar (normal phone), Last Call (silences calls & texts, lets VIPs and 3x emergencies through, and auto-replies), and On the Clock (mutes noisy social apps during work)."
                                        )
                                    }
                                    Text(
                                        text = state.activeMode.label,
                                        color = if (state.activeMode == TavernMode.LAST_CALL) WhiskeyAmber else BrightBrass,
                                        fontSize = 18.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 2
                                    )
                                }
                                Text(
                                    text = if (state.activeMode == TavernMode.OPEN_BAR) "OFF" else "ARMED",
                                    color = CharredOak,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (state.activeMode == TavernMode.OPEN_BAR) SmokeMuted else WhiskeyAmber
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                StatPill("BLOCKED", "${state.chaos.blockedCount}")
                                StatPill("SHREDDED", "${state.chaos.shreddedComplaintsCount}")
                                StatPill("BAR CREDIT", "${state.chaos.barCreditScore}")
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            BrassButton(
                                text = when (state.activeMode) {
                                    TavernMode.OPEN_BAR -> "PULL LAST CALL"
                                    TavernMode.LAST_CALL -> "SWITCH TO ON THE CLOCK"
                                    TavernMode.ON_THE_CLOCK -> "RE-OPEN THE BAR"
                                },
                                onClick = onToggleLastCall,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Quick teaser banner straight into The F-Tap Daily
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(BroadsheetCream)
                                .border(2.dp, TarnishedBrass, RoundedCornerShape(14.dp))
                                .clickable { onSelectTab(TavernTab.DAILY) }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Column {
                                Text(
                                    text = "THE F-TAP DAILY • TAP TO READ MORNING PAPER",
                                    color = CrimsonSeal,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = state.dailyEdition.bannerHeadline,
                                    color = Color(0xFF1D1510),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "CHOOSE YOUR BARTENDER",
                                    color = BrightBrass,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.4.sp
                                )
                                InfoTipIcon(
                                    title = "Choose Your Bartender",
                                    message = "Tap any bartender to change who guards your phone, answers messages, and writes your morning paper. Selecting The Holy One automatically turns on PG Clean Mode."
                                )
                            }
                            if (state.selectedCharacter.isCleanMode) {
                                Text(
                                    text = "CLEAN MODE • PG",
                                    color = CharredOak,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.8.sp,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BrightBrass)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            BartenderCharacter.entries.chunked(3).forEach { rowChars ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowChars.forEach { character ->
                                        val selected = character == state.selectedCharacter
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(102.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) Color(0x66C89B4B) else Color(0x66120C08))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) BrightBrass else TarnishedBrass.copy(alpha = 0.35f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectCharacter(character) }
                                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = avatarResFor(character)),
                                                contentDescription = character.displayName,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            Text(
                                                text = character.shortLabel,
                                                color = if (selected) BrightBrass else BroadsheetCream,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                            if (character.isCleanMode) {
                                                Text(
                                                    text = "CLEAN",
                                                    color = if (selected) BrightBrass else SmokeMuted,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                    repeat((3 - rowChars.size).coerceAtLeast(0)) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when {
                                    state.selectedCharacter == BartenderCharacter.ORANGE_BARRON -> "VOICE STYLE • EXCLUSIVE BARRON"
                                    state.selectedCharacter.isCleanMode -> "SPEAKING STYLE • CLEAN MODE"
                                    else -> "SPEAKING STYLE"
                                },
                                color = BrightBrass,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.1.sp,
                                maxLines = 1
                            )
                            InfoTipIcon(
                                title = "Speaking Style",
                                message = "Pick the slang and humor era for your bartender. The Orange Barron uses his own exclusive voice library."
                            )
                        }
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GenerationDialect.entries.forEach { dialect ->
                                val selected = dialect == state.selectedDialect
                                Text(
                                    text = dialect.label,
                                    color = if (selected) CharredOak else BroadsheetCream,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(if (selected) BrightBrass else Color(0xAA21150F))
                                        .border(1.dp, TarnishedBrass, RoundedCornerShape(18.dp))
                                        .clickable { onSelectDialect(dialect) }
                                        .padding(horizontal = 13.dp, vertical = 8.dp)
                                )
                            }
                        }

                        BrassButton(
                            text = "POUR A FRESH ROAST",
                            onClick = onPourFreshLine,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "${state.activeAiTier.label} • ${state.dailyEdition.trophies.count { it.unlocked }}/${state.dailyEdition.trophies.size} Trophies Unlocked",
                            color = SmokeMuted,
                            fontSize = 11.sp
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "TERMS OF SERVICE",
                                color = BrightBrass,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x991C120C))
                                    .border(1.dp, TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { onOpenTerms() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "PRIVACY POLICY",
                                color = BrightBrass,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x991C120C))
                                    .border(1.dp, TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                                    .clickable { onOpenPrivacy() }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    TavernTab.DAILY -> {
                        TheFTapDailyScreen(
                            state = state,
                            onToggleTtsBriefing = onToggleMorningBriefingTts,
                            onSelectTtsEngine = onSelectTtsEngine,
                            onOpenSystemVoices = onOpenSystemVoices,
                            onComplaintDraftChange = onComplaintDraftChange,
                            onShredComplaint = onShredComplaint,
                            onWipeTab = onWipeTab
                        )
                    }

                    TavernTab.AI_ENGINE -> {
                        AiSwitchboardScreen(
                            state = state,
                            onSelectAiPreference = onSelectAiPreference,
                            onHomePcUrlChange = onHomePcUrlChange,
                            onHomePcModelChange = onHomePcModelChange,
                            onHomePcApiKeyChange = onHomePcApiKeyChange,
                            onApplyBridgePreset = onApplyBridgePreset,
                            onPingHomePcBridge = onPingHomePcBridge,
                            onRefreshDeviceAi = onRefreshDeviceAi,
                            onImportLiteRtModel = onImportLiteRtModel,
                            onSelectLiteRtModel = onSelectLiteRtModel,
                            onClearLiteRtVault = onClearLiteRtVault,
                            onNeuralVoiceUrlChange = onNeuralVoiceUrlChange,
                            onNeuralVoiceModelChange = onNeuralVoiceModelChange,
                            onNeuralVoiceApiKeyChange = onNeuralVoiceApiKeyChange,
                            onBarronVoiceIdChange = onBarronVoiceIdChange,
                            onApplyVoicePreset = onApplyVoicePreset,
                            onTestBartenderVoice = onTestBartenderVoice,
                            onOpenSystemVoices = onOpenSystemVoices,
                            onAutoInstallVoicePack = onAutoInstallVoicePack,
                            onImportVoicePack = onImportVoicePack,
                            onClearVoicePack = onClearVoicePack,
                            onToggleUseCarlinForMale = onToggleUseCarlinForMale,
                            onToggleAutoSpeakBartender = onToggleAutoSpeakBartender,
                            onToggleSpeakBlockedWhileUnlocked = onToggleSpeakBlockedWhileUnlocked
                        )
                    }

                    TavernTab.WINGMAN -> {
                        WingmanAndReplySection(
                            state = state,
                            onSelectBulletScenario = onSelectBulletScenario,
                            onBulletTargetChange = onBulletTargetChange,
                            onRollTakeTheBullet = onRollTakeTheBullet,
                            onSelectWingmanTier = onSelectWingmanTier,
                            onWingmanTargetChange = onWingmanTargetChange,
                            onRollWingman = onRollWingman,
                            onCopyText = onCopyText,
                            onShareText = onShareText,
                            onSendDirectShadeReply = onSendDirectShadeReply,
                            onSlangUrlChange = onSlangUrlChange,
                            onSyncWeeklySlang = onSyncWeeklySlang,
                            onResetSlangCache = onResetSlangCache
                        )
                    }

                    TavernTab.BOUNCER -> {
                        BouncerControlSection(
                            state = state,
                            onAddVip = onAddVip,
                            onRemoveVip = onRemoveVip,
                            onAddSafeWord = onAddSafeWord,
                            onRemoveSafeWord = onRemoveSafeWord,
                            onToggleEmergencyRepeat = onToggleEmergencyRepeat,
                            onToggleAutoReply = onToggleAutoReply,
                            onToggleNotifColorLogo = onToggleNotifColorLogo,
                            onWipeTab = onWipeTab,
                            onOpenListenerSettings = onOpenListenerSettings,
                            onOpenDndSettings = onOpenDndSettings,
                            onRequestBatteryWhitelist = onRequestBatteryWhitelist,
                            onRequestCallScreeningRole = onRequestCallScreeningRole,
                            onRequestContactsPermission = onRequestContactsPermission
                        )
                    }

                    TavernTab.ALARM -> {
                        AlarmAndConfessionsSection(
                            state = state,
                            onToggleAlarmEnabled = onToggleAlarmEnabled,
                            onAdjustAlarmTime = onAdjustAlarmTime,
                            onSetPresetAlarmTime = onSetPresetAlarmTime,
                            onSelectDifficulty = onSelectDifficulty,
                            onToggleShameMode = onToggleShameMode,
                            onToggleAutoOpenBar = onToggleAutoOpenBar,
                            onReturnToActiveAlarm = onReturnToActiveAlarm,
                            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                            onToggleRecordConfession = onToggleRecordConfession,
                            onPlayOrStopConfession = onPlayOrStopConfession,
                            onDeleteConfession = onDeleteConfession,
                            onBurnAllConfessions = onBurnAllConfessions
                        )
                    }

                    TavernTab.DROP_IN -> {
                        DropInSection(
                            state = state,
                            onDraftChange = onDropInDraftChange,
                            onAnalyzeText = onAnalyzeDropIn,
                            onPickScreenshot = onPickScreenshot
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xAA120C08))
            .border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Text(value, color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 15.sp)
        Text(label, color = SmokeMuted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
