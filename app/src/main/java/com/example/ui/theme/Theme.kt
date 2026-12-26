package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = ApricotContainer,
    onPrimaryContainer = OnApricotContainer,
    secondary = SageSecondary,
    onSecondary = Color.White,
    secondaryContainer = MintSageContainer,
    onSecondaryContainer = OnMintSageContainer,
    tertiary = AmberTertiary,
    onTertiary = Color.White,
    tertiaryContainer = CreamAmberContainer,
    onTertiaryContainer = OnCreamAmberContainer,
    background = IvoryBackground,
    onBackground = EspressoInk,
    surface = AlabasterCard,
    onSurface = EspressoInk,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = MutedStoneInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFDFBF8),
    surfaceContainer = Color(0xFFF5EFE7),
    surfaceContainerHigh = Color(0xFFEDE5DA),
    surfaceContainerHighest = Color(0xFFE5DCCF),
    outline = WarmBorder,
    outlineVariant = Color(0xFFEEE6DA),
    error = UrgentRed,
    onError = Color.White,
    errorContainer = UrgentRedSoft,
    onErrorContainer = Color(0xFF631109)
)

private val DarkColors = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = Color(0xFF471206),
    primaryContainer = ApricotContainerDark,
    onPrimaryContainer = OnApricotContainerDark,
    secondary = SageSecondaryDark,
    onSecondary = Color(0xFF003731),
    secondaryContainer = MintSageContainerDark,
    onSecondaryContainer = OnMintSageContainerDark,
    tertiary = AmberTertiaryDark,
    onTertiary = Color(0xFF3E2800),
    tertiaryContainer = CreamAmberContainerDark,
    onTertiaryContainer = OnCreamAmberContainerDark,
    background = CharcoalBackground,
    onBackground = CreamInkDark,
    surface = CharcoalSurface,
    onSurface = CreamInkDark,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = MutedSandInkDark,
    surfaceContainerLowest = Color(0xFF110F0D),
    surfaceContainerLow = Color(0xFF1D1916),
    surfaceContainer = Color(0xFF25201C),
    surfaceContainerHigh = Color(0xFF2F2824),
    surfaceContainerHighest = Color(0xFF3B322C),
    outline = CharcoalBorder,
    outlineVariant = Color(0xFF302924),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF6C1F16),
    onErrorContainer = Color(0xFFFFDAD6)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun VoucherWalletTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
