package com.theftap.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.BartenderCharacter
import com.theftap.ui.theme.*

fun avatarResFor(character: BartenderCharacter): Int = when (character) {
    BartenderCharacter.CHILL -> R.drawable.avatar_chill
    BartenderCharacter.KAREN -> R.drawable.avatar_karen
    BartenderCharacter.EXECUTIVE -> R.drawable.avatar_executive
    BartenderCharacter.UNFILTERED -> R.drawable.avatar_unfiltered
    BartenderCharacter.HOLY_ONE -> R.drawable.avatar_holy_one
    BartenderCharacter.ORANGE_BARRON -> R.drawable.avatar_orange_barron
    BartenderCharacter.DONUT_DAD -> R.drawable.avatar_donut_dad
    BartenderCharacter.SLIM_LYRICIST -> R.drawable.avatar_slim_lyricist
    BartenderCharacter.EL_SKATER -> R.drawable.avatar_el_skater
    BartenderCharacter.B_MODE -> R.drawable.avatar_b_mode
    BartenderCharacter.J_CORE -> R.drawable.avatar_j_core
}

fun portraitCardResFor(character: BartenderCharacter): Int = when (character) {
    BartenderCharacter.CHILL -> R.drawable.portrait_card_chill
    BartenderCharacter.KAREN -> R.drawable.portrait_card_karen
    BartenderCharacter.EXECUTIVE -> R.drawable.portrait_card_executive
    BartenderCharacter.UNFILTERED -> R.drawable.portrait_card_unfiltered
    BartenderCharacter.HOLY_ONE -> R.drawable.portrait_card_holy_one
    BartenderCharacter.ORANGE_BARRON -> R.drawable.portrait_card_orange_barron
    BartenderCharacter.DONUT_DAD -> R.drawable.portrait_card_donut_dad
    BartenderCharacter.SLIM_LYRICIST -> R.drawable.portrait_card_slim_lyricist
    BartenderCharacter.EL_SKATER -> R.drawable.portrait_card_el_skater
    BartenderCharacter.B_MODE -> R.drawable.portrait_card_b_mode
    BartenderCharacter.J_CORE -> R.drawable.portrait_card_j_core
}

@Composable
fun CoverBadge(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.badge_the_cover),
        contentDescription = "The Cover Guardian Badge",
        modifier = modifier.size(size)
    )
}

@Composable
fun BrassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(
                id = if (isPressed) R.drawable.btn_brass_pressed else R.drawable.btn_brass_normal
            ),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier.fillMaxSize()
        )
        Text(
            text = text.uppercase(),
            color = CharredOak,
            fontWeight = FontWeight.Black,
            fontSize = 13.sp,
            letterSpacing = 0.8.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        )
    }
}

@Composable
fun CharacterSpeechBubble(
    character: BartenderCharacter,
    message: String,
    modifier: Modifier = Modifier,
    isSpeaking: Boolean = false,
    isPreparing: Boolean = false,
    voiceStatusText: String? = null,
    autoSpeakEnabled: Boolean? = null,
    onToggleAutoSpeak: ((Boolean) -> Unit)? = null,
    onToggleSpeak: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xDD1C120C))
            .border(1.5.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = avatarResFor(character)),
            contentDescription = character.displayName,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = character.displayName.uppercase(),
                    color = BrightBrass,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (autoSpeakEnabled != null && onToggleAutoSpeak != null) {
                        Text(
                            text = if (autoSpeakEnabled) "AUTO" else "MUTE",
                            color = if (autoSpeakEnabled) CharredOak else BroadsheetCream,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (autoSpeakEnabled) WhiskeyAmber else Color(0xFF4A2520))
                                .clickable { onToggleAutoSpeak(!autoSpeakEnabled) }
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    if (onToggleSpeak != null) {
                        val btnLabel = when {
                            isSpeaking -> "STOP"
                            isPreparing -> "LOADING..."
                            else -> "PLAY"
                        }
                        val btnBg = when {
                            isSpeaking -> CrimsonSeal
                            isPreparing -> WhiskeyAmber
                            else -> BrightBrass
                        }
                        Text(
                            text = btnLabel,
                            color = if (isSpeaking) BroadsheetCream else CharredOak,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(btnBg)
                                .clickable { onToggleSpeak() }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                color = BroadsheetCream,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )
            if (!voiceStatusText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = voiceStatusText,
                    color = WhiskeyAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact circular info icon ('i') that opens a concise dark-tavern help dialog on tap.
 * Keeps screens clean while giving users instant plain-English guidance for any section.
 */
@Composable
fun InfoTipIcon(
    title: String,
    message: String,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(Color(0xBB1C120C))
            .border(1.dp, TarnishedBrass.copy(alpha = 0.85f), CircleShape)
            .clickable { open = true },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "i",
            color = BrightBrass,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false
        )
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = WornLeather,
            titleContentColor = BrightBrass,
            textContentColor = BroadsheetCream,
            shape = RoundedCornerShape(16.dp),
            title = {
                Text(
                    text = title,
                    color = BrightBrass,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black
                )
            },
            text = {
                Text(
                    text = message,
                    color = BroadsheetCream,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Text(
                    text = "GOT IT",
                    color = CharredOak,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(BrightBrass)
                        .clickable { open = false }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        )
    }
}
