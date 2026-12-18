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
 * Material You (Material 3) design tokens for Courier.
 *
 * On Android 12+ the active [ColorScheme] comes from wallpaper dynamic
 * color; on older devices it falls back to a single baseline brand scheme
 * (see [tokensFor]). Surfaces are opaque tonal containers
 * (surfaceContainerLow/High/Highest), never translucent glass.
 *
 * Legacy field names ([cardBg], [cardBorder], [inputBg], [surfaceHover],
 * [textPrimary], [textSecondary], [backgroundSolid]) are kept as a
 * compatibility shim mapping to the corresponding Material You roles.
 */
data class CourierTokens(
    val dark: Boolean,
    // Rendered roles (Material You).
    val background: Color,
    val onBackground: Color,
    val surface: Color,
    val onSurface: Color,
    val surfaceVariant: Color,
    val onSurfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val surfaceDim: Color,
    val surfaceBright: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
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
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val error: Color,
    val onError: Color,
    val errorContainer: Color,
    val onErrorContainer: Color,
    val shapes: Shapes,
) {
    // Compatibility shim for pre-Material-You call sites.
    val backgroundSolid: Color get() = background
    val backgroundTint: Color get() = background
    val textPrimary: Color get() = onSurface
    val textSecondary: Color get() = onSurfaceVariant
    val cardBg: Color get() = surfaceContainerLow
    val cardBorder: Color get() = outlineVariant
    val inputBg: Color get() = surfaceContainerHigh
    val surfaceHover: Color get() = surfaceContainerHighest
}

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(40.dp),
)

/** Single baseline brand scheme used when dynamic color is unavailable/off. */
fun tokensFor(dark: Boolean): CourierTokens = if (!dark) {
    CourierTokens(
        dark = false,
        background = Color(0xFFF8F9FE),
        onBackground = Color(0xFF191C20),
        surface = Color(0xFFF8F9FE),
        onSurface = Color(0xFF191C20),
        surfaceVariant = Color(0xFFE0E3EC),
        onSurfaceVariant = Color(0xFF454B5C),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF1F3FA),
        surfaceContainer = Color(0xFFECEEF6),
        surfaceContainerHigh = Color(0xFFE6E8F1),
        surfaceContainerHighest = Color(0xFFE0E3EC),
        surfaceDim = Color(0xFFD9DCE4),
        surfaceBright = Color(0xFFF8F9FE),
        outline = Color(0xFF757B8C),
        outlineVariant = Color(0xFFC3C8D8),
        inverseSurface = Color(0xFF2E3138),
        inverseOnSurface = Color(0xFFEFF1F7),
        inversePrimary = Color(0xFFA9C7FF),
        primary = Color(0xFF2563EB),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFDAE2FF),
        onPrimaryContainer = Color(0xFF00276E),
        secondary = Color(0xFF55608A),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFDCE1FF),
        onSecondaryContainer = Color(0xFF131B3C),
        tertiary = Color(0xFF006A6E),
        onTertiary = Color.White,
        tertiaryContainer = Color(0xFF9DF2F0),
        onTertiaryContainer = Color(0xFF00201F),
        error = Color(0xFFBA1A1A),
        onError = Color.White,
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF93000A),
        shapes = ExpressiveShapes,
    )
} else {
    CourierTokens(
        dark = true,
        background = Color(0xFF111319),
        onBackground = Color(0xFFE3E5ED),
        surface = Color(0xFF111319),
        onSurface = Color(0xFFE3E5ED),
        surfaceVariant = Color(0xFF31363F),
        onSurfaceVariant = Color(0xFFC2C7D6),
        surfaceContainerLowest = Color(0xFF0B0D12),
        surfaceContainerLow = Color(0xFF181B22),
        surfaceContainer = Color(0xFF1C1F27),
        surfaceContainerHigh = Color(0xFF262A33),
        surfaceContainerHighest = Color(0xFF31363F),
        surfaceDim = Color(0xFF111319),
        surfaceBright = Color(0xFF171A21),
        outline = Color(0xFF8C93A5),
        outlineVariant = Color(0xFF424756),
        inverseSurface = Color(0xFFE3E5ED),
        inverseOnSurface = Color(0xFF2E3138),
        inversePrimary = Color(0xFF2563EB),
        primary = Color(0xFFA9C7FF),
        onPrimary = Color(0xFF002E70),
        primaryContainer = Color(0xFF0049AE),
        onPrimaryContainer = Color(0xFFDAE2FF),
        secondary = Color(0xFFB9C4FF),
        onSecondary = Color(0xFF1F2A5C),
        secondaryContainer = Color(0xFF394678),
        onSecondaryContainer = Color(0xFFDCE1FF),
        tertiary = Color(0xFF7BD5D1),
        onTertiary = Color(0xFF003737),
        tertiaryContainer = Color(0xFF004F52),
        onTertiaryContainer = Color(0xFF9DF2F0),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        shapes = ExpressiveShapes,
    )
}

