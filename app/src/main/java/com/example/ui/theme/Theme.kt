package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HridoyLightColorScheme = lightColorScheme(
    primary = DeepGreen,
    onPrimary = PureWhite,
    primaryContainer = DeepGreenContainer,
    onPrimaryContainer = OnDeepGreenContainer,
    secondary = EmeraldGreen,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = OnEmeraldContainer,
    tertiary = WarmGoldAccent,
    onTertiary = PureWhite,
    tertiaryContainer = WarmGoldContainer,
    onTertiaryContainer = OnWarmGoldContainer,
    background = LightBackground,
    onBackground = DarkNavy,
    surface = PureWhite,
    onSurface = DarkNavy,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = SubtleBorder,
    outlineVariant = ColorTokens.OutlineVariantLight,
    error = DueRed,
    onError = PureWhite,
    errorContainer = DueRedContainer,
    onErrorContainer = OnDueRedContainer
)

private val HridoyDarkColorScheme = darkColorScheme(
    primary = SoftMintAccent,
    onPrimary = DarkBackground,
    primaryContainer = DeepGreen,
    onPrimaryContainer = DeepGreenContainer,
    secondary = EmeraldGreen,
    onSecondary = DarkBackground,
    secondaryContainer = OnEmeraldContainer,
    onSecondaryContainer = EmeraldContainer,
    tertiary = WarmGoldAccent,
    onTertiary = PureWhite,
    tertiaryContainer = OnWarmGoldContainer,
    onTertiaryContainer = WarmGoldContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkTextSecondary,
    error = DueRed,
    onError = PureWhite,
    errorContainer = OnDueRedContainer,
    onErrorContainer = DueRedContainer
)

private object ColorTokens {
    val OutlineVariantLight = androidx.compose.ui.graphics.Color(0xFFE2E8F0)
}

val HridoyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HridoyTelecomTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HridoyDarkColorScheme else HridoyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HridoyTypography,
        shapes = HridoyShapes,
        content = content
    )
}
