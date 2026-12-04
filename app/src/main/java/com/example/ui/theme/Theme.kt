package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode {
    AUTO,
    LIGHT,
    DARK
}

@Immutable
data class FocusGlassColors(
    val isDark: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val ambientGlow: Color,
    val glassFill: Color,
    val glassFillElevated: Color,
    val glassBorder: Color,
    val glassHighlightTop: Color,
    val mintTintFill: Color,
    val mintTintBorder: Color,
    val dangerFill: Color,
    val dangerBorder: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val trackColor: Color,
    val chartWastedTop: Color,
    val chartWastedBottom: Color,
    val bottomBarFill: Color
)

private val DarkGlassColors = FocusGlassColors(
    isDark = true,
    bgTop = DarkBgTop,
    bgBottom = DarkBgBottom,
    ambientGlow = DarkGlowTeal,
    glassFill = Color.White.copy(alpha = 0.065f),
    glassFillElevated = Color.White.copy(alpha = 0.10f),
    glassBorder = Color.White.copy(alpha = 0.12f),
    glassHighlightTop = Color.White.copy(alpha = 0.20f),
    mintTintFill = FocusMint.copy(alpha = 0.14f),
    mintTintBorder = FocusMint.copy(alpha = 0.40f),
    dangerFill = FocusDangerFillDark.copy(alpha = 0.85f),
    dangerBorder = FocusDanger.copy(alpha = 0.65f),
    textPrimary = DarkTextPrimary,
    textMuted = DarkTextMuted,
    trackColor = Color.White.copy(alpha = 0.10f),
    chartWastedTop = Color(0xFF758785),
    chartWastedBottom = Color(0xFF41504E),
    bottomBarFill = Color(0xFF0D1D1B).copy(alpha = 0.88f)
)

private val LightGlassColors = FocusGlassColors(
    isDark = false,
    bgTop = LightBgTop,
    bgBottom = LightBgBottom,
    ambientGlow = LightGlowTeal,
    glassFill = Color.White.copy(alpha = 0.72f),
    glassFillElevated = Color.White.copy(alpha = 0.88f),
    glassBorder = FocusMintDeep.copy(alpha = 0.16f),
    glassHighlightTop = Color.White.copy(alpha = 0.95f),
    mintTintFill = FocusMint.copy(alpha = 0.18f),
    mintTintBorder = FocusMintDeep.copy(alpha = 0.40f),
    dangerFill = FocusDangerFillLight,
    dangerBorder = FocusDanger.copy(alpha = 0.55f),
    textPrimary = LightTextPrimary,
    textMuted = LightTextMuted,
    trackColor = FocusMintDeep.copy(alpha = 0.12f),
    chartWastedTop = Color(0xFF8CA09C),
    chartWastedBottom = Color(0xFF657975),
    bottomBarFill = Color.White.copy(alpha = 0.86f)
)

val LocalFocusGlassColors = staticCompositionLocalOf { DarkGlassColors }

private val FocusDarkColorScheme = darkColorScheme(
    primary = FocusMint,
    onPrimary = FocusOnMint,
    secondary = FocusMintBright,
    onSecondary = FocusOnMint,
    tertiary = FocusWarningFlame,
    background = DarkBgTop,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF142825),
    onSurfaceVariant = DarkTextMuted,
    error = FocusDanger,
    onError = Color.White,
    outline = Color.White.copy(alpha = 0.14f)
)

private val FocusLightColorScheme = lightColorScheme(
    primary = FocusMint,
    onPrimary = FocusOnMint,
    secondary = FocusMintDeep,
    onSecondary = Color.White,
    tertiary = FocusWarningFlame,
    background = LightBgTop,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFDCEEE9),
    onSurfaceVariant = LightTextMuted,
    error = FocusDanger,
    onError = Color.White,
    outline = FocusMintDeep.copy(alpha = 0.18f)
)

private val FocusShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun FocusTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    isBengali: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) FocusDarkColorScheme else FocusLightColorScheme
    val glassColors = if (darkTheme) DarkGlassColors else LightGlassColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
    }

    CompositionLocalProvider(LocalFocusGlassColors provides glassColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = focusTypography(isBengali),
            shapes = FocusShapes,
            content = content
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
