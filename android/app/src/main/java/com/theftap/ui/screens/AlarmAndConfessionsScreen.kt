package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.R
import com.theftap.model.SobrietyDifficulty
import com.theftap.model.TavernUiState
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.InfoTipIcon
import com.theftap.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlarmAndConfessionsSection(
    state: TavernUiState,
    onToggleAlarmEnabled: (Boolean) -> Unit,
    onAdjustAlarmTime: (hourDelta: Int, minuteDelta: Int) -> Unit,
    onSetPresetAlarmTime: (hour: Int, minute: Int) -> Unit,
    onSelectDifficulty: (SobrietyDifficulty) -> Unit,
    onToggleShameMode: (Boolean) -> Unit,
    onToggleAutoOpenBar: (Boolean) -> Unit,
    onReturnToActiveAlarm: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onToggleRecordConfession: () -> Unit,
    onPlayOrStopConfession: (String) -> Unit,
    onDeleteConfession: (String) -> Unit,
    onBurnAllConfessions: () -> Unit
) {
    val alarm = state.alarmSettings

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Morning Wake-Up & Sobriety Lock Scheduler
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.badge_alarm_bell),
                        contentDescription = "Sobriety Alarm Bell",
                        modifier = Modifier.size(42.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "MORNING SOBRIETY ALARM",
                                color = BrightBrass,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            InfoTipIcon(
                                title = "Morning Sobriety Alarm",
                                message = "Rings right through Do Not Disturb at your set wake-up time. Set the time with the buttons below and flip the switch ON."
                            )
                        }
                        Text(
                            text = "DND Bypass • ${state.nextAlarmLabel}",
                            color = if (alarm.enabled) WhiskeyAmber else SmokeMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Switch(
                    checked = alarm.enabled,
                    onCheckedChange = onToggleAlarmEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CharredOak,
                        checkedTrackColor = WhiskeyAmber
                    )
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Big Brass Time Readout + +/- Steppers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xAA120C08))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StepChip("+1h") { onAdjustAlarmTime(1, 0) }
                    Spacer(modifier = Modifier.height(6.dp))
                    StepChip("-1h") { onAdjustAlarmTime(-1, 0) }
                }

                Text(
                    text = alarm.formattedTime(),
                    color = BrightBrass,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.5.sp
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StepChip("+5m") { onAdjustAlarmTime(0, 5) }
                    Spacer(modifier = Modifier.height(6.dp))
                    StepChip("-5m") { onAdjustAlarmTime(0, -5) }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Quick Morning Presets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(Triple("7:00 AM", 7, 0), Triple("8:00 AM", 8, 0), Triple("9:30 AM", 9, 30)).forEach { (lbl, h, m) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xAA1C120C))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable { onSetPresetAlarmTime(h, m) }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(lbl, color = BroadsheetCream, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!state.permissions.exactAlarmGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x885C161A))
                        .clickable { onOpenExactAlarmSettings() }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Exact Alarm permission needed for lock-screen wake-up",
                        color = BroadsheetCream,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text("ALLOW", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 11.sp)
                }
            }
        }

        // 2. Sobriety Lock & Shame Mode Config Card
        TavernLeatherCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.badge_sobriety_lock),
                    contentDescription = "Sobriety Lock",
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("WAKE-UP CHECK & SHAME MODE", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                        InfoTipIcon(
                            title = "3-Step Wake-Up Check",
                            message = "To turn off the alarm, pass 3 quick checks: Reverse Math (type the answer backwards), Reaction Tap, and Steady-Hand Balance. Wrong answers trigger Shame Mode cooldowns."
                        )
                    }
                    Text("3-step challenge to silence the bell", color = SmokeMuted, fontSize = 11.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Difficulty Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SobrietyDifficulty.entries.forEach { diff ->
                    val selected = diff == alarm.difficulty
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) BrightBrass else Color(0xAA120C08))
                            .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                            .clickable { onSelectDifficulty(diff) }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = diff.label.uppercase(),
                            color = if (selected) CharredOak else BroadsheetCream,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(id = R.drawable.badge_shame_stamp),
                        contentDescription = "Shame Mode",
                        modifier = Modifier.size(30.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text("Shame Mode Penalties", color = BroadsheetCream, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text("Escalating lockouts & roasts if you fail a check", color = SmokeMuted, fontSize = 11.sp)
                    }
                }
                Switch(
                    checked = alarm.shameModeEnabled,
                    onCheckedChange = onToggleShameMode,
                    colors = SwitchDefaults.colors(checkedThumbColor = CharredOak, checkedTrackColor = CrimsonSeal)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("End Last Call When You Pass", color = BroadsheetCream, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text("Automatically reopen the bar after passing the check", color = SmokeMuted, fontSize = 11.sp)
                }
                Switch(
                    checked = alarm.autoOpenBarOnPass,
                    onCheckedChange = onToggleAutoOpenBar,
                    colors = SwitchDefaults.colors(checkedThumbColor = CharredOak, checkedTrackColor = WhiskeyAmber)
                )
            }

            if (state.isAlarmRinging) {
                Spacer(modifier = Modifier.height(12.dp))
                BrassButton(
                    text = "RETURN TO ACTIVE ALARM",
                    onClick = onReturnToActiveAlarm,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 3. Barstool Confessions (100% Local Bedtime Voice Memos)
        TavernLeatherCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.badge_barstool_mic),
                        contentDescription = "Barstool Confessions",
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("BARSTOOL CONFESSIONS", color = BrightBrass, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            InfoTipIcon(
                                title = "Barstool Confessions",
                                message = "Record private bedtime voice notes to tomorrow-you. Audio stays strictly on your phone until you delete it or tap Burn All."
                            )
                        }
                        Text("Private bedtime voice memos", color = SmokeMuted, fontSize = 11.sp)
                    }
                }
                if (state.confessions.isNotEmpty()) {
                    Text(
                        text = "BURN ALL",
                        color = BroadsheetCream,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CrimsonSeal)
                            .clickable { onBurnAllConfessions() }
                            .padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Center 3D Hardware Record Button
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Image(
                    painter = painterResource(
                        id = if (state.isRecordingConfession) R.drawable.btn_record_live else R.drawable.btn_record_idle
                    ),
                    contentDescription = if (state.isRecordingConfession) "Stop Recording" else "Record Confession",
                    modifier = Modifier
                        .size(84.dp)
                        .clickable { onToggleRecordConfession() }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (state.isRecordingConfession) {
                        "RECORDING CONFESSION • ${formatSeconds(state.recordingElapsedSec)} (TAP TO STOP)"
                    } else {
                        "TAP TO SPILL YOUR GUTS BEFORE BED"
                    },
                    color = if (state.isRecordingConfession) CrimsonSeal else BrightBrass,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )
                state.confessionStatusMessage?.let { msg ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(msg, color = SmokeMuted, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (state.confessions.isEmpty()) {
                Text(
                    text = "No bedtime voice memos yet. Tap the microphone above to record one.",
                    color = SmokeMuted,
                    fontSize = 12.sp
                )
            } else {
                state.confessions.forEach { clip ->
                    val isPlaying = state.playingConfessionId == clip.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xAA120C08))
                            .border(
                                1.dp,
                                if (isPlaying) WhiskeyAmber else TarnishedBrass.copy(alpha = 0.35f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Confession • ${formatClipTime(clip.createdAtMs)}",
                                color = BrightBrass,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Length: ${formatSeconds(clip.durationSec)} • Saved on device",
                                color = SmokeMuted,
                                fontSize = 11.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (isPlaying) "STOP" else "PLAY",
                                color = CharredOak,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isPlaying) WhiskeyAmber else BrightBrass)
                                    .clickable { onPlayOrStopConfession(clip.id) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                            Text(
                                text = "✕",
                                color = BroadsheetCream,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CrimsonSeal)
                                    .clickable { onDeleteConfession(clip.id) }
                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepChip(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = CharredOak,
        fontSize = 11.sp,
        fontWeight = FontWeight.Black,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(TarnishedBrass)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

private fun formatSeconds(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return "%02d:%02d".format(m, s)
}

private fun formatClipTime(epochMs: Long): String {
    return runCatching {
        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(epochMs))
    }.getOrDefault("Last Night")
}
