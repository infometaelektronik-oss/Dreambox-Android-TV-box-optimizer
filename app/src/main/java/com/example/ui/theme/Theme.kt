package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

@OptIn(ExperimentalTvMaterial3Api::class)
private val TvDarkColorScheme = darkColorScheme(
    primary = TvColors.FocusCyan,
    onPrimary = TvColors.Background,
    primaryContainer = TvColors.PrimaryContainer,
    onPrimaryContainer = TvColors.TextPrimary,
    secondary = TvColors.PrimaryBlue,
    onSecondary = TvColors.Background,
    secondaryContainer = TvColors.SurfaceVariant,
    onSecondaryContainer = TvColors.TextPrimary,
    background = TvColors.Background,
    onBackground = TvColors.TextPrimary,
    surface = TvColors.Surface,
    onSurface = TvColors.TextPrimary,
    surfaceVariant = TvColors.SurfaceVariant,
    onSurfaceVariant = TvColors.TextSecondary,
    error = TvColors.ErrorRed,
    onError = TvColors.TextPrimary,
    border = TvColors.BorderSubtle
)

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvOptimizerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        typography = TvTypography,
        content = content
    )
}
