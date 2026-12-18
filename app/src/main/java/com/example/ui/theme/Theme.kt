package com.example.ui.theme

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.model.AppFontOption
import com.example.ui.player.tabletop.findActivity

@Composable
fun OneMediaTheme(
    appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    useDynamicColor: Boolean = true,
    accentPalette: OneUiPalette = OneUiPalette.GALAXY_COBALT,
    useCustomAccentColor: Boolean = false,
    customAccentArgb: Int = 0xFF1B5EF7.toInt(),
    fontOption: AppFontOption = AppFontOption.ONEMEDIA,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val darkTheme = when (appearanceMode) {
        AppearanceMode.SYSTEM -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK, AppearanceMode.AMOLED -> true
    }
    val amoled = appearanceMode == AppearanceMode.AMOLED

    val context = LocalContext.current
    val baseScheme = when {
        useCustomAccentColor -> customAccentColorScheme(
            seedArgb = customAccentArgb,
            darkTheme = darkTheme,
            amoled = amoled
        )

        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val dynamicScheme = if (darkTheme) {
                val monetDark = dynamicDarkColorScheme(context)
                if (amoled) {
                    monetDark.copy(
                        background = OneUiAmoledBg,
                        surface = OneUiAmoledSurface,
                        surfaceContainerLowest = OneUiAmoledBg,
                        surfaceContainerLow = OneUiAmoledSurface,
                        surfaceContainer = OneUiAmoledSurfaceContainer,
                        surfaceContainerHigh = OneUiAmoledSurfaceContainerHigh
                    )
                } else {
                    monetDark
                }
            } else {
                dynamicLightColorScheme(context)
            }
            dynamicScheme.withGuaranteedReadability(darkTheme = darkTheme)
        }

        else -> oneUiColorScheme(
            palette = accentPalette,
            darkTheme = darkTheme,
            amoled = amoled
        ).withGuaranteedReadability(darkTheme = darkTheme)
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        val windowBgArgb = baseScheme.background.toArgb()
        DisposableEffect(darkTheme, windowBgArgb) {
            val activity = view.context.findActivity()
            activity?.window?.setBackgroundDrawable(ColorDrawable(windowBgArgb))
            if (activity is ComponentActivity) {
                val statusStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                val navStyle = if (darkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                activity.enableEdgeToEdge(
                    statusBarStyle = statusStyle,
                    navigationBarStyle = navStyle
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    activity.window.isNavigationBarContrastEnforced = false
                }
            } else if (activity != null) {
                WindowCompat.getInsetsController(activity.window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            onDispose {}
        }
    }

    val activeTypography = remember(fontOption) { oneMediaTypography(fontOption) }

    MaterialTheme(
        colorScheme = baseScheme,
        typography = activeTypography,
        shapes = OneUiShapes,
        content = content
    )
}
