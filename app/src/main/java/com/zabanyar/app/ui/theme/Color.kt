package com.zabanyar.app.ui.theme

import androidx.compose.ui.graphics.Color

// ───── پالت برند: سرمه‌ای و بنفش ─────
val Navy950 = Color(0xFF070B2A)
val Navy900 = Color(0xFF0B1240)
val Navy800 = Color(0xFF141C55)
val Navy700 = Color(0xFF1E2A78)
val Indigo600 = Color(0xFF4F46E5)
val Indigo400 = Color(0xFF818CF8)
val Violet600 = Color(0xFF7C3AED)
val Violet500 = Color(0xFF8B5CF6)
val Violet300 = Color(0xFFC4B5FD)
val Lavender50 = Color(0xFFF5F3FF)
val Lavender100 = Color(0xFFEDE9FE)

// ───── رنگ‌های معنایی ─────
val Gold = Color(0xFFFFC857)
val GoldDeep = Color(0xFFF59E0B)
val Silver = Color(0xFFC9D1E3)
val Bronze = Color(0xFFE0915A)
val PositiveGreen = Color(0xFF10B981)
val PositiveGreenLight = Color(0xFF34D399)
val NegativeRose = Color(0xFFF43F5E)
val NegativeRoseLight = Color(0xFFFB7185)
val LateAmber = Color(0xFFF59E0B)

/** رنگ‌های تزئینی کارت کلاس‌ها (جفت گرادیان). */
val ClassPalette: List<Pair<Color, Color>> = listOf(
    Color(0xFF6366F1) to Color(0xFF8B5CF6),
    Color(0xFF0EA5E9) to Color(0xFF6366F1),
    Color(0xFFEC4899) to Color(0xFF8B5CF6),
    Color(0xFF14B8A6) to Color(0xFF0EA5E9),
    Color(0xFFF59E0B) to Color(0xFFEC4899),
    Color(0xFF8B5CF6) to Color(0xFF312E81),
)

fun classColors(index: Int): Pair<Color, Color> = ClassPalette[((index % ClassPalette.size) + ClassPalette.size) % ClassPalette.size]

/** رنگ آواتار شاگرد بر اساس نام (پایدار). */
fun avatarColors(seed: String): Pair<Color, Color> = classColors(seed.hashCode())
