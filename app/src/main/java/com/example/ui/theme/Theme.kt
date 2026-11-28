package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ReportKitMonochromeColorScheme = darkColorScheme(
    primary = PureWhite,
    onPrimary = AmoledBlack,
    primaryContainer = SurfaceElevated,
    onPrimaryContainer = PureWhite,
    secondary = SoftWhite,
    onSecondary = AmoledBlack,
    secondaryContainer = SurfaceElevated,
    onSecondaryContainer = PureWhite,
    tertiary = PureWhite,
    onTertiary = AmoledBlack,
    background = AmoledBlack,
    onBackground = PureWhite,
    surface = SurfaceCard,
    onSurface = PureWhite,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = MutedGray,
    surfaceContainerLowest = AmoledBlack,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceHighest,
    surfaceContainerHighest = SurfaceHighest,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = CrimsonAlert,
    onError = PureWhite,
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
        colorScheme = ReportKitMonochromeColorScheme,
        typography = ReportKitTypography,
        shapes = ReportKitShapes,
        content = content
    )
}
