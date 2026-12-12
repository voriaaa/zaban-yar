package com.zabanyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.LocalIsDark
import com.zabanyar.app.ui.theme.Navy700
import com.zabanyar.app.ui.theme.Navy900
import com.zabanyar.app.ui.theme.Navy950
import com.zabanyar.app.ui.theme.Violet500
import com.zabanyar.app.ui.theme.Violet600
import kotlin.math.cos
import kotlin.math.sin

/**
 * پس‌زمینه‌ی کل صفحه با گوی‌های نورانی نرم که بسیار آهسته شناورند.
 * فقط در مرحله‌ی رسم تغییر می‌کند (بدون recomposition) و با نرخ کم به‌روز می‌شود تا باتری مصرف نکند.
 */
@Composable
fun AnimatedBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = LocalIsDark.current
    // ۱۲ فریم در ثانیه کافی است؛ حرکت آن‌قدر کند است که تفاوتی دیده نمی‌شود
    val cycle = rememberSlowPhase(26_000)
    val base = if (dark) listOf(Navy950, Color(0xFF0D1340)) else listOf(Color(0xFFF7F5FF), Color(0xFFEEEAFE))
    val orbA = if (dark) Violet600.copy(alpha = 0.22f) else Violet500.copy(alpha = 0.13f)
    val orbB = if (dark) Indigo600.copy(alpha = 0.20f) else Indigo600.copy(alpha = 0.10f)
    Box(modifier.background(Brush.verticalGradient(base))) {
        // لایه‌ی جدا: رسم مجدد گوی‌ها باعث رسم مجدد محتوای صفحه نمی‌شود
        Box(Modifier.matchParentSize().graphicsLayer().drawBehind {
                val w = size.width
                val h = size.height
                val phase = cycle.value * (2 * Math.PI).toFloat()
                val r = w * 0.75f
                val c1 = Offset(w * (0.15f + 0.12f * cos(phase)), h * (0.35f + 0.08f * sin(phase)))
                val c2 = Offset(w * (0.9f + 0.1f * sin(phase * 2)), h * (0.75f + 0.06f * cos(phase)))
                drawCircle(Brush.radialGradient(listOf(orbA, Color.Transparent), c1, r), r, c1)
                drawCircle(Brush.radialGradient(listOf(orbB, Color.Transparent), c2, r), r, c2)
            })
        content()
    }
}

/** گرادیان متحرک سرمه‌ای ← بنفش برای هدرها. */
@Composable
fun Modifier.animatedHeaderGradient(): Modifier {
    val cycle = rememberSlowPhase(18_000)
    return this.drawBehind {
        val shift = pingPong(cycle.value)
        val w = size.width
        val h = size.height
        drawRect(
            Brush.linearGradient(
                colors = listOf(Navy900, Navy700, Violet600, Violet500),
                start = Offset(-w * 0.3f + w * 0.6f * shift, h * 1.2f),
                end = Offset(w * 1.3f - w * 0.4f * shift, -h * 0.2f),
            )
        )
        // درخشش ملایم
        val c = Offset(w * (0.2f + 0.6f * shift), h * 0.1f)
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.16f), Color.Transparent), c, w * 0.6f), w * 0.6f, c)
    }
}

/** هدر گرادیانی با گوشه‌های پایینی گرد. */
@Composable
fun GradientHeader(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))) {
        Box(Modifier.matchParentSize().graphicsLayer().animatedHeaderGradient())
        content()
    }
}
