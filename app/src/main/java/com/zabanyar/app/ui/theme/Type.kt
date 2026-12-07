package com.zabanyar.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.zabanyar.app.R

/** خانواده‌ی فونت وزیرمتن در وزن‌های مختلف. */
val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_light, FontWeight.Light),
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold),
    Font(R.font.vazirmatn_black, FontWeight.Black),
)

private fun style(size: Int, weight: FontWeight, line: Int = (size * 1.5f).toInt()) =
    TextStyle(fontFamily = Vazirmatn, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

val AppTypography = Typography(
    displayLarge = style(52, FontWeight.Black, 64),
    displayMedium = style(42, FontWeight.ExtraBold, 54),
    displaySmall = style(34, FontWeight.ExtraBold, 46),
    headlineLarge = style(30, FontWeight.Bold, 42),
    headlineMedium = style(26, FontWeight.Bold, 38),
    headlineSmall = style(22, FontWeight.Bold, 34),
    titleLarge = style(20, FontWeight.Bold, 30),
    titleMedium = style(16, FontWeight.SemiBold, 26),
    titleSmall = style(14, FontWeight.SemiBold, 22),
    bodyLarge = style(16, FontWeight.Normal, 26),
    bodyMedium = style(14, FontWeight.Normal, 23),
    bodySmall = style(12, FontWeight.Normal, 20),
    labelLarge = style(14, FontWeight.SemiBold, 20),
    labelMedium = style(12, FontWeight.Medium, 18),
    labelSmall = style(11, FontWeight.Medium, 16),
)
