package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.*
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.InfoTipIcon
import com.theftap.ui.theme.*

@Composable
fun AiSwitchboardScreen(
    state: TavernUiState,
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
    var showApiKey by remember { mutableStateOf(false) }
    var showVoiceKey by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

        // 1. MASTER 3-TIER AI SWITCHBOARD CARD
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.badge_ai_switchboard),
                    contentDescription = "3-Tier AI Switchboard",
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "AI ENGINE SETTINGS",
                            color = BrightBrass,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                        InfoTipIcon(
                            title = "AI Engine Settings",
                            message = "The F-Tap works 100% offline out of the box. Choose Auto to automatically use your phone's chip AI or a connected custom AI when available, or lock it strictly to Offline mode."
                        )
                    }
                    Text(
                        text = "ACTIVE: ${state.activeAiTier.label}",
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }



            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AiTierPreference.entries.forEach { pref ->
                    val active = pref == state.aiPreference
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) BrightBrass else Color(0xAA120C08))
                            .border(
                                1.dp,
                                if (active) BrightBrass else TarnishedBrass.copy(alpha = 0.5f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectAiPreference(pref) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = pref.shortLabel.uppercase(),
                            color = if (active) CharredOak else BroadsheetCream,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        // 2. TIER 2B: PERSONAL HOME PC BRIDGE (LOCAL WI-FI OLLAMA / LM STUDIO)
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = R.drawable.badge_pc_bridge),
                    contentDescription = "Home PC Bridge",
                    modifier = Modifier.size(42.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "CUSTOM AI & HOME PC",
                            color = BrightBrass,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        InfoTipIcon(
                            title = "Custom AI & Home PC",
                            message = "Connect to your own Ollama or LM Studio server on home Wi-Fi, or enter an OpenAI-compatible HTTPS endpoint and API key (encrypted on-device). Falls back to Offline mode automatically if unreachable."
                        )
                    }
                    Text(
                        text = state.pcBridgeStatus.summary,
                        color = if (state.pcBridgeStatus.reachable) WhiskeyAmber else SmokeMuted,
                        fontSize = 11.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Equal-width 3-column presets (all 3 always 100% visible, zero right-edge clipping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PresetChip("OLLAMA", modifier = Modifier.weight(1f)) {
                    onApplyBridgePreset("http://192.168.1.50:11434/v1", "llama3.2")
                }
                PresetChip("OPENAI HTTPS", modifier = Modifier.weight(1f)) {
                    onApplyBridgePreset("https://api.openai.com/v1", "gpt-4o-mini")
                    if (state.homePcApiKey.equals("ollama", ignoreCase = true)) {
                        onHomePcApiKeyChange("")
                    }
                }
                PresetChip("LM STUDIO", modifier = Modifier.weight(1f)) {
                    onApplyBridgePreset("http://192.168.1.50:1234/v1", "local-model")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.homePcBridgeUrl,
                onValueChange = onHomePcUrlChange,
                label = { Text("Server URL (Local Wi-Fi or HTTPS)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = aiFieldColors()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = state.homePcModelName,
                    onValueChange = onHomePcModelChange,
                    label = { Text("Model Tag") },
                    placeholder = { Text("llama3.2 / qwen3:8b") },
                    singleLine = true,
                    modifier = Modifier.weight(1.3f),
                    colors = aiFieldColors()
                )
                OutlinedTextField(
                    value = state.homePcApiKey,
                    onValueChange = onHomePcApiKeyChange,
                    label = { Text("API Key") },
                    placeholder = { Text("Optional") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        Text(
                            text = if (showApiKey) "HIDE" else "SHOW",
                            color = BrightBrass,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clickable { showApiKey = !showApiKey }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    },
                    modifier = Modifier.weight(0.95f),
                    colors = aiFieldColors()
                )
            }

            if (state.pcBridgeStatus.discoveredModels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "DISCOVERED ON YOUR PC (TAP TO SELECT):",
                    color = BrightBrass,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.pcBridgeStatus.discoveredModels.forEach { model ->
                        val picked = model.equals(state.homePcModelName, ignoreCase = true)
                        Text(
                            text = model,
                            color = if (picked) CharredOak else BroadsheetCream,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (picked) WhiskeyAmber else Color(0xAA120C08))
                                .border(1.dp, TarnishedBrass, RoundedCornerShape(14.dp))
                                .clickable { onHomePcModelChange(model) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            BrassButton(
                text = if (state.aiBusy) "CONNECTING..." else "CONNECT & FIND MODELS",
                onClick = onPingHomePcBridge,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. TIER 1 (CHIP AI) + TIER 2A (LOCAL LITERT VAULT) + TIER 3 (CORE ENGINE) DIAGNOSTICS
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "AVAILABLE AI ENGINES",
                        color = BrightBrass,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    InfoTipIcon(
                        title = "Available AI Engines",
                        message = "View on-device AI support, import your own offline local model file (.litertlm / .task) into private device storage, or rely on the built-in offline engine."
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "RESCAN",
                    color = CharredOak,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(TarnishedBrass)
                        .clickable { onRefreshDeviceAi() }
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            TierDiagnosticRow(
                iconRes = R.drawable.badge_chip_ai,
                title = "Built-In Phone AI",
                badge = if (state.chipAiStatus.aicoreInstalled && state.chipAiStatus.promptSdkPresent) "READY" else "STANDBY",
                badgeActive = state.chipAiStatus.aicoreInstalled && state.chipAiStatus.promptSdkPresent,
                detail = state.chipAiStatus.summary
            )

            Spacer(modifier = Modifier.height(8.dp))

            TierDiagnosticRow(
                iconRes = R.drawable.badge_pc_bridge,
                title = "Local Model Vault",
                badge = if (state.liteRtStatus.installedModels.isNotEmpty()) "${state.liteRtStatus.installedModels.size} FILE" else "EMPTY",
                badgeActive = state.liteRtStatus.installedModels.isNotEmpty(),
                detail = state.liteRtStatus.summary
            )

            if (state.liteRtStatus.installedModels.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.liteRtStatus.installedModels.forEach { mf ->
                        val picked = mf == state.liteRtStatus.selectedModelFile
                        Text(
                            text = mf,
                            color = if (picked) CharredOak else BroadsheetCream,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (picked) BrightBrass else Color(0xAA120C08))
                                .border(1.dp, TarnishedBrass, RoundedCornerShape(12.dp))
                                .clickable { onSelectLiteRtModel(mf) }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PresetChip("IMPORT LOCAL MODEL") { onImportLiteRtModel() }
                if (state.liteRtStatus.installedModels.isNotEmpty()) {
                    Text(
                        text = "CLEAR VAULT",
                        maxLines = 1,
                        softWrap = false,
                        color = BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CrimsonSeal)
                            .clickable { onClearLiteRtVault() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TierDiagnosticRow(
                iconRes = R.drawable.badge_core_engine,
                title = "Built-In Offline Engine",
                badge = "ALWAYS ON",
                badgeActive = true,
                detail = "6 Bartenders × 5 Speaking Styles • Instant offline replies"
            )
        }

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

            Spacer(modifier = Modifier.height(8.dp))

            // Honest 30-second custom HD voice warm-up notice
            Text(
                text = "Custom HD offline voices (~100 MB) prepare the full clip cleanly so playback never pauses or cuts off, and may take up to 30 seconds on first warm-up.",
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
                        text = when { state.ttsSpeaking -> "STOP VOICE"; state.ttsPreparing -> "LOADING VOICE... (CANCEL)"; else -> "TEST VOICE NOW" },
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
}

@Composable
private fun TierDiagnosticRow(
    iconRes: Int,
    title: String,
    badge: String,
    badgeActive: Boolean,
    detail: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xAA120C08))
            .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = title,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = BrightBrass,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = badge,
                    color = CharredOak,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (badgeActive) WhiskeyAmber else SmokeMuted)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(detail, color = SmokeMuted, fontSize = 11.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun PresetChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TarnishedBrass)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = CharredOak,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun aiFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BroadsheetCream,
    unfocusedTextColor = BroadsheetCream,
    focusedBorderColor = BrightBrass,
    unfocusedBorderColor = TarnishedBrass.copy(alpha = 0.6f),
    focusedLabelColor = BrightBrass,
    unfocusedLabelColor = SmokeMuted,
    cursorColor = WhiskeyAmber
)
