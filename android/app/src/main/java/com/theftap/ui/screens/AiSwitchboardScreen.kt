package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.*
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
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
    onAiTestPromptChange: (String) -> Unit,
    onRunAiTestBench: () -> Unit
) {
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
                    Text(
                        text = "3-TIER AI SWITCHBOARD",
                        color = BrightBrass,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = "ACTIVE: ${state.activeAiTier.label}",
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Sandboxed text-only AI (zero code/file access). Use Chip AI, your Home PC, or enter your own HTTPS AI API key. Rule #1 enforced on every tier.",
                color = SmokeMuted,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )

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
                    Text(
                        text = "TIER 2 • BYO-AI & HOME PC BRIDGE",
                        color = BrightBrass,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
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
                label = { Text("Endpoint URL (LAN HTTP or OpenAI-compatible HTTPS)") },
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
                    singleLine = true,
                    modifier = Modifier.weight(0.7f),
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
                text = if (state.aiBusy) "PINGING HOME PC..." else "PING & DISCOVER PC MODELS",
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
                Text(
                    text = "ON-DEVICE HARDWARE TELEMETRY",
                    color = BrightBrass,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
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
                title = "Tier 1 • Chip AI (AICore)",
                badge = if (state.chipAiStatus.aicoreInstalled && state.chipAiStatus.promptSdkPresent) "READY" else "STANDBY",
                badgeActive = state.chipAiStatus.aicoreInstalled && state.chipAiStatus.promptSdkPresent,
                detail = state.chipAiStatus.summary
            )

            Spacer(modifier = Modifier.height(8.dp))

            TierDiagnosticRow(
                iconRes = R.drawable.badge_pc_bridge,
                title = "Tier 2A • LiteRT Vault",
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
                PresetChip("IMPORT .LITERTLM / .TASK") { onImportLiteRtModel() }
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
                title = "Tier 3 • Core Engine",
                badge = "ALWAYS ON",
                badgeActive = true,
                detail = "3-Part Combiner • 4 Bartenders × 5 Dialects • Slang OTA v${state.slangPack.version} • Zero Lag"
            )
        }

        // 4. LIVE 3-TIER AI TEST BENCH
        TavernLeatherCard {
            Text(
                text = "LIVE 3-TIER BARTENDER TEST BENCH",
                color = BrightBrass,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Fires a real foreground request through the active switchboard (${state.selectedCharacter.shortLabel} • ${state.selectedDialect.label}) and falls back cleanly if offline.",
                color = SmokeMuted,
                fontSize = 11.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.aiTestPrompt,
                onValueChange = onAiTestPromptChange,
                label = { Text("Test Scenario or Incoming Text") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                colors = aiFieldColors()
            )

            Spacer(modifier = Modifier.height(10.dp))

            BrassButton(
                text = if (state.aiBusy) "THINKING BEHIND THE BAR..." else "TEST 3-TIER AI NOW",
                onClick = onRunAiTestBench,
                modifier = Modifier.fillMaxWidth()
            )

            state.lastAiOutcome?.let { out ->
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = out.engineLabel.uppercase(),
                        color = if (out.blockedByHardLine) CrimsonSeal else WhiskeyAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${out.latencyMs}ms",
                        color = BrightBrass,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                if (!out.fellBackFrom.isNullOrBlank()) {
                    Text(
                        text = "Fallback note: ${out.fellBackFrom}",
                        color = SmokeMuted,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                CharacterSpeechBubble(
                    character = state.selectedCharacter,
                    message = out.text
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
