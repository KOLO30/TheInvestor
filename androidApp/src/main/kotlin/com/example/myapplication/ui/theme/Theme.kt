package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class MarketColors(
    val gain: Color,
    val loss: Color,
    val neutral: Color,
    val gold: Color,
    val chartGrid: Color,
    val chartAccent: Color,
    val sma50: Color,
    val sma200: Color,
    val bands: Color,
    val palette: List<Color>,
)

private val DarkMarket = MarketColors(
    gain = Color(0xFF16C784),
    loss = Color(0xFFEA3943),
    neutral = Color(0xFF8A94A6),
    gold = Color(0xFFF5B841),
    chartGrid = Color(0x1FFFFFFF),
    chartAccent = Color(0xFF4F8CFF),
    sma50 = Color(0xFFF5B841),
    sma200 = Color(0xFFB57BFF),
    bands = Color(0xFF5AC8FA),
    palette = listOf(
        Color(0xFF4F8CFF), Color(0xFF16C784), Color(0xFFF5B841), Color(0xFFB57BFF),
        Color(0xFFFF7A59), Color(0xFF5AC8FA), Color(0xFFFF5FA2), Color(0xFF9BE15D),
    ),
)

private val LightMarket = DarkMarket.copy(
    gain = Color(0xFF0E9F6E),
    loss = Color(0xFFD92D3A),
    neutral = Color(0xFF6B7280),
    gold = Color(0xFFD99A00),
    chartGrid = Color(0x14000000),
    chartAccent = Color(0xFF2563EB),
)

val LocalMarketColors = staticCompositionLocalOf { DarkMarket }

private val DarkColors = darkColorScheme(
    primary = Color(0xFF4F8CFF),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1C2D4F),
    onPrimaryContainer = Color(0xFFD6E3FF),
    secondary = Color(0xFFF5B841),
    onSecondary = Color(0xFF1A1300),
    secondaryContainer = Color(0xFF3A2E10),
    onSecondaryContainer = Color(0xFFFFE3A6),
    tertiary = Color(0xFF16C784),
    background = Color(0xFF0A0E16),
    onBackground = Color(0xFFE7EAF0),
    surface = Color(0xFF0F1420),
    onSurface = Color(0xFFE7EAF0),
    surfaceVariant = Color(0xFF1A2233),
    onSurfaceVariant = Color(0xFF9AA4B8),
    surfaceContainerLowest = Color(0xFF0A0E16),
    surfaceContainerLow = Color(0xFF111725),
    surfaceContainer = Color(0xFF151C2B),
    surfaceContainerHigh = Color(0xFF1A2233),
    surfaceContainerHighest = Color(0xFF222B3E),
    outline = Color(0xFF2E3850),
    outlineVariant = Color(0xFF232B3D),
    error = Color(0xFFEA3943),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF2563EB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE7FF),
    onPrimaryContainer = Color(0xFF0B2A66),
    secondary = Color(0xFFB27C00),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEDC2),
    onSecondaryContainer = Color(0xFF3A2A00),
    tertiary = Color(0xFF0E9F6E),
    background = Color(0xFFF4F6FA),
    onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF1F6),
    onSurfaceVariant = Color(0xFF5B6475),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF1F3F8),
    surfaceContainerHighest = Color(0xFFE8EBF2),
    outline = Color(0xFFD5DAE3),
    outlineVariant = Color(0xFFE5E8EF),
    error = Color(0xFFD92D3A),
)

private val base = Typography()
private val AppTypography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

val NumberStyle = TextStyle(fontFeatureSettings = "tnum", letterSpacing = 0.sp)

enum class ThemeMode(val label: String) { SYSTEM("Systemowy"), DARK("Ciemny"), LIGHT("Jasny") }

@Composable
fun AppTheme(mode: ThemeMode = ThemeMode.DARK, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    CompositionLocalProvider(LocalMarketColors provides if (dark) DarkMarket else LightMarket) {
        MaterialTheme(
            colorScheme = if (dark) DarkColors else LightColors,
            typography = AppTypography,
            content = content,
        )
    }
}

object AppColors {
    val market: MarketColors
        @Composable get() = LocalMarketColors.current
}
