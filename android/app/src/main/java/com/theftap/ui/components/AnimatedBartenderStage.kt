package com.theftap.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.engine.BartenderAnimationEngine
import com.theftap.engine.BartenderPose
import com.theftap.engine.StageReactionType
import com.theftap.model.BartenderCharacter
import com.theftap.model.TavernMode
import com.theftap.ui.theme.BrightBrass
import com.theftap.ui.theme.SmokeMuted
import com.theftap.ui.theme.WhiskeyAmber
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val EMPTY_MOUTH_FLOW: StateFlow<Boolean> = MutableStateFlow(false)

private val JCORE_SPEAK_PALETTE = listOf(
    Color(0xFF22E8F5), // Aqua Cyan
    Color(0xFFFFC845), // Warm Gold
    Color(0xFF28EA8C), // Luminous Emerald
    Color(0xFFB366FF), // Electric Violet
    Color(0xFF22E8F5)  // Back to Aqua Cyan
)

private val JCORE_ALERT_DARK = Color(0xFFB51020)
private val JCORE_ALERT_BRIGHT = Color(0xFFFF3648)
private val JCORE_CALM_GREEN = Color(0xFF1EE27E)
private val JCORE_CALM_AQUA = Color(0xFF2EF0E8)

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
    BartenderCharacter.DONUT_DAD -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_donut_dad_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_donut_dad_action
        BartenderPose.IDLE -> R.drawable.bartender_donut_dad_idle
    }
    BartenderCharacter.SLIM_LYRICIST -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_slim_lyricist_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_slim_lyricist_action
        BartenderPose.IDLE -> R.drawable.bartender_slim_lyricist_idle
    }
    BartenderCharacter.EL_SKATER -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_el_skater_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_el_skater_action
        BartenderPose.IDLE -> R.drawable.bartender_el_skater_idle
    }
    BartenderCharacter.B_MODE -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_b_mode_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_b_mode_action
        BartenderPose.IDLE -> R.drawable.bartender_b_mode_idle
    }
    BartenderCharacter.J_CORE -> when (pose) {
        BartenderPose.TALK -> R.drawable.bartender_j_core_talk
        BartenderPose.ACTION, BartenderPose.ACTION_DISGUST, BartenderPose.ACTION_MANAGER -> R.drawable.bartender_j_core_action
        BartenderPose.IDLE -> R.drawable.bartender_j_core_idle
    }
}

