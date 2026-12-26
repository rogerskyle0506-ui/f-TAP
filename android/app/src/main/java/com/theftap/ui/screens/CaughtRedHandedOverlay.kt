package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.engine.StageReactionType
import com.theftap.model.BartenderCharacter
import com.theftap.ui.components.AnimatedBartenderStage
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.components.CoverBadge
import com.theftap.ui.theme.BrightBrass
import com.theftap.ui.theme.CrimsonSeal
import com.theftap.ui.theme.SmokeMuted
import com.theftap.ui.theme.WhiskeyAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun CaughtRedHandedOverlay(
    character: BartenderCharacter,
    attemptNumber: Int = 1,
    metaCaptureCount: Int = 0,
    calloutText: String = character.screenshotRoast,
    isTtsSpeaking: Boolean = false,
    mouthOpenFlow: StateFlow<Boolean> = MutableStateFlow(false),
    durationMs: Long = 5_000L,
    onBeforeDismiss: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var remainingSec by remember(attemptNumber, metaCaptureCount) {
        mutableIntStateOf(((durationMs + 999L) / 1000L).toInt().coerceAtLeast(1))
    }

    LaunchedEffect(attemptNumber, metaCaptureCount, durationMs) {
        val steps = (durationMs / 1000L).coerceAtLeast(1L)
        for (sec in steps downTo 1L) {
            remainingSec = sec.toInt()
            delay(1_000L)
        }
        // Re-lock FLAG_SECURE while the opaque pure-black roast screen is STILL covering the app!
        onBeforeDismiss()
        delay(150L)
        onDismiss()
    }

    val isMetaCaught = metaCaptureCount > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                CoverBadge(size = 64.dp)
                Image(
                    painter = painterResource(id = R.drawable.badge_anti_karen_eye),
                    contentDescription = "No Snitching",
                    modifier = Modifier.size(64.dp)
                )
            }
            Text(
                text = if (isMetaCaught) "YOU LIKED THAT, DIDN'T YOU?" else "NO SNITCHING • CAUGHT RED-HANDED",
                color = if (isMetaCaught) WhiskeyAmber else CrimsonSeal,
                fontSize = 20.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMetaCaught) {
                    "SOUVENIR ROAST CAPTURED • ${remainingSec}s"
                } else {
                    "ROAST WINDOW • SNAP THIS FOR ${remainingSec}s"
                },
                color = BrightBrass,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .border(
                        1.dp,
                        (if (isMetaCaught) WhiskeyAmber else CrimsonSeal).copy(alpha = 0.75f),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            )
            AnimatedBartenderStage(
                character = character,
                spokenText = calloutText,
                isTtsSpeaking = isTtsSpeaking,
                mouthOpenFlow = mouthOpenFlow,
                autoSpeakEnabled = isTtsSpeaking,
                alertPulseNonce = (attemptNumber * 100 + metaCaptureCount).toLong(),
                reactionNonce = attemptNumber * 100 + metaCaptureCount,
                reactionType = StageReactionType.SNITCH_TRAP,
                stageHeight = 195.dp,
                showBarLedge = false,
                onTapBartender = null
            )
            CharacterSpeechBubble(character = character, message = calloutText)
            Text(
                text = if (isMetaCaught) {
                    "Screen lock resumes in ${remainingSec}s • Share the roast, not the bar"
                } else {
                    "Re-locking screen in ${remainingSec}s • Real app stays hidden"
                },
                color = SmokeMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }
    }
}
