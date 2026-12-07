package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SonifyExtendedColors(
    val border: Color,
    val subtleSurface: Color,
    val scopeBg: Color,
    val scopeGrid: Color,
    val scopeAxis: Color,
    val scopeText: Color,
    val accentGlow: Color,
    val signalAmber: Color,
    val signalCoral: Color,
    val signalCobalt: Color,
    val syntaxNumber: Color,
    val syntaxFunction: Color,
    val syntaxVariable: Color,
    val syntaxOperator: Color
)

val LocalSonifyColors = staticCompositionLocalOf {
    SonifyExtendedColors(
        border = CeramicBorder,
        subtleSurface = CeramicSurfaceVariant,
        scopeBg = OledScopeBg,
        scopeGrid = OledScopeGrid,
        scopeAxis = OledScopeAxis,
        scopeText = OledScopeText,
        accentGlow = SignalTealGlow,
        signalAmber = SignalAmber,
        signalCoral = SignalCoral,
        signalCobalt = SignalCobalt,
        syntaxNumber = SyntaxNumberLight,
        syntaxFunction = SyntaxFunctionLight,
        syntaxVariable = SyntaxVariableLight,
        syntaxOperator = SyntaxOperatorLight
    )
}

private val CeramicLightColorScheme = lightColorScheme(
    primary = CeramicInkPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0F5F0),
    onPrimaryContainer = Color(0xFF004D40),
    secondary = SignalTeal,
    onSecondary = Color(0xFF061613),
    secondaryContainer = CeramicSurfaceVariant,
    onSecondaryContainer = CeramicInkPrimary,
    tertiary = SignalCobalt,
    onTertiary = Color.White,
    background = CeramicBackground,
    onBackground = CeramicInkPrimary,
    surface = CeramicSurface,
    onSurface = CeramicInkPrimary,
    surfaceVariant = CeramicSurfaceVariant,
    onSurfaceVariant = CeramicInkSecondary,
    outline = CeramicBorder,
    outlineVariant = Color(0xFFE4E5E0),
    error = SignalCoral,
    onError = Color.White
)

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = SignalTealGlow,
    onPrimary = Color(0xFF051A16),
    primaryContainer = Color(0xFF0D2E29),
    onPrimaryContainer = SignalTealGlow,
    secondary = SignalAmber,
    onSecondary = Color(0xFF1F1400),
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = ObsidianInkPrimary,
    tertiary = SignalCobalt,
    onTertiary = Color.White,
    background = ObsidianBackground,
    onBackground = ObsidianInkPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianInkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianInkSecondary,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1F242E),
    error = SignalCoral,
    onError = Color.White
)

val SonifyShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun SonifyTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ObsidianDarkColorScheme else CeramicLightColorScheme
    val extended = if (darkTheme) {
        SonifyExtendedColors(
            border = ObsidianBorder,
            subtleSurface = ObsidianSurfaceVariant,
            scopeBg = OledScopeBg,
            scopeGrid = OledScopeGrid,
            scopeAxis = OledScopeAxis,
            scopeText = OledScopeText,
            accentGlow = SignalTealGlow,
            signalAmber = SignalAmber,
            signalCoral = SignalCoral,
            signalCobalt = SignalCobalt,
            syntaxNumber = SyntaxNumberDark,
            syntaxFunction = SyntaxFunctionDark,
            syntaxVariable = SyntaxVariableDark,
            syntaxOperator = SyntaxOperatorDark
        )
    } else {
        SonifyExtendedColors(
            border = CeramicBorder,
            subtleSurface = CeramicSurfaceVariant,
            scopeBg = OledScopeBg,
            scopeGrid = OledScopeGrid,
            scopeAxis = OledScopeAxis,
            scopeText = OledScopeText,
            accentGlow = SignalTealGlow,
            signalAmber = SignalAmber,
            signalCoral = SignalCoral,
            signalCobalt = SignalCobalt,
            syntaxNumber = SyntaxNumberLight,
            syntaxFunction = SyntaxFunctionLight,
            syntaxVariable = SyntaxVariableLight,
            syntaxOperator = SyntaxOperatorLight
        )
    }

    CompositionLocalProvider(LocalSonifyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SonifyTypography,
            shapes = SonifyShapes,
            content = content
        )
    }
}
