package com.movtery.zalithlauncher.ui.theme.nick

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.setting.LauncherSettings
import com.movtery.zalithlauncher.ui.theme.ColorThemeType
import com.movtery.zalithlauncher.ui.theme.festivals.FestivalEffectType
import com.movtery.zalithlauncher.ui.theme.nickGlassScheme
import java.time.LocalDate
import java.time.MonthDay

/**
 * A complete launcher look. To add one, add an entry here and a background drawable.
 * [season] is the default date range for automatic mode, "MM-DD:MM-DD".
 */
enum class NickTheme(
    val title: String,
    val emoji: String,
    val tagline: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val tint: Color,
    val background: Int,
    /** How strongly pages are darkened over the background. */
    val dim: Float,
    val effect: FestivalEffectType?,
    val season: String?
) {
    DEFAULT(
        "Premium", "\u26CF\uFE0F", "Your world is waiting.",
        Color(0xFF6EE7B7), Color(0xFFA7D7C5), Color(0xFFB9A4FF), Color(0xFF0D1F1C),
        R.drawable.nick_bg_default, 0.2f, null, null
    ),
    CHRISTMAS(
        "Christmas", "\uD83C\uDF84", "Merry crafting.",
        Color(0xFFFF6B6B), Color(0xFF6FD08C), Color(0xFFFFD166), Color(0xFF14233F),
        R.drawable.nick_bg_christmas, 0.25f, FestivalEffectType.SNOW, "12-01:12-30"
    ),
    HALLOWEEN(
        "Halloween", "\uD83C\uDF83", "Something is lurking.",
        Color(0xFFFF9F43), Color(0xFFC084FC), Color(0xFFA3E635), Color(0xFF241038),
        R.drawable.nick_bg_halloween, 0.2f, FestivalEffectType.BAT_SWARM, "10-01:11-01"
    ),
    NEW_YEAR(
        "New Year", "\uD83C\uDF86", "A new world, a new year.",
        Color(0xFFFFD166), Color(0xFFD5DEEF), Color(0xFFFFAB5E), Color(0xFF141A38),
        R.drawable.nick_bg_new_year, 0.15f, FestivalEffectType.FIREWORKS, "12-31:01-02"
    ),
    VALENTINE(
        "Valentine", "\uD83D\uDC97", "Build something you love.",
        Color(0xFFFF8FAB), Color(0xFFFF6B81), Color(0xFFFFC2D1), Color(0xFF3A142E),
        R.drawable.nick_bg_valentine, 0.35f, FestivalEffectType.HEARTS, "02-01:02-29"
    ),
    SUMMER(
        "Summer", "\uD83C\uDF34", "Sun, sand and blocks.",
        Color(0xFF4FD1E0), Color(0xFFFFC857), Color(0xFFFF8A65), Color(0xFF0F2F45),
        R.drawable.nick_bg_summer, 0.4f, FestivalEffectType.FIREFLIES, "04-01:05-31"
    ),
    SPRING(
        "Spring", "\uD83C\uDF38", "Everything is blooming.",
        Color(0xFFF7A8C4), Color(0xFFA8E6A1), Color(0xFFB5D8FF), Color(0xFF2B2436),
        R.drawable.nick_bg_spring, 0.45f, FestivalEffectType.PETALS, "03-01:03-31"
    ),
    EASTER(
        "Easter", "\uD83E\uDD5A", "Hunt for something new.",
        Color(0xFFC8B6FF), Color(0xFFB8E0C2), Color(0xFFFFE29A), Color(0xFF262545),
        R.drawable.nick_bg_easter, 0.45f, FestivalEffectType.PETALS, null
    )
}

/** A look the user saved: a base theme plus their own adjustments. */
data class SavedTheme(
    val name: String,
    val base: NickTheme,
    val accent: Int,
    val opacity: Int,
    val blur: Int,
    val effects: Boolean
)

object NickThemes {
    /** The theme on screen: the seasonal one in automatic mode, otherwise the chosen one. */
    val active: NickTheme
        @Composable get() {
            val chosen = byName(LauncherSettings.nickTheme.state)
            //read so that editing a date range redraws the theme
            LauncherSettings.nickSeasonRanges.state
            if (!LauncherSettings.nickAutoSeason.state) return chosen
            return seasonal(LocalDate.now()) ?: chosen
        }

    private fun byName(name: String) = NickTheme.entries.firstOrNull { it.name == name } ?: NickTheme.DEFAULT

    private fun customRanges(): Map<String, String> =
        LauncherSettings.nickSeasonRanges.getValue().split(';')
            .filter { '=' in it }
            .associate { it.substringBefore('=') to it.substringAfter('=') }

    /** The range in use for [theme], "MM-DD:MM-DD", or empty when it follows its default rule. */
    fun range(theme: NickTheme): String = customRanges()[theme.name] ?: theme.season.orEmpty()

    fun saveRange(theme: NickTheme, value: String) {
        val ranges = customRanges().toMutableMap()
        if (parse(value) == null) ranges.remove(theme.name) else ranges[theme.name] = value
        LauncherSettings.nickSeasonRanges.save(ranges.entries.joinToString(";") { "${it.key}=${it.value}" })
    }

