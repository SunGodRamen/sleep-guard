package dev.ra.sleepguard.ui.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Typography

@Composable
fun SleepGuardTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colors = wearColorPalette,
        typography = WearTypography,
        content = content
    )
}

private val wearColorPalette = Colors(
    primary = WearColors.primary,
    primaryVariant = WearColors.primaryVariant,
    secondary = WearColors.secondary,
    secondaryVariant = WearColors.secondaryVariant,
    background = WearColors.background,
    surface = WearColors.surface,
    onPrimary = WearColors.onPrimary,
    onSecondary = WearColors.onSecondary,
    onBackground = WearColors.onBackground,
    onSurface = WearColors.onSurface,
)
