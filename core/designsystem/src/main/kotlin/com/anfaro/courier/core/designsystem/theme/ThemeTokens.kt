package com.anfaro.courier.core.designsystem.theme

import android.content.Context
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ThemeStyle { MD3, CLAY, NEU, CLI }

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/**
 * Design tokens mirroring the web app's CSS variables (app/globals.css):
 * MD3 Expressive glass (default), Claymorphism, Neumorphism, CLI Terminal,
 * each in light and dark.
 */
data class CourierTokens(
    val style: ThemeStyle,
    val dark: Boolean,
    val backgroundSolid: Color,
    val backgroundTint: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val inputBg: Color,
    val surfaceHover: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val blobs: List<Color>,
    val showBlobs: Boolean,
    val scrim: Color,
    val cardElevation: androidx.compose.ui.unit.Dp,
    val cardBorderWidth: androidx.compose.ui.unit.Dp,
    val monospace: Boolean,
    val shapes: Shapes,
    /** Clay pastel surface pairs (bg to text), also reused by stat cards in clay mode. */
    val pastels: List<Pair<Color, Color>>,
)

private fun shapesFor(style: ThemeStyle): Shapes = when (style) {
    ThemeStyle.MD3 -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp),
    )
    ThemeStyle.CLAY -> Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp),
    )
    ThemeStyle.NEU -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(18.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp),
    )
    ThemeStyle.CLI -> Shapes(
        extraSmall = RoundedCornerShape(2.dp),
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(6.dp),
        large = RoundedCornerShape(6.dp),
        extraLarge = RoundedCornerShape(8.dp),
    )
}

