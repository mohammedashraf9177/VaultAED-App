package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ClearLedgerColorScheme = lightColorScheme(
    primary = ObsidianInk,
    onPrimary = SolidWhite,
    primaryContainer = MistSurface,
    onPrimaryContainer = ObsidianInk,
    secondary = SavingsBlue,
    onSecondary = SolidWhite,
    secondaryContainer = SavingsBlueTint,
    onSecondaryContainer = ObsidianInk,
    tertiary = IncomeGreen,
    onTertiary = SolidWhite,
    tertiaryContainer = IncomeGreenTint,
    onTertiaryContainer = ObsidianInk,
    error = ExpenseCoral,
    onError = SolidWhite,
    errorContainer = ExpenseCoralTint,
    onErrorContainer = ExpenseCoral,
    background = SoftIceSurface,
    onBackground = ObsidianInk,
    surface = SolidWhite,
    onSurface = ObsidianInk,
    surfaceVariant = MistSurface,
    onSurfaceVariant = MutedSlate,
    outline = ControlBorder,
    outlineVariant = CrispDivider
)

val ClearLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ClearLedgerTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ClearLedgerColorScheme,
        typography = ClearLedgerTypography,
        shapes = ClearLedgerShapes,
        content = content
    )
}
