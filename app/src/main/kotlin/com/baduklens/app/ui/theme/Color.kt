package com.baduklens.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// The brand colours (see branding/README.md): jade for actions, wood for the board, vermilion for warnings.
internal val Jade = Color(0xFF0FA78A)
internal val JadeDeep = Color(0xFF087A65)
internal val JadeLight = Color(0xFF4FDDC0)
internal val Vermilion = Color(0xFFD9512C)
internal val Amber = Color(0xFFE0A526)
internal val PaperLight = Color(0xFFFBF8F2)
internal val InkDark = Color(0xFF101615)

/** Colours of the light theme. Each "on..." colour is the text colour on top of its partner. */
internal val LightColors = lightColorScheme(
    primary = JadeDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFBDF3E6),
    onPrimaryContainer = Color(0xFF00201A),
    secondary = Color(0xFF7A5A2A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6E3BF),
    onSecondaryContainer = Color(0xFF2B1D05),
    tertiary = Color(0xFFB8401F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBD0),
    onTertiaryContainer = Color(0xFF3B0A00),
    background = PaperLight,
    onBackground = Color(0xFF14201F),
    surface = PaperLight,
    onSurface = Color(0xFF14201F),
    surfaceVariant = Color(0xFFE7E2D8),
    onSurfaceVariant = Color(0xFF4A4A42),
    outline = Color(0xFF7C7A70),
    outlineVariant = Color(0xFFCFCABD),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = Color(0xFFF1ECE3),
    surfaceContainerHigh = Color(0xFFEBE6DC),
    surfaceContainerHighest = Color(0xFFE5E0D6),
)

/** Colours of the dark theme. */
internal val DarkColors = darkColorScheme(
    primary = JadeLight,
    onPrimary = Color(0xFF00382E),
    primaryContainer = Color(0xFF005143),
    onPrimaryContainer = Color(0xFF7BEFD6),
    secondary = Color(0xFFE4C28A),
    onSecondary = Color(0xFF412D05),
    secondaryContainer = Color(0xFF5A4318),
    onSecondaryContainer = Color(0xFFFFDEA6),
    tertiary = Color(0xFFFFB59E),
    onTertiary = Color(0xFF5F1600),
    tertiaryContainer = Color(0xFF862200),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = InkDark,
    onBackground = Color(0xFFE2E3DF),
    surface = InkDark,
    onSurface = Color(0xFFE2E3DF),
    surfaceVariant = Color(0xFF3F4946),
    onSurfaceVariant = Color(0xFFBEC9C5),
    outline = Color(0xFF899390),
    outlineVariant = Color(0xFF3F4946),
    surfaceContainerLowest = Color(0xFF0B100F),
    surfaceContainerLow = Color(0xFF171D1C),
    surfaceContainer = Color(0xFF1B2120),
    surfaceContainerHigh = Color(0xFF252B2A),
    surfaceContainerHighest = Color(0xFF303635),
)
