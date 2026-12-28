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

/** Top-level app mode switched from the header dropdown. */
enum class AppMode { DELIVERY, EARNINGS, ADMIN }

/** In-app language override; SYSTEM follows the device locale. */
enum class AppLanguage { SYSTEM, ENGLISH, INDONESIAN }

fun localeForAppLanguage(language: AppLanguage): java.util.Locale? = when (language) {
    AppLanguage.SYSTEM -> null
    AppLanguage.ENGLISH -> java.util.Locale.forLanguageTag("en")
    AppLanguage.INDONESIAN -> java.util.Locale.forLanguageTag("id")
}

/** Wraps this context with the given locale (for attachBaseContext overrides). */
fun Context.withAppLocale(locale: java.util.Locale): Context {
    val config = android.content.res.Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLocales(android.os.LocaleList(locale))
    return createConfigurationContext(config)
}

/**
 * Reads the persisted language override synchronously (for
 * attachBaseContext, before any Compose theme state exists).
 * The preference key/name must stay in sync with CourierThemeState.
 */
fun readPersistedAppLanguage(context: Context): AppLanguage {
    val prefs = context.applicationContext.getSharedPreferences(
        "courier_theme", Context.MODE_PRIVATE,
    )
    return runCatching {
        AppLanguage.valueOf(prefs.getString("app_language", null).orEmpty())
    }.getOrDefault(AppLanguage.SYSTEM)
}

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


/**
 * Selectable Material You color palettes. Each palette defines a full
 * light scheme and a full dark scheme (primary / secondary / tertiary
 * tonal roles); neutral surface containers are derived by tinting a
 * neutral ramp toward the palette primary, so every palette works in
 * both light and dark mode. BLUE keeps the original baseline scheme
 * exactly (see the special case in [tokensFor]).
 */
