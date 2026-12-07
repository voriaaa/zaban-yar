package com.zabanyar.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.zabanyar.app.data.prefs.ThemeMode

private val LightColors = lightColorScheme(
    primary = Violet600,
    onPrimary = Color.White,
    primaryContainer = Lavender100,
    onPrimaryContainer = Navy900,
    secondary = Indigo600,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Navy900,
    tertiary = GoldDeep,
    onTertiary = Color.White,
    background = Lavender50,
    onBackground = Navy900,
    surface = Color.White,
    onSurface = Navy900,
    surfaceVariant = Color(0xFFEAE6F8),
    onSurfaceVariant = Color(0xFF555A7A),
    surfaceContainer = Color(0xFFF1EEFB),
    surfaceContainerHigh = Color(0xFFEAE6F8),
    surfaceContainerHighest = Color(0xFFE2DDF4),
    outline = Color(0xFFB9B3D6),
    outlineVariant = Color(0xFFDCD7EE),
    error = NegativeRose,
)

private val DarkColors = darkColorScheme(
    primary = Violet500,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2E2370),
    onPrimaryContainer = Lavender100,
    secondary = Indigo400,
    onSecondary = Navy950,
    secondaryContainer = Navy700,
    onSecondaryContainer = Lavender100,
    tertiary = Gold,
    onTertiary = Navy950,
    background = Navy950,
    onBackground = Color(0xFFE9E7FA),
    surface = Navy900,
    onSurface = Color(0xFFE9E7FA),
    surfaceVariant = Navy800,
    onSurfaceVariant = Color(0xFFB4B6D6),
    surfaceContainer = Color(0xFF10174A),
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Color(0xFF1A2363),
    outline = Color(0xFF4A4F86),
    outlineVariant = Color(0xFF262E6B),
    error = NegativeRoseLight,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** آیا تم تاریک فعال است؟ (برای کامپوننت‌هایی که رنگ شیشه را تنظیم می‌کنند) */
val LocalIsDark = staticCompositionLocalOf { false }

/** فعال بودن بازخورد لمسی در تنظیمات. */
val LocalHapticsEnabled = staticCompositionLocalOf { true }

@Composable
fun ZabanYarTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    hapticsEnabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // نوار وضعیت روی هدر گرادیانی همیشه روشن (آیکون سفید) است
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = false
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
    ) {
        // کل اپ راست‌چین است
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalIsDark provides dark,
            LocalHapticsEnabled provides hapticsEnabled,
            content = content,
        )
    }
}
