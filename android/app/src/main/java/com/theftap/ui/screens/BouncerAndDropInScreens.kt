package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.InterceptDisposition
import com.theftap.model.TavernUiState
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.theme.*

@Composable
fun BouncerControlSection(
    state: TavernUiState,
    onAddVip: (String) -> Unit,
    onRemoveVip: (String) -> Unit,
    onAddSafeWord: (String) -> Unit,
    onRemoveSafeWord: (String) -> Unit,
    onToggleEmergencyRepeat: (Boolean) -> Unit,
    onSimulateMessage: (String, String) -> Unit,
    onWipeTab: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    onRequestBatteryWhitelist: () -> Unit
) {
    var vipInput by remember { mutableStateOf("") }
    var safeWordInput by remember { mutableStateOf("") }
    var simSender by remember { mutableStateOf("Drunk Uncle Dave") }
    var simBody by remember { mutableStateOf("PICK UP THE PHONE RIGHT NOW!!! 😂😂😂😂") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TavernLeatherCard {
            Text(
                text = "BOUNCER PERMISSIONS",
                color = BrightBrass,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            PermissionRow(
                label = "Notification Bouncer Access",
                granted = state.permissions.notificationListenerGranted,
                onFix = onOpenListenerSettings
            )
            PermissionRow(
                label = "Do Not Disturb Bypass",
                granted = state.permissions.dndPolicyGranted,
                onFix = onOpenDndSettings
            )
            PermissionRow(
                label = "Battery Whitelist (Stay Alive)",
                granted = state.permissions.batteryWhitelisted,
                onFix = onRequestBatteryWhitelist
            )
        }

        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_vip_rope),
                    contentDescription = "VIP Velvet Rope",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("VIP VELVET ROPE", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("Never blocked during Last Call or Day Shift", color = SmokeMuted, fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = vipInput,
                    onValueChange = { vipInput = it },
                    placeholder = { Text("Add VIP name (e.g. Mom, Kid)", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = tavernTextFieldColors()
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ADD",
                    color = CharredOak,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(BrightBrass)
                        .clickable {
                            if (vipInput.isNotBlank()) {
                                onAddVip(vipInput)
                                vipInput = ""
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
            if (state.vipContacts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                ChipWrapRow(items = state.vipContacts, onRemove = onRemoveVip)
            }
        }

        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_safe_word),
                    contentDescription = "Safe Words",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("SAFE WORDS & EMERGENCY OVERRIDE", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("Breaks through blackout immediately", color = SmokeMuted, fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = safeWordInput,
                    onValueChange = { safeWordInput = it },
                    placeholder = { Text("Add safe word (e.g. hospital)", fontSize = 13.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    colors = tavernTextFieldColors()
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ADD",
                    color = CharredOak,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(WhiskeyAmber)
                        .clickable {
                            if (safeWordInput.isNotBlank()) {
                                onAddSafeWord(safeWordInput)
                                safeWordInput = ""
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            ChipWrapRow(items = state.safeWords, onRemove = onRemoveSafeWord)

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("3x Repeat Emergency Bypass", color = BroadsheetCream, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Let same sender through if they ping 3+ times in 2 min", color = SmokeMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = state.emergencyRepeatBypassEnabled,
                    onCheckedChange = onToggleEmergencyRepeat,
                    colors = SwitchDefaults.colors(checkedThumbColor = CharredOak, checkedTrackColor = WhiskeyAmber)
                )
            }
        }

        TavernLeatherCard {
            Text("BOUNCER TEST BENCH", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 12.sp, letterSpacing = 1.2.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = simSender,
                onValueChange = { simSender = it },
                label = { Text("Sender Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = tavernTextFieldColors()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = simBody,
                onValueChange = { simBody = it },
                label = { Text("Incoming Text") },
                modifier = Modifier.fillMaxWidth(),
                colors = tavernTextFieldColors()
            )
            Spacer(modifier = Modifier.height(10.dp))
            BrassButton(
                text = "SIMULATE INCOMING TEXT",
                onClick = { onSimulateMessage(simSender, simBody) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "RAM-ONLY LOG (${state.chaos.recentEvents.size})",
                    color = BrightBrass,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                )
                Text(
                    text = "WIPE TAB",
                    color = BroadsheetCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CrimsonSeal)
                        .clickable { onWipeTab() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (state.chaos.recentEvents.isEmpty()) {
                Text("No pings intercepted yet. Quiet night at the bar.", color = SmokeMuted, fontSize = 13.sp)
            } else {
                state.chaos.recentEvents.take(8).forEach { ev ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xAA120C08))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${ev.sender} (${ev.sourceApp})", color = BrightBrass, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            val badgeColor = when (ev.disposition) {
                                InterceptDisposition.BYPASSED_VIP,
                                InterceptDisposition.BYPASSED_SAFE_WORD,
                                InterceptDisposition.BYPASSED_EMERGENCY_REPEAT -> WhiskeyAmber
                                InterceptDisposition.SAFETY_HARD_LINE -> CrimsonSeal
                                else -> TarnishedBrass
                            }
                            Text(
                                text = "${ev.disposition.badge} • +${ev.chaosPoints}",
                                color = CharredOak,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(ev.bartenderQuip, color = BroadsheetCream, fontSize = 12.sp, lineHeight = 16.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun DropInSection(
    state: TavernUiState,
    onDraftChange: (String) -> Unit,
    onAnalyzeText: () -> Unit,
    onPickScreenshot: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TavernLeatherCard {
            Text(
                text = "MANUAL DROP-IN & SCREENSHOT OCR",
                color = BrightBrass,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Share any text or screenshot directly to The F-Tap from another app—or paste/upload right here. 100% offline on-device OCR.",
                color = SmokeMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = state.dropInDraft,
                onValueChange = onDraftChange,
                placeholder = { Text("Paste a crazy text thread or group chat rant here...") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth(),
                colors = tavernTextFieldColors()
            )
            Spacer(modifier = Modifier.height(10.dp))
            BrassButton(
                text = if (state.dropInLoading) "READING SCREENSHOT..." else "ROAST THIS TEXT",
                onClick = onAnalyzeText,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onPickScreenshot,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = BrightBrass)
            ) {
                Text("UPLOAD SCREENSHOT FOR OFFLINE OCR", fontWeight = FontWeight.Bold)
            }
        }

        state.lastDropInResult?.let { res ->
            TavernLeatherCard {
                Text(
                    text = "${res.sourceLabel.uppercase()} • CHAOS +${res.chaosPoints}",
                    color = if (res.blockedByHardLine) CrimsonSeal else WhiskeyAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                if (res.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(res.tags.joinToString("  "), color = BrightBrass, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(10.dp))
                CharacterSpeechBubble(
                    character = state.selectedCharacter,
                    message = res.bartenderRoast
                )
            }
        }
    }
}

@Composable
fun TavernLeatherCard(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(id = R.drawable.panel_worn_leather),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.matchParentSize()
        )
        Column(
            modifier = Modifier.padding(18.dp),
            content = content
        )
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = BroadsheetCream, fontSize = 13.sp, modifier = Modifier.weight(1f))
        Text(
            text = if (granted) "READY" else "ENABLE",
            color = CharredOak,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(if (granted) BrightBrass else WhiskeyAmber)
                .clickable(enabled = !granted) { onFix() }
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipWrapRow(items: List<String>, onRemove: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            Text(
                text = "$item  ✕",
                color = BroadsheetCream,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xAA120C08))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .clickable { onRemove(item) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun tavernTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BroadsheetCream,
    unfocusedTextColor = BroadsheetCream,
    focusedBorderColor = BrightBrass,
    unfocusedBorderColor = TarnishedBrass.copy(alpha = 0.6f),
    focusedLabelColor = BrightBrass,
    unfocusedLabelColor = SmokeMuted,
    cursorColor = WhiskeyAmber
)
