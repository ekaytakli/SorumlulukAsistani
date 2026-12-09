package com.sorumlulukasistani.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF185ABD),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E6FF),
    onPrimaryContainer = Color(0xFF001B42),
    secondary = Color(0xFF416376),
    tertiary = Color(0xFF65538D),
    background = Color(0xFFF8F9FF),
    surface = Color(0xFFF8F9FF)
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFA9C7FF),
    onPrimary = Color(0xFF002E68),
    primaryContainer = Color(0xFF004494),
    onPrimaryContainer = Color(0xFFD8E6FF),
    secondary = Color(0xFFA9CCDF),
    tertiary = Color(0xFFCFBCF8),
    background = Color(0xFF10131A),
    surface = Color(0xFF10131A)
)

@Composable
fun SorumlulukAsistaniTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}
