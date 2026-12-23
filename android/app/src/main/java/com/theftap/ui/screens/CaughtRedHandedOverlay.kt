package com.theftap.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.model.BartenderCharacter
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.components.CoverBadge
import com.theftap.ui.theme.CrimsonSeal

/**
 * Pure #000000 Anti-Karen screen triggered when a screenshot or capture attempt is detected.
 */
@Composable
fun CaughtRedHandedOverlay(
    character: BartenderCharacter,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            CoverBadge(size = 84.dp)
            Text(
                text = "CAUGHT RED-HANDED",
                color = CrimsonSeal,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )
            CharacterSpeechBubble(
                character = character,
                message = character.screenshotRoast
            )
            Spacer(modifier = Modifier.height(8.dp))
            BrassButton(
                text = "Fair enough, my bad",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
