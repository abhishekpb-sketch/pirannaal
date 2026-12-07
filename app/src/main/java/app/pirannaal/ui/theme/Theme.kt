package app.pirannaal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.pirannaal.R
import app.pirannaal.data.DarkMode
import app.pirannaal.data.Settings

/**
 * The Kerala mural pigments (panchavarna). Each one has a job:
 * green owns the shell, red ochre marks today / Sundays / the main action,
 * turmeric marks stars and Malayalam-month lines, soot is ink and the contour
 * that holds every coloured mark, lime white is the ground.
 */
object Pigment {
    val Verdigris = Color(0xFF1E4D33)
    val RedOchre = Color(0xFFB4381F)
    val Turmeric = Color(0xFFDFA32A)
    val Soot = Color(0xFF161311)
    val Lime = Color(0xFFF2F0EA)
    val Neelam = Color(0xFF23395B)
}

/** Shell colours offered in Settings → App colour (the pigment that owns header and bottom bar). */
val ThemeColors = listOf(
    0xFF1E4D33, // verdigris (default)
    0xFF23395B, // neelam indigo
    0xFF8E2A17, // deep red ochre
    0xFF2B2724, // soot
).map { it.toInt() }

/** Colours offered for people: mural-compatible mineral and plant pigments. */
val PersonColors = listOf(
    0xFFB4381F, 0xFFD9822B, 0xFFC99A1E, 0xFF5E8C31, 0xFF1F7A5C, 0xFF2D7F8C,
    0xFF2F5FA7, 0xFF5146A0, 0xFF8A3E8F, 0xFFC2456B, 0xFF8C5A2B, 0xFF5D6B73,
).map { it.toInt() }

/** World colours that are not Material roles. */
@Immutable
data class WorldColors(
    val shell: Color,
    val onShell: Color,
    val onShellMuted: Color,
    val shellAccent: Color,
    val contour: Color,
    /** The contour for marks drawn straight on the ground (rings): soot in light, a lime hairline in dark. */
    val groundContour: Color,
    val ochre: Color,
    /** Red ochre for text on the ground (lightened in dark for contrast); fills always use [ochre]. */
    val ochreInk: Color,
    val turmeric: Color,
    val muted: Color,
    val panel: Color,
)

val LocalWorld = staticCompositionLocalOf {
    WorldColors(Pigment.Verdigris, Pigment.Lime, Color(0xFFBFD3C5), Pigment.Turmeric, Pigment.Soot, Pigment.Soot, Pigment.RedOchre, Pigment.RedOchre, Pigment.Turmeric, Color(0xFF6E685F), Color.White)
}

val Anek = FontFamily(
    Font(R.font.anek_regular, FontWeight.Normal),
    Font(R.font.anek_medium, FontWeight.Medium),
    Font(R.font.anek_semibold, FontWeight.SemiBold),
    Font(R.font.anek_bold, FontWeight.Bold),
    Font(R.font.anek_extrabold, FontWeight.ExtraBold),
)

private fun t(size: Int, line: Int, weight: FontWeight, tracking: Double = 0.0) = TextStyle(
    fontFamily = Anek, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight,
    letterSpacing = tracking.sp, fontFeatureSettings = "tnum",
)

