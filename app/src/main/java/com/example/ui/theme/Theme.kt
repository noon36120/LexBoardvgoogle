package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LexDarkColorScheme = darkColorScheme(
  primary = LexBluePrimary,
  onPrimary = Color(0xFF061629),
  primaryContainer = LexBlueContainer,
  onPrimaryContainer = LexOnBlueContainer,
  secondary = LexEmerald,
  onSecondary = Color(0xFF052418),
  secondaryContainer = LexEmeraldContainer,
  onSecondaryContainer = LexEmerald,
  tertiary = LexAmber,
  tertiaryContainer = LexAmberContainer,
  background = LexBackground,
  onBackground = LexTextPrimary,
  surface = LexSurface,
  onSurface = LexTextPrimary,
  surfaceVariant = LexSurfaceVariant,
  onSurfaceVariant = LexTextSecondary,
  outline = LexOutline,
  error = LexRed,
)

@Composable
fun MyApplicationTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = LexDarkColorScheme,
    typography = Typography,
    content = content,
  )
}
