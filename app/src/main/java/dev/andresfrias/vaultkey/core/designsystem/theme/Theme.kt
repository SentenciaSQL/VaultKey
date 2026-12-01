package dev.andresfrias.vaultkey.core.designsystem.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import dev.andresfrias.vaultkey.domain.model.ThemeMode

private val LightColorScheme = lightColorScheme(
    primary = VaultKeyColors.PrimaryLight,
    onPrimary = VaultKeyColors.SurfaceLight,
    primaryContainer = VaultKeyColors.SecondaryLight.copy(alpha = 0.25f),
    onPrimaryContainer = VaultKeyColors.PrimaryLight,
    secondary = VaultKeyColors.SecondaryLight,
    onSecondary = VaultKeyColors.TextLight,
    background = VaultKeyColors.BackgroundLight,
    onBackground = VaultKeyColors.TextLight,
    surface = VaultKeyColors.SurfaceLight,
    onSurface = VaultKeyColors.TextLight,
    surfaceVariant = VaultKeyColors.BackgroundLight,
    onSurfaceVariant = VaultKeyColors.TextSecondaryLight,
    outline = VaultKeyColors.OutlineLight,
    error = VaultKeyColors.Error,
    onError = VaultKeyColors.SurfaceLight
)

private val DarkColorScheme = darkColorScheme(
    primary = VaultKeyColors.PrimaryDark,
    onPrimary = VaultKeyColors.BackgroundDark,
    primaryContainer = VaultKeyColors.PrimaryDark.copy(alpha = 0.22f),
    onPrimaryContainer = VaultKeyColors.PrimaryDark,
    secondary = VaultKeyColors.SecondaryDark,
    onSecondary = VaultKeyColors.TextDark,
    background = VaultKeyColors.BackgroundDark,
    onBackground = VaultKeyColors.TextDark,
    surface = VaultKeyColors.SurfaceDark,
    onSurface = VaultKeyColors.TextDark,
    surfaceVariant = VaultKeyColors.SurfaceDark,
    onSurfaceVariant = VaultKeyColors.TextSecondaryDark,
    outline = VaultKeyColors.OutlineDark,
    error = VaultKeyColors.Error,
    onError = VaultKeyColors.TextDark
)

@Composable
fun VaultKeyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = VaultKeyTypography,
        shapes = VaultKeyShapes,
        content = content
    )
}
