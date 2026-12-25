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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.BartenderCharacter
import com.theftap.model.BulletScenario
import com.theftap.model.TavernUiState
import com.theftap.model.WingmanHeatTier
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.components.portraitCardResFor
import com.theftap.ui.theme.*

@Composable
fun WingmanAndReplySection(
    state: TavernUiState,
    onSelectBulletScenario: (BulletScenario) -> Unit,
    onBulletTargetChange: (String) -> Unit,
    onRollTakeTheBullet: () -> Unit,
    onSelectWingmanTier: (WingmanHeatTier) -> Unit,
    onWingmanTargetChange: (String) -> Unit,
    onRollWingman: () -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onSendDirectShadeReply: (slotId: String, message: String) -> Unit,
    onSlangUrlChange: (String) -> Unit,
    onSyncWeeklySlang: () -> Unit,
    onResetSlangCache: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Active Bartender Portrait Card Header
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = portraitCardResFor(state.selectedCharacter)),
                    contentDescription = state.selectedCharacter.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(86.dp)
                        .height(102.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ON SHIFT NOW",
                        color = WhiskeyAmber,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = state.selectedCharacter.displayName,
                        color = BrightBrass,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = state.selectedCharacter.tagline,
                        color = BroadsheetCream,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = when {
                            state.selectedCharacter == BartenderCharacter.ORANGE_BARRON -> "Exclusive Voice: Barron Weave Engine • 100% Isolated"
                            state.selectedCharacter.isCleanMode -> "Dialect: ${state.selectedDialect.label} • Clean Mode (PG)"
                            else -> "Dialect: ${state.selectedDialect.label} • Rule #1 Open"
                        },
                        color = SmokeMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 2. TAKE THE BULLET (Interception Reply Composer)
        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_take_bullet),
                    contentDescription = "Take the Bullet",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("TAKE THE BULLET", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
                    Text("Bartender steps in & takes the heat for you", color = SmokeMuted, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BulletScenario.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { scenario ->
                            val selected = scenario == state.bulletScenario
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) BrightBrass else Color(0xAA120C08))
                                    .border(1.dp, TarnishedBrass, RoundedCornerShape(14.dp))
                                    .clickable { onSelectBulletScenario(scenario) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = scenario.label,
                                    color = if (selected) CharredOak else BroadsheetCream,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.bulletTargetName,
                onValueChange = onBulletTargetChange,
                placeholder = { Text("Who's blowing up your phone? (optional)", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = wingmanTextFieldColors()
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (state.bulletOutput.isNotBlank()) {
                CharacterSpeechBubble(
                    character = state.selectedCharacter,
                    message = state.bulletOutput
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuickActionStrip(
                    onCopy = { onCopyText(state.bulletOutput) },
                    onShare = { onShareText(state.bulletOutput) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            BrassButton(
                text = "ROLL TAKE THE BULLET",
                onClick = onRollTakeTheBullet,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. THE WINGMAN (Realistic / Generic / Unhinged Excuses)
        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_wingman),
                    contentDescription = "The Wingman",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("THE WINGMAN", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
                    Text(
                            text = if (state.selectedCharacter == BartenderCharacter.ORANGE_BARRON) {
                                "100% exclusive Barron deals, pressers & unhinged excuses"
                            } else {
                                "Realistic cover stories to Wendy's raccoon fights"
                            },
                            color = SmokeMuted,
                            fontSize = 11.sp
                        )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WingmanHeatTier.entries.forEach { tier ->
                    val selected = tier == state.wingmanTier
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) WhiskeyAmber else Color(0xAA120C08))
                            .border(
                                1.dp,
                                if (selected) BrightBrass else TarnishedBrass.copy(alpha = 0.5f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectWingmanTier(tier) }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                    ) {
                        Text(
                            text = tier.label.uppercase(),
                            color = if (selected) CharredOak else BrightBrass,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.wingmanTargetName,
                onValueChange = onWingmanTargetChange,
                placeholder = { Text("Recipient name (optional)", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = wingmanTextFieldColors()
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (state.wingmanOutput.isNotBlank()) {
                CharacterSpeechBubble(
                    character = state.selectedCharacter,
                    message = state.wingmanOutput
                )
                Spacer(modifier = Modifier.height(8.dp))
                QuickActionStrip(
                    onCopy = { onCopyText(state.wingmanOutput) },
                    onShare = { onShareText(state.wingmanOutput) }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            BrassButton(
                text = "ROLL ${state.wingmanTier.label.uppercase()} EXCUSE",
                onClick = onRollWingman,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 4. ANDROID REMOTEINPUT SHADE REPLY QUEUE (RAM-ONLY)
        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_remote_reply),
                    contentDescription = "Direct Shade Reply",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("DIRECT SHADE REPLY QUEUE", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text("Fire replies straight back via Android RemoteInput (RAM-only)", color = SmokeMuted, fontSize = 11.sp)
                }
            }

            state.shadeReplyStatus?.let { status ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(status, color = WhiskeyAmber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (state.queuedReplies.isEmpty()) {
                Text(
                    text = "No reply hooks captured yet. Turn on Last Call to capture live reply hooks from incoming chats.",
                    color = SmokeMuted,
                    fontSize = 12.sp
                )
            } else {
                state.queuedReplies.take(5).forEach { slot ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xAA120C08))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${slot.sender} (${slot.sourceApp})",
                                color = BrightBrass,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = if (slot.hasLiveRemoteInput) "LIVE HOOK" else "EXPIRED",
                                color = CharredOak,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (slot.hasLiveRemoteInput) WhiskeyAmber else SmokeMuted)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "FIRE BULLET",
                                color = CharredOak,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(BrightBrass)
                                    .clickable {
                                        val msg = state.bulletOutput.ifBlank { state.livePreviewMessage }
                                        onSendDirectShadeReply(slot.slotId, msg)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "FIRE WINGMAN",
                                color = CharredOak,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WhiskeyAmber)
                                    .clickable {
                                        val msg = state.wingmanOutput.ifBlank { state.livePreviewMessage }
                                        onSendDirectShadeReply(slot.slotId, msg)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        slot.lastSentReply?.let { sent ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Sent: \"$sent\"", color = SmokeMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // 5. WEEKLY SLANG & HASHTAG SCOUT OTA PANEL
        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_slang_radar),
                    contentDescription = "Weekly Slang Scout",
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("WEEKLY SLANG SCOUT (OTA)", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    Text(
                        text = "${state.slangPack.sourceLabel} • v${state.slangPack.version}",
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = state.slangPack.trendingHashtags.joinToString("  "),
                color = BroadsheetCream,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = state.slangOtaUrl,
                onValueChange = onSlangUrlChange,
                placeholder = { Text("Optional raw slang_ota.json URL (GitHub Pages/Raw)", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = wingmanTextFieldColors()
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.weight(1f)) {
                    BrassButton(
                        text = if (state.slangSyncing) "SYNCING..." else "SYNC SLANG OTA",
                        onClick = onSyncWeeklySlang,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    text = "RESET",
                    color = BroadsheetCream,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CrimsonSeal)
                        .clickable { onResetSlangCache() }
                        .padding(horizontal = 12.dp, vertical = 17.dp)
                )
            }

            state.slangStatusMessage?.let { msg ->
                Spacer(modifier = Modifier.height(6.dp))
                Text(msg, color = SmokeMuted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun QuickActionStrip(onCopy: () -> Unit, onShare: () -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "COPY TEXT",
            color = CharredOak,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(TarnishedBrass)
                .clickable(onClick = onCopy)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
        Text(
            text = "SHARE TO CHAT",
            color = CharredOak,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(WhiskeyAmber)
                .clickable(onClick = onShare)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun wingmanTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = BroadsheetCream,
    unfocusedTextColor = BroadsheetCream,
    focusedBorderColor = BrightBrass,
    unfocusedBorderColor = TarnishedBrass.copy(alpha = 0.6f),
    focusedLabelColor = BrightBrass,
    unfocusedLabelColor = SmokeMuted,
    cursorColor = WhiskeyAmber
)
