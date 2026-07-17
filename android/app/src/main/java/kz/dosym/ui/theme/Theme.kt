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
import androidx.compose.ui.unit.sp

/*
 * Notion-flavoured palette: near-neutral canvas, warm-grey text, hairline
 * borders, and blue used sparingly as an accent rather than as a background.
 * The earlier scheme painted brand blue across whole surfaces, which is what
 * made the app read as loud and unfinished.
 */

// Accent — the only saturated colour in the system.
val DosymBlue = Color(0xFF2383E2)
val DosymBlueDark = Color(0xFF1A6FC4)

// Light canvas
private val LightBg = Color(0xFFFFFFFF)
private val LightSurface = Color(0xFFFBFBFA)
private val LightText = Color(0xFF37352F) // Notion's warm near-black
private val LightMuted = Color(0xFF787774)
private val LightBorder = Color(0xFFE9E9E7)
private val LightHover = Color(0xFFF1F1EF)

// Dark canvas
private val DarkBg = Color(0xFF191919)
private val DarkSurface = Color(0xFF202020)
private val DarkText = Color(0xFFD4D4D4)
private val DarkMuted = Color(0xFF9B9B9B)
private val DarkBorder = Color(0xFF2F2F2F)
private val DarkHover = Color(0xFF252525)

private val LightColors = lightColorScheme(
    primary = DosymBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7F1FC),
    onPrimaryContainer = DosymBlueDark,
    background = LightBg,
    onBackground = LightText,
    surface = LightSurface,
    onSurface = LightText,
    surfaceVariant = LightHover,
    onSurfaceVariant = LightMuted,
    outline = LightBorder,
    outlineVariant = LightBorder,
    error = Color(0xFFD44C47),
    onError = Color.White,
    errorContainer = Color(0xFFFDEBEC),
    onErrorContainer = Color(0xFF9F3A36),
)

private val DarkColors = darkColorScheme(
    primary = DosymBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1F3A54),
    onPrimaryContainer = Color(0xFFCCE3F8),
    background = DarkBg,
    onBackground = DarkText,
    surface = DarkSurface,
    onSurface = DarkText,
    surfaceVariant = DarkHover,
    onSurfaceVariant = DarkMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
    error = Color(0xFFFF7369),
    onError = Color(0xFF3A0A08),
    errorContainer = Color(0xFF2E1B1B),
    onErrorContainer = Color(0xFFFFA79F),
)

/**
 * Explicit lineHeight throughout: Cyrillic — and Kazakh especially — renders
 * cramped on Material's defaults, which read as sloppy rather than dense.
 */
private val DosymTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontSize = 13.5.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp),
)

/** Corner radii — Notion keeps these small; the old 20–24dp read as bubbly. */
object DosymShape {
    val block = 10
    val control = 8
    val pill = 50
}

/**
 * @param themeMode "light" | "dark" | "system". Light is the product's default
 *   look; the system setting is opt-in rather than the other way round.
 */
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
