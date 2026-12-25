package com.theftap

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import com.theftap.data.BlackoutStore
import com.theftap.engine.ChaosScorer
import com.theftap.engine.DailyBroadsheetEngine
import com.theftap.model.BartenderCharacter
import com.theftap.ui.screens.CaughtRedHandedOverlay
import com.theftap.ui.theme.TheFTapTheme

/**
 * Automatic 5-second pure #000000 Anti-Karen flash triggered on screenshot/capture detection.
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
                val callout = remember(initialCharacter, attemptNumber) {
                    DailyBroadsheetEngine.antiKarenCallout(initialCharacter, attemptNumber)
                }
                CaughtRedHandedOverlay(
                    character = initialCharacter,
                    attemptNumber = attemptNumber,
                    calloutText = callout,
                    durationMs = 5_000L,
                    onDismiss = { finish() }
                )
            }
        }
    }
}
