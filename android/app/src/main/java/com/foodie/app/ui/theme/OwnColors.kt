package com.foodie.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * Foodie's own orange palette. It is one of the accents in Settings, for when the wallpaper colors are off.
 */

internal val OwnLightColors = lightColorScheme(
    primary = Color(0xFFB83B08), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBCB), onPrimaryContainer = Color(0xFF380D00),
    secondary = Color(0xFF77574A), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDBCB), onSecondaryContainer = Color(0xFF2C160C),
    tertiary = Color(0xFF685F30), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF1E3A8), onTertiaryContainer = Color(0xFF211B00),
    background = Color(0xFFFFFBFF), surface = Color(0xFFFFFBFF),
    surfaceContainerLow = Color(0xFFFFF1EC), surfaceContainer = Color(0xFFFCEAE4),
    surfaceContainerHigh = Color(0xFFF7E4DE), surfaceContainerHighest = Color(0xFFF1DFD9),
)

internal val OwnDarkColors = darkColorScheme(
    primary = Color(0xFFFFB59A), onPrimary = Color(0xFF5C1900),
    primaryContainer = Color(0xFF842400), onPrimaryContainer = Color(0xFFFFDBCB),
    secondary = Color(0xFFE7BEAE), onSecondary = Color(0xFF442A1F),
    secondaryContainer = Color(0xFF5C4034), onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFD4C78E), onTertiary = Color(0xFF383006),
    tertiaryContainer = Color(0xFF4F471B), onTertiaryContainer = Color(0xFFF1E3A8),
    background = Color(0xFF201A18), surface = Color(0xFF201A18),
    surfaceContainerLow = Color(0xFF251E1B), surfaceContainer = Color(0xFF29221F),
    surfaceContainerHigh = Color(0xFF342C29), surfaceContainerHighest = Color(0xFF3F3734),
)
