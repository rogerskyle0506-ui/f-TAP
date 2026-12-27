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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
    val holoAnim = rememberInfiniteTransition(label = "jarvisAtom")

    val calmWaveState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jarvisCalm"
    )

    val alertWaveState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jarvisAlert"
    )

    val speakSpectrumState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvisSpeakSpectrum"
    )

    // Continuous electron orbit phase (0..360 deg)
    val electronPhaseState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvisElectronPhase"
    )

    // Slow 3D orbital-plane precession (actuates all 3 atomic planes smoothly in 3D space)
    val precessionState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvisPrecession"
    )

    // Dynamic inclination breathing wave so each atomic ring visibly tilts & actuates
    val tiltWaveState = holoAnim.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "jarvisTiltActuate"
    )

    val floatYState = holoAnim.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jarvisFloat"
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
        animationSpec = tween(durationMillis = 300),
        label = "jarvisColor"
    )

    val voiceScaleBoostState = animateFloatAsState(
        targetValue = when {
            isSpeaking && isVoicePulsePeak -> 1.07f
            isSpeaking -> 1.025f
            isIncomingAlert -> 1.0f + (alertWaveState.value * 0.04f)
            else -> 1.0f + (calmWaveState.value * 0.02f)
        },
        animationSpec = tween(durationMillis = 110),
        label = "jarvisPulseScale"
    )

    // Single shared square container — padding applied OUTSIDE size() so the orb and all 3 atomic rings
    // share the EXACT same geometric center (0.5f, 0.5f) on EVERY page (Bar, No-Snitch, Daily, Alarm)!
    val bottomPad = if (showBarLedge) 42.dp else 4.dp
    val atomBoxSize = (stageHeight - bottomPad).coerceAtLeast(140.dp)

    Box(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .padding(bottom = bottomPad)
            .size(atomBoxSize)
            .graphicsLayer {
                translationY = floatYState.value * density
            },
        contentAlignment = Alignment.Center
    ) {
        // PASS 1 (BEHIND ORB): Volumetric halo + rear halves (z < 0) of all 3 actuating atomic orbitals
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val scale = voiceScaleBoostState.value
            val haloAlpha = when {
                isIncomingAlert -> 0.24f + alertWaveState.value * 0.34f
                isSpeaking && isVoicePulsePeak -> 0.48f
                isSpeaking -> 0.32f
                else -> 0.20f + calmWaveState.value * 0.18f
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = haloAlpha),
                        activeColor.copy(alpha = haloAlpha * 0.25f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.48f
                ),
                radius = size.minDimension * 0.48f,
                center = center
            )

            drawAtomicOrbitalsPass(
                center = center,
                orbitRadius = size.minDimension * 0.435f * scale,
                color = activeColor,
                electronPhaseDeg = electronPhaseState.value,
                precessionDeg = precessionState.value,
                tiltWaveRad = tiltWaveState.value,
                isSpeaking = isSpeaking,
                isVoicePulsePeak = isVoicePulsePeak,
                drawFrontHalf = false
            )
        }

        // PASS 2 (CENTER NUCLEUS): Exact-centered Jarvis holographic sphere
        Image(
            painter = painterResource(id = poseDrawable),
            contentDescription = "Jarvis Atomic Hologram Core",
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(activeColor.copy(alpha = 0.66f), BlendMode.SrcAtop),
            modifier = Modifier
                .fillMaxSize(0.76f)
                .align(Alignment.Center)
                .graphicsLayer {
                    val s = voiceScaleBoostState.value
                    scaleX = s
                    scaleY = s
                    rotationZ = (precessionState.value * 0.25f) % 360f
                }
        )

        Image(
            painter = painterResource(id = poseDrawable),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize(0.76f)
                .align(Alignment.Center)
                .graphicsLayer {
                    val s = voiceScaleBoostState.value
                    scaleX = s
                    scaleY = s
                    rotationZ = (precessionState.value * 0.25f) % 360f
                    alpha = if (isIncomingAlert) 0.28f else 0.44f
                }
        )

        // PASS 3 (IN FRONT OF ORB): Front halves (z >= 0) of all 3 atomic orbitals + glowing electrons
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val scale = voiceScaleBoostState.value

            drawAtomicOrbitalsPass(
                center = center,
                orbitRadius = size.minDimension * 0.435f * scale,
                color = activeColor,
                electronPhaseDeg = electronPhaseState.value,
                precessionDeg = precessionState.value,
                tiltWaveRad = tiltWaveState.value,
                isSpeaking = isSpeaking,
                isVoicePulsePeak = isVoicePulsePeak,
                drawFrontHalf = true
            )
        }
    }
}

