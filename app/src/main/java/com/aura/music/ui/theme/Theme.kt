package com.aura.music.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils

val LocalIsDark = staticCompositionLocalOf { true }
val LocalAmoled = staticCompositionLocalOf { false }

val AuraShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(40.dp)
)

fun amoledScheme(s: ColorScheme): ColorScheme = s.copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF070707),
    surfaceContainer = Color(0xFF0D0D0D),
    surfaceContainerHigh = Color(0xFF141414),
    surfaceContainerHighest = Color(0xFF1B1B1B)
)

@Composable
fun AuraTheme(mode: Int, dynamic: Boolean, content: @Composable () -> Unit) {
    val dark = when (mode) {
        1 -> false
        2, 3 -> true
        else -> isSystemInDarkTheme()
    }
    val amoled = mode == 3
    val ctx = LocalContext.current
    var scheme = when {
        dynamic && Build.VERSION.SDK_INT >= 31 ->
            if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }
    if (amoled) scheme = amoledScheme(scheme)
    CompositionLocalProvider(LocalIsDark provides dark, LocalAmoled provides amoled) {
        MaterialTheme(colorScheme = scheme, shapes = AuraShapes, typography = Typography(), content = content)
    }
}

fun seedScheme(seed: Int, dark: Boolean, amoled: Boolean, base: ColorScheme): ColorScheme {
    val hsl = FloatArray(3)
    ColorUtils.colorToHSL(seed, hsl)
    val h = hsl[0]
    val s = hsl[1].coerceIn(0.35f, 0.85f)
    fun c(hh: Float, ss: Float, ll: Float) =
        Color(ColorUtils.HSLToColor(floatArrayOf((hh + 360f) % 360f, ss.coerceIn(0f, 1f), ll.coerceIn(0f, 1f))))
    return if (dark) {
        val bg = if (amoled) Color.Black else c(h, 0.30f, 0.08f)
        base.copy(
            primary = c(h, s, 0.78f), onPrimary = c(h, s, 0.15f),
            primaryContainer = c(h, s, 0.28f), onPrimaryContainer = c(h, s, 0.90f),
            secondary = c(h, 0.35f, 0.78f), onSecondary = c(h, 0.30f, 0.15f),
            secondaryContainer = c(h, 0.30f, 0.27f), onSecondaryContainer = c(h, 0.35f, 0.90f),
            tertiary = c(h + 40f, s * 0.8f, 0.78f),
            background = bg, onBackground = c(h, 0.15f, 0.92f),
            surface = bg, onSurface = c(h, 0.15f, 0.92f),
            surfaceVariant = c(h, 0.20f, 0.25f), onSurfaceVariant = c(h, 0.20f, 0.78f),
            surfaceContainerHighest = c(h, 0.22f, 0.22f)
        )
    } else {
        base.copy(
            primary = c(h, s, 0.35f), onPrimary = Color.White,
            primaryContainer = c(h, s, 0.88f), onPrimaryContainer = c(h, s, 0.12f),
            secondary = c(h, 0.30f, 0.38f), onSecondary = Color.White,
            secondaryContainer = c(h, 0.40f, 0.88f), onSecondaryContainer = c(h, 0.35f, 0.12f),
            tertiary = c(h + 40f, s * 0.8f, 0.38f),
            background = c(h, 0.40f, 0.96f), onBackground = c(h, 0.15f, 0.10f),
            surface = c(h, 0.40f, 0.96f), onSurface = c(h, 0.15f, 0.10f),
            surfaceVariant = c(h, 0.30f, 0.88f), onSurfaceVariant = c(h, 0.20f, 0.30f),
            surfaceContainerHighest = c(h, 0.30f, 0.86f)
        )
    }
}
