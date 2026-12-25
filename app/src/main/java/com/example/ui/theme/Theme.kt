package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DuneColorScheme =
  lightColorScheme(
    primary = SunTerracotta,
    onPrimary = DuneCream,
    primaryContainer = DesertGold,
    onPrimaryContainer = EspressoInk,
    secondary = NitroBlue,
    onSecondary = DuneCream,
    secondaryContainer = NitroCyan,
    onSecondaryContainer = EspressoInk,
    tertiary = SageGreen,
    onTertiary = DuneCream,
    background = DuneSandLight,
    onBackground = EspressoInk,
    surface = DuneCream,
    onSurface = EspressoInk,
    surfaceVariant = DuneSandMid,
    onSurfaceVariant = CanyonBrown,
    outline = DuneSandDeep,
    error = AlertRed,
    onError = DuneCream,
  )

private val DuneShapes =
  Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
  )

@Composable
fun DuneChaseTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = DuneColorScheme,
    typography = Typography,
    shapes = DuneShapes,
    content = content,
  )
}
