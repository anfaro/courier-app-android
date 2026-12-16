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

enum class ThemeMode { LIGHT, DARK, SYSTEM }

/**
 * Material 3 Expressive design tokens for Courier.
 *
 * Brand fallback palette (used when dynamic color is off / pre-Android 12):
 * vivid blue primary with indigo/cyan accents over a soft tinted backdrop
 * with drifting color blobs. Glass surfaces use translucent fills with
 * hairline borders; elevation comes from borders, not shadows, so text
 * stays readable over the backdrop.
 */
data class CourierTokens(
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
    val shapes: Shapes,
)

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

fun tokensFor(dark: Boolean): CourierTokens = if (!dark) {
    CourierTokens(
        dark = false,
        backgroundSolid = Color(0xFFF4F6FB),
        backgroundTint = Color(0xFFF4F6FB).copy(alpha = 0.5f),
        textPrimary = Color(0xFF111827),
        textSecondary = Color(0xFF4B5563),
        cardBg = Color.White.copy(alpha = 0.55f),
        cardBorder = Color.White.copy(alpha = 0.45f),
        inputBg = Color.White.copy(alpha = 0.55f),
        surfaceHover = Color(0xFFF1F5F9).copy(alpha = 0.7f),
        primary = Color(0xFF2563EB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDBEAFE),
        onPrimaryContainer = Color(0xFF1D4ED8),
        secondary = Color(0xFF4338CA),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE0E7FF),
        onSecondaryContainer = Color(0xFF312E81),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF0F172A),
        error = Color(0xFFDC2626),
        onError = Color.White,
        errorContainer = Color(0xFFFEE2E2),
        onErrorContainer = Color(0xFF991B1B),
        blobs = listOf(
            Color(0xFF6366F1).copy(alpha = 0.40f),
            Color(0xFFEC4899).copy(alpha = 0.34f),
            Color(0xFF3B82F6).copy(alpha = 0.34f),
            Color(0xFFA855F7).copy(alpha = 0.30f),
        ),
        showBlobs = true,
        scrim = Color.White.copy(alpha = 0.35f),
        cardElevation = 0.dp,
        cardBorderWidth = 1.dp,
        shapes = ExpressiveShapes,
    )
} else {
    CourierTokens(
        dark = true,
        backgroundSolid = Color(0xFF0C0E1A),
        backgroundTint = Color(0xFF0C0E1A).copy(alpha = 0.5f),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        cardBg = Color(0xFF18203A).copy(alpha = 0.55f),
        cardBorder = Color.White.copy(alpha = 0.28f),
        inputBg = Color(0xFF161E30).copy(alpha = 0.6f),
        surfaceHover = Color(0xFF1E293B).copy(alpha = 0.6f),
        primary = Color(0xFF60A5FA),
        onPrimary = Color(0xFF0B1220),
        primaryContainer = Color(0xFF1E3A8A),
        onPrimaryContainer = Color(0xFFDBEAFE),
        secondary = Color(0xFFA5B4FC),
        onSecondary = Color(0xFF1E1B4B),
        secondaryContainer = Color(0xFF312E81),
        onSecondaryContainer = Color(0xFFE0E7FF),
        tertiary = Color(0xFF38BDF8),
        onTertiary = Color(0xFF0B1220),
        error = Color(0xFFF87171),
        onError = Color(0xFF0B1220),
        errorContainer = Color(0xFF7F1D1D),
        onErrorContainer = Color(0xFFFECACA),
        blobs = listOf(
            Color(0xFF6366F1).copy(alpha = 0.40f),
            Color(0xFFEC4899).copy(alpha = 0.32f),
            Color(0xFF2563EB).copy(alpha = 0.36f),
            Color(0xFFA855F7).copy(alpha = 0.34f),
        ),
        showBlobs = true,
        scrim = Color(0xFF080A14).copy(alpha = 0.45f),
        cardElevation = 0.dp,
        cardBorderWidth = 1.dp,
        shapes = ExpressiveShapes,
    )
}

fun CourierTokens.toColorScheme(): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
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
 * Persisted Material 3 Expressive preferences: light/dark/system mode and
 * dynamic color. (Replaces the previous web theme-style selection; the old
 * "theme-style" key is ignored.)
 */
class CourierThemeState internal constructor(
    private val prefs: android.content.SharedPreferences,
    initialMode: ThemeMode,
    initialDynamicColor: Boolean,
) {
    var mode by mutableStateOf(initialMode)
        private set
    var dynamicColor by mutableStateOf(initialDynamicColor)
        private set

    fun updateMode(newMode: ThemeMode) {
        mode = newMode
        prefs.edit().putString(KEY_MODE, newMode.name).apply()
    }

    fun updateDynamicColor(enabled: Boolean) {
        dynamicColor = enabled
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
    }

    companion object {
        private const val PREFS = "courier_theme"
        private const val KEY_MODE = "theme"
        private const val KEY_DYNAMIC = "dynamic_color"

        fun read(context: Context): CourierThemeState {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val mode = runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_MODE, null).orEmpty())
            }.getOrDefault(ThemeMode.SYSTEM)
            val dynamic = prefs.getBoolean(KEY_DYNAMIC, true)
            return CourierThemeState(prefs, mode, dynamic)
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
