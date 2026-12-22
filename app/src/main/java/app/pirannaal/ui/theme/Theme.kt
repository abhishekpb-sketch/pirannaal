package app.pirannaal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pirannaal.R
import app.pirannaal.data.DarkMode
import app.pirannaal.data.Settings

/**
 * Keynote: a dark stage where one thing is lit at a time. Graphite tiles carry everything else; one
 * colourway (the user's choice in Settings → App colour) fills the single solid tile on a screen and
 * marks pirannaal days. No outlines and no drop shadows: rank comes from which surface a thing sits on.
 */
object Keynote {
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val Blue = Color(0xFF2141B0)
}

/** Colourways offered in Settings → App colour: they fill the one lit tile and mark star days. */
val ThemeColors = listOf(
    0xFF2141B0, // blue (default)
    0xFF1B6B4A, // green
    0xFF8A2F7A, // plum
    0xFFB3361E, // red
).map { it.toInt() }

/**
 * Kept for the event colour field stored with every person (backups, imports). The UI no longer shows a
 * colour per person; a day is marked with the person's initial instead.
 */
val PersonColors = listOf(
    0xFFB4381F, 0xFFD9822B, 0xFFC99A1E, 0xFF5E8C31, 0xFF1F7A5C, 0xFF2D7F8C,
    0xFF2F5FA7, 0xFF5146A0, 0xFF8A3E8F, 0xFFC2456B, 0xFF8C5A2B, 0xFF5D6B73,
).map { it.toInt() }

/** Colours of the stage that are not Material roles. */
@Immutable
data class WorldColors(
    /** The stage: true black in dark (OLED), white in light. */
    val ground: Color,
    /** Graphite tiles and rows that sit on the stage. */
    val tile: Color,
    /** One step up from a tile: initials, pressed rows, controls on a tile. */
    val tileHigh: Color,
    val ink: Color,
    /** Secondary text; clears 4.5:1 on both the ground and a tile. */
    val muted: Color,
    /** Days that have passed, the year beside the month name. */
    val faint: Color,
    /** The one lit tile per screen. */
    val plate: Color,
    val onPlate: Color,
    val onPlateMuted: Color,
    /** Star days and the Malayalam-month marks, as text and small marks on the ground. */
    val accent: Color,
    val bar: Color,
    val dark: Boolean,
)

val LocalWorld = staticCompositionLocalOf {
    WorldColors(
        Keynote.Black, Color(0xFF1C1C1E), Color(0xFF2C2C2E), Color(0xFFF5F5F7), Color(0xFF8E8E93), Color(0xFF4A4A50),
        Keynote.Blue, Keynote.White, Color(0xC7FFFFFF), Color(0xFF93A8FF), Color(0xFF0E0E10), true,
    )
}

/** Anek Malayalam (variable width and weight): Malayalam script, and condensed for the per-day date-and-star line. */
private fun anek(weight: FontWeight, width: Float = 100f) = Font(
    R.font.anek, weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), FontVariation.width(width)),
)

val Anek = FontFamily(
    anek(FontWeight.Normal), anek(FontWeight.Medium), anek(FontWeight.SemiBold), anek(FontWeight.Bold), anek(FontWeight.ExtraBold),
)

/** Anek at three-quarter width: the Malayalam date and star under each day, which must fit a seventh of the screen. */
val AnekCondensed = FontFamily(anek(FontWeight.Normal, 78f), anek(FontWeight.Medium, 78f), anek(FontWeight.SemiBold, 78f), anek(FontWeight.Bold, 78f))

private fun inter(weight: FontWeight, opsz: Float) = Font(
    R.font.inter, weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), FontVariation.Setting("opsz", opsz)),
)

/** Inter for text sizes (optical size 14). */
val Inter = FontFamily(inter(FontWeight.Normal, 14f), inter(FontWeight.Medium, 14f), inter(FontWeight.SemiBold, 14f), inter(FontWeight.Bold, 14f))

/** Inter at its display optical size (32): tighter spacing and finer details for the big numbers and titles. */
val InterDisplay = FontFamily(inter(FontWeight.SemiBold, 32f), inter(FontWeight.Bold, 32f))

