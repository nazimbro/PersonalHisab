package com.personalhisab.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Semantic colours that Material 3 has no slot for. Always read via LocalHisabColors. */
data class HisabColors(
    val income: Color,
    val expense: Color,
    val accentGradient: Brush,
    val divider: Color,
    val surfaceElevated: Color,
)

private val Violet = Color(0xFFA78BFA)
private val Cyan = Color(0xFF35D6C3)

val DarkHisabColors = HisabColors(
    income = Cyan,
    expense = Color(0xFFFF8B9A),
    accentGradient = Brush.linearGradient(listOf(Violet, Cyan)),
    divider = Color(0xFF35445C),
    surfaceElevated = Color(0xFF26364F),
)

val LightHisabColors = HisabColors(
    income = Color(0xFF008F86),
    expense = Color(0xFFD94F70),
    accentGradient = Brush.linearGradient(listOf(Color(0xFF7257E8), Color(0xFF008F86))),
    divider = Color(0xFFE1E6F0),
    surfaceElevated = Color(0xFFFFFFFF),
)

val DarkScheme = darkColorScheme(
    primary = Violet,
    onPrimary = Color(0xFF101827),
    secondary = Cyan,
    onSecondary = Color(0xFF101827),
    background = Color(0xFF101827),
    onBackground = Color(0xFFF4F7FF),
    surface = Color(0xFF172238),
    onSurface = Color(0xFFF4F7FF),
    surfaceVariant = Color(0xFF202D43),
    onSurfaceVariant = Color(0xFFA8B8D5),
    surfaceContainer = Color(0xFF202D43),
    surfaceContainerHigh = Color(0xFF26364F),
    outline = Color(0xFF35445C),
    outlineVariant = Color(0xFF35445C),
    error = Color(0xFFFF8B9A),
)

val LightScheme = lightColorScheme(
    primary = Color(0xFF7257E8),
    onPrimary = Color.White,
    secondary = Color(0xFF008F86),
    onSecondary = Color.White,
    background = Color(0xFFF4F6FC),
    onBackground = Color(0xFF17233B),
    surface = Color(0xFFF4F6FC),
    onSurface = Color(0xFF17233B),
    surfaceVariant = Color(0xFFFFFFFF),
    onSurfaceVariant = Color(0xFF66758C),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFFFFFFF),
    outline = Color(0xFFE1E6F0),
    outlineVariant = Color(0xFFE1E6F0),
    error = Color(0xFFD94F70),
)
