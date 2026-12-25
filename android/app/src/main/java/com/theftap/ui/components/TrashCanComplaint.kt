package com.theftap.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.BartenderCharacter
import com.theftap.model.ComplaintShredRecord
import com.theftap.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * INTERACTIVE 3D PAPER-CRUMPLE COMPLAINT BIN & SHREDDER
 * Stages: 0 = Idle parchment slip -> 1 = Folded -> 2 = Crushed wad -> 3 = Dunk into open bin -> 4 = Bin chomp + sparks
 */
@Composable
fun TrashCanComplaint(
    character: BartenderCharacter,
    draft: String,
    shreddedCount: Int,
    lastRecord: ComplaintShredRecord?,
    onDraftChange: (String) -> Unit,
    onShredComplaint: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var animStage by remember { mutableIntStateOf(0) }

    val paperOffsetY by animateFloatAsState(
        targetValue = when (animStage) {
            1 -> 6f
            2 -> 18f
            3 -> 64f
            else -> 0f
        },
        animationSpec = tween(220),
        label = "paperOffsetY"
    )
    val paperScale by animateFloatAsState(
        targetValue = when (animStage) {
            1 -> 0.95f
            2 -> 0.82f
            3 -> 0.56f
            else -> 1f
        },
        animationSpec = tween(220),
        label = "paperScale"
    )
    val paperRotate by animateFloatAsState(
        targetValue = when (animStage) {
            1 -> -6f
            2 -> 14f
            3 -> -22f
            else -> 0f
        },
        animationSpec = tween(220),
        label = "paperRotate"
    )
    val binScale by animateFloatAsState(
        targetValue = if (animStage == 4) 1.12f else 1.0f,
        animationSpec = tween(180),
        label = "binScale"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xDD1A110C))
            .border(1.5.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "FILE A COMPLAINT",
                        color = BrightBrass,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.0.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                    InfoTipIcon(
                        title = "Complaint Shredder",
                        message = "Vent any late-night annoyance and toss it straight into the trash can for an instant bartender verdict. Nothing is saved."
                    )
                }
                Text(
                    text = "MANAGEMENT TAKES YOUR FEEDBACK VERY SERIOUSLY",
                    color = SmokeMuted,
                    fontSize = 9.sp,
                    letterSpacing = 0.4.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "SHREDDED: $shreddedCount",
                color = CharredOak,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(WhiskeyAmber)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        // Parchment slip editor (over forged frame_crumpled_paper)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.frame_crumpled_paper),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.matchParentSize()
            )
            OutlinedTextField(
                value = draft,
                onValueChange = onDraftChange,
                enabled = animStage == 0,
                placeholder = {
                    Text(
                        "Type your grievance, petty rant, or complaint for management...",
                        color = Color(0xFF5A4836),
                        fontSize = 13.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color(0xFF1F160E),
                    unfocusedTextColor = Color(0xFF1F160E),
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = CrimsonSeal,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                ),
                minLines = 3,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
            )
        }

        // Interactive 3D Crumple + Brass Trash Can Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xAA120C08))
                .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            // 3D Brass Trash Can (open vs chomp)
            Image(
                painter = painterResource(
                    id = if (animStage == 4) R.drawable.trash_can_chomp else R.drawable.trash_can_open
                ),
                contentDescription = "Complaint Trash Bin",
                modifier = Modifier
                    .size(112.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .scale(binScale)
            )

            // Animated Crumpling Paper Slip falling into the bin
            if (animStage in 1..3) {
                val paperRes = when (animStage) {
                    1 -> R.drawable.paper_crumple_1
                    2 -> R.drawable.paper_crumple_2
                    else -> R.drawable.paper_crumple_3
                }
                Image(
                    painter = painterResource(id = paperRes),
                    contentDescription = "Crumpling Complaint Paper",
                    modifier = Modifier
                        .size(76.dp)
                        .align(Alignment.TopCenter)
                        .offset(y = paperOffsetY.dp)
                        .scale(paperScale)
                        .rotate(paperRotate)
                        .alpha(if (animStage == 3) 0.92f else 1f)
                )
            }

            if (animStage == 4) {
                Text(
                    text = "CHOMP! FILED IN TRASH",
                    color = WhiskeyAmber,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 8.dp)
                )
            }
        }

        BrassButton(
            text = when (animStage) {
                0 -> "CRUMPLE & FILE IN TRASH"
                in 1..3 -> "CRUMPLING..."
                else -> "SHREDDED!"
            },
            onClick = {
                if (animStage != 0) return@BrassButton
                if (draft.trim().isEmpty()) {
                    onShredComplaint()
                    return@BrassButton
                }
                scope.launch {
                    animStage = 1
                    delay(170L)
                    animStage = 2
                    delay(180L)
                    animStage = 3
                    delay(220L)
                    animStage = 4
                    onShredComplaint()
                    delay(750L)
                    animStage = 0
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (lastRecord != null) {
            CharacterSpeechBubble(
                character = character,
                message = lastRecord.verdictLine
            )
        }
    }
}
