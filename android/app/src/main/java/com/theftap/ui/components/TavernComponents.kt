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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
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
}

fun portraitCardResFor(character: BartenderCharacter): Int = when (character) {
    BartenderCharacter.CHILL -> R.drawable.portrait_card_chill
    BartenderCharacter.KAREN -> R.drawable.portrait_card_karen
    BartenderCharacter.EXECUTIVE -> R.drawable.portrait_card_executive
    BartenderCharacter.UNFILTERED -> R.drawable.portrait_card_unfiltered
    BartenderCharacter.HOLY_ONE -> R.drawable.portrait_card_holy_one
    BartenderCharacter.ORANGE_BARRON -> R.drawable.portrait_card_orange_barron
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
            fontSize = 15.sp,
            letterSpacing = 1.2.sp
        )
    }
}

@Composable
fun CharacterSpeechBubble(
    character: BartenderCharacter,
    message: String,
    modifier: Modifier = Modifier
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
            Text(
                text = character.displayName.uppercase(),
                color = BrightBrass,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = message,
                color = BroadsheetCream,
                fontSize = 15.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
