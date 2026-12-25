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
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.TavernTrophy
import com.theftap.model.TavernUiState
import com.theftap.model.TrophyId
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CoverBadge
import com.theftap.ui.components.InfoTipIcon
import com.theftap.ui.components.TrashCanComplaint
import com.theftap.ui.theme.*

private val NewsprintInk = Color(0xFF1D1510)
private val NewsprintMuted = Color(0xFF564636)
private val NewsprintRule = Color(0xFF3A2A1E)

@Composable
fun TheFTapDailyScreen(
    state: TavernUiState,
    onToggleTtsBriefing: () -> Unit,
    onSelectTtsEngine: (String) -> Unit,
    onOpenSystemVoices: () -> Unit,
    onComplaintDraftChange: (String) -> Unit,
    onShredComplaint: () -> Unit,
    onWipeTab: () -> Unit
) {
    val edition = state.dailyEdition
    var selectedTrophy by remember { mutableStateOf<TavernTrophy?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

        // 1. VINTAGE BROADSHEET FRONT PAGE ("THE F-TAP DAILY")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, TarnishedBrass, RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.daily_newsprint_bg),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Masthead Banner (Master or forged fallback)
                Image(
                    painter = painterResource(id = R.drawable.daily_masthead),
                    contentDescription = "The F-Tap Daily Masthead",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, NewsprintRule, RoundedCornerShape(8.dp))
                )

                // Edition & Lockdown Dateline
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(NewsprintRule)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = edition.editionCode,
                        color = NewsprintMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = "IN-APP ONLY",
                        color = CrimsonSeal,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif
                    )
                }
                Text(
                    text = edition.dateLine,
                    color = NewsprintMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(NewsprintRule.copy(alpha = 0.65f))
                )

                // Front Page Banner Headline
                Text(
                    text = edition.bannerHeadline,
                    color = NewsprintInk,
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Serif
                )

                Text(
                    text = edition.subHeadline,
                    color = CrimsonSeal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    fontFamily = FontFamily.Serif
                )

                // Broadsheet Lead Column
                Text(
                    text = edition.leadStory,
                    color = NewsprintInk,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontFamily = FontFamily.Serif
                )

                // Trending & #cringyuncle Hashtag Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    edition.frontPageTags.forEach { tag ->
                        val isCringy = tag.equals("#cringyuncle", ignoreCase = true)
                        Text(
                            text = tag,
                            color = if (isCringy) BroadsheetCream else NewsprintInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isCringy) CrimsonSeal else Color(0xFFD5C19E))
                                .border(1.dp, NewsprintRule.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // 2. BAR CREDIT SCORE & TTS MORNING BRIEFING CARD
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.badge_tts_briefing),
                        contentDescription = "TTS Morning Briefing",
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "BAR CREDIT SCORE",
                                color = SmokeMuted,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.1.sp
                            )
                            InfoTipIcon(
                                title = "Bar Credit & Morning Briefing",
                                message = "Tracks your overnight quiet streak and lets your bartender read today's front page aloud using your phone's built-in voice engine."
                            )
                        }
                        Text(
                            text = "${state.chaos.barCreditScore} • ${edition.creditGrade}",
                            color = BrightBrass,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                CoverBadge(size = 38.dp)
            }

            Spacer(modifier = Modifier.height(8.dp))

            val creditFraction = ((state.chaos.barCreditScore - 300f) / 550f).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { creditFraction },
                color = if (state.chaos.barCreditScore >= 680) BrightBrass else CrimsonSeal,
                trackColor = Color(0xFF1A100A),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = edition.creditVerdict,
                color = BroadsheetCream,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            BrassButton(
                text = when { state.ttsSpeaking -> "STOP MORNING BRIEFING"; state.ttsPreparing -> "LOADING VOICE... (CANCEL)"; else -> "PLAY MORNING BRIEFING" },
                onClick = onToggleTtsBriefing,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SYSTEM VOICES",
                    color = BrightBrass,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xAA120C08))
                        .border(1.dp, TarnishedBrass, RoundedCornerShape(8.dp))
                        .clickable { onOpenSystemVoices() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                )
                state.ttsEngines.forEach { (pkg, label) ->
                    val picked = pkg == state.selectedTtsEngine
                    Text(
                        text = label,
                        color = if (picked) CharredOak else BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (picked) WhiskeyAmber else Color(0xAA120C08))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { onSelectTtsEngine(pkg) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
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

        // 3. HERALDIC TAVERN TROPHY CASE (2x2 Grid)
        TavernLeatherCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.badge_trophy_case),
                    contentDescription = "Trophy Case",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "TAVERN TROPHY CASE",
                            color = BrightBrass,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                        InfoTipIcon(
                            title = "Tavern Trophy Case",
                            message = "Collect session crests by arming Last Call, setting up your VIP list & alarm, or catching a screenshot attempt. Tap any crest to see how to earn it."
                        )
                    }
                    val unlockedCount = edition.trophies.count { it.unlocked }
                    Text(
                        text = "$unlockedCount/${edition.trophies.size} CRESTS UNLOCKED • THIS SESSION",
                        maxLines = 1,
                        color = SmokeMuted,
                        fontSize = 10.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            val rows = edition.trophies.chunked(2)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { trophy ->
                            TrophyTile(
                                trophy = trophy,
                                selected = selectedTrophy?.id == trophy.id,
                                onClick = { selectedTrophy = trophy },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            selectedTrophy?.let { t ->
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xAA120C08))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${t.title.uppercase()} — ${if (t.unlocked) "UNLOCKED" else "LOCKED"}",
                        color = if (t.unlocked) BrightBrass else SmokeMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = t.subtitle,
                        color = BroadsheetCream,
                        fontSize = 12.sp
                    )
                    Text(
                        text = t.progressLabel,
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // 4. INTERACTIVE 3D PAPER-CRUMPLE COMPLAINT BIN
        TrashCanComplaint(
            character = state.selectedCharacter,
            draft = state.complaintDraft,
            shreddedCount = state.chaos.shreddedComplaintsCount,
            lastRecord = state.lastShreddedComplaint,
            onDraftChange = onComplaintDraftChange,
            onShredComplaint = onShredComplaint
        )

        // 5. PERMANENT ANTI-KAREN SCREENSHOT SHIELD (4-LAYER AUTO 5s BLACKOUT FLASH) & WIPE TAB
        TavernLeatherCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.badge_anti_karen_eye),
                    contentDescription = "Anti-Karen Screen Lock",
                    modifier = Modifier.size(44.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "NO-SNITCH SCREEN SHIELD",
                            color = BrightBrass,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        InfoTipIcon(
                            title = "No-Snitch Screen Shield",
                            message = "Blocks screenshots of the app automatically. If someone tries to snap a screen, a 5-second black roast screen appears so they can share the bartender roasting them—never the actual app."
                        )
                    }
                    Text(
                        text = "Screen capture locked • Caught ${state.chaos.screenshotTrapCount} attempt(s) this session.",
                        color = SmokeMuted,
                        fontSize = 11.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ARMED",
                    color = CharredOak,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BrightBrass)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF2A1412))
                    .border(1.5.dp, CrimsonSeal, RoundedCornerShape(14.dp))
                    .clickable { onWipeTab() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "CLEAR SESSION TAB",
                    color = BroadsheetCream,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun TrophyTile(
    trophy: TavernTrophy,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawableRes = when (trophy.id) {
        TrophyId.UNBROKEN_GLASS -> R.drawable.trophy_unbroken_glass
        TrophyId.VELVET_VAULT -> R.drawable.trophy_velvet_vault
        TrophyId.IRON_BELL -> R.drawable.trophy_iron_bell
        TrophyId.ANTI_KAREN -> R.drawable.trophy_anti_karen
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (trophy.unlocked) Color(0xAA26180E) else Color(0x88120C08))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (trophy.unlocked) BrightBrass else TarnishedBrass.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = trophy.title,
            modifier = Modifier
                .size(72.dp)
                .alpha(if (trophy.unlocked) 1f else 0.38f)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = trophy.title,
            color = if (trophy.unlocked) BrightBrass else SmokeMuted,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (trophy.unlocked) "EARNED" else "LOCKED",
            color = if (trophy.unlocked) WhiskeyAmber else SmokeMuted.copy(alpha = 0.7f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}
