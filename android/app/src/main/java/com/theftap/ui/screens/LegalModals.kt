package com.theftap.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.theftap.BuildConfig
import com.theftap.R
import com.theftap.engine.LegalDocuments
import com.theftap.engine.LegalTab
import com.theftap.ui.components.BrassButton
import com.theftap.ui.components.CoverBadge
import com.theftap.ui.theme.*

/**
 * Full-screen first-launch House Rules & Legal acceptance gate, OR reusable anytime viewer
 * when opened from the Bar footer. Clear, plain-language layout with dark tavern styling.
 */
@Composable
fun LegalDocumentScreen(
    isFirstLaunchGate: Boolean,
    initialTab: LegalTab = LegalTab.TERMS,
    onAccept: () -> Unit,
    onClose: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF5120C08))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_the_f_tap),
                        contentDescription = "f-TAP",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, TarnishedBrass, RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = if (isFirstLaunchGate) "HOUSE RULES & LEGAL" else "TERMS & PRIVACY",
                            color = BrightBrass,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) • Updated ${LegalDocuments.LAST_UPDATED}",
                            color = SmokeMuted,
                            fontSize = 10.sp
                        )
                    }
                }
                CoverBadge(size = 38.dp)
            }

            // Tab switcher: Terms of Service / Privacy Policy
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xCC1C120C))
                    .border(1.dp, TarnishedBrass.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LegalTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) BrightBrass else Color.Transparent)
                            .clickable { activeTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label.uppercase(),
                            color = if (selected) CharredOak else BroadsheetCream,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp
                        )
                    }
                }
            }

            // Scrollable Legal Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Plain-English Summary Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF1F140E))
                        .border(1.dp, WhiskeyAmber.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "THE SHORT VERSION",
                        color = WhiskeyAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp
                    )
                    LegalDocuments.quickSummaryBullets.forEach { bullet ->
                        Text(
                            text = "• $bullet",
                            color = BroadsheetCream,
                            fontSize = 12.sp,
                            lineHeight = 17.sp
                        )
                    }
                }

                // Detailed Sections
                val sections = when (activeTab) {
                    LegalTab.TERMS -> LegalDocuments.termsSections
                    LegalTab.PRIVACY -> LegalDocuments.privacySections
                }

                sections.forEach { sec ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xDD1A110C))
                            .border(1.dp, TarnishedBrass.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = sec.heading,
                            color = BrightBrass,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = sec.body,
                            color = BroadsheetCream,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }

                // App & Update Readiness Footer Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xAA160F0B))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "APP & UPDATE INFO",
                        color = SmokeMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Package ID: ${BuildConfig.APPLICATION_ID} • Version ${BuildConfig.VERSION_NAME} (Code ${BuildConfig.VERSION_CODE})",
                        color = BroadsheetCream,
                        fontSize = 11.sp
                    )
                    Text(
                        text = "Signed release APKs update right over previous versions without losing your local settings.",
                        color = SmokeMuted,
                        fontSize = 11.sp
                    )
                }
            }

            // Bottom Action Button
            if (isFirstLaunchGate) {
                BrassButton(
                    text = "I'M 18+ & AGREE TO HOUSE RULES",
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                BrassButton(
                    text = "BACK TO THE BAR",
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