@Composable
fun AnimatedBartenderStage(
    character: BartenderCharacter,
    spokenText: String,
    isTtsSpeaking: Boolean = false,
    isTtsPreparing: Boolean = false,
    mouthOpenFlow: StateFlow<Boolean> = EMPTY_MOUTH_FLOW,
    autoSpeakEnabled: Boolean = true,
    activeMode: TavernMode = TavernMode.OPEN_BAR,
    alertPulseNonce: Long = 0L,
    reactionNonce: Int = 0,
    reactionType: StageReactionType = StageReactionType.TALK_ONLY,
    stageHeight: Dp = 258.dp,
    showBarLedge: Boolean = true,
    onTapBartender: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // Scoped locally inside AnimatedBartenderStage so 20 Hz lip-sync NEVER recomposes parent screens!
    val isVoiceMouthOpen by mouthOpenFlow.collectAsState()

    var currentPose by remember(character) { mutableStateOf(BartenderPose.IDLE) }
    var actionActive by remember(character) { mutableStateOf(false) }

    var incomingAlertPulseActive by remember { mutableStateOf(false) }
    LaunchedEffect(alertPulseNonce) {
        if (alertPulseNonce > 0L) {
            incomingAlertPulseActive = true
            delay(8_000L)
            incomingAlertPulseActive = false
        }
    }

    val glassSlide = remember { Animatable(0f) }
    val glassAlpha = remember { Animatable(0f) }

    // Read inside graphicsLayer / drawBehind lambdas ONLY -> 0 recompositions/sec while idling!
    val infinite = rememberInfiniteTransition(label = "bartenderAlive")
    val breathScaleYState = infinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.009f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathY"
    )
    val glowAlphaState = infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.36f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "amberGlow"
    )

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

    LaunchedEffect(character, isTtsSpeaking, isVoiceMouthOpen) {
        if (isTtsSpeaking) {
            actionActive = false
            currentPose = if (isVoiceMouthOpen) BartenderPose.TALK else BartenderPose.IDLE
        } else if (!actionActive) {
            currentPose = BartenderPose.IDLE
        }
    }

    LaunchedEffect(character, spokenText, autoSpeakEnabled) {
        if (spokenText.isBlank() || isTtsSpeaking || isTtsPreparing || autoSpeakEnabled) return@LaunchedEffect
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
    val isJCore = character == BartenderCharacter.J_CORE
    val jCoreAlertActive = incomingAlertPulseActive || reactionType == StageReactionType.SNITCH_TRAP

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
        if (isJCore) {
            JCoreHologramStage(
                poseDrawable = poseDrawable,
                isSpeaking = isTtsSpeaking || currentPose == BartenderPose.TALK,
                isVoicePulsePeak = isVoiceMouthOpen,
                isIncomingAlert = jCoreAlertActive,
                stageHeight = stageHeight,
                showBarLedge = showBarLedge
            )
        } else {
            // Draw-phase ambient amber rim glow (zero Compose layout/recomposition work)
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(stageHeight * 0.88f)
                    .align(Alignment.BottomCenter)
                    .drawBehind {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    WhiskeyAmber.copy(alpha = glowAlphaState.value),
                                    Color(0x22120C08),
                                    Color.Transparent
                                )
                            )
                        )
                    }
            )

            Image(
                painter = painterResource(id = poseDrawable),
                contentDescription = character.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxHeight(0.98f)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = if (showBarLedge) 22.dp else 0.dp)
                    .graphicsLayer {
                        scaleY = breathScaleYState.value
                        scaleX = 1.0f
                        translationX = 0f
                        transformOrigin = TransformOrigin(0.5f, 1.0f)
                    }
            )
        }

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

            // Draw-phase whiskey glass slide (alpha=0 skips drawing when idle)
            Image(
                painter = painterResource(id = R.drawable.prop_whiskey_glass),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
                    .graphicsLayer {
                        val a = glassAlpha.value
                        alpha = a
                        if (a > 0.01f) {
                            val p = glassSlide.value
                            translationX = (-140f + (p * 245f)) * density
                            translationY = (-8f * (1f - p)) * density
                            scaleX = 0.72f + (0.34f * p)
                            scaleY = 0.72f + (0.34f * p)
                            rotationZ = (1f - p) * -4.5f
                        }
                    }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = character.displayName.uppercase(),
                    color = BrightBrass,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.0.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = when {
                        isJCore && jCoreAlertActive -> "INCOMING ALERT"
                        isJCore && isTtsSpeaking -> "TRANSMITTING..."
                        isJCore && activeMode == TavernMode.LAST_CALL -> "SHIELDS ARMED"
                        isJCore -> "ALL SYSTEMS GREEN"
                        currentPose == BartenderPose.ACTION_MANAGER || currentPose == BartenderPose.ACTION_DISGUST -> "SPEAK TO MANAGER"
                        isTtsSpeaking -> "SPEAKING..."
                        isTtsPreparing -> "LOADING VOICE..."
                        currentPose == BartenderPose.TALK -> "SPEAKING..."
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.HOLY_ONE -> "BLESSED & CLEAN"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.ORANGE_BARRON -> "TREMENDOUS"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.DONUT_DAD -> "SECTOR 7G OK"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.SLIM_LYRICIST -> "MIC DROPPED"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.EL_SKATER -> "KICKFLIP!"
                        currentPose == BartenderPose.ACTION && character == BartenderCharacter.B_MODE -> "COZY MODE"
                        currentPose == BartenderPose.ACTION -> "ON THE HOUSE"
                        else -> "TAP BARTENDER"
                    },
                    color = if (isJCore && jCoreAlertActive) Color(0xFFFF5566) else SmokeMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun BoxScope.JCoreHologramStage(
    poseDrawable: Int,
    isSpeaking: Boolean,
    isVoicePulsePeak: Boolean,
    isIncomingAlert: Boolean,
    stageHeight: Dp,
    showBarLedge: Boolean
) {
    val holoAnim = rememberInfiniteTransition(label = "jCoreHolo")

    val calmWaveState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jCoreCalm"
    )

    val alertWaveState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jCoreAlert"
    )

    val speakSpectrumState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jCoreSpeakSpectrum"
    )

    val orbitDegState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jCoreOrbit"
    )

    val floatYState = holoAnim.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jCoreFloat"
    )

    val rawTargetColor = when {
        isIncomingAlert -> lerp(JCORE_ALERT_DARK, JCORE_ALERT_BRIGHT, alertWaveState.value)
        isSpeaking -> {
            val sp = speakSpectrumState.value
            val idx = sp.toInt().coerceIn(0, 3)
            val frac = (sp - idx).coerceIn(0f, 1f)
            lerp(JCORE_SPEAK_PALETTE[idx], JCORE_SPEAK_PALETTE[idx + 1], frac)
        }
        else -> lerp(JCORE_CALM_GREEN, JCORE_CALM_AQUA, calmWaveState.value)
    }

    val activeColor by animateColorAsState(
        targetValue = rawTargetColor,
        animationSpec = tween(durationMillis = 320),
        label = "jCoreColor"
    )

    val voiceScaleBoostState = animateFloatAsState(
        targetValue = when {
            isSpeaking && isVoicePulsePeak -> 1.075f
            isSpeaking -> 1.025f
            isIncomingAlert -> 1.0f + (alertWaveState.value * 0.04f)
            else -> 1.0f + (calmWaveState.value * 0.02f)
        },
        animationSpec = tween(durationMillis = 110),
        label = "jCorePulseScale"
    )

    val bottomPad = if (showBarLedge) 42.dp else 10.dp

    // Combined ambient halo + orbiting 3D code rings & nodes drawn cleanly in a single GPU Canvas pass
    Canvas(
        modifier = Modifier
            .size(stageHeight * 0.94f)
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomPad)
            .graphicsLayer {
                translationY = floatYState.value * density
            }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val scale = voiceScaleBoostState.value
        val baseR = size.minDimension * 0.37f * scale
        val haloAlpha = when {
            isIncomingAlert -> 0.24f + alertWaveState.value * 0.34f
            isSpeaking && isVoicePulsePeak -> 0.50f
            isSpeaking -> 0.34f
            else -> 0.20f + calmWaveState.value * 0.20f
        }

        // Volumetric halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    activeColor.copy(alpha = haloAlpha),
                    activeColor.copy(alpha = haloAlpha * 0.28f),
                    Color.Transparent
                ),
                center = center,
                radius = size.minDimension * 0.5f
            ),
            radius = size.minDimension * 0.5f,
            center = center
        )

        // Outer & inner orbital telemetry rings
        drawCircle(
            color = activeColor.copy(alpha = 0.28f),
            radius = baseR * 1.18f,
            center = center,
            style = Stroke(width = 1.6.dp.toPx())
        )
        drawCircle(
            color = activeColor.copy(alpha = 0.42f),
            radius = baseR * 0.92f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        val orbitDeg = orbitDegState.value
        val nodeR = (if (isSpeaking && isVoicePulsePeak) 4.2f else 3.0f).dp.toPx()
        val tetherStroke = 1.4.dp.toPx()
        val nodeCount = 12
        for (i in 0 until nodeCount) {
            val angleRad = ((orbitDeg + i * (360f / nodeCount)) * PI / 180.0)
            val ringScale = if (i % 2 == 0) 1.16f else 0.96f
            val rx = baseR * ringScale
            val ry = baseR * ringScale * (if (i % 3 == 0) 0.62f else 0.92f)
            val px = center.x + (cos(angleRad) * rx).toFloat()
            val py = center.y + (sin(angleRad) * ry).toFloat()

            drawCircle(
                color = activeColor.copy(alpha = 0.85f),
                radius = nodeR,
                center = Offset(px, py)
            )
            if (i % 3 == 0) {
                val ix = center.x + (cos(angleRad) * rx * 0.68f).toFloat()
                val iy = center.y + (sin(angleRad) * ry * 0.68f).toFloat()
                drawLine(
                    color = activeColor.copy(alpha = 0.35f),
                    start = Offset(ix, iy),
                    end = Offset(px, py),
                    strokeWidth = tetherStroke
                )
            }
        }
    }

    // Floating 3D Photorealistic Holographic Core tinted dynamically to active pulse color
    Image(
        painter = painterResource(id = poseDrawable),
        contentDescription = "J-Core Floating Code Matrix",
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(activeColor.copy(alpha = 0.68f), BlendMode.SrcAtop),
        modifier = Modifier
            .fillMaxHeight(0.84f)
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomPad)
            .graphicsLayer {
                translationY = floatYState.value * density
                val s = voiceScaleBoostState.value
                scaleX = s
                scaleY = s
                rotationZ = (orbitDegState.value * 0.08f) % 360f
            }
    )

    // Crisp un-tinted inner highlight pass preserving volumetric neural filaments
    Image(
        painter = painterResource(id = poseDrawable),
        contentDescription = null,
        contentScale = ContentScale.Fit,
        modifier = Modifier
            .fillMaxHeight(0.84f)
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomPad)
            .graphicsLayer {
                translationY = floatYState.value * density
                val s = voiceScaleBoostState.value
                scaleX = s
                scaleY = s
                rotationZ = (orbitDegState.value * 0.08f) % 360f
                alpha = if (isIncomingAlert) 0.28f else 0.44f
            }
    )
}
