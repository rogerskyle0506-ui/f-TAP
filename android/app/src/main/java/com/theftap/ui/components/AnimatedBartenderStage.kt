package com.theftap.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.engine.BartenderAnimationEngine
import com.theftap.engine.BartenderPose
import com.theftap.engine.StageReactionType
import com.theftap.model.BartenderCharacter
import com.theftap.ui.theme.BrightBrass
import com.theftap.ui.theme.SmokeMuted
import com.theftap.ui.theme.WhiskeyAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Resolves the active character's lightweight WebP animation drawable without preloading other characters.
 */
fun stagePoseResFor(character: BartenderCharacter, pose: BartenderPose): Int = when (character) {
    BartenderCharacter.CHILL -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_chill_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_chill_action
        BartenderPose.IDLE -> R.drawable.bartender_chill_idle
    }
    BartenderCharacter.EXECUTIVE -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_executive_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_executive_action
        BartenderPose.IDLE -> R.drawable.bartender_executive_idle
    }
    BartenderCharacter.KAREN -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_karen_talk
        BartenderPose.ACTION -> R.drawable.bartender_karen_action
        BartenderPose.ACTION_DISGUST -> R.drawable.bartender_karen_action_disgust
        BartenderPose.ACTION_MANAGER -> R.drawable.bartender_karen_action_manager
        BartenderPose.IDLE -> R.drawable.bartender_karen_idle
    }
    BartenderCharacter.UNFILTERED -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_unfiltered_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_unfiltered_action
        BartenderPose.IDLE -> R.drawable.bartender_unfiltered_idle
    }
    BartenderCharacter.HOLY_ONE -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_holy_one_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_holy_one_action
        BartenderPose.IDLE -> R.drawable.bartender_holy_one_idle
    }
    BartenderCharacter.ORANGE_BARRON -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_orange_barron_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_orange_barron_action
        BartenderPose.IDLE -> R.drawable.bartender_orange_barron_idle
    }
}

/**
 * SEAMLESS IN-SCENE 60 FPS ANIMATED BARTENDER STAGE
 * - Zero box or card background: transparent photorealistic cutout merges directly into the tavern backdrop
 *   behind the 3D charred-oak bar rail (`bar_counter_ledge.webp`).
 * - GPU-only `graphicsLayer` breathing, subtle sway, warm rim-light flicker, and 60 FPS sliding whiskey glass.
 * - Lifecycle-safe coroutines: cancels cleanly on tab switch or screen exit (zero memory leaks).
 */
