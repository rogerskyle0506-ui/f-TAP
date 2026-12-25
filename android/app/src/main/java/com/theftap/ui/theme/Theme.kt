package com.theftap.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val CharredOak = Color(0xFF120C08)
val WornLeather = Color(0xFF21150F)
val LeatherSurface = Color(0xFF2C1C14)
val TarnishedBrass = Color(0xFFC89B4B)
val BrightBrass = Color(0xFFE8C67A)
val WhiskeyAmber = Color(0xFFDA7C22)
val CrimsonSeal = Color(0xFFA62A2A)
val BroadsheetCream = Color(0xFFECE0C8)
val SmokeMuted = Color(0xFFB5A48B)

private val TavernColorScheme = darkColorScheme(
    primary = TarnishedBrass,
    onPrimary = CharredOak,
    secondary = WhiskeyAmber,
    onSecondary = CharredOak,
    background = CharredOak,
    onBackground = BroadsheetCream,
    surface = WornLeather,
    onSurface = BroadsheetCream,
    surfaceVariant = LeatherSurface,
    onSurfaceVariant = SmokeMuted,
    error = CrimsonSeal
)

@Composable
fun TheFTapTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TavernColorScheme,
        content = content
    )
}
