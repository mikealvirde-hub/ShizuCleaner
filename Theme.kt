package com.shizucleaner.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val BgDark = Color(0xFF0A0A12)
val CardDark = Color(0xFF141424)
val CardBorder = Color(0xFF282442)
val NeonPurple = Color(0xFF9D4EDD)
val NeonPurpleDeep = Color(0xFF5A189A)
val NeonCyan = Color(0xFF00F5D4)
val DangerRed = Color(0xFFFF4D6D)
val TextPrimary = Color(0xFFF4F4F8)
val TextSecondary = Color(0xFFA0A0B8)

private val ShizuDarkScheme = darkColorScheme(
    primary = NeonPurple,
    secondary = NeonCyan,
    background = BgDark,
    surface = CardDark,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    error = DangerRed
)

@Composable
fun ShizuCleanerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ShizuDarkScheme,
        content = content
    )
}
