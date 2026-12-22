package com.regionalfoodscanner.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EmeraldPrimaryLight = Color(0xFF1B6B4F)
val EmeraldOnPrimaryLight = Color(0xFFFFFFFF)
val EmeraldContainerLight = Color(0xFFA7F2CF)
val EmeraldOnContainerLight = Color(0xFF002114)

val TurmericAmberLight = Color(0xFF9C5B00)
val TurmericContainerLight = Color(0xFFFFE0B2)
val TurmericOnContainerLight = Color(0xFF331B00)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimaryLight,
    onPrimary = EmeraldOnPrimaryLight,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = EmeraldOnContainerLight,
    secondary = Color(0xFF4C6358),
    secondaryContainer = Color(0xFFCEE9DA),
    onSecondaryContainer = Color(0xFF092017),
    tertiary = TurmericAmberLight,
    tertiaryContainer = TurmericContainerLight,
    onTertiaryContainer = TurmericOnContainerLight,
    background = Color(0xFFF6FAF6),
    surface = Color(0xFFF6FAF6),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFE5ECE7),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF6BD9AA),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF005136),
    onPrimaryContainer = Color(0xFFA7F2CF),
    secondary = Color(0xFFB3CCC0),
    secondaryContainer = Color(0xFF354B41),
    onSecondaryContainer = Color(0xFFCEE9DA),
    tertiary = Color(0xFFFFB95C),
    tertiaryContainer = Color(0xFF5D3400),
    onTertiaryContainer = Color(0xFFFFDDB5),
    background = Color(0xFF0F1512),
    surface = Color(0xFF0F1512),
    surfaceContainerLow = Color(0xFF171E1B),
    surfaceContainerHigh = Color(0xFF232C28),
)

@Composable
fun RegionalFoodScannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        content = content,
    )
}