private fun typography(text: FontFamily, display: FontFamily): Typography {
    fun t(f: FontFamily, size: Double, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
        fontFamily = f, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight,
        letterSpacing = tracking.sp, fontFeatureSettings = "tnum",
    )
    return Typography(
        // The lit tile's number and the month title: rank by size here, everything else by weight.
        displayLarge = t(display, 64.0, 66, FontWeight.Bold, -2.4),
        displayMedium = t(display, 48.0, 52, FontWeight.Bold, -1.6),
        displaySmall = t(display, 34.0, 40, FontWeight.Bold, -1.0),
        headlineLarge = t(display, 30.0, 36, FontWeight.Bold, -0.8),
        headlineMedium = t(display, 26.0, 32, FontWeight.Bold, -0.6),
        headlineSmall = t(text, 22.0, 28, FontWeight.SemiBold, -0.3),
        titleLarge = t(text, 19.0, 25, FontWeight.SemiBold, -0.2),
        titleMedium = t(text, 16.0, 22, FontWeight.SemiBold, -0.1),
        titleSmall = t(text, 14.0, 20, FontWeight.SemiBold),
        bodyLarge = t(text, 16.0, 24, FontWeight.Normal),
        bodyMedium = t(text, 14.0, 20, FontWeight.Normal),
        bodySmall = t(text, 12.5, 17, FontWeight.Normal),
        labelLarge = t(text, 14.0, 20, FontWeight.SemiBold),
        labelMedium = t(text, 12.0, 16, FontWeight.Medium),
        labelSmall = t(text, 11.0, 14, FontWeight.Medium, 0.2),
    )
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PirannaalTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val plate = Color(settings.themeColor).takeIf { settings.themeColor in ThemeColors } ?: Keynote.Blue
    // On black the colourway is lifted for text and small marks; on white it is used as it is.
    val accent = if (dark) lerpColor(plate, Color.White, 0.5f) else plate
    val malayalamUi = LocalConfiguration.current.locales[0].language == "ml"
    val type = remember(malayalamUi) {
        // A Malayalam interface is set in Anek throughout; English in Inter, with Anek wherever Malayalam script appears.
        if (malayalamUi) typography(Anek, Anek) else typography(Inter, InterDisplay)
    }

    val world = if (dark) WorldColors(
        ground = Keynote.Black, tile = Color(0xFF1C1C1E), tileHigh = Color(0xFF2C2C2E), ink = Color(0xFFF5F5F7),
        muted = Color(0xFF8E8E93), faint = Color(0xFF4A4A50), plate = plate, onPlate = Keynote.White,
        onPlateMuted = Color(0xC7FFFFFF), accent = accent, bar = Color(0xFF0E0E10), dark = true,
    ) else WorldColors(
        ground = Keynote.White, tile = Color(0xFFF2F2F5), tileHigh = Color(0xFFE5E5EA), ink = Color(0xFF1C1C1E),
        muted = Color(0xFF6E6E73), faint = Color(0xFFB4B4BA), plate = plate, onPlate = Keynote.White,
        onPlateMuted = Color(0xD1FFFFFF), accent = accent, bar = Color(0xFFF7F7F9), dark = false,
    )

    val scheme = if (dark) darkColorScheme(
        primary = accent,
        onPrimary = lerpColor(plate, Color.Black, 0.55f),
        primaryContainer = plate,
        onPrimaryContainer = Keynote.White,
        secondary = Color(0xFFC7C7CC),
        onSecondary = Color(0xFF1C1C1E),
        secondaryContainer = Color(0xFF2C2C2E),
        onSecondaryContainer = Color(0xFFF5F5F7),
        tertiary = Color(0xFFFFD27A),
        onTertiary = Color(0xFF3D2A00),
        tertiaryContainer = Color(0xFF3A2C0B),
        onTertiaryContainer = Color(0xFFFFE2A6),
        background = Keynote.Black,
        onBackground = world.ink,
        surface = Keynote.Black,
        onSurface = world.ink,
        surfaceVariant = Color(0xFF2C2C2E),
        onSurfaceVariant = world.muted,
        surfaceContainerLowest = Keynote.Black,
        surfaceContainerLow = Color(0xFF121214),
        surfaceContainer = Color(0xFF1C1C1E),
        surfaceContainerHigh = Color(0xFF242426),
        surfaceContainerHighest = Color(0xFF2C2C2E),
        outline = Color(0xFF636366),
        outlineVariant = Color(0xFF2C2C2E),
        error = Color(0xFFFF6B60),
        onError = Color(0xFF3A0703),
        errorContainer = Color(0xFF4A1510),
        onErrorContainer = Color(0xFFFFDAD5),
        inverseSurface = world.ink,
        inverseOnSurface = Keynote.Black,
        inversePrimary = plate,
    ) else lightColorScheme(
        primary = plate,
        onPrimary = Keynote.White,
        primaryContainer = lerpColor(plate, Color.White, 0.86f),
        onPrimaryContainer = lerpColor(plate, Color.Black, 0.45f),
        secondary = Color(0xFF3A3A3C),
        onSecondary = Keynote.White,
        secondaryContainer = Color(0xFFE5E5EA),
        onSecondaryContainer = Color(0xFF1C1C1E),
        tertiary = Color(0xFF8A5A00),
        onTertiary = Keynote.White,
        tertiaryContainer = Color(0xFFFFF0CC),
        onTertiaryContainer = Color(0xFF4A3300),
        background = Keynote.White,
        onBackground = world.ink,
        surface = Keynote.White,
        onSurface = world.ink,
        surfaceVariant = Color(0xFFE9E9EE),
        onSurfaceVariant = world.muted,
        surfaceContainerLowest = Keynote.White,
        surfaceContainerLow = Color(0xFFF7F7F9),
        surfaceContainer = Color(0xFFF2F2F5),
        surfaceContainerHigh = Color(0xFFECECF0),
        surfaceContainerHighest = Color(0xFFE5E5EA),
        outline = Color(0xFFAEAEB2),
        outlineVariant = Color(0xFFE5E5EA),
        error = Color(0xFFC4291C),
        onError = Keynote.White,
        errorContainer = Color(0xFFFFE4E0),
        onErrorContainer = Color(0xFF5C0F08),
        inverseSurface = world.ink,
        inverseOnSurface = Keynote.White,
        inversePrimary = lerpColor(plate, Color.White, 0.5f),
    )
    CompositionLocalProvider(LocalWorld provides world) {
        MaterialTheme(colorScheme = scheme, typography = type, shapes = AppShapes, content = content)
    }
}

fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