    fun parse(value: String): Pair<MonthDay, MonthDay>? = runCatching {
        val (from, to) = value.split(':')
        MonthDay.parse("--${from.trim()}") to MonthDay.parse("--${to.trim()}")
    }.getOrNull()

    fun seasonal(date: LocalDate): NickTheme? {
        val today = MonthDay.from(date)
        fun matches(theme: NickTheme): Boolean {
            val range = parse(range(theme))
            if (range == null) {
                //Easter moves every year: the week before it until the day after
                if (theme != NickTheme.EASTER) return false
                val easter = easterSunday(date.year)
                return !date.isBefore(easter.minusDays(7)) && !date.isAfter(easter.plusDays(1))
            }
            val (from, to) = range
            return if (from <= to) today >= from && today <= to else today >= from || today <= to
        }
        //short holidays win over the long seasons they fall in
        return listOf(
            NickTheme.NEW_YEAR, NickTheme.EASTER, NickTheme.CHRISTMAS, NickTheme.HALLOWEEN,
            NickTheme.VALENTINE, NickTheme.SPRING, NickTheme.SUMMER
        ).firstOrNull(::matches)
    }

    private fun easterSunday(year: Int): LocalDate {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
        val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val n = h + l - 7 * m + 114
        return LocalDate.of(year, n / 31, n % 31 + 1)
    }

    /** Choosing a theme by hand turns automatic mode off, so the choice stays. */
    fun apply(theme: NickTheme) {
        LauncherSettings.nickTheme.save(theme.name)
        LauncherSettings.nickAutoSeason.save(false)
        LauncherSettings.nickAccent.save(0)
        LauncherSettings.launcherColorTheme.save(ColorThemeType.NICK_GLASS)
    }

    @Composable
    fun saved(): List<SavedTheme> = read(LauncherSettings.nickSavedThemes.state)

    private fun stored() = read(LauncherSettings.nickSavedThemes.getValue())

    private fun read(text: String): List<SavedTheme> = text.lines().mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size != 6) return@mapNotNull null
        SavedTheme(
            parts[0], byName(parts[1]), parts[2].toIntOrNull() ?: 0,
            parts[3].toIntOrNull() ?: 68, parts[4].toIntOrNull() ?: 0, parts[5].toBoolean()
        )
    }

    private fun store(themes: List<SavedTheme>) {
        LauncherSettings.nickSavedThemes.save(
            themes.joinToString("\n") {
                "${it.name}\t${it.base.name}\t${it.accent}\t${it.opacity}\t${it.blur}\t${it.effects}"
            }
        )
    }

    fun saveCurrent(name: String, base: NickTheme) {
        val clean = name.replace('\t', ' ').replace('\n', ' ').trim()
        if (clean.isEmpty()) return
        val theme = SavedTheme(
            clean, base, LauncherSettings.nickAccent.getValue(),
            LauncherSettings.launcherBackgroundOpacity.getValue(),
            LauncherSettings.backgroundBlur.getValue(),
            LauncherSettings.launcherFestivalEffects.getValue()
        )
        store(stored().filter { it.name != clean } + theme)
    }

    fun applySaved(theme: SavedTheme) {
        apply(theme.base)
        LauncherSettings.nickAccent.save(theme.accent)
        LauncherSettings.launcherBackgroundOpacity.save(theme.opacity)
        LauncherSettings.backgroundBlur.save(theme.blur)
        LauncherSettings.launcherFestivalEffects.save(theme.effects)
    }

    fun delete(theme: SavedTheme) = store(stored().filter { it.name != theme.name })
}

/** The dark glass palette recoloured for [theme]. An [accent] of 0 keeps the theme's own. */
fun nickScheme(theme: NickTheme, accent: Int): ColorScheme {
    val primary = if (accent != 0) Color(accent) else theme.primary
    val base = nickGlassScheme
    fun tinted(color: Color) = lerp(color, theme.tint, 0.55f)
    return base.copy(
        primary = primary,
        onPrimary = lerp(primary, Color.Black, 0.82f),
        primaryContainer = lerp(primary, Color.Black, 0.55f),
        onPrimaryContainer = lerp(primary, Color.White, 0.8f),
        secondary = theme.secondary,
        onSecondary = lerp(theme.secondary, Color.Black, 0.8f),
        secondaryContainer = lerp(theme.secondary, Color.Black, 0.65f),
        onSecondaryContainer = lerp(theme.secondary, Color.White, 0.8f),
        tertiary = theme.tertiary,
        background = tinted(base.background),
        surface = tinted(base.surface),
        surfaceVariant = tinted(base.surfaceVariant),
        surfaceDim = tinted(base.surfaceDim),
        surfaceBright = tinted(base.surfaceBright),
        surfaceContainerLowest = tinted(base.surfaceContainerLowest),
        surfaceContainerLow = tinted(base.surfaceContainerLow),
        surfaceContainer = tinted(base.surfaceContainer),
        surfaceContainerHigh = tinted(base.surfaceContainerHigh),
        surfaceContainerHighest = tinted(base.surfaceContainerHighest)
    )
}
