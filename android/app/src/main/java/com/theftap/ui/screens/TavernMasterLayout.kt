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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.*
import com.theftap.ui.components.*
import com.theftap.ui.theme.*

@Composable
fun TavernMasterLayout(
    state: TavernUiState,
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
    // Phase 4 callbacks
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
    // Phase 5 callbacks
    onToggleMorningBriefingTts: () -> Unit,
    onComplaintDraftChange: (String) -> Unit,
    onShredComplaint: () -> Unit,
    // Phase 6 callbacks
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
    // Phase 8 & Release Legal callbacks
    onTapBartenderStage: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onSelectTtsEngine: (String) -> Unit,
    onOpenSystemVoices: () -> Unit,
    onToggleScreenshotProtection: (Boolean) -> Unit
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
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xC2120C08),
                            Color(0xA8120C08),
                            Color(0xEE120C08)
                        )
                    )
                )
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
                            text = if (state.screenshotProtectionEnabled) {
                                "FLAG_SECURE • RAM-ONLY"
                            } else {
                                "TEST MODE • SCREENSHOTS ON"
                            },
                            color = if (state.screenshotProtectionEnabled) SmokeMuted else WhiskeyAmber,
                            fontSize = 10.sp,
                            fontWeight = if (state.screenshotProtectionEnabled) FontWeight.Normal else FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                    }
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (state.screenshotProtectionEnabled) Color(0x991C120C) else Color(0xCC3B1C0E)
                        )
                        .border(
                            1.dp,
                            if (state.screenshotProtectionEnabled) TarnishedBrass else WhiskeyAmber,
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onToggleScreenshotProtection(!state.screenshotProtectionEnabled)
                        }
                        .padding(horizontal = 6.dp, vertical = 3.dp)
                ) {
                    CoverBadge(size = 32.dp)
                    Text(
                        text = if (state.screenshotProtectionEnabled) "LOCKED" else "TEST",
                        color = if (state.screenshotProtectionEnabled) BrightBrass else WhiskeyAmber,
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
                        // Phase 8: Seamless In-Scene Photorealistic Bartender behind the Oak Bar Rail
                        AnimatedBartenderStage(
                            character = state.selectedCharacter,
                            spokenText = state.livePreviewMessage,
                            isTtsSpeaking = state.ttsSpeaking,
                            reactionNonce = state.animationReactionNonce,
                            reactionType = state.animationReactionType,
                            stageHeight = 252.dp,
                            showBarLedge = true,
                            onTapBartender = onTapBartenderStage
                        )

                        CharacterSpeechBubble(
                            character = state.selectedCharacter,
                            message = state.livePreviewMessage
                        )

                        TavernLeatherCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "HOUSE STATUS",
                                        color = SmokeMuted,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp
                                    )
                                    Text(
                                        text = state.activeMode.label,
                                        color = if (state.activeMode == TavernMode.LAST_CALL) WhiskeyAmber else BrightBrass,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                                Text(
                                    text = if (state.activeMode == TavernMode.OPEN_BAR) "OFF" else "ARMED",
                                    color = CharredOak,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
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
                                StatPill("86'D (RAM)", "${state.chaos.blockedCount}")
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
                            Text(
                                text = "CHOOSE YOUR BARTENDER",
                                color = BrightBrass,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp
                            )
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
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (selected) Color(0x66C89B4B) else Color(0x66120C08))
                                                .border(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) BrightBrass else TarnishedBrass.copy(alpha = 0.35f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSelectCharacter(character) }
                                                .padding(vertical = 10.dp, horizontal = 4.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = avatarResFor(character)),
                                                contentDescription = character.displayName,
                                                modifier = Modifier
                                                    .size(50.dp)
                                                    .clip(CircleShape)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = character.shortLabel,
                                                color = if (selected) BrightBrass else BroadsheetCream,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            if (character.isCleanMode) {
                                                Text(
                                                    text = "CLEAN",
                                                    color = if (selected) BrightBrass else SmokeMuted,
                                                    fontSize = 8.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.6.sp
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = when {
                                state.selectedCharacter == BartenderCharacter.ORANGE_BARRON -> "BARRON WEAVE ENGINE • EXCLUSIVE VOICE"
                                state.selectedCharacter.isCleanMode -> "GENERATION DIALECT • CLEAN MODE ON"
                                else -> "GENERATION DIALECT • RULE #1 OPEN"
                            },
                            color = BrightBrass,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.1.sp,
                            maxLines = 1
                        )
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
                            text = "POUR ANOTHER 3-PART ROAST",
                            onClick = onPourFreshLine,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "${state.activeAiTier.label} • Slang v${state.slangPack.version} • ${state.dailyEdition.trophies.count { it.unlocked }}/${state.dailyEdition.trophies.size} Trophies",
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
                            onToggleScreenshotProtection = onToggleScreenshotProtection,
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
                            onClearLiteRtVault = onClearLiteRtVault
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
