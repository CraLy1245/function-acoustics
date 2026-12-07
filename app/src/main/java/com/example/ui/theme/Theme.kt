package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SonifyExtendedColors(
    val isDark: Boolean,
    val border: Color,
    val rimHighlight: Color,
    val glassSurface: Color,
    val glassElevated: Color,
    val subtleSurface: Color,
    val scopeBg: Color,
    val scopeBgBottom: Color,
    val scopeGrid: Color,
    val scopeAxis: Color,
    val scopeText: Color,
    val accentGlow: Color,
    val signalAmber: Color,
    val signalCoral: Color,
    val signalCobalt: Color,
    val signalViolet: Color,
    val syntaxNumber: Color,
    val syntaxFunction: Color,
    val syntaxVariable: Color,
    val syntaxOperator: Color
)

val LocalSonifyColors = staticCompositionLocalOf {
    SonifyExtendedColors(
        isDark = true,
        border = CosmicBorder,
        rimHighlight = CosmicRimTop,
        glassSurface = CosmicSurface,
        glassElevated = CosmicSurfaceElevated,
        subtleSurface = CosmicSurfaceVariant,
        scopeBg = OledScopeBg,
        scopeBgBottom = OledScopeBgBottom,
        scopeGrid = OledScopeGrid,
        scopeAxis = OledScopeAxis,
        scopeText = OledScopeText,
        accentGlow = SignalTealGlow,
        signalAmber = SignalAmber,
        signalCoral = SignalCoral,
        signalCobalt = SignalCobalt,
        signalViolet = SignalViolet,
        syntaxNumber = SyntaxNumberDark,
        syntaxFunction = SyntaxFunctionDark,
        syntaxVariable = SyntaxVariableDark,
        syntaxOperator = SyntaxOperatorDark
    )
}

private val FrostLightColorScheme = lightColorScheme(
    primary = SignalCobalt,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE9FF),
    onPrimaryContainer = Color(0xFF0A2C6B),
    secondary = SignalTeal,
    onSecondary = Color(0xFF041D1A),
    secondaryContainer = FrostSurfaceVariant,
    onSecondaryContainer = FrostInkPrimary,
    tertiary = SignalViolet,
    onTertiary = Color.White,
    background = FrostBackground,
    onBackground = FrostInkPrimary,
    surface = FrostSurfaceElevated,
    onSurface = FrostInkPrimary,
    surfaceVariant = FrostSurfaceVariant,
    onSurfaceVariant = FrostInkSecondary,
    outline = FrostBorder,
    outlineVariant = Color(0xFFDCE5F5),
    error = SignalCoral,
    onError = Color.White
)

private val CosmicDarkColorScheme = darkColorScheme(
    primary = SignalTealGlow,
    onPrimary = Color(0xFF041B19),
    primaryContainer = Color(0xFF10333B),
    onPrimaryContainer = SignalTealGlow,
    secondary = SignalViolet,
    onSecondary = Color(0xFF140A2E),
    secondaryContainer = CosmicSurfaceVariant,
    onSecondaryContainer = CosmicInkPrimary,
    tertiary = SignalCobalt,
    onTertiary = Color.White,
    background = CosmicBackground,
    onBackground = CosmicInkPrimary,
    surface = CosmicSurfaceElevated,
    onSurface = CosmicInkPrimary,
    surfaceVariant = CosmicSurfaceVariant,
    onSurfaceVariant = CosmicInkSecondary,
    outline = CosmicBorder,
    outlineVariant = Color(0xFF1F2B44),
    error = SignalCoral,
    onError = Color.White
)

val SonifyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SonifyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val animSpec = tween<Color>(durationMillis = 260)
    val baseScheme = if (darkTheme) CosmicDarkColorScheme else FrostLightColorScheme

    val animBg by animateColorAsState(baseScheme.background, animSpec, label = "themeBg")
    val animOnBg by animateColorAsState(baseScheme.onBackground, animSpec, label = "themeOnBg")
    val animSurface by animateColorAsState(baseScheme.surface, animSpec, label = "themeSurface")
    val animOnSurface by animateColorAsState(baseScheme.onSurface, animSpec, label = "themeOnSurface")
    val animSurfaceVar by animateColorAsState(baseScheme.surfaceVariant, animSpec, label = "themeSurfVar")
    val animOnSurfaceVar by animateColorAsState(baseScheme.onSurfaceVariant, animSpec, label = "themeOnSurfVar")
    val animOutline by animateColorAsState(baseScheme.outline, animSpec, label = "themeOutline")

    val colorScheme = baseScheme.copy(
        background = animBg,
        onBackground = animOnBg,
        surface = animSurface,
        onSurface = animOnSurface,
        surfaceVariant = animSurfaceVar,
        onSurfaceVariant = animOnSurfaceVar,
        outline = animOutline
    )

    val animBorder by animateColorAsState(if (darkTheme) CosmicBorder else FrostBorder, animSpec, label = "extBorder")
    val animRim by animateColorAsState(if (darkTheme) CosmicRimTop else FrostRimTop, animSpec, label = "extRim")
    val animGlass by animateColorAsState(if (darkTheme) CosmicSurface else FrostSurface, animSpec, label = "extGlass")
    val animGlassEl by animateColorAsState(if (darkTheme) CosmicSurfaceElevated else FrostSurfaceElevated, animSpec, label = "extGlassEl")
    val animSubtle by animateColorAsState(if (darkTheme) CosmicSurfaceVariant else FrostSurfaceVariant, animSpec, label = "extSubtle")

    val extended = SonifyExtendedColors(
        isDark = darkTheme,
        border = animBorder,
        rimHighlight = animRim,
        glassSurface = animGlass,
        glassElevated = animGlassEl,
        subtleSurface = animSubtle,
        scopeBg = OledScopeBg,
        scopeBgBottom = OledScopeBgBottom,
        scopeGrid = OledScopeGrid,
        scopeAxis = OledScopeAxis,
        scopeText = OledScopeText,
        accentGlow = if (darkTheme) SignalTealGlow else SignalTeal,
        signalAmber = SignalAmber,
        signalCoral = SignalCoral,
        signalCobalt = SignalCobalt,
        signalViolet = SignalViolet,
        syntaxNumber = if (darkTheme) SyntaxNumberDark else SyntaxNumberLight,
        syntaxFunction = if (darkTheme) SyntaxFunctionDark else SyntaxFunctionLight,
        syntaxVariable = if (darkTheme) SyntaxVariableDark else SyntaxVariableLight,
        syntaxOperator = if (darkTheme) SyntaxOperatorDark else SyntaxOperatorLight
    )

    CompositionLocalProvider(LocalSonifyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonifyTypography,
            shapes = SonifyShapes,
            content = content
        )
    }
}