enum class ColorPalette(
    private val spec: PaletteSpec,
) {
    BLUE(
        PaletteSpec(
            lightPrimary = Color(0xFF2563EB), lightOnPrimary = Color.White,
            lightPrimaryContainer = Color(0xFFDAE2FF), lightOnPrimaryContainer = Color(0xFF00276E),
            lightSecondary = Color(0xFF55608A), lightOnSecondary = Color.White,
            lightSecondaryContainer = Color(0xFFDCE1FF), lightOnSecondaryContainer = Color(0xFF131B3C),
            lightTertiary = Color(0xFF006A6E), lightOnTertiary = Color.White,
            lightTertiaryContainer = Color(0xFF9DF2F0), lightOnTertiaryContainer = Color(0xFF00201F),
            darkPrimary = Color(0xFFA9C7FF), darkOnPrimary = Color(0xFF002E70),
            darkPrimaryContainer = Color(0xFF0049AE), darkOnPrimaryContainer = Color(0xFFDAE2FF),
            darkSecondary = Color(0xFFB9C4FF), darkOnSecondary = Color(0xFF1F2A5C),
            darkSecondaryContainer = Color(0xFF394678), darkOnSecondaryContainer = Color(0xFFDCE1FF),
            darkTertiary = Color(0xFF7BD5D1), darkOnTertiary = Color(0xFF003737),
            darkTertiaryContainer = Color(0xFF004F52), darkOnTertiaryContainer = Color(0xFF9DF2F0),
        ),
    ),
    VIOLET(
        PaletteSpec(
            lightPrimary = Color(0xFF6750A4), lightOnPrimary = Color.White,
            lightPrimaryContainer = Color(0xFFEADDFF), lightOnPrimaryContainer = Color(0xFF21005D),
            lightSecondary = Color(0xFF625B71), lightOnSecondary = Color.White,
            lightSecondaryContainer = Color(0xFFE8DEF8), lightOnSecondaryContainer = Color(0xFF1D192B),
            lightTertiary = Color(0xFF7D5260), lightOnTertiary = Color.White,
            lightTertiaryContainer = Color(0xFFFFD8E4), lightOnTertiaryContainer = Color(0xFF31111D),
            darkPrimary = Color(0xFFD0BCFF), darkOnPrimary = Color(0xFF381E72),
            darkPrimaryContainer = Color(0xFF4F378B), darkOnPrimaryContainer = Color(0xFFEADDFF),
            darkSecondary = Color(0xFFCCC2DC), darkOnSecondary = Color(0xFF332D41),
            darkSecondaryContainer = Color(0xFF4A4458), darkOnSecondaryContainer = Color(0xFFE8DEF8),
            darkTertiary = Color(0xFFEFB8C8), darkOnTertiary = Color(0xFF492532),
            darkTertiaryContainer = Color(0xFF633B48), darkOnTertiaryContainer = Color(0xFFFFD8E4),
        ),
    ),
    TEAL(
        PaletteSpec(
            lightPrimary = Color(0xFF006A6A), lightOnPrimary = Color.White,
            lightPrimaryContainer = Color(0xFFA7F1F1), lightOnPrimaryContainer = Color(0xFF002020),
            lightSecondary = Color(0xFF4A6365), lightOnSecondary = Color.White,
            lightSecondaryContainer = Color(0xFFCEE9EA), lightOnSecondaryContainer = Color(0xFF071F20),
            lightTertiary = Color(0xFF006C48), lightOnTertiary = Color.White,
            lightTertiaryContainer = Color(0xFF9DF2C2), lightOnTertiaryContainer = Color(0xFF002111),
            darkPrimary = Color(0xFF82DFDB), darkOnPrimary = Color(0xFF003737),
            darkPrimaryContainer = Color(0xFF004F52), darkOnPrimaryContainer = Color(0xFF9DF2F0),
            darkSecondary = Color(0xFFACE0E2), darkOnSecondary = Color(0xFF1C3536),
            darkSecondaryContainer = Color(0xFF334B4C), darkOnSecondaryContainer = Color(0xFFCEE9EA),
            darkTertiary = Color(0xFF7BDDA8), darkOnTertiary = Color(0xFF00391E),
            darkTertiaryContainer = Color(0xFF004D33), darkOnTertiaryContainer = Color(0xFF9DF2C2),
        ),
    ),
    AMBER(
        PaletteSpec(
            lightPrimary = Color(0xFF9A5000), lightOnPrimary = Color.White,
            lightPrimaryContainer = Color(0xFFFFDBA8), lightOnPrimaryContainer = Color(0xFF2C1600),
            lightSecondary = Color(0xFF7A5A3A), lightOnSecondary = Color.White,
            lightSecondaryContainer = Color(0xFFFFE0C2), lightOnSecondaryContainer = Color(0xFF291703),
            lightTertiary = Color(0xFF77536D), lightOnTertiary = Color.White,
            lightTertiaryContainer = Color(0xFFFFD8E8), lightOnTertiaryContainer = Color(0xFF301323),
            darkPrimary = Color(0xFFFFB877), darkOnPrimary = Color(0xFF4F2A00),
            darkPrimaryContainer = Color(0xFF783800), darkOnPrimaryContainer = Color(0xFFFFDCB9),
            darkSecondary = Color(0xFFE3C09A), darkOnSecondary = Color(0xFF3E2A15),
            darkSecondaryContainer = Color(0xFF57432C), darkOnSecondaryContainer = Color(0xFFFFE0C2),
            darkTertiary = Color(0xFFE2B8D4), darkOnTertiary = Color(0xFF44263B),
            darkTertiaryContainer = Color(0xFF5F3A54), darkOnTertiaryContainer = Color(0xFFFFD8E8),
        ),
    ),
    ROSE(
        PaletteSpec(
            lightPrimary = Color(0xFF9E2A5F), lightOnPrimary = Color.White,
            lightPrimaryContainer = Color(0xFFFFD9E1), lightOnPrimaryContainer = Color(0xFF3D001B),
            lightSecondary = Color(0xFF7E5564), lightOnSecondary = Color.White,
            lightSecondaryContainer = Color(0xFFFFDCE6), lightOnSecondaryContainer = Color(0xFF2B111E),
            lightTertiary = Color(0xFF7E5625), lightOnTertiary = Color.White,
            lightTertiaryContainer = Color(0xFFFFDDBE), lightOnTertiaryContainer = Color(0xFF2B1700),
            darkPrimary = Color(0xFFFFB0C6), darkOnPrimary = Color(0xFF5E1133),
            darkPrimaryContainer = Color(0xFF7E2549), darkOnPrimaryContainer = Color(0xFFFFD9E1),
            darkSecondary = Color(0xFFEFB9CC), darkOnSecondary = Color(0xFF412632),
            darkSecondaryContainer = Color(0xFF5A3A47), darkOnSecondaryContainer = Color(0xFFFFDCE6),
            darkTertiary = Color(0xFFFFC08A), darkOnTertiary = Color(0xFF472A00),
            darkTertiaryContainer = Color(0xFF653C0D), darkOnTertiaryContainer = Color(0xFFFFDDBE),
        ),
    );

    fun primaryContainerFor(dark: Boolean): Color =
        if (dark) spec.darkPrimaryContainer else spec.lightPrimaryContainer
    fun onPrimaryContainerFor(dark: Boolean): Color =
        if (dark) spec.darkOnPrimaryContainer else spec.lightOnPrimaryContainer
    fun secondaryContainerFor(dark: Boolean): Color =
        if (dark) spec.darkSecondaryContainer else spec.lightSecondaryContainer
    fun tertiaryContainerFor(dark: Boolean): Color =
        if (dark) spec.darkTertiaryContainer else spec.lightTertiaryContainer

    fun primaryFor(dark: Boolean): Color = if (dark) spec.darkPrimary else spec.lightPrimary
    fun onPrimaryFor(dark: Boolean): Color = if (dark) spec.darkOnPrimary else spec.lightOnPrimary
    fun secondaryFor(dark: Boolean): Color = if (dark) spec.darkSecondary else spec.lightSecondary
    fun tertiaryFor(dark: Boolean): Color = if (dark) spec.darkTertiary else spec.lightTertiary

    fun tokensFor(dark: Boolean): CourierTokens = paletteTokens(spec, dark)
}

