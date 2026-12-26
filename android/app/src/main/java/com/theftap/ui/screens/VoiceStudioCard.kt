package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.OfflineVoiceSlot
import com.theftap.model.TavernUiState
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.avatarResFor
import com.theftap.ui.components.InfoTipIcon
import com.theftap.ui.theme.*

@Composable
internal fun VoiceStudioCard(
    state: TavernUiState,
    onNeuralVoiceUrlChange: (String) -> Unit,
    onNeuralVoiceModelChange: (String) -> Unit,
    onNeuralVoiceApiKeyChange: (String) -> Unit,
    onBarronVoiceIdChange: (String) -> Unit,
    onApplyVoicePreset: (String, String, String) -> Unit,
    onTestBartenderVoice: () -> Unit,
    onOpenSystemVoices: () -> Unit,
    onAutoInstallVoicePack: (OfflineVoiceSlot) -> Unit,
    onImportVoicePack: (OfflineVoiceSlot) -> Unit,
    onClearVoicePack: (OfflineVoiceSlot) -> Unit,
    onToggleUseCarlinForMale: (Boolean) -> Unit,
    onToggleAutoSpeakBartender: (Boolean) -> Unit,
    onToggleSpeakBlockedWhileUnlocked: (Boolean) -> Unit
) {
    var showVoiceKey by remember { mutableStateOf(false) }
    var showNewCastSlots by remember { mutableStateOf(true) }

    // NEURAL VOICE & CUSTOM VOICE CLONE STUDIO (Home PC Trump Cloner / Kokoro / OpenAI / Sherpa-ONNX)
            TavernLeatherCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.badge_tts_briefing),
                        contentDescription = "Neural Voice Studio",
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "NEURAL VOICE & BARRON CLONE",
                                color = BrightBrass,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            InfoTipIcon(
                                title = "Human Voices & Trump Voice Clone",
                                message = "Replace stock Android TTS with realistic human voices: (1) Connect a free local Home PC cloner (Chatterbox / OpenedAI-Speech / Kokoro-FastAPI) with a 'trump' voice sample for an exact Donald Trump voice, (2) Enter an OpenAI HTTPS API key for gpt-4o-mini-tts, OR (3) Install free offline Sherpa-ONNX / VoxSherpa on your phone and pick it in System Voices."
                            )
                        }
                        Text(
                            text = if (state.neuralVoiceUrl.isNotBlank()) {
                                "Custom Server Active • Barron ID: ${state.barronVoiceId.ifBlank { "trump" }}"
                            } else {
                                state.offlineVoiceStatus.summary
                            },
                            color = if (state.offlineVoiceStatus.barronCustomReady || state.offlineVoiceStatus.defaultNeuralReady || state.neuralVoiceUrl.isNotBlank()) WhiskeyAmber else SmokeMuted,
                            fontSize = 11.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val voiceSt = state.offlineVoiceStatus
                val isDownloadingAny = voiceSt.activeDownloadSlot != null

                // Progress bar whenever a 1-tap voice pack is downloading or patching
                if (isDownloadingAny) {
                    LinearProgressIndicator(
                        progress = { (voiceSt.downloadProgressPercent.coerceIn(0, 100) / 100f) },
                        color = WhiskeyAmber,
                        trackColor = Color(0xFF1A100A),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // SLOT 1: ORANGE BARRON (TRUMP) OFFLINE VOICE PACK
                TierDiagnosticRow(
                    iconRes = R.drawable.badge_tts_briefing,
                    title = "Orange Barron Voice Pack",
                    badge = if (voiceSt.barronCustomReady) "LOADED" else "INSTALL",
                    badgeActive = voiceSt.barronCustomReady,
                    detail = if (voiceSt.barronCustomReady) {
                        "Active offline voice: ${voiceSt.barronVoiceLabel} • Dedicated exclusively to The Orange Barron"
                    } else {
                        "Tap Auto-Install to download & set up Barron's offline voice (~101 MB, works 24/7 offline once installed)."
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val barronBusy = voiceSt.activeDownloadSlot == OfflineVoiceSlot.BARRON
                    PresetChip(
                        label = if (barronBusy) "INSTALLING ${voiceSt.downloadProgressPercent}%" else if (voiceSt.barronCustomReady) "RE-INSTALL" else "AUTO-INSTALL",
                        modifier = Modifier.weight(1.25f)
                    ) {
                        if (!isDownloadingAny) onAutoInstallVoicePack(OfflineVoiceSlot.BARRON)
                    }
                    PresetChip(
                        label = "IMPORT ZIP",
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!isDownloadingAny) onImportVoicePack(OfflineVoiceSlot.BARRON)
                    }
                    if (voiceSt.barronCustomReady) {
                        Text(
                            text = "CLEAR",
                            maxLines = 1,
                            softWrap = false,
                            color = BroadsheetCream,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CrimsonSeal)
                                .clickable { if (!isDownloadingAny) onClearVoicePack(OfflineVoiceSlot.BARRON) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // SLOT 2: GEORGE CARLIN OFFLINE VOICE PACK (FOR MALE BARTENDERS)
                TierDiagnosticRow(
                    iconRes = R.drawable.badge_tts_briefing,
                    title = "George Carlin Voice Pack",
                    badge = if (voiceSt.carlinCustomReady) "LOADED" else "INSTALL",
                    badgeActive = voiceSt.carlinCustomReady,
                    detail = if (voiceSt.carlinCustomReady) {
                        "Active offline voice: ${voiceSt.carlinVoiceLabel} • Available for Unfiltered, Exec, Holy One & Chill"
                    } else {
                        "Optional offline George Carlin voice (~101 MB) for male bartenders (Unfiltered, Exec, Holy One & Chill)."
                    }
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val carlinBusy = voiceSt.activeDownloadSlot == OfflineVoiceSlot.CARLIN
                    PresetChip(
                        label = if (carlinBusy) "INSTALLING ${voiceSt.downloadProgressPercent}%" else if (voiceSt.carlinCustomReady) "RE-INSTALL" else "AUTO-INSTALL",
                        modifier = Modifier.weight(1.25f)
                    ) {
                        if (!isDownloadingAny) onAutoInstallVoicePack(OfflineVoiceSlot.CARLIN)
                    }
                    PresetChip(
                        label = "IMPORT ZIP",
                        modifier = Modifier.weight(1f)
                    ) {
                        if (!isDownloadingAny) onImportVoicePack(OfflineVoiceSlot.CARLIN)
                    }
                    if (voiceSt.carlinCustomReady) {
                        Text(
                            text = "CLEAR",
                            maxLines = 1,
                            softWrap = false,
                            color = BroadsheetCream,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(CrimsonSeal)
                                .clickable { if (!isDownloadingAny) onClearVoicePack(OfflineVoiceSlot.CARLIN) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA120C08))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Use Carlin Voice for Male Bartenders",
                            color = BroadsheetCream,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Applies to Unfiltered, Exec, Holy One & Chill",
                            color = SmokeMuted,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = state.useCarlinForMaleBartenders,
                        onCheckedChange = onToggleUseCarlinForMale,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA1A120B))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .clickable { showNewCastSlots = !showNewCastSlots }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "NEW CAST OFFLINE VOICE SLOTS (5)",
                        color = BrightBrass,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (showNewCastSlots) "HIDE" else "SHOW",
                        color = CharredOak,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(BrightBrass)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (showNewCastSlots) {
                    Spacer(modifier = Modifier.height(8.dp))
                    val castVoiceSlots = remember {
                        listOf(
                            OfflineVoiceSlot.DONUT_DAD,
                            OfflineVoiceSlot.SLIM_LYRICIST,
                            OfflineVoiceSlot.EL_SKATER,
                            OfflineVoiceSlot.B_MODE,
                            OfflineVoiceSlot.J_CORE
                        )
                    }
                    castVoiceSlots.forEach { slot ->
                        val slotReady = voiceSt.isSlotReady(slot)
                        val slotLabel = voiceSt.labelForSlot(slot)
                        val slotBusy = voiceSt.activeDownloadSlot == slot
                        val iconDrawable = slot.character?.let { avatarResFor(it) } ?: R.drawable.badge_tts_briefing

                        TierDiagnosticRow(
                            iconRes = iconDrawable,
                            title = slot.displayName,
                            badge = if (slotReady) "LOADED" else "ADD VOICE",
                            badgeActive = slotReady,
                            detail = if (slotReady) {
                                "Active offline voice: $slotLabel • ${slot.shortHint}"
                            } else {
                                "${slot.shortHint} • Auto-installs ${slot.releaseAssetName} or import .zip/.onnx"
                            }
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PresetChip(
                                label = if (slotBusy) "INSTALLING ${voiceSt.downloadProgressPercent}%" else if (slotReady) "RE-INSTALL" else "AUTO-INSTALL",
                                modifier = Modifier.weight(1.25f)
                            ) {
                                if (!isDownloadingAny) onAutoInstallVoicePack(slot)
                            }
                            PresetChip(
                                label = "IMPORT ZIP",
                                modifier = Modifier.weight(1f)
                            ) {
                                if (!isDownloadingAny) onImportVoicePack(slot)
                            }
                            if (slotReady) {
                                Text(
                                    text = "CLEAR",
                                    maxLines = 1,
                                    softWrap = false,
                                    color = BroadsheetCream,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CrimsonSeal)
                                        .clickable { if (!isDownloadingAny) onClearVoicePack(slot) }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // Speed & cache tip
                Text(
                    text = "Tip: Original FP32 voice packs (~101 MB) run fastest on ARM phone CPUs. Clips cache automatically on-device for instant replay.",
                    color = SmokeMuted,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Auto-Speak Assistant Toggle (Bartender lines, roasts & Daily only — never UI buttons!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA120C08))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Auto-Speak Bartender Assistant",
                            color = BroadsheetCream,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Automatically reads roasts, Daily paper & replies (never UI labels)",
                            color = SmokeMuted,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = state.autoSpeakBartender,
                        onCheckedChange = onToggleAutoSpeakBartender,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Speak Blocked Alerts ONLY When Screen Is ON & Phone Is Unlocked
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA120C08))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Speak Blocked Alerts While Unlocked",
                            color = BroadsheetCream,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Only while scrolling unlocked — 100% silent when phone is locked",
                            color = SmokeMuted,
                            fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = state.speakBlockedWhileUnlocked,
                        onCheckedChange = onToggleSpeakBlockedWhileUnlocked,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PresetChip("TRUMP CLONE", modifier = Modifier.weight(1f)) {
                        onApplyVoicePreset("http://192.168.1.50:8000/v1", "tts-1", "trump")
                    }
                    PresetChip("KOKORO LAN", modifier = Modifier.weight(1f)) {
                        onApplyVoicePreset("http://192.168.1.50:8880/v1", "kokoro", "am_adam")
                    }
                    PresetChip("OPENAI TTS", modifier = Modifier.weight(1f)) {
                        onApplyVoicePreset("https://api.openai.com/v1", "gpt-4o-mini-tts", "onyx")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.neuralVoiceUrl,
                    onValueChange = onNeuralVoiceUrlChange,
                    label = { Text("Voice Server URL (Local Wi-Fi or HTTPS)") },
                    placeholder = { Text("Leave blank to use phone / Sherpa-ONNX voice") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = aiFieldColors()
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = state.neuralVoiceModel,
                        onValueChange = onNeuralVoiceModelChange,
                        label = { Text("Voice Model") },
                        placeholder = { Text("tts-1 / kokoro") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = aiFieldColors()
                    )
                    OutlinedTextField(
                        value = state.barronVoiceId,
                        onValueChange = onBarronVoiceIdChange,
                        label = { Text("Barron Voice ID") },
                        placeholder = { Text("trump") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = aiFieldColors()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = state.neuralVoiceApiKey,
                    onValueChange = onNeuralVoiceApiKeyChange,
                    label = { Text("Voice API Key (Optional — auto-uses AI key on OpenAI)") },
                    singleLine = true,
                    visualTransformation = if (showVoiceKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Text(
                            text = if (showVoiceKey) "HIDE" else "SHOW",
                            color = BrightBrass,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clickable { showVoiceKey = !showVoiceKey }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = aiFieldColors()
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        BrassButton(
                            text = when { state.ttsSpeaking -> "STOP VOICE"; state.ttsPreparing -> "LOADING... (STOP)"; else -> "TEST VOICE NOW" },
                            onClick = onTestBartenderVoice,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Text(
                        text = "VOICES",
                        color = BrightBrass,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xAA120C08))
                            .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                            .clickable { onOpenSystemVoices() }
                            .padding(horizontal = 10.dp, vertical = 10.dp)
                    )
                }
                if (!state.ttsStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${state.ttsVoiceLabel} • ${state.ttsStatus}",
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
}
