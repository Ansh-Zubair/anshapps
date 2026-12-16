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

private val LightColorScheme =
  lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainer,
    onSecondaryContainer = OnSaffronContainer,
    tertiary = ElectricBlueRoute,
    onTertiary = Color.White,
    tertiaryContainer = ElectricBlueContainer,
    background = WarmIvoryBackground,
    onBackground = SlateInk,
    surface = PureCardSurface,
    onSurface = SlateInk,
    surfaceVariant = SoftWarmSurfaceVariant,
    onSurfaceVariant = MutedSlate,
    outline = HairlineOutline,
    error = Color(0xFFBA1A1A),
    onError = Color.White,
  )

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFFFF6B76),
    onPrimary = Color(0xFF3E0007),
    primaryContainer = CrimsonDark,
    onPrimaryContainer = Color(0xFFFFDAD9),
    secondary = Color(0xFFFFB76B),
    onSecondary = Color(0xFF3E1E00),
    secondaryContainer = Color(0xFF5D3200),
    onSecondaryContainer = SaffronContainer,
    tertiary = Color(0xFF8AB4F8),
    onTertiary = Color(0xFF002D6B),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMuted,
    outline = Color(0xFF343A46),
  )

val AnshEatsShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
  )

@Composable
fun AnshEatsTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
    typography = AppTypography,
    shapes = AnshEatsShapes,
    content = content,
  )
}