private data class PaletteSpec(
    val lightPrimary: Color, val lightOnPrimary: Color,
    val lightPrimaryContainer: Color, val lightOnPrimaryContainer: Color,
    val lightSecondary: Color, val lightOnSecondary: Color,
    val lightSecondaryContainer: Color, val lightOnSecondaryContainer: Color,
    val lightTertiary: Color, val lightOnTertiary: Color,
    val lightTertiaryContainer: Color, val lightOnTertiaryContainer: Color,
    val darkPrimary: Color, val darkOnPrimary: Color,
    val darkPrimaryContainer: Color, val darkOnPrimaryContainer: Color,
    val darkSecondary: Color, val darkOnSecondary: Color,
    val darkSecondaryContainer: Color, val darkOnSecondaryContainer: Color,
    val darkTertiary: Color, val darkOnTertiary: Color,
    val darkTertiaryContainer: Color, val darkOnTertiaryContainer: Color,
)

/**
 * Builds a full Material You token set from a palette spec: the spec's
 * tonal roles plus neutral containers tinted toward the primary (and
 * outlines toward the secondary), in light or dark mode.
 */
private fun paletteTokens(spec: PaletteSpec, dark: Boolean): CourierTokens {
    val primary = if (dark) spec.darkPrimary else spec.lightPrimary
    val secondary = if (dark) spec.darkSecondary else spec.lightSecondary
    val tertiary = if (dark) spec.darkTertiary else spec.lightTertiary
    fun tint(base: Color, toward: Color, fraction: Float): Color =
        androidx.compose.ui.graphics.lerp(base, toward, fraction)

    val lightBackground = tint(Color.White, spec.lightPrimary, 0.09f)
    val lightOn = tint(Color(0xFF1B1B1F), spec.lightPrimary, 0.10f)
    val darkBackground = tint(Color(0xFF101014), spec.darkPrimary, 0.12f)
    val darkOn = tint(Color(0xFFE7E7EA), spec.darkPrimary, 0.08f)

    return if (!dark) {
        CourierTokens(
            dark = false,
            background = lightBackground, onBackground = lightOn,
            surface = lightBackground, onSurface = lightOn,
            surfaceVariant = tint(Color(0xFFE2E2E2), spec.lightSecondary, 0.32f),
            onSurfaceVariant = tint(Color(0xFF3F3F46), spec.lightSecondary, 0.28f),
            surfaceContainerLowest = Color.White,
            surfaceContainerLow = tint(Color.White, primary, 0.025f),
            surfaceContainer = tint(Color.White, primary, 0.05f),
            surfaceContainerHigh = tint(Color.White, primary, 0.08f),
            surfaceContainerHighest = tint(Color.White, primary, 0.12f),
            surfaceDim = tint(Color.White, primary, 0.16f),
            surfaceBright = tint(Color.White, spec.lightPrimary, 0.04f),
            outline = tint(Color(0xFF757575), secondary, 0.30f),
            outlineVariant = tint(Color(0xFFC6C6C6), secondary, 0.25f),
            inverseSurface = darkBackground, inverseOnSurface = darkOn,
            inversePrimary = spec.darkPrimary,
            primary = spec.lightPrimary, onPrimary = spec.lightOnPrimary,
            primaryContainer = spec.lightPrimaryContainer,
            onPrimaryContainer = spec.lightOnPrimaryContainer,
            secondary = spec.lightSecondary, onSecondary = spec.lightOnSecondary,
            secondaryContainer = spec.lightSecondaryContainer,
            onSecondaryContainer = spec.lightOnSecondaryContainer,
            tertiary = spec.lightTertiary, onTertiary = spec.lightOnTertiary,
            tertiaryContainer = spec.lightTertiaryContainer,
            onTertiaryContainer = spec.lightOnTertiaryContainer,
            error = Color(0xFFBA1A1A), onError = Color.White,
            errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF93000A),
            shapes = ExpressiveShapes,
        )
    } else {
        CourierTokens(
            dark = true,
            background = darkBackground, onBackground = darkOn,
            surface = darkBackground, onSurface = darkOn,
            surfaceVariant = tint(Color(0xFF2E2E33), secondary, 0.18f),
            onSurfaceVariant = tint(Color(0xFFC9C9CF), secondary, 0.12f),
            surfaceContainerLowest = tint(Color(0xFF0A0A0D), primary, 0.08f),
            surfaceContainerLow = tint(Color(0xFF16161A), primary, 0.10f),
            surfaceContainer = tint(Color(0xFF1B1B20), primary, 0.13f),
            surfaceContainerHigh = tint(Color(0xFF232329), primary, 0.16f),
            surfaceContainerHighest = tint(Color(0xFF2E2E35), primary, 0.18f),
            surfaceDim = darkBackground,
            surfaceBright = tint(Color(0xFF1E1E24), primary, 0.14f),
            outline = tint(Color(0xFF8F8F96), secondary, 0.25f),
            outlineVariant = tint(Color(0xFF45454C), secondary, 0.20f),
            inverseSurface = lightBackground, inverseOnSurface = lightOn,
            inversePrimary = spec.lightPrimary,
            primary = spec.darkPrimary, onPrimary = spec.darkOnPrimary,
            primaryContainer = spec.darkPrimaryContainer,
            onPrimaryContainer = spec.darkOnPrimaryContainer,
            secondary = spec.darkSecondary, onSecondary = spec.darkOnSecondary,
            secondaryContainer = spec.darkSecondaryContainer,
            onSecondaryContainer = spec.darkOnSecondaryContainer,
            tertiary = spec.darkTertiary, onTertiary = spec.darkOnTertiary,
            tertiaryContainer = spec.darkTertiaryContainer,
            onTertiaryContainer = spec.darkOnTertiaryContainer,
            error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
            shapes = ExpressiveShapes,
        )
    }
}

