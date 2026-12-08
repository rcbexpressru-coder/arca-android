package com.arca.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Canvas = Color(0xFFE8E9ED)
val Ink = Color(0xFF161113)
val Ink2 = Color(0xFF4B4548)
val Rule = Color(0xFFBDBEC9)
val Accent = Color(0xFF264FC5)
val TypeDocs = Color(0xFFC98A1B)
val TypeMedia = Color(0xFF2E8A86)
val TypeArchive = Color(0xFFB9513B)
val TypeAudio = Color(0xFF86968B)

val CanvasDark = Color(0xFF121214)
val InkDark = Color(0xFFE8E9ED)
val Ink2Dark = Color(0xFFA6A3A8)
val RuleDark = Color(0xFF2C2C33)
val AccentDark = Color(0xFF6F8EF0)
val White = Color(0xFFFFFFFF)

val ArcaType = Typography(
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp, letterSpacing = 0.5.sp)
)

private val LightColors = lightColorScheme(
    primary = Accent, onPrimary = White,
    background = Canvas, onBackground = Ink,
    surface = Canvas, onSurface = Ink,
    surfaceVariant = Rule, onSurfaceVariant = Ink2,
    outline = Rule
)

private val DarkColors = darkColorScheme(
    primary = AccentDark, onPrimary = Ink,
    background = CanvasDark, onBackground = InkDark,
    surface = CanvasDark, onSurface = InkDark,
    surfaceVariant = RuleDark, onSurfaceVariant = Ink2Dark,
    outline = RuleDark
)

@Composable
fun ArcaTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = ArcaType,
        content = content
    )
}
