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
    primary = GoldYellowPrimary,
    onPrimary = Color.Black,
    primaryContainer = GoldYellowContainer,
    onPrimaryContainer = OnGoldYellowContainer,
    secondary = CrimsonRedSecondary,
    onSecondary = Color.White,
    secondaryContainer = CrimsonRedContainer,
    onSecondaryContainer = OnCrimsonRedContainer,
    tertiary = AmberTertiary,
    background = DarkCanvasBackground,
    surface = DarkSurfaceCard,
    surfaceVariant = DarkSurfaceVariantCard,
    onBackground = Color(0xFFF5F5F7),
    onSurface = Color(0xFFF5F5F7),
    onSurfaceVariant = Color(0xFFD1D1DB),
    error = RoseError
  )

private val LightColorScheme =
  lightColorScheme(
    primary = Color(0xFFD97706),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = Color(0xFFC2410C),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDD5),
    onSecondaryContainer = Color(0xFF7C2D12),
    tertiary = GoldYellowPrimary,
    background = LightBackground,
    surface = LightSurface,
    onBackground = Color(0xFF0F172A),
    onSurface = Color(0xFF0F172A),
    error = RoseError
  )

@Composable
fun MyApplicationTheme(
  darkTheme: Boolean = true, // Default to Dark Theme as requested by user
  dynamicColor: Boolean = false, // Disable wallpaper colors so custom red/yellow dark theme shows
  content: @Composable () -> Unit,
) {
  val colorScheme =
    when {
      dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
        val context = LocalContext.current
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
      }

      darkTheme -> DarkColorScheme
      else -> LightColorScheme
    }

  MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
}
