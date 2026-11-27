package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ReportKitDarkColorScheme = darkColorScheme(
    primary = CyanAccent,
    onPrimary = AmoledBlack,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanAccent,
    secondary = CyanSoft,
    onSecondary = AmoledBlack,
    secondaryContainer = SurfaceHighest,
    onSecondaryContainer = TextPrimary,
    tertiary = EmeraldSafe,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = SurfaceHighest,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = CrimsonAlert,
    onError = TextPrimary,
    errorContainer = CrimsonContainer,
    onErrorContainer = CrimsonAlert
)

val ReportKitShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun ReportKitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ReportKitDarkColorScheme,
        typography = ReportKitTypography,
        shapes = ReportKitShapes,
        content = content
    )
}
