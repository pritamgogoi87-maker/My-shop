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
  primary = RoyalPurple,
  onPrimary = PureWhite,
  primaryContainer = SoftLavender,
  onPrimaryContainer = DeepPlum,
  secondary = BrightViolet,
  onSecondary = PureWhite,
  secondaryContainer = MistLavender,
  onSecondaryContainer = InkDark,
  tertiary = WarmGold,
  onTertiary = PureWhite,
  tertiaryContainer = SoftAmber,
  onTertiaryContainer = InkDark,
  background = MistLavender,
  onBackground = InkDark,
  surface = PureWhite,
  onSurface = InkDark,
  surfaceVariant = SoftLavender,
  onSurfaceVariant = SlateMuted,
  outline = OutlineLavender,
  error = CoralRed,
  onError = PureWhite,
  errorContainer = SoftRose,
  onErrorContainer = CoralRed,
)

private val DarkColorScheme = darkColorScheme(
  primary = SoftVioletPrimary,
  onPrimary = DeepPlum,
  primaryContainer = RoyalPurple,
  onPrimaryContainer = LightLavenderText,
  secondary = BrightViolet,
  onSecondary = PureWhite,
  secondaryContainer = DarkSurfaceContainer,
  onSecondaryContainer = LightLavenderText,
  tertiary = WarmGold,
  onTertiary = PureWhite,
  background = DarkSurface,
  onBackground = LightLavenderText,
  surface = DarkSurfaceContainer,
  onSurface = LightLavenderText,
  surfaceVariant = RoyalPurple.copy(alpha = 0.25f),
  onSurfaceVariant = SoftVioletPrimary,
  outline = RoyalPurple.copy(alpha = 0.5f),
  error = CoralRed,
  onError = PureWhite,
)

val MyShopShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyShopTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
  MaterialTheme(
    colorScheme = colorScheme,
    typography = MyShopTypography,
    shapes = MyShopShapes,
    content = content,
  )
}
