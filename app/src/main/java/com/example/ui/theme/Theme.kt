package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class UbtPalette(
    val bg: Color,
    val card: Color,
    val ink: Color,
    val line: Color,
    val blue: Color,
    val onBlue: Color,
    val ok: Color,
    val no: Color,
    val isDark: Boolean
)

val LightUbtPalette = UbtPalette(
    bg = LightBg,
    card = LightCard,
    ink = LightInk,
    line = LightLine,
    blue = LightBlue,
    onBlue = LightOn,
    ok = LightOk,
    no = LightNo,
    isDark = false
)

val DarkUbtPalette = UbtPalette(
    bg = DarkBg,
    card = DarkCard,
    ink = DarkInk,
    line = DarkLine,
    blue = DarkBlue,
    onBlue = DarkOn,
    ok = DarkOk,
    no = DarkNo,
    isDark = true
)

val LocalUbtPalette = staticCompositionLocalOf { LightUbtPalette }

private val LightColorScheme = lightColorScheme(
    primary = LightBlue,
    onPrimary = LightOn,
    background = LightBg,
    onBackground = LightInk,
    surface = LightCard,
    onSurface = LightInk,
    outline = LightLine,
    error = LightNo,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkBlue,
    onPrimary = DarkOn,
    background = DarkBg,
    onBackground = DarkInk,
    surface = DarkCard,
    onSurface = DarkInk,
    outline = DarkLine,
    error = DarkNo,
    onError = DarkOn
)

@Composable
fun EpsUbtTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkUbtPalette else LightUbtPalette
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalUbtPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = EpsTypography,
            content = content
        )
    }
}
