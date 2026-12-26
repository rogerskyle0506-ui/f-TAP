package com.theftap

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.data.BlackoutStore
import com.theftap.engine.ChaosScorer
import com.theftap.engine.SobrietyEngine
import com.theftap.model.BartenderCharacter
import com.theftap.model.SobrietyDifficulty
import com.theftap.model.TavernMode
import com.theftap.service.DirectReplyQueue
import com.theftap.service.SobrietyAlarmController
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.screens.TavernLeatherCard
import com.theftap.ui.theme.*
import kotlinx.coroutines.delay

/**
 * FULL-SCREEN LOCK-SCREEN SOBRIETY ALARM
 * - Pierces lock screen & DND (USAGE_ALARM audio stream + vibration)
 * - Enforces FLAG_SECURE
 * - 3-Step Sobriety Lock: (1) Reverse Math -> (2) Reaction Tap -> (3) Steady-Hand Balance Check
 * - Shame Mode: Cooldown penalty + escalating bartender roasts on any failed attempt
 */
class SobrietyAlarmActivity : ComponentActivity(), SensorEventListener {

    private var sensorManager: SensorManager? = null
    private var hasAccelerometer: Boolean = false

    private val accelLevelState = mutableStateOf(true)
    private val accelTiltReadout = mutableStateOf("Hold phone steady...")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        BlackoutStore.init(applicationContext)
        val cfg = BlackoutStore.config.value

