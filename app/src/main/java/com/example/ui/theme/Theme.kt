package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// primary = ink (main actions), secondary = brand blue (selected accents),
// tertiary = amber (expiring), error = red (expired / destructive).
private val LightColors = lightColorScheme(
    primary = InkPrimary,
    onPrimary = Color.White,
    primaryContainer = SurfaceVariantLight,
    onPrimaryContainer = InkPrimary,
    secondary = BrandBlue,
    onSecondary = Color.White,
    secondaryContainer = BrandBlueContainer,
    onSecondaryContainer = OnBrandBlueContainer,
    tertiary = WarningAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarningAmberSoft,
    onTertiaryContainer = Color(0xFF5C3A04),
    background = AppBackground,
    onBackground = InkPrimary,
    surface = CardSurface,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFBFC),
    surfaceContainer = Color(0xFFF1F3F6),
    surfaceContainerHigh = Color(0xFFEAEDF1),
    surfaceContainerHighest = Color(0xFFE2E6EC),
    outline = HairlineLight,
    outlineVariant = HairlineVariantLight,
    error = UrgentRed,
    onError = Color.White,
    errorContainer = UrgentRedSoft,
    onErrorContainer = Color(0xFF6E1A0D)
)

private val DarkColors = darkColorScheme(
    primary = InkPrimaryDark,
    onPrimary = Color(0xFF14171B),
    primaryContainer = SurfaceVariantDark,
    onPrimaryContainer = InkPrimaryDark,
    secondary = BrandBlueDark,
    onSecondary = Color(0xFF0E2447),
    secondaryContainer = BrandBlueContainerDark,
    onSecondaryContainer = OnBrandBlueContainerDark,
    tertiary = WarningAmberDark,
    onTertiary = Color(0xFF3D2C0E),
    tertiaryContainer = WarningAmberSoftDark,
    onTertiaryContainer = Color(0xFFF7DCA8),
    background = AppBackgroundDark,
    onBackground = InkPrimaryDark,
    surface = CardSurfaceDark,
    onSurface = InkPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkMutedDark,
    surfaceContainerLowest = Color(0xFF101317),
    surfaceContainerLow = Color(0xFF1A1E24),
    surfaceContainer = Color(0xFF22272F),
    surfaceContainerHigh = Color(0xFF2A3038),
    surfaceContainerHighest = Color(0xFF333A43),
    outline = HairlineDark,
    outlineVariant = HairlineVariantDark,
    error = UrgentRedDark,
    onError = Color(0xFF4A150C),
    errorContainer = UrgentRedSoftDark,
    onErrorContainer = Color(0xFFFFD9D1)
)

// Two radius tiers only; pill shape is reserved for chips at call sites.
val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp)
)

@Composable
fun VoucherWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

/** Switch: on = brand blue/white thumb; off = dark thumb on light
 *  outlined track so the thumb never disappears into the track. */
@Composable
fun appSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedTrackColor = BrandBlue,
    checkedThumbColor = Color.White,
    checkedBorderColor = BrandBlue,
    uncheckedTrackColor = MaterialTheme.colorScheme.surface,
    uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
    uncheckedBorderColor = MaterialTheme.colorScheme.outline
)