/**
 * Renders 3 true 3D-tilted atomic electron orbitals (0 deg, 60 deg, 120 deg planes) that actuate,
 * tilt-breathe, and precess around [center]. Split cleanly into back (z < 0) and front (z >= 0)
 * passes so the orbitals wrap in genuine 3D around the centered Jarvis sphere.
 */
private fun DrawScope.drawAtomicOrbitalsPass(
    center: Offset,
    orbitRadius: Float,
    color: Color,
    electronPhaseDeg: Float,
    precessionDeg: Float,
    tiltWaveRad: Float,
    isSpeaking: Boolean,
    isVoicePulsePeak: Boolean,
    drawFrontHalf: Boolean
) {
    val segments = 56
    val stepRad = (2.0 * PI / segments).toFloat()
    val strokePx = (if (drawFrontHalf) 1.9f else 1.25f).dp.toPx()
    val baseNodePx = (if (isSpeaking && isVoicePulsePeak) 4.0f else 3.1f).dp.toPx()

    // 3 classic intersecting atomic orbital shells with distinct speeds & 3D tilt actuation
    for (ringIdx in 0 until 3) {
        val baseAzimuthDeg = ringIdx * 60f + precessionDeg * (if (ringIdx == 1) -0.5f else 0.5f)
        val azimuthRad = (baseAzimuthDeg * PI / 180.0).toFloat()
        val cosAz = cos(azimuthRad)
        val sinAz = sin(azimuthRad)

        // Actuate inclination tilt smoothly between ~56 deg and ~76 deg so orbitals breathe like a live atom
        val actuateOffset = sin(tiltWaveRad + ringIdx * 2.094f) * 11f
        val incRad = ((66f + actuateOffset) * PI / 180.0).toFloat()
        val cosInc = cos(incRad)
        val sinInc = sin(incRad)

        val ringR = orbitRadius * (1.0f + (ringIdx - 1) * 0.045f)

        // Draw segmented 3D orbital curve, filtering strictly to back (z < 0) or front (z >= 0)
        for (s in 0 until segments) {
            val a0 = s * stepRad
            val a1 = (s + 1) * stepRad

            val lx0 = ringR * cos(a0)
            val ly0 = ringR * sin(a0) * cosInc
            val z0 = ringR * sin(a0) * sinInc

            val lx1 = ringR * cos(a1)
            val ly1 = ringR * sin(a1) * cosInc
            val z1 = ringR * sin(a1) * sinInc

            val zMid = (z0 + z1) * 0.5f
            val isFront = zMid >= 0f
            if (isFront != drawFrontHalf) continue

            val sx0 = center.x + (lx0 * cosAz - ly0 * sinAz)
            val sy0 = center.y + (lx0 * sinAz + ly0 * cosAz)
            val sx1 = center.x + (lx1 * cosAz - ly1 * sinAz)
            val sy1 = center.y + (lx1 * sinAz + ly1 * cosAz)

            val depthNorm = ((zMid / ringR) + 1f) * 0.5f // 0 = far back, 1 = close front
            val segAlpha = if (drawFrontHalf) {
                0.38f + depthNorm * 0.44f
            } else {
                0.14f + depthNorm * 0.20f
            }

            drawLine(
                color = color.copy(alpha = segAlpha),
                start = Offset(sx0, sy0),
                end = Offset(sx1, sy1),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Draw 2 opposite electrons orbiting smoothly along this 3D shell
        val speedMul = when (ringIdx) {
            0 -> 1f
            1 -> -1.35f
            else -> 1.7f
        }
        val phaseShift = ringIdx * 42f
        for (e in 0 until 2) {
            val eDeg = electronPhaseDeg * speedMul + phaseShift + e * 180f
            val eRad = (eDeg * PI / 180.0).toFloat()
            val lx = ringR * cos(eRad)
            val ly = ringR * sin(eRad) * cosInc
            val ez = ringR * sin(eRad) * sinInc

            val isFront = ez >= 0f
            if (isFront != drawFrontHalf) continue

            val px = center.x + (lx * cosAz - ly * sinAz)
            val py = center.y + (lx * sinAz + ly * cosAz)
            val depthNorm = ((ez / ringR) + 1f) * 0.5f
            val rElectron = baseNodePx * (0.72f + depthNorm * 0.46f)

            // Soft outer glow halo around electron
            drawCircle(
                color = color.copy(alpha = if (drawFrontHalf) 0.36f else 0.16f),
                radius = rElectron * 2.2f,
                center = Offset(px, py)
            )
            // Bright electron core
            drawCircle(
                color = color.copy(alpha = if (drawFrontHalf) 0.96f else 0.45f),
                radius = rElectron,
                center = Offset(px, py)
            )
        }
    }
}
