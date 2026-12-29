package com.duannian.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** 一套颜色：主色和背景各有浅色和深色；glow 是大按钮渐变上面的亮色 */
data class Palette(
    val label: String,
    val light: Color, val dark: Color,
    val bgLight: Color, val bgDark: Color,
    val glow: Color
)

val Palettes: Map<String, Palette> = linkedMapOf(
    "orange" to Palette("橙色", Color(0xFFC24E00), Color(0xFFFFB777), Color(0xFFFFF8F2), Color(0xFF1B120B), Color(0xFFF58A1F)),
    "green" to Palette("绿色", Color(0xFF00796B), Color(0xFF80CBC4), Color(0xFFF6FAF8), Color(0xFF101413), Color(0xFF2FA595)),
    "blue" to Palette("蓝色", Color(0xFF1565C0), Color(0xFF90CAF9), Color(0xFFF3F7FC), Color(0xFF0F1419), Color(0xFF4A93E6)),
    "purple" to Palette("紫色", Color(0xFF6A1B9A), Color(0xFFCE93D8), Color(0xFFFAF5FC), Color(0xFF171119), Color(0xFFA24FCB)),
    "pink" to Palette("粉色", Color(0xFFAD1457), Color(0xFFF48FB1), Color(0xFFFFF6F8), Color(0xFF1A1115), Color(0xFFE0558F))
)

/** 大按钮从上到下的渐变色；浅色和深色下一样，字都是白色 */
val LocalButtonColors = staticCompositionLocalOf { listOf(Color.Unspecified, Color.Unspecified) }

private fun mix(a: Color, b: Color, r: Float) = Color(
    red = a.red * (1f - r) + b.red * r,
    green = a.green * (1f - r) + b.green * r,
    blue = a.blue * (1f - r) + b.blue * r
)

private fun colors(p: Palette, dark: Boolean): ColorScheme {
    val primary = if (dark) p.dark else p.light
    val bg = if (dark) p.bgDark else p.bgLight
    val onPrimary = if (dark) mix(p.dark, Color.Black, 0.72f) else Color.White
    val container = mix(primary, bg, if (dark) 0.70f else 0.82f)
    val onContainer = if (dark) mix(p.dark, Color.White, 0.75f) else mix(p.light, Color.Black, 0.65f)
    val on = if (dark) mix(Color(0xFFECE8E5), p.dark, 0.08f) else mix(p.light, Color(0xFF111111), 0.88f)
    val onMuted = if (dark) mix(Color(0xFFC6C4C2), p.dark, 0.18f) else mix(p.light, Color(0xFF404040), 0.85f)
    fun layer(r: Float) = mix(bg, primary, r)
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = primary, onPrimary = onPrimary,
        primaryContainer = container, onPrimaryContainer = onContainer,
        secondary = primary, onSecondary = onPrimary,
        secondaryContainer = container, onSecondaryContainer = onContainer,
        tertiary = primary, onTertiary = onPrimary,
        background = bg, onBackground = on,
        surface = bg, onSurface = on,
        surfaceVariant = layer(0.10f), onSurfaceVariant = onMuted,
        surfaceTint = primary,
        surfaceContainerLowest = if (dark) layer(0.07f) else Color.White,
        surfaceContainerLow = layer(0.04f),
        surfaceContainer = layer(0.05f),
        surfaceContainerHigh = layer(if (dark) 0.09f else 0.05f),
        surfaceContainerHighest = layer(if (dark) 0.10f else 0.07f),
        outline = mix(onMuted, bg, 0.30f), outlineVariant = mix(onMuted, bg, 0.75f),
        error = if (dark) Color(0xFFFFB4AB) else Color(0xFFBA1A1A)
    )
}

@Composable
fun DuanNianTheme(theme: String, dark: Boolean, content: @Composable () -> Unit) {
    val palette = Palettes[theme] ?: Palettes.getValue("orange")
    CompositionLocalProvider(LocalButtonColors provides listOf(palette.glow, palette.light)) {
        MaterialTheme(colorScheme = colors(palette, dark), content = content)
    }
}
