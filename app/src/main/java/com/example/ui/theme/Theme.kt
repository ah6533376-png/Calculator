package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CalculatorDarkColorScheme = darkColorScheme(
    primary = CalcEqualsSurface,
    onPrimary = CalcEqualsContent,
    primaryContainer = CalcOperatorSurface,
    onPrimaryContainer = CalcOperatorContent,
    secondary = CalcUtilitySurface,
    onSecondary = CalcUtilityContent,
    secondaryContainer = CalcHiddenChipSurface,
    onSecondaryContainer = CalcHiddenChipContent,
    tertiary = CalcClearSurface,
    onTertiary = CalcClearContent,
    background = CalcBackground,
    onBackground = CalcTextPrimary,
    surface = CalcDisplaySurface,
    onSurface = CalcTextPrimary,
    surfaceVariant = CalcDigitSurface,
    onSurfaceVariant = CalcTextSecondary,
    surfaceContainerLowest = CalcBackground,
    surfaceContainerLow = CalcDisplaySurface,
    surfaceContainer = CalcHiddenStripSurface,
    surfaceContainerHigh = CalcDigitSurface,
    surfaceContainerHighest = CalcDisplaySurfaceElevated,
    outline = CalcHiddenChipBorder,
    outlineVariant = CalcDivider,
    error = CalcErrorText,
    onError = CalcClearSurface
)

private val CalculatorShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun CalculatorTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CalculatorDarkColorScheme,
        typography = CalculatorTypography,
        shapes = CalculatorShapes,
        content = content
    )
}
