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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.InterceptDisposition
import com.theftap.model.TavernUiState
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.components.InfoTipIcon
import com.theftap.ui.theme.*

@Composable
fun BouncerControlSection(
    state: TavernUiState,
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
    onRequestContactsPermission: () -> Unit
) {
    var vipInput by remember { mutableStateOf("") }
    var safeWordInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TavernLeatherCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "BOUNCER PERMISSIONS",
                    color = BrightBrass,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.3.sp
                )
                InfoTipIcon(
                    title = "Bouncer Permissions",
                    message = "Last Call locks Do Not Disturb so late-night pings stay silent. Only VIPs, Safe Words, 3x rapid repeats, and your Morning Alarm ring through. On Android 13+, unlock Notification Access via Settings -> Apps -> The F-Tap -> (⋮) -> Allow restricted settings."
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            PermissionRow(
                label = "Notification Bouncer Access",
                granted = state.permissions.notificationListenerGranted,
                onFix = onOpenListenerSettings
            )
            PermissionRow(
                label = "Do Not Disturb Lock & Red Rope",
                granted = state.permissions.dndPolicyGranted,
                onFix = onOpenDndSettings
            )
            PermissionRow(
                label = "Call Bouncer (Block Calls)",
                granted = state.permissions.callScreeningGranted,
                onFix = onRequestCallScreeningRole
            )
            PermissionRow(
                label = "VIP Caller ID Lookup (Optional)",
                granted = state.permissions.contactsGranted,
                onFix = onRequestContactsPermission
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("VIP VELVET ROPE", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        InfoTipIcon(
                            title = "VIP Velvet Rope",
                            message = "Add trusted contacts by name (e.g. Mom) or phone number. Their calls and texts always ring through Do Not Disturb immediately."
                        )
                    }
                    Text("Always let these people through", color = SmokeMuted, fontSize = 11.sp)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = vipInput,
                    onValueChange = { vipInput = it },
                    placeholder = { Text("VIP name or phone # (e.g. Mom, 705-555-1234)", fontSize = 12.sp) },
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
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("SAFE WORDS & AUTO-REPLY", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        InfoTipIcon(
                            title = "Safe Words & Auto-Reply",
                            message = "Messages containing a Safe Word—or 3 rapid pings within 2 minutes—break through silence immediately. When Auto-Reply is ON, your bartender automatically answers blocked chats once every 10 minutes."
                        )
                    }
                    Text("Emergency rules & automatic replies", color = SmokeMuted, fontSize = 11.sp)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.emergencyRepeatBypassEnabled) "ON" else "OFF",
                        color = if (state.emergencyRepeatBypassEnabled) CharredOak else BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (state.emergencyRepeatBypassEnabled) WhiskeyAmber else CrimsonSeal)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Switch(
                        checked = state.emergencyRepeatBypassEnabled,
                        onCheckedChange = onToggleEmergencyRepeat,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Bartender Auto-Reply (Last Call)", color = BroadsheetCream, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Replies automatically in WhatsApp, Messenger & SMS (10m cooldown)", color = SmokeMuted, fontSize = 11.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.autoReplyEnabled) "ON" else "OFF",
                        color = if (state.autoReplyEnabled) CharredOak else BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (state.autoReplyEnabled) WhiskeyAmber else CrimsonSeal)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Switch(
                        checked = state.autoReplyEnabled,
                        onCheckedChange = onToggleAutoReply,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Color f-TAP Logo on Notifications", color = BroadsheetCream, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("ON: Full-color f-TAP logo • OFF: Active bartender face", color = SmokeMuted, fontSize = 11.sp)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (state.useColorLogoInNotifications) "LOGO" else "FACE",
                        color = if (state.useColorLogoInNotifications) CharredOak else BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (state.useColorLogoInNotifications) BrightBrass else Color(0xFF4A2520))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                    Switch(
                        checked = state.useColorLogoInNotifications,
                        onCheckedChange = onToggleNotifColorLogo,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CharredOak,
                            checkedTrackColor = WhiskeyAmber,
                            uncheckedThumbColor = BroadsheetCream,
                            uncheckedTrackColor = Color(0xFF4A2520)
                        )
                    )
                }
            }
        }

        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "SESSION ACTIVITY (${state.chaos.recentEvents.size})",
                        color = BrightBrass,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                    InfoTipIcon(
                        title = "Session Activity",
                        message = "Shows calls and messages handled during this session. Kept in temporary memory only—never saved to disk. Tap Wipe Tab to clear immediately."
                    )
                }
                Text(
                    text = "WIPE TAB",
                    color = BroadsheetCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ev.sender} (${ev.sourceApp})",
                                color = BrightBrass,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeColor)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "MESSAGE & SCREENSHOT ROAST",
                    color = BrightBrass,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                InfoTipIcon(
                    title = "Message & Screenshot Roast",
                    message = "Paste any text message, upload a screenshot, or share directly from another app to read text offline, score its chaos level, and get a bartender roast."
                )
            }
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
                Text("UPLOAD SCREENSHOT", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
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

/**
 * Resolution-independent 3D worn-leather card with fixed-dp brass stitching & round corner rivets.
 * Never stretches rivets or cuts stitched lines across card headers regardless of card height.
 */
@Composable
fun TavernLeatherCard(content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xF2271911),
                        Color(0xF21C120C),
                        Color(0xF5150D09)
                    )
                )
            )
            .border(1.5.dp, TarnishedBrass.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .drawBehind {
                val inset = 7.dp.toPx()
                val strokeW = 1.dp.toPx()
                val dashLen = 6.dp.toPx()
                val gapLen = 4.dp.toPx()
                val cornerR = 12.dp.toPx()
                // Crisp inset brass stitching
                drawRoundRect(
                    color = TarnishedBrass.copy(alpha = 0.42f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(cornerR, cornerR),
                    style = Stroke(
                        width = strokeW,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, gapLen), 0f)
                    )
                )
                // Four perfectly round corner brass rivets (never stretched vertically!)
                val rivetInset = 12.dp.toPx()
                val rivetR = 2.8.dp.toPx()
                val corners = listOf(
                    Offset(rivetInset, rivetInset),
                    Offset(size.width - rivetInset, rivetInset),
                    Offset(rivetInset, size.height - rivetInset),
                    Offset(size.width - rivetInset, size.height - rivetInset)
                )
                corners.forEach { pt ->
                    drawCircle(color = Color(0xFF5A3D17), radius = rivetR + 1.dp.toPx(), center = pt)
                    drawCircle(color = BrightBrass, radius = rivetR, center = pt)
                }
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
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
