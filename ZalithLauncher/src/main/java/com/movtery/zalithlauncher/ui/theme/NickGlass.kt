package com.movtery.zalithlauncher.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.movtery.zalithlauncher.setting.LauncherSettings

/** Dark glass palette with a sky blue accent. */
val nickGlassScheme = darkColorScheme(
    primary = Color(0xFF7DD3FC),
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF0C4A6E),
    onPrimaryContainer = Color(0xFFD6F0FF),
    secondary = Color(0xFFA9CCE3),
    onSecondary = Color(0xFF0B3348),
    secondaryContainer = Color(0xFF1D4560),
    onSecondaryContainer = Color(0xFFD3EBFA),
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
