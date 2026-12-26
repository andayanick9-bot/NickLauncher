package com.movtery.zalithlauncher.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.LauncherSettings

/** Dark glass palette with an emerald accent. */
val nickGlassScheme = darkColorScheme(
    primary = Color(0xFF6EE7B7),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFFA7D7C5),
    onSecondary = Color(0xFF0A3527),
    secondaryContainer = Color(0xFF1E4A3B),
    onSecondaryContainer = Color(0xFFD5F5E6),
    tertiary = Color(0xFFB9A4FF),
    onTertiary = Color(0xFF24135E),
    background = Color(0xFF0D121A),
    onBackground = Color(0xFFEAF0F6),
    surface = Color(0xFF111720),
    onSurface = Color(0xFFEAF0F6),
    surfaceVariant = Color(0xFF232C38),
    onSurfaceVariant = Color(0xFFBCC6D2),
    surfaceDim = Color(0xFF0D121A),
    surfaceBright = Color(0xFF1D2632),
    surfaceContainerLowest = Color(0xFF090D13),
    surfaceContainerLow = Color(0xFF111720),
    surfaceContainer = Color(0xFF141B25),
    surfaceContainerHigh = Color(0xFF1B2330),
    surfaceContainerHighest = Color(0xFF242E3C),
    outline = Color(0xFF5B6777),
    outlineVariant = Color(0xFF2E3846),
)

@Composable
fun isNickGlass(): Boolean = LauncherSettings.launcherColorTheme.state == ColorThemeType.NICK_GLASS

/** Thin light edge that makes a translucent panel read as glass. No blur, so it costs almost nothing. */
@Composable
fun nickGlassBorder(): BorderStroke? =
    if (isNickGlass()) BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)) else null
