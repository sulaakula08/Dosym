package kz.dosym.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Notion-flavoured system: a near-neutral canvas, warm-grey text, and blue used
 * only where something is actionable. Both schemes are tuned as a pair — the
 * first dark theme was half-specified and fell back to Material defaults that
 * clashed with the brand blue.
 */

// Accent — the only saturated colour in the product.
val DosymBlue = Color(0xFF2383E2)
val DosymBlueDark = Color(0xFF1A6FC4)
/** Lifted for dark mode: #2383E2 is too dim to read as interactive on #191919. */
val DosymBlueLight = Color(0xFF529CCA)

// ---- Light ----
private val LightBg = Color(0xFFFFFFFF)
private val LightSurface = Color(0xFFF7F7F5) // Notion's warm off-white panel
private val LightText = Color(0xFF37352F) // warm near-black, never pure #000
private val LightMuted = Color(0xFF787774)
private val LightBorder = Color(0xFFE9E9E7)
private val LightHover = Color(0xFFF1F1EF)

// ---- Dark ----
private val DarkBg = Color(0xFF191919)
private val DarkSurface = Color(0xFF202020)
private val DarkText = Color(0xFFE3E3E1)
private val DarkMuted = Color(0xFF9B9B9B)
private val DarkBorder = Color(0xFF2F2F2F)
private val DarkHover = Color(0xFF2C2C2C)

private val LightColors = lightColorScheme(
    primary = DosymBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7F1FC),
    onPrimaryContainer = DosymBlueDark,
    secondary = LightMuted,
    onSecondary = Color.White,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightHover,
    onSurfaceVariant = LightMuted,
    surfaceContainerHighest = LightHover,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = Color(0xFFD44C47),
    onError = Color.White,
    errorContainer = Color(0xFFFDEBEC),
    onErrorContainer = Color(0xFF9F3A36),
    scrim = Color(0x33000000),
)

private val DarkColors = darkColorScheme(
    primary = DosymBlueLight,
    onPrimary = Color(0xFF06213A),
    primaryContainer = Color(0xFF1F3A54),
    onPrimaryContainer = Color(0xFFCCE3F8),
    secondary = DarkMuted,
    onSecondary = Color(0xFF101010),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkHover,
    onSurfaceVariant = DarkMuted,
    surfaceContainerHighest = DarkHover,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFFF7369),
    onError = Color(0xFF3A0A08),
    errorContainer = Color(0xFF32201F),
    onErrorContainer = Color(0xFFFFA79F),
    scrim = Color(0x66000000),
)

/**
 * Explicit lineHeight throughout: Cyrillic — Kazakh especially, with its taller
 * glyphs — renders cramped on Material's defaults and reads as unfinished.
 */
private val DosymTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 31.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 27.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

/** One spacing scale, so screens stop inventing their own paddings. */
object Space {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    /** Horizontal page gutter — identical on every screen. */
    val gutter = 20.dp
}

/** Corner radii. Notion keeps these small; 20–24dp read as bubbly. */
object Radius {
    val control = 8.dp
    val block = 10.dp
    val sheet = 14.dp
    val pill = 50.dp
}

@Composable
fun DosymTheme(
    themeMode: String = "light",
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        "dark" -> true
        "system" -> isSystemInDarkTheme()
        else -> false
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = DosymTypography,
        content = content,
    )
}