        // Permanently enforce FLAG_SECURE + wake over lock screen
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SECURE or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        // Prevent accidental Back-button bypass while ringing
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                // Must pass Sobriety Check (or use emergency escape)
            }
        })

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accel = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        hasAccelerometer = accel != null
        if (accel != null) {
            sensorManager?.registerListener(this, accel, SensorManager.SENSOR_DELAY_UI)
        }

        // Morning wake-up alarm started: flush overnight re-offender tracking & stale reply slots
        ChaosScorer.clearReOffenderMemory()
        DirectReplyQueue.wipeAll()
        // Idempotent singleton start: guarantees one alarm player + persistent return notification
        SobrietyAlarmController.startRinging(applicationContext, cfg.character)

        setContent {
            TheFTapTheme {
                SobrietyLockScreen(
                    character = cfg.character,
                    difficulty = cfg.alarm.difficulty,
                    shameModeEnabled = cfg.alarm.shameModeEnabled,
                    hasAccelerometer = hasAccelerometer,
                    isDeviceLevel = accelLevelState.value,
                    tiltReadout = accelTiltReadout.value,
                    onAlarmCleared = { shameFails, reactionMs ->
                        SobrietyAlarmController.stopRinging(applicationContext)
                        ChaosScorer.recordSobrietyOutcome(shameFails, reactionMs)
                        // Morning wake-up cleared: flush overnight re-offender escalation RAM & stale slots (zero bloat!)
                        ChaosScorer.clearReOffenderMemory()
                        DirectReplyQueue.wipeAll()
                        if (cfg.alarm.autoOpenBarOnPass && cfg.mode == TavernMode.LAST_CALL) {
                            BlackoutStore.setMode(applicationContext, TavernMode.OPEN_BAR)
                        }
                        finish()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        // Re-ensure ringing & notification without resetting current Sobriety Lock step
        val cfg = BlackoutStore.config.value
        SobrietyAlarmController.startRinging(applicationContext, cfg.character)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_ACCELEROMETER) return
        val x = event.values[0]
        val y = event.values[1]
        val level = SobrietyEngine.isDeviceLevel(x, y)
        accelLevelState.value = level
        accelTiltReadout.value = if (level) {
            "STEADY! Keep holding level..."
        } else {
            "Too wobbly! Flatten the phone (X=%.1f, Y=%.1f)".format(x, y)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    override fun onDestroy() {
        sensorManager?.unregisterListener(this)
        // If the activity was destroyed while still ringing (e.g., OS memory trim or task swipe),
        // SobrietyAlarmController keeps the ongoing notification alive and MainActivity.onResume()
        // immediately routes the user right back here when they reopen f-TAP.
        super.onDestroy()
    }
}

private enum class SobrietyStage {
    REVERSE_MATH,
    REACTION_TAP,
    BALANCE_HOLD
}

@Composable
private fun SobrietyLockScreen(
    character: BartenderCharacter,
    difficulty: SobrietyDifficulty,
    shameModeEnabled: Boolean,
    hasAccelerometer: Boolean,
    isDeviceLevel: Boolean,
    tiltReadout: String,
    onAlarmCleared: (shameFails: Int, reactionMs: Long?) -> Unit
) {
    var stage by remember { mutableStateOf(SobrietyStage.REVERSE_MATH) }
    var puzzle by remember { mutableStateOf(SobrietyEngine.generateReverseMath(difficulty)) }
    var mathInput by remember { mutableStateOf("") }

    var shameFails by remember { mutableIntStateOf(0) }
    var shameCooldownSec by remember { mutableIntStateOf(0) }
    var bartenderBanner by remember {
        mutableStateOf(
            when (character) {
                BartenderCharacter.HOLY_ONE -> "Good morning, friend. How does Moses make coffee? Hebrews it. Pass the 3-step Sobriety Lock to silence the bell."
                BartenderCharacter.ORANGE_BARRON -> "Tremendous morning, folks. Pass the greatest 3-step Sobriety Lock in history to turn this bell off, believe me."
                BartenderCharacter.DONUT_DAD -> "Rise and shine, buddy. Pass the 3-step Sobriety Lock and go grab a donut."
                BartenderCharacter.SLIM_LYRICIST -> "Alarm ringing, time to wake up sharp. Clear the 3-step Sobriety Lock to drop the bell."
                BartenderCharacter.EL_SKATER -> "Wake up, man. Nail the 3-step Sobriety Lock to kill the alarm."
                BartenderCharacter.B_MODE -> "Beep boop, good morning friend. Complete the 3 fun wake-up games to stop the bell."
                BartenderCharacter.J_CORE -> "Good morning, sir. Complete the 3-step cognitive verification sequence to disengage the alarm."
                else -> "Rise and shine, legend. Pass the 3-step Sobriety Lock to shut this bell up."
            }
        )
    }

    // Reaction step state
    var reactionArmed by remember { mutableStateOf(false) }
    var reactionGoMs by remember { mutableLongStateOf(0L) }
    var bestReactionMs by remember { mutableStateOf<Long?>(null) }

    // Balance / Steady Hold step state
    var steadyProgress by remember { mutableFloatStateOf(0f) }
    var manualHoldActive by remember { mutableStateOf(false) }

    // Shame countdown ticker
    LaunchedEffect(shameCooldownSec) {
        if (shameCooldownSec > 0) {
            delay(1_000L)
            shameCooldownSec -= 1
        }
    }

    // Arm reaction target when entering stage 2 (and not in shame cooldown)
    LaunchedEffect(stage, shameCooldownSec) {
        if (stage == SobrietyStage.REACTION_TAP && shameCooldownSec == 0) {
            reactionArmed = false
            reactionGoMs = 0L
            delay((1200L..2600L).random())
            reactionArmed = true
            reactionGoMs = System.currentTimeMillis()
        }
    }

    // Balance / Steady hold ticker when entering stage 3
    LaunchedEffect(stage, shameCooldownSec, isDeviceLevel, manualHoldActive) {
        if (stage == SobrietyStage.BALANCE_HOLD && shameCooldownSec == 0) {
            val stepMs = 100L
            val targetMs = (difficulty.holdSeconds * 1000f)
            while (steadyProgress < 1f) {
                delay(stepMs)
                val holdingGood = if (hasAccelerometer) (isDeviceLevel || manualHoldActive) else manualHoldActive
                if (holdingGood) {
                    steadyProgress = (steadyProgress + (stepMs / targetMs)).coerceAtMost(1f)
                } else {
                    steadyProgress = (steadyProgress - 0.05f).coerceAtLeast(0f)
                }
            }
            onAlarmCleared(shameFails, bestReactionMs)
        }
    }

    fun triggerFail(reason: String) {
        shameFails += 1
        val penalty = SobrietyEngine.computeShamePenalty(shameFails, character, shameModeEnabled)
        shameCooldownSec = penalty.cooldownSeconds
        bartenderBanner = "$reason ${penalty.roast}"
        if (stage == SobrietyStage.REVERSE_MATH) {
            puzzle = SobrietyEngine.generateReverseMath(difficulty)
            mathInput = ""
        }
        if (stage == SobrietyStage.REACTION_TAP) {
            reactionArmed = false
            reactionGoMs = 0L
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (shameCooldownSec > 0) Color(0xFF1A0608) else CharredOak)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(
                    id = if (shameCooldownSec > 0) R.drawable.badge_shame_stamp else R.drawable.badge_alarm_bell
                ),
                contentDescription = "Sobriety Alarm",
                modifier = Modifier.size(84.dp)
            )

            Text(
                text = if (shameCooldownSec > 0) "SHAME MODE LOCKOUT" else "LAST CALL WAKE-UP",
                color = if (shameCooldownSec > 0) CrimsonSeal else BrightBrass,
                fontSize = 23.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "STEP ${stage.ordinal + 1} OF 3 • ${difficulty.label.uppercase()} • SHAME FAILS: $shameFails",
                color = SmokeMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )

            CharacterSpeechBubble(
                character = character,
                message = bartenderBanner
            )

            if (shameCooldownSec > 0) {
                TavernLeatherCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${shameCooldownSec}s",
                            color = CrimsonSeal,
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Sit with that alarm and think about last night.",
                            color = BroadsheetCream,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                when (stage) {
                    SobrietyStage.REVERSE_MATH -> {
                        TavernLeatherCard {
                            Text(
                                text = "STEP 1: REVERSE MATH",
                                color = BrightBrass,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Solve the math, then type the digits BACKWARDS.\n(Example: 25 → type 52)",
                                color = SmokeMuted,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "${puzzle.expression} = ?",
                                color = WhiskeyAmber,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedTextField(
                                value = mathInput,
                                onValueChange = { mathInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Reversed Answer") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = BroadsheetCream,
                                    unfocusedTextColor = BroadsheetCream,
                                    focusedBorderColor = BrightBrass,
                                    unfocusedBorderColor = TarnishedBrass,
                                    focusedLabelColor = BrightBrass,
                                    unfocusedLabelColor = SmokeMuted
                                )
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            BrassButton(
                                text = "VERIFY REVERSE MATH",
                                onClick = {
                                    if (SobrietyEngine.isReverseMathCorrect(puzzle, mathInput)) {
                                        bartenderBanner = "Math checks out. Now let's test those hungover reflexes."
                                        stage = SobrietyStage.REACTION_TAP
                                    } else {
                                        triggerFail("Wrong reversed answer!")
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    SobrietyStage.REACTION_TAP -> {
                        TavernLeatherCard {
                            Text(
                                text = "STEP 2: REACTION CHECK",
                                color = BrightBrass,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Wait for the tap to glow WHISKEY AMBER, then smash it under ${difficulty.reactionLimitMs}ms.",
                                color = SmokeMuted,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (reactionArmed) WhiskeyAmber else Color(0xFF1F1612))
                                    .border(
                                        width = 3.dp,
                                        color = if (reactionArmed) BrightBrass else TarnishedBrass.copy(alpha = 0.4f),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        if (!reactionArmed) {
                                            triggerFail("Jumped the gun too early!")
                                        } else {
                                            val elapsed = System.currentTimeMillis() - reactionGoMs
                                            if (SobrietyEngine.isReactionPassing(elapsed, difficulty)) {
                                                bestReactionMs = elapsed
                                                bartenderBanner = "${elapsed}ms reflexes—not bad. Final check: steady your hands!"
                                                stage = SobrietyStage.BALANCE_HOLD
                                            } else {
                                                triggerFail("Too slow (${elapsed}ms vs ${difficulty.reactionLimitMs}ms limit)!")
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (reactionArmed) "TAP NOW!!" else "WAIT FOR AMBER...",
                                    color = if (reactionArmed) CharredOak else SmokeMuted,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.5.sp
                                )
                            }
                        }
                    }

                    SobrietyStage.BALANCE_HOLD -> {
                        TavernLeatherCard {
                            Text(
                                text = "STEP 3: STEADY-HAND BALANCE CHECK",
                                color = BrightBrass,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                                letterSpacing = 1.2.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (hasAccelerometer) {
                                    "Hold your phone flat and steady for ${difficulty.holdSeconds}s (or tap Steady Assist below)."
                                } else {
                                    "Tap Steady Hold below to complete your morning balance check."
                                },
                                color = SmokeMuted,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (manualHoldActive) "STEADY ASSIST ACTIVE..." else tiltReadout,
                                color = if (isDeviceLevel || manualHoldActive) BrightBrass else CrimsonSeal,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(
                                progress = { steadyProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(7.dp)),
                                color = WhiskeyAmber,
                                trackColor = Color(0xFF1A120D)
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            BrassButton(
                                text = if (manualHoldActive) "HOLDING STEADY..." else "STEADY ASSIST FALLBACK",
                                onClick = { manualHoldActive = true },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            EmergencyKillSwitch(onEmergencyStop = { onAlarmCleared(shameFails, bestReactionMs) })
        }
    }
}

@Composable
private fun EmergencyKillSwitch(onEmergencyStop: () -> Unit) {
    var taps by remember { mutableIntStateOf(0) }
    Text(
        text = if (taps == 0) "EMERGENCY BYPASS (TAP 3x)" else "EMERGENCY BYPASS (${3 - taps} MORE TAPS)",
        color = CrimsonSeal.copy(alpha = 0.85f),
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, CrimsonSeal.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .clickable {
                taps += 1
                if (taps >= 3) onEmergencyStop()
            }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    )
}
