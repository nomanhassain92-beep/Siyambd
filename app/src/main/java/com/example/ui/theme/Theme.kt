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

private val DarkColorScheme =
  darkColorScheme(
    primary = ElectricCobalt,
    onPrimary = Color.White,
    primaryContainer = DarkCobaltContainer,
    onPrimaryContainer = SoftCobaltContainer,
    secondary = CoralInk,
    onSecondary = Color.White,
    secondaryContainer = CoralContainerDark,
    onSecondaryContainer = CoralContainerLight,
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = ObsidianBg,
    onBackground = TextLight,
    surface = StudioSlate,
    onSurface = TextLight,
    surfaceVariant = StudioElevated,
    onSurfaceVariant = TextMutedDark,
    outline = OutlineDark,
  )

private val LightColorScheme =
  lightColorScheme(
    primary = DeepCobalt,
    onPrimary = Color.White,
    primaryContainer = SoftCobaltContainer,
    onPrimaryContainer = MidnightNavy,
    secondary = CoralInk,
    onSecondary = Color.White,
    secondaryContainer = CoralContainerLight,
    onSecondaryContainer = CoralContainerDark,
    tertiary = EmeraldAccent,
    onTertiary = Color.White,
    background = AlabasterBg,
    onBackground = InkDark,
    surface = CrispWhite,
    onSurface = InkDark,
    surfaceVariant = PaperTint,
    onSurfaceVariant = MutedSlate,
    outline = OutlineLight,
  )

val FolioShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun FolioPdfTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(
    colorScheme = colorScheme,
    typography = Typography,
    shapes = FolioShapes,
    content = content,
  )
}
