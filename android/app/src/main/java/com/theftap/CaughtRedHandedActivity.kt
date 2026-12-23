package com.theftap

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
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
import com.theftap.data.BlackoutStore
import com.theftap.engine.ChaosScorer
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.model.BartenderCharacter
import com.theftap.engine.StageReactionType
import com.theftap.ui.components.AnimatedBartenderStage
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CharacterSpeechBubble
import com.theftap.ui.components.CoverBadge
import com.theftap.ui.components.avatarResFor
import com.theftap.ui.theme.*

/**
 * PHASE 5: STANDALONE CAUGHT RED-HANDED ANTI-KAREN ACTIVITY
 * - Enforces FLAG_SECURE + excludeFromRecents="true"
 * - Pure #000000 black background (screenshots & recordings capture black void)
 * - Displays The Cover badge, crossed-out camera medallion, RAM attempt counter,
 *   rotating character anti-Karen speech bubble, and "Fair enough, my bad" dismiss button.
 */
class CaughtRedHandedActivity : ComponentActivity() {

    companion object {
        private const val EXTRA_CHARACTER_ID = "extra_character_id"
        private const val EXTRA_ATTEMPT_COUNT = "extra_attempt_count"

        fun createIntent(
            context: Context,
            character: BartenderCharacter,
            attemptNumber: Int
        ): Intent = Intent(context, CaughtRedHandedActivity::class.java).apply {
            putExtra(EXTRA_CHARACTER_ID, character.id)
            putExtra(EXTRA_ATTEMPT_COUNT, attemptNumber)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // HARD PRIVACY LOCK: Pure black screen on screenshots, recordings, & recent apps peek
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        BlackoutStore.init(applicationContext)
        val initialCharId = intent.getStringExtra(EXTRA_CHARACTER_ID)
        val initialCharacter = BartenderCharacter.entries.firstOrNull { it.id == initialCharId }
            ?: BlackoutStore.config.value.character
        val attemptNumber = intent.getIntExtra(
            EXTRA_ATTEMPT_COUNT,
            ChaosScorer.snapshot.value.screenshotTrapCount.coerceAtLeast(1)
        )

        setContent {
            TheFTapTheme {
                var activeChar by remember { mutableStateOf(initialCharacter) }
                var trapAnimNonce by remember { mutableIntStateOf(1) }
                val callout = remember(activeChar, attemptNumber) {
                    DailyBroadsheetEngine.antiKarenCallout(activeChar, attemptNumber)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CoverBadge(size = 76.dp)
                            Image(
                                painter = painterResource(id = R.drawable.badge_anti_karen_eye),
                                contentDescription = "No Screenshots Allowed",
                                modifier = Modifier.size(76.dp)
                            )
                        }

                        Text(
                            text = "CAUGHT RED-HANDED",
                            color = CrimsonSeal,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 2.4.sp,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "FLAG_SECURE ACTIVE • ATTEMPT #$attemptNumber LOGGED IN RAM • ZERO EVIDENCE",
                            color = SmokeMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF140A0A))
                                .border(1.dp, CrimsonSeal.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )

                        AnimatedBartenderStage(
                            character = activeChar,
                            spokenText = callout,
                            reactionNonce = trapAnimNonce,
                            reactionType = StageReactionType.SNITCH_TRAP,
                            stageHeight = 205.dp,
                            showBarLedge = false,
                            onTapBartender = { trapAnimNonce += 1 }
                        )

                        CharacterSpeechBubble(
                            character = activeChar,
                            message = callout
                        )

                        // Quick switcher to hear how each bartender roasts a snitch
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BartenderCharacter.entries.forEach { c ->
                                val selected = c == activeChar
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) Color(0x44C89B4B) else Color.Transparent)
                                        .border(
                                            1.dp,
                                            if (selected) BrightBrass else Color(0x33FFFFFF),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { activeChar = c; trapAnimNonce += 1 }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = avatarResFor(c)),
                                        contentDescription = c.displayName,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = c.shortLabel,
                                        color = if (selected) BrightBrass else SmokeMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        BrassButton(
                            text = "Fair enough, my bad",
                            onClick = { finish() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
