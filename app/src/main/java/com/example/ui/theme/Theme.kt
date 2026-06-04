package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme =
  darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    secondary = Color(0xFFCCC2DC),
    background = Color(0xFF1A1C1E),
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF2D2F33),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF2A2C2F),
    onSurfaceVariant = Color(0xFFC4C6D0)
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFF1F4E79),
    onPrimary = Color.White,
    secondary = Color(0xFF4A6F91),
    background = Color(0xFF1A1C1E), // Sophisticated Dark is dominant
    onBackground = Color(0xFFE2E2E6),
    surface = Color(0xFF2D2F33),
    onSurface = Color(0xFFE2E2E6),
    surfaceVariant = Color(0xFF2D2F33),
    onSurfaceVariant = Color(0xFFC4C6D0)
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Force Dark theme for the "Sophisticated Dark" signature aesthetic
  dynamicColor: Boolean = false, // Disable dynamic colors to keep the premium signature brand design intact
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