/** Single baseline brand scheme used when dynamic color is unavailable/off. */
fun tokensFor(dark: Boolean): CourierTokens = tokensFor(dark, ColorPalette.BLUE)

fun tokensFor(dark: Boolean, palette: ColorPalette): CourierTokens {
    if (palette != ColorPalette.BLUE) return palette.tokensFor(dark)
    return if (!dark) {
    CourierTokens(
        dark = false,
        background = Color(0xFFE9EDF9),
        onBackground = Color(0xFF191C20),
        surface = Color(0xFFE9EDF9),
        onSurface = Color(0xFF191C20),
        surfaceVariant = Color(0xFFDCE1EE),
        onSurfaceVariant = Color(0xFF454B5C),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF5F7FD),
        surfaceContainer = Color(0xFFEEF1FA),
        surfaceContainerHigh = Color(0xFFE5E9F5),
        surfaceContainerHighest = Color(0xFFDDE3F1),
        surfaceDim = Color(0xFFD3D9EA),
        surfaceBright = Color(0xFFF6F8FE),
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
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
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
    initialPalette: ColorPalette,
    initialFontScale: Float,
    initialLanguage: AppLanguage,
    initialAppMode: AppMode,
) {
    var mode by mutableStateOf(initialMode)
        private set
    var dynamicColor by mutableStateOf(initialDynamicColor)
        private set
    var palette by mutableStateOf(initialPalette)
        private set
    /** User text-size multiplier (1.0 / 1.15 / 1.3) applied via LocalDensity. */
    var fontScale by mutableStateOf(initialFontScale)
        private set
    var language by mutableStateOf(initialLanguage)
        private set
    var appMode by mutableStateOf(initialAppMode)
        private set

    fun updateMode(newMode: ThemeMode) {
        mode = newMode
        prefs.edit().putString(KEY_MODE, newMode.name).apply()
    }

    fun updateDynamicColor(enabled: Boolean) {
        dynamicColor = enabled
        prefs.edit().putBoolean(KEY_DYNAMIC, enabled).apply()
    }

    fun updateFontScale(scale: Float) {
        fontScale = scale
        prefs.edit().putFloat(KEY_FONT_SCALE, scale).apply()
    }

    fun updateAppMode(newMode: AppMode) {
        appMode = newMode
        prefs.edit().putString(KEY_APP_MODE, newMode.name).apply()
    }

    fun updateLanguage(newLanguage: AppLanguage) {
        language = newLanguage
        prefs.edit().putString(KEY_LANGUAGE, newLanguage.name).apply()
    }

    fun updatePalette(newPalette: ColorPalette) {
        palette = newPalette
        prefs.edit().putString(KEY_PALETTE, newPalette.name).apply()
    }

    companion object {
        private const val PREFS = "courier_theme"
        private const val KEY_MODE = "theme"
        private const val KEY_DYNAMIC = "dynamic_color"
        private const val KEY_PALETTE = "color_palette"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_APP_MODE = "app_mode"

        fun read(context: Context): CourierThemeState {
            val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val mode = runCatching {
                ThemeMode.valueOf(prefs.getString(KEY_MODE, null).orEmpty())
            }.getOrDefault(ThemeMode.SYSTEM)
            val dynamic = prefs.getBoolean(KEY_DYNAMIC, true)
            val palette = runCatching {
                ColorPalette.valueOf(prefs.getString(KEY_PALETTE, null).orEmpty())
            }.getOrDefault(ColorPalette.BLUE)
            val fontScale = prefs.getFloat(KEY_FONT_SCALE, 1f).coerceIn(0.85f, 1.5f)
            val language = runCatching {
                AppLanguage.valueOf(prefs.getString(KEY_LANGUAGE, null).orEmpty())
            }.getOrDefault(AppLanguage.SYSTEM)
            val appMode = runCatching {
                AppMode.valueOf(prefs.getString(KEY_APP_MODE, null).orEmpty())
            }.getOrDefault(AppMode.DELIVERY)
            return CourierThemeState(prefs, mode, dynamic, palette, fontScale, language, appMode)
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