/** One family at a few sizes; rank comes from weight and case before size. */
val AppTypography = Typography(
    displaySmall = t(36, 40, FontWeight.Bold, -0.8),
    headlineLarge = t(32, 38, FontWeight.Bold, -0.6),
    headlineMedium = t(28, 34, FontWeight.Bold, -0.4),
    headlineSmall = t(24, 30, FontWeight.SemiBold, -0.2),
    titleLarge = t(21, 27, FontWeight.SemiBold),
    titleMedium = t(16, 22, FontWeight.SemiBold),
    titleSmall = t(14, 20, FontWeight.SemiBold),
    bodyLarge = t(16, 23, FontWeight.Normal),
    bodyMedium = t(14, 20, FontWeight.Normal),
    bodySmall = t(12, 17, FontWeight.Normal),
    labelLarge = t(14, 20, FontWeight.SemiBold),
    labelMedium = t(12, 16, FontWeight.SemiBold, 0.3),
    labelSmall = t(11, 15, FontWeight.SemiBold, 0.4),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PirannaalTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.darkMode) {
        DarkMode.SYSTEM -> isSystemInDarkTheme()
        DarkMode.LIGHT -> false
        DarkMode.DARK -> true
    }
    val shellChoice = Color(settings.themeColor).takeIf { settings.themeColor in ThemeColors } ?: Pigment.Verdigris
    // Dark is the mural by lamplight: warm earth ground, the pigments themselves unchanged.
    val shell = shellChoice

    val scheme = if (!dark) lightColorScheme(
        primary = shellChoice,
        onPrimary = Pigment.Lime,
        primaryContainer = lerpColor(Pigment.Lime, shellChoice, 0.16f),
        onPrimaryContainer = lerpColor(shellChoice, Color.Black, 0.45f),
        secondary = Pigment.RedOchre,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFF6DDD3),
        onSecondaryContainer = Color(0xFF5A1A0C),
        tertiary = Color(0xFF8A6100),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFFF8E6B8),
        onTertiaryContainer = Color(0xFF3F2C00),
        background = Pigment.Lime,
        onBackground = Pigment.Soot,
        surface = Pigment.Lime,
        onSurface = Pigment.Soot,
        surfaceVariant = Color(0xFFE6E2D8),
        onSurfaceVariant = Color(0xFF5B564E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF8F7F2),
        surfaceContainer = Color(0xFFECE9E1),
        surfaceContainerHigh = Color(0xFFE6E2D9),
        surfaceContainerHighest = Color(0xFFDFDBD1),
        outline = Color(0xFF8A847A),
        outlineVariant = Color(0xFFD9D4C9),
        error = Pigment.RedOchre,
        onError = Color.White,
        errorContainer = Color(0xFFF6DDD3),
        onErrorContainer = Color(0xFF5A1A0C),
    ) else darkColorScheme(
        primary = lerpColor(shellChoice, Color(0xFFF2F0EA), 0.62f),
        onPrimary = lerpColor(shellChoice, Color.Black, 0.5f),
        primaryContainer = lerpColor(Color(0xFF1A1511), shellChoice, 0.55f),
        onPrimaryContainer = Color(0xFFE3EEE6),
        secondary = Color(0xFFE5785D),
        onSecondary = Color(0xFF3A0D03),
        secondaryContainer = Color(0xFF5C2416),
        onSecondaryContainer = Color(0xFFFFDBD0),
        tertiary = Pigment.Turmeric,
        onTertiary = Color(0xFF2E2000),
        tertiaryContainer = Color(0xFF4A3812),
        onTertiaryContainer = Color(0xFFFFE3A0),
        background = Color(0xFF1A1511),
        onBackground = Color(0xFFEFE9DC),
        surface = Color(0xFF1A1511),
        onSurface = Color(0xFFEFE9DC),
        surfaceVariant = Color(0xFF2E2620),
        onSurfaceVariant = Color(0xFFBDB3A4),
        surfaceContainerLowest = Color(0xFF130F0C),
        surfaceContainerLow = Color(0xFF201A15),
        surfaceContainer = Color(0xFF251E19),
        surfaceContainerHigh = Color(0xFF2E2620),
        surfaceContainerHighest = Color(0xFF38302A),
        outline = Color(0xFF978C7E),
        outlineVariant = Color(0xFF3D342C),
        error = Color(0xFFE5785D),
        onError = Color(0xFF3A0D03),
        errorContainer = Color(0xFF5C2416),
        onErrorContainer = Color(0xFFFFDBD0),
    )
    val world = WorldColors(
        shell = shell,
        onShell = Color(0xFFF2F0EA),
        onShellMuted = lerpColor(shell, Color.White, 0.68f),
        shellAccent = Pigment.Turmeric,
        contour = if (dark) Color(0xFF0B0A09) else Pigment.Soot,
        groundContour = if (dark) Color(0x99EFE9DC) else Pigment.Soot,
        ochre = Pigment.RedOchre,
        ochreInk = if (dark) Color(0xFFE5785D) else Pigment.RedOchre,
        turmeric = if (dark) Pigment.Turmeric else Color(0xFF9A6A00),
        muted = if (dark) Color(0xFFA89E90) else Color(0xFF6E685F),
        panel = if (dark) Color(0xFF241D18) else Color.White,
    )
    CompositionLocalProvider(LocalWorld provides world) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

fun lerpColor(a: Color, b: Color, t: Float) = androidx.compose.ui.graphics.lerp(a, b, t)