@Composable
fun AnimatedBartenderStage(
    character: BartenderCharacter,
    spokenText: String,
    isTtsSpeaking: Boolean = false,
    isTtsPreparing: Boolean = false,
    autoSpeakEnabled: Boolean = true,
    reactionNonce: Int = 0,
    reactionType: StageReactionType = StageReactionType.TALK_ONLY,
    stageHeight: Dp = 258.dp,
    showBarLedge: Boolean = true,
    onTapBartender: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var currentPose by remember(character) { mutableStateOf(BartenderPose.IDLE) }
    var actionActive by remember(character) { mutableStateOf(false) }

    // 60 FPS GPU-driven whiskey slide progress (-1f off-stage -> 1f settled on bar front)
    val glassSlide = remember { Animatable(0f) }
    val glassAlpha = remember { Animatable(0f) }

    // Subtle ambient breathing + weight sway (pure graphicsLayer, zero relayouts)
    val infinite = rememberInfiniteTransition(label = "bartenderAlive")
    val breathScaleY by infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.009f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathY"
    )
    val glowAlpha by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "amberGlow"
    )

    // 1. Reaction / Action Pose + Karen "I Want Your Manager" Sequence + Whiskey Slide
    LaunchedEffect(character, reactionNonce, reactionType) {
        if (reactionNonce <= 0) return@LaunchedEffect
        if (reactionType == StageReactionType.TALK_ONLY) return@LaunchedEffect

        actionActive = true
        val slideGlass = BartenderAnimationEngine.shouldSlideWhiskeyGlass(character, reactionType)
        val slideJob = if (slideGlass) {
            launch {
                glassSlide.snapTo(0f)
                glassAlpha.snapTo(0f)
                launch { glassAlpha.animateTo(1f, tween(180)) }
                glassSlide.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
                )
                delay(1_150L)
                glassAlpha.animateTo(0f, tween(340))
            }
        } else {
            null
        }

        val keyframes = BartenderAnimationEngine.buildActionSequence(character, reactionType)
        for (kf in keyframes) {
            currentPose = kf.pose
            delay(kf.durationMs)
        }
        slideJob?.join()
        actionActive = false
        currentPose = BartenderPose.IDLE
    }

    // 2. Continuous TTS Lip-Sync whenever Morning Briefing is speaking aloud
    LaunchedEffect(character, isTtsSpeaking) {
        if (!isTtsSpeaking) {
            if (!actionActive) currentPose = BartenderPose.IDLE
            return@LaunchedEffect
        }
        var open = true
        while (isTtsSpeaking) {
            if (!actionActive) {
                currentPose = if (open) BartenderPose.TALK else BartenderPose.IDLE
                open = !open
            }
            delay(if (open) 145L else 115L)
        }
        if (!actionActive) currentPose = BartenderPose.IDLE
    }

    // 3. Silent visual lip-sync burst ONLY when Auto-Voice is muted (when Auto-Voice is ON,
    //    mouth animation stays synced strictly to REAL audio playback!)
    LaunchedEffect(character, spokenText, autoSpeakEnabled) {
        if (spokenText.isBlank() || isTtsSpeaking || isTtsPreparing || autoSpeakEnabled) return@LaunchedEffect
        // If an action pose is running right now, wait briefly for it to finish before talking
        var waited = 0
        while (actionActive && waited < 25) {
            delay(100L)
            waited++
        }
        if (actionActive) return@LaunchedEffect

        val timeline = BartenderAnimationEngine.buildTalkTimeline(spokenText)
        for (kf in timeline) {
            if (actionActive || isTtsSpeaking) break
            currentPose = kf.pose
            delay(kf.durationMs)
        }
        if (!actionActive && !isTtsSpeaking) {
            currentPose = BartenderPose.IDLE
        }
    }

    val tapSource = remember { MutableInteractionSource() }
    val poseDrawable = stagePoseResFor(character, currentPose)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clickable(
                interactionSource = tapSource,
                indication = null,
                enabled = onTapBartender != null
            ) { onTapBartender?.invoke() },
        contentAlignment = Alignment.BottomCenter
    ) {
        // Warm tavern overhead amber rim glow behind the bartender silhouette (blends seamlessly into scene)
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(stageHeight * 0.88f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            WhiskeyAmber.copy(alpha = glowAlpha),
                            Color(0x22120C08),
                            Color.Transparent
                        )
                    )
                )
        )

        // Transparent Photorealistic Bartender Cutout (no box, merges straight into the tavern)
        Image(
            painter = painterResource(id = poseDrawable),
            contentDescription = character.displayName,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxHeight(0.98f)
                .align(Alignment.BottomCenter)
                .padding(bottom = if (showBarLedge) 22.dp else 0.dp)
                .graphicsLayer {
                    scaleY = breathScaleY
                    scaleX = 1.0f
                    translationX = 0f
                    transformOrigin = TransformOrigin(0.5f, 1.0f)
                }
        )

        // Foreground 3D Charred-Oak Bar Counter Ledge (sits cleanly over the bartender's waist/arms)
        if (showBarLedge) {
            Image(
                painter = painterResource(id = R.drawable.bar_counter_ledge),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .align(Alignment.BottomCenter)
            )

            // 60 FPS Sliding Photorealistic Whiskey Rocks Glass on Brass Coaster
            if (glassAlpha.value > 0.01f) {
                Image(
                    painter = painterResource(id = R.drawable.prop_whiskey_glass),
                    contentDescription = "Sliding Whiskey Glass",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(72.dp)
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .graphicsLayer {
                            val p = glassSlide.value
                            translationX = (-140f + (p * 245f)) * density
                            translationY = (-8f * (1f - p)) * density
                            scaleX = 0.72f + (0.34f * p)
                            scaleY = 0.72f + (0.34f * p)
                            rotationZ = (1f - p) * -4.5f
                            alpha = glassAlpha.value
                        }
                )
            }

            // Subtle interactive hint label inlaid on the brass bar rail
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = character.displayName.uppercase(),
                    color = BrightBrass,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp
                )
                Text(
                    text = when {
                        currentPose == BartenderPose.ACTION_MANAGER || currentPose == BartenderPose.ACTION_DISGUST -> "SPEAK TO MANAGER"
                        isTtsSpeaking -> "SPEAKING..."
                        isTtsPreparing -> "LOADING VOICE..."
                        currentPose == BartenderPose.TALK -> "SPEAKING..."
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.HOLY_ONE -> "BLESSED & CLEAN"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.ORANGE_BARRON -> "TREMENDOUS"
                        currentPose == BartenderPose.ACTION -> "ON THE HOUSE"
                        else -> "TAP BARTENDER"
                    },
                    color = SmokeMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }
        }
    }
}