fun tokensFor(style: ThemeStyle, dark: Boolean): CourierTokens {
    val shapes = shapesFor(style)
    return when (style) {
        ThemeStyle.MD3 -> if (!dark) CourierTokens(
            style = style, dark = false,
            backgroundSolid = Color(0xFFF4F6FB),
            backgroundTint = Color(0xFFF4F6FB).copy(alpha = 0.5f),
            textPrimary = Color(0xFF111827), textSecondary = Color(0xFF4B5563),
            cardBg = Color.White.copy(alpha = 0.12f),
            cardBorder = Color.White.copy(alpha = 0.25f),
            inputBg = Color.White.copy(alpha = 0.55f),
            surfaceHover = Color(0xFFF1F5F9).copy(alpha = 0.7f),
            primary = Color(0xFF2563EB), onPrimary = Color.White,
            primaryContainer = Color(0xFFDBEAFE), onPrimaryContainer = Color(0xFF1D4ED8),
            secondary = Color(0xFF4338CA), onSecondary = Color.White,
            secondaryContainer = Color(0xFFE0E7FF), onSecondaryContainer = Color(0xFF312E81),
            tertiary = Color(0xFF38BDF8), onTertiary = Color(0xFF0F172A),
            error = Color(0xFFDC2626), onError = Color.White,
            errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF991B1B),
            blobs = listOf(
                Color(0xFF6366F1).copy(alpha = 0.40f),
                Color(0xFFEC4899).copy(alpha = 0.34f),
                Color(0xFF3B82F6).copy(alpha = 0.34f),
                Color(0xFFA855F7).copy(alpha = 0.30f),
            ),
            showBlobs = true,
            scrim = Color.White.copy(alpha = 0.35f),
            cardElevation = 2.dp, cardBorderWidth = 1.dp,
            monospace = false, shapes = shapes, pastels = emptyList(),
        ) else CourierTokens(
            style = style, dark = true,
            backgroundSolid = Color(0xFF0C0E1A),
            backgroundTint = Color(0xFF0C0E1A).copy(alpha = 0.5f),
            textPrimary = Color(0xFFF8FAFC), textSecondary = Color(0xFF94A3B8),
            cardBg = Color(0xFF18203A).copy(alpha = 0.35f),
            cardBorder = Color.White.copy(alpha = 0.18f),
            inputBg = Color(0xFF161E30).copy(alpha = 0.6f),
            surfaceHover = Color(0xFF1E293B).copy(alpha = 0.6f),
            primary = Color(0xFF60A5FA), onPrimary = Color(0xFF0B1220),
            primaryContainer = Color(0xFF1E3A8A), onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = Color(0xFFA5B4FC), onSecondary = Color(0xFF1E1B4B),
            secondaryContainer = Color(0xFF312E81), onSecondaryContainer = Color(0xFFE0E7FF),
            tertiary = Color(0xFF38BDF8), onTertiary = Color(0xFF0B1220),
            error = Color(0xFFF87171), onError = Color(0xFF0B1220),
            errorContainer = Color(0xFF7F1D1D), onErrorContainer = Color(0xFFFECACA),
            blobs = listOf(
                Color(0xFF6366F1).copy(alpha = 0.40f),
                Color(0xFFEC4899).copy(alpha = 0.32f),
                Color(0xFF2563EB).copy(alpha = 0.36f),
                Color(0xFFA855F7).copy(alpha = 0.34f),
            ),
            showBlobs = true,
            scrim = Color(0xFF080A14).copy(alpha = 0.45f),
            cardElevation = 2.dp, cardBorderWidth = 1.dp,
            monospace = false, shapes = shapes, pastels = emptyList(),
        )

        ThemeStyle.CLAY -> if (!dark) CourierTokens(
            style = style, dark = false,
            backgroundSolid = Color(0xFFEEE8F5),
            backgroundTint = Color(0xFFEEE8F5),
            textPrimary = Color(0xFF332E3B), textSecondary = Color(0xFF61597A),
            cardBg = Color(0xFFFFF7EF),
            cardBorder = Color.Transparent,
            inputBg = Color(0xFFE7E0F2),
            surfaceHover = Color(0xFFF0EAF7),
            primary = Color(0xFFE6D8F8), onPrimary = Color(0xFF5B3FA0),
            primaryContainer = Color(0xFFE6D8F8), onPrimaryContainer = Color(0xFF5B3FA0),
            secondary = Color(0xFFDCD2F5), onSecondary = Color(0xFF58469A),
            secondaryContainer = Color(0xFFDCD2F5), onSecondaryContainer = Color(0xFF58469A),
            tertiary = Color(0xFFD6F0E3), onTertiary = Color(0xFF2F7D5F),
            error = Color(0xFFA13458), onError = Color.White,
            errorContainer = Color(0xFFFBDbe4), onErrorContainer = Color(0xFFA13458),
            blobs = emptyList(), showBlobs = false,
            scrim = Color.Transparent,
            cardElevation = 8.dp, cardBorderWidth = 0.dp,
            monospace = false, shapes = shapes,
            pastels = listOf(
                Color(0xFFE6D8F8) to Color(0xFF5B3FA0),
                Color(0xFFFFDDD3) to Color(0xFFA24F33),
                Color(0xFFD6F0E3) to Color(0xFF2F7D5F),
                Color(0xFFD6E9FB) to Color(0xFF2F6DA0),
                Color(0xFFFBDbe4) to Color(0xFFA13458),
                Color(0xFFDCD2F5) to Color(0xFF58469A),
            ),
        ) else CourierTokens(
            style = style, dark = true,
            backgroundSolid = Color(0xFF221E2B),
            backgroundTint = Color(0xFF221E2B),
            textPrimary = Color(0xFFF2ECFD), textSecondary = Color(0xFFB6AED0),
            cardBg = Color(0xFF35303F),
            cardBorder = Color.Transparent,
            inputBg = Color(0xFF2A2633),
            surfaceHover = Color(0xFF3D3748),
            primary = Color(0xFF4A3A6B), onPrimary = Color(0xFFE0D4FF),
            primaryContainer = Color(0xFF4A3A6B), onPrimaryContainer = Color(0xFFE0D4FF),
            secondary = Color(0xFF443A68), onSecondary = Color(0xFFE2D7FF),
            secondaryContainer = Color(0xFF443A68), onSecondaryContainer = Color(0xFFE2D7FF),
            tertiary = Color(0xFF2F5C47), onTertiary = Color(0xFFC8F0DD),
            error = Color(0xFFFFD4E0), onError = Color(0xFF221E2B),
            errorContainer = Color(0xFF6B3A4D), onErrorContainer = Color(0xFFFFD4E0),
            blobs = emptyList(), showBlobs = false,
            scrim = Color.Transparent,
            cardElevation = 8.dp, cardBorderWidth = 0.dp,
            monospace = false, shapes = shapes,
            pastels = listOf(
                Color(0xFF4A3A6B) to Color(0xFFE0D4FF),
                Color(0xFF6B4436) to Color(0xFFFFDCD0),
                Color(0xFF2F5C47) to Color(0xFFC8F0DD),
                Color(0xFF2F5270) to Color(0xFFD2E9FF),
                Color(0xFF6B3A4D) to Color(0xFFFFD4E0),
                Color(0xFF443A68) to Color(0xFFE2D7FF),
            ),
        )

        ThemeStyle.NEU -> if (!dark) CourierTokens(
            style = style, dark = false,
            backgroundSolid = Color(0xFFE0E5EC),
            backgroundTint = Color(0xFFE0E5EC),
            textPrimary = Color(0xFF4A5361), textSecondary = Color(0xFF68717F),
            cardBg = Color(0xFFE0E5EC),
            cardBorder = Color.Transparent,
            inputBg = Color(0xFFE0E5EC),
            surfaceHover = Color(0xFFDBE0E8),
            primary = Color(0xFF4A7DFF), onPrimary = Color.White,
            primaryContainer = Color(0xFFDBEAFE), onPrimaryContainer = Color(0xFF4A5361),
            secondary = Color(0xFF68717F), onSecondary = Color.White,
            secondaryContainer = Color(0xFFDBE0E8), onSecondaryContainer = Color(0xFF4A5361),
            tertiary = Color(0xFF4A7DFF), onTertiary = Color.White,
            error = Color(0xFFD64550), onError = Color.White,
            errorContainer = Color(0xFFF3D9DC), onErrorContainer = Color(0xFFD64550),
            blobs = emptyList(), showBlobs = false,
            scrim = Color.Transparent,
            cardElevation = 8.dp, cardBorderWidth = 0.dp,
            monospace = false, shapes = shapes, pastels = emptyList(),
        ) else CourierTokens(
            style = style, dark = true,
            backgroundSolid = Color(0xFF2A2E35),
            backgroundTint = Color(0xFF2A2E35),
            textPrimary = Color(0xFFE6E9EF), textSecondary = Color(0xFF9AA3B2),
            cardBg = Color(0xFF2A2E35),
            cardBorder = Color.Transparent,
            inputBg = Color(0xFF2A2E35),
            surfaceHover = Color(0xFF2F333C),
            primary = Color(0xFF5B8CFF), onPrimary = Color.White,
            primaryContainer = Color(0xFF33415E), onPrimaryContainer = Color(0xFFE6E9EF),
            secondary = Color(0xFF9AA3B2), onSecondary = Color(0xFF2A2E35),
            secondaryContainer = Color(0xFF2F333C), onSecondaryContainer = Color(0xFFE6E9EF),
            tertiary = Color(0xFF5B8CFF), onTertiary = Color.White,
            error = Color(0xFFF2787F), onError = Color(0xFF2A2E35),
            errorContainer = Color(0xFF5E2B31), onErrorContainer = Color(0xFFFFC9CD),
            blobs = emptyList(), showBlobs = false,
            scrim = Color.Transparent,
            cardElevation = 8.dp, cardBorderWidth = 0.dp,
            monospace = false, shapes = shapes, pastels = emptyList(),
        )

        ThemeStyle.CLI -> if (!dark) CourierTokens(
            style = style, dark = false,
            backgroundSolid = Color(0xFFF6F8FA),
            backgroundTint = Color(0xFFF6F8FA),
            textPrimary = Color(0xFF1F2328), textSecondary = Color(0xFF59636E),
            cardBg = Color(0xFFFFFFFF),
            cardBorder = Color(0xFFD0D7DE),
            inputBg = Color(0xFFFFFFFF),
            surfaceHover = Color(0xFFF3F4F6),
            primary = Color(0xFF116329), onPrimary = Color.White,
            primaryContainer = Color(0xFFDAFBE1), onPrimaryContainer = Color(0xFF116329),
            secondary = Color(0xFF59636E), onSecondary = Color.White,
            secondaryContainer = Color(0xFFF3F4F6), onSecondaryContainer = Color(0xFF1F2328),
            tertiary = Color(0xFF116329), onTertiary = Color.White,
            error = Color(0xFFCF222E), onError = Color.White,
            errorContainer = Color(0xFFFFE3E6), onErrorContainer = Color(0xFFCF222E),
            blobs = listOf(
                Color(0xFF6366F1).copy(alpha = 0.40f),
                Color(0xFFEC4899).copy(alpha = 0.34f),
                Color(0xFF3B82F6).copy(alpha = 0.34f),
                Color(0xFFA855F7).copy(alpha = 0.30f),
            ),
            showBlobs = true,
            scrim = Color.White.copy(alpha = 0.35f),
            cardElevation = 0.dp, cardBorderWidth = 1.dp,
            monospace = true, shapes = shapes, pastels = emptyList(),
        ) else CourierTokens(
            style = style, dark = true,
            backgroundSolid = Color(0xFF0D1117),
            backgroundTint = Color(0xFF0D1117),
            textPrimary = Color(0xFFE6EDF3), textSecondary = Color(0xFF8B949E),
            cardBg = Color(0xFF161B22),
            cardBorder = Color(0xFF30363D),
            inputBg = Color(0xFF0D1117),
            surfaceHover = Color(0xFF21262D),
            primary = Color(0xFF3FB950), onPrimary = Color(0xFF0D1117),
            primaryContainer = Color(0xFF0F2F18), onPrimaryContainer = Color(0xFF3FB950),
            secondary = Color(0xFF8B949E), onSecondary = Color(0xFF0D1117),
            secondaryContainer = Color(0xFF21262D), onSecondaryContainer = Color(0xFFE6EDF3),
            tertiary = Color(0xFF3FB950), onTertiary = Color(0xFF0D1117),
            error = Color(0xFFFF7B72), onError = Color(0xFF0D1117),
            errorContainer = Color(0xFF571F24), onErrorContainer = Color(0xFFFFC0B8),
            blobs = listOf(
                Color(0xFF6366F1).copy(alpha = 0.40f),
                Color(0xFFEC4899).copy(alpha = 0.32f),
                Color(0xFF2563EB).copy(alpha = 0.36f),
                Color(0xFFA855F7).copy(alpha = 0.34f),
            ),
            showBlobs = true,
            scrim = Color(0xFF080A14).copy(alpha = 0.45f),
            cardElevation = 0.dp, cardBorderWidth = 1.dp,
            monospace = true, shapes = shapes, pastels = emptyList(),
        )
    }
}

