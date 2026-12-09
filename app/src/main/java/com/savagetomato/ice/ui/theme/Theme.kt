package com.savagetomato.ice.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.savagetomato.ice.domain.model.ThemeMode
import com.savagetomato.ice.domain.model.ThemePalette

@Composable
fun IceTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    themePalette: ThemePalette = ThemePalette.GLACIAL_ICE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val spec = paletteSpecFor(themePalette)
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> spec.dark
        else -> spec.light
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = IceShapes,
        typography = IceTypography,
        content = content
    )
}
