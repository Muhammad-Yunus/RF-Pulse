package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FluentLightColorScheme = lightColorScheme(
  primary = ActionObsidian,
  onPrimary = BgSurfacePure,
  primaryContainer = AccentFluentLime,
  onPrimaryContainer = AccentLimeInk,
  secondary = AccentFluentBlue,
  onSecondary = BgSurfacePure,
  secondaryContainer = BgSurfaceSubtle,
  onSecondaryContainer = TextPrimary,
  tertiary = AccentLimeVivid,
  onTertiary = AccentLimeInk,
  background = BgCanvasMica,
  onBackground = TextPrimary,
  surface = BgSurfacePure,
  onSurface = TextPrimary,
  surfaceVariant = BgRowSubtle,
  onSurfaceVariant = TextSecondary,
  outline = BorderAcrylic,
  outlineVariant = DividerSubtle,
  error = StatusAnomaly,
  onError = BgSurfacePure,
)

private val FluentShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RfPulseTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = FluentLightColorScheme,
    typography = AppTypography,
    shapes = FluentShapes,
    content = content,
  )
}
