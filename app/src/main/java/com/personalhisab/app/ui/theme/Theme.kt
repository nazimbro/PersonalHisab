package com.personalhisab.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/** Dark is the default on first launch (spec §3). Persisted via DataStore in Stage 7. */
enum class ThemeMode { SYSTEM, LIGHT, DARK;
    companion object { val Default = DARK }
}

val LocalHisabColors = staticCompositionLocalOf { DarkHisabColors }

object HisabTheme {
    val colors: HisabColors
        @Composable @ReadOnlyComposable get() = LocalHisabColors.current
}

private val HisabShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun PersonalHisabTheme(mode: ThemeMode = ThemeMode.Default, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalHisabColors provides if (dark) DarkHisabColors else LightHisabColors) {
        MaterialTheme(
            colorScheme = if (dark) DarkScheme else LightScheme,
            typography = HisabTypography,
            shapes = HisabShapes,
            content = content,
        )
    }
}
