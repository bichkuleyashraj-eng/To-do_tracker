package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = SagePrimary,
    onPrimary = SageOnPrimary,
    primaryContainer = SagePrimaryContainer,
    onPrimaryContainer = SageOnPrimaryContainer,
    secondary = TerracottaSecondary,
    onSecondary = TerracottaOnSecondary,
    secondaryContainer = TerracottaSecondaryContainer,
    onSecondaryContainer = TerracottaOnSecondaryContainer,
    tertiary = MilestoneAmber,
    onTertiary = MilestoneOnTertiary,
    tertiaryContainer = MilestoneContainer,
    onTertiaryContainer = MilestoneOnContainer,
    background = BotanicalBackground,
    onBackground = BotanicalOnBackground,
    surface = BotanicalSurface,
    onSurface = BotanicalOnSurface,
    surfaceVariant = BotanicalSurfaceVariant,
    onSurfaceVariant = BotanicalOnSurfaceVariant,
    outline = BotanicalOutline,
    outlineVariant = BotanicalOutlineVariant,
    error = ErrorCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkSagePrimary,
    onPrimary = DarkSageOnPrimary,
    primaryContainer = DarkSagePrimaryContainer,
    onPrimaryContainer = DarkSageOnPrimaryContainer,
    secondary = DarkTerracottaSecondary,
    onSecondary = DarkTerracottaOnSecondary,
    secondaryContainer = DarkTerracottaSecondaryContainer,
    onSecondaryContainer = DarkTerracottaOnSecondaryContainer,
    tertiary = DarkMilestoneAmber,
    onTertiary = DarkMilestoneOnTertiary,
    tertiaryContainer = DarkMilestoneContainer,
    onTertiaryContainer = DarkMilestoneOnContainer,
    background = DarkBotanicalBackground,
    onBackground = DarkBotanicalOnBackground,
    surface = DarkBotanicalSurface,
    onSurface = DarkBotanicalOnSurface,
    surfaceVariant = DarkBotanicalSurfaceVariant,
    onSurfaceVariant = DarkBotanicalOnSurfaceVariant,
    outline = DarkBotanicalOutline,
    outlineVariant = DarkBotanicalOutlineVariant,
    error = DarkErrorCrimson
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ToDoTrakarTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