fun CourierTokens.toColorScheme(): ColorScheme {
    val base = if (dark) {
        darkColorScheme()
    } else {
        lightColorScheme()
    }
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        background = backgroundTint,
        onBackground = textPrimary,
        surface = cardBg,
        onSurface = textPrimary,
        surfaceVariant = inputBg,
        onSurfaceVariant = textSecondary,
        surfaceContainer = cardBg,
        surfaceContainerHigh = inputBg,
        surfaceContainerHighest = surfaceHover,
        surfaceContainerLow = cardBg,
        surfaceContainerLowest = cardBg,
        outline = cardBorder,
        outlineVariant = cardBorder,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
    )
}

/**
 * Persisted theme selection (style + light/dark/system), mirroring the web
 * ThemeProvider's localStorage keys ("theme-style" / "theme").
 */
class CourierThemeState internal constructor(
    private val prefs: android.content.SharedPreferences,
    initialStyle: ThemeStyle,
    initialMode: ThemeMode,
) {
    var style by mutableStateOf(initialStyle)
        private set
    var mode by mutableStateOf(initialMode)
        private set

    fun updateStyle(newStyle: ThemeStyle) {
        style = newStyle
        prefs.edit().putString(KEY_STYLE, newStyle.name).apply()
    }

    fun updateMode(newMode: ThemeMode) {
        mode = newMode
        prefs.edit().putString(KEY_MODE, newMode.name).apply()
    }

    companion object {
        private const val PREFS = "courier_theme"
        private const val KEY_STYLE = "theme-style"
        private const val KEY_MODE = "theme"

        fun read(context: Context): CourierThemeState {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val style = runCatching {
                ThemeStyle.valueOf(prefs.getString(KEY_STYLE, null).orEmpty())
            }.getOrDefault(ThemeStyle.MD3)
            val mode = runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_MODE, null).orEmpty())
            }.getOrDefault(ThemeMode.SYSTEM)
            return CourierThemeState(prefs, style, mode)
        }
    }
}

val LocalCourierThemeState = staticCompositionLocalOf<CourierThemeState> {
    error("CourierThemeState not provided")
}

val LocalCourierTokens = staticCompositionLocalOf<CourierTokens> {
    error("CourierTokens not provided")
}

@Composable
fun rememberCourierThemeState(): CourierThemeState {
    val context = LocalContext.current
    return remember { CourierThemeState.read(context) }
}