/** Build tokens from any active scheme (dynamic or baseline). */
fun tokensFromColorScheme(scheme: ColorScheme, dark: Boolean): CourierTokens = CourierTokens(
    dark = dark,
    background = scheme.background,
    onBackground = scheme.onBackground,
    surface = scheme.surface,
    onSurface = scheme.onSurface,
    surfaceVariant = scheme.surfaceVariant,
    onSurfaceVariant = scheme.onSurfaceVariant,
    surfaceContainerLowest = scheme.surfaceContainerLowest,
    surfaceContainerLow = scheme.surfaceContainerLow,
    surfaceContainer = scheme.surfaceContainer,
    surfaceContainerHigh = scheme.surfaceContainerHigh,
    surfaceContainerHighest = scheme.surfaceContainerHighest,
    surfaceDim = scheme.surfaceDim,
    surfaceBright = scheme.surfaceBright,
    outline = scheme.outline,
    outlineVariant = scheme.outlineVariant,
    inverseSurface = scheme.inverseSurface,
    inverseOnSurface = scheme.inverseOnSurface,
    inversePrimary = scheme.inversePrimary,
    primary = scheme.primary,
    onPrimary = scheme.onPrimary,
    primaryContainer = scheme.primaryContainer,
    onPrimaryContainer = scheme.onPrimaryContainer,
    secondary = scheme.secondary,
    onSecondary = scheme.onSecondary,
    secondaryContainer = scheme.secondaryContainer,
    onSecondaryContainer = scheme.onSecondaryContainer,
    tertiary = scheme.tertiary,
    onTertiary = scheme.onTertiary,
    tertiaryContainer = scheme.tertiaryContainer,
    onTertiaryContainer = scheme.onTertiaryContainer,
    error = scheme.error,
    onError = scheme.onError,
    errorContainer = scheme.errorContainer,
    onErrorContainer = scheme.onErrorContainer,
    shapes = ExpressiveShapes,
)

fun CourierTokens.toColorScheme(): ColorScheme {
    val builder = if (dark) ::darkColorScheme else ::lightColorScheme
    return builder(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        inversePrimary = inversePrimary,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onSurface,
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = onSurfaceVariant,
        surfaceTint = primary,
        inverseSurface = inverseSurface,
        inverseOnSurface = inverseOnSurface,
        error = error,
        onError = onError,
        errorContainer = errorContainer,
        onErrorContainer = onErrorContainer,
        outline = outline,
        outlineVariant = outlineVariant,
        scrim = Color.Black,
        surfaceBright = surfaceBright,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceDim = surfaceDim,
        primaryFixed = primaryContainer,
        primaryFixedDim = secondaryContainer,
        onPrimaryFixed = onPrimaryContainer,
        onPrimaryFixedVariant = onPrimaryContainer,
        secondaryFixed = secondaryContainer,
        secondaryFixedDim = tertiaryContainer,
        onSecondaryFixed = onSecondaryContainer,
        onSecondaryFixedVariant = onSecondaryContainer,
        tertiaryFixed = tertiaryContainer,
        tertiaryFixedDim = tertiaryContainer,
        onTertiaryFixed = onTertiaryContainer,
        onTertiaryFixedVariant = onTertiaryContainer,
    )
}

/**
 * Persisted Material You preferences: light/dark/system mode and
 * dynamic (wallpaper) color. (Replaces the previous web theme-style
 * selection; the old "theme-style" key is ignored.)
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
