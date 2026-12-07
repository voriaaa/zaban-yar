package com.zabanyar.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.Violet500
import com.zabanyar.app.util.fa
import kotlin.math.max
import kotlin.math.min

/**
 * نمودار خطی پیشرفت امتیاز در جلسات با رسم تدریجی، ناحیه‌ی گرادیانی و خط روند.
 * محور افقی از چپ به راست (جلسه‌ی ۱ تا n) رسم می‌شود تا با عرف نمودارها سازگار باشد.
 */
@Composable
fun LineChart(
    values: List<Int>,
    modifier: Modifier = Modifier,
    height: Dp = 180.dp,
    colors: List<Color> = listOf(Indigo600, Violet500),
    showLabels: Boolean = true,
    trend: Float? = null,
) {
    val progress = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { progress.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val measurer = rememberTextMeasurer()
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier.fillMaxWidth().height(height)) {
        if (values.isEmpty()) return@Canvas
        val padL = if (showLabels) 34.dp.toPx() else 6.dp.toPx()
        val padB = if (showLabels) 22.dp.toPx() else 6.dp.toPx()
        val padT = 10.dp.toPx()
        val padR = 10.dp.toPx()
        val w = size.width - padL - padR
        val h = size.height - padT - padB
        val maxV = max(values.max(), 0).toFloat()
        val minV = min(values.min(), 0).toFloat()
        val range = (maxV - minV).takeIf { it > 0 } ?: 1f
        fun x(i: Int) = padL + if (values.size == 1) w / 2 else w * i / (values.size - 1)
        fun y(v: Float) = padT + h * (1 - (v - minV) / range)

        // خطوط راهنما
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
        listOf(maxV, (maxV + minV) / 2, minV).distinct().forEach { gv ->
            drawLine(gridColor, Offset(padL, y(gv)), Offset(padL + w, y(gv)), 1.dp.toPx(), pathEffect = dash)
            if (showLabels) drawLabel(measurer, gv.toInt().fa(), Offset(2.dp.toPx(), y(gv) - 8.dp.toPx()), labelColor)
        }
        if (minV < 0) drawLine(labelColor.copy(alpha = 0.5f), Offset(padL, y(0f)), Offset(padL + w, y(0f)), 1.dp.toPx())

        val line = Path()
        values.forEachIndexed { i, v ->
            val px = x(i); val py = y(v.toFloat())
            if (i == 0) line.moveTo(px, py) else {
                // منحنی نرم با نقاط کنترل افقی
                val prevX = x(i - 1); val prevY = y(values[i - 1].toFloat())
                val mid = (prevX + px) / 2
                line.cubicTo(mid, prevY, mid, py, px, py)
            }
        }
        val p = progress.value
        clipRect(right = padL + w * p + 8.dp.toPx()) {
            val fill = Path().apply {
                addPath(line)
                lineTo(x(values.lastIndex), padT + h)
                lineTo(x(0), padT + h)
                close()
            }
            drawPath(fill, Brush.verticalGradient(listOf(colors.last().copy(alpha = 0.30f), Color.Transparent), padT, padT + h))
        }
        val measure = PathMeasure().apply { setPath(line, false) }
        val partial = Path()
        measure.getSegment(0f, measure.length * p, partial, true)
        drawPath(partial, Brush.horizontalGradient(colors), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // خط روند (رگرسیون)
        if (trend != null && values.size >= 2 && p > 0.99f) {
            val mean = values.average().toFloat()
            val mx = (values.size - 1) / 2f
            val y0 = mean - trend * mx
            val y1 = mean + trend * mx
            drawLine(
                colors.last().copy(alpha = 0.55f), Offset(x(0), y(y0)), Offset(x(values.lastIndex), y(y1)),
                2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)), cap = StrokeCap.Round,
            )
        }
        values.forEachIndexed { i, v ->
            if (i.toFloat() / max(1, values.lastIndex) <= p + 0.001f) {
                val c = Offset(x(i), y(v.toFloat()))
                drawCircle(Color.White, 5.dp.toPx(), c)
                drawCircle(colors.last(), 3.5.dp.toPx(), c)
            }
            if (showLabels && (values.size <= 12 || i % 2 == 0)) {
                drawLabel(measurer, (i + 1).fa(), Offset(x(i) - 4.dp.toPx(), padT + h + 4.dp.toPx()), labelColor)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLabel(m: TextMeasurer, text: String, at: Offset, color: Color) {
    drawText(m, text, at, TextStyle(fontSize = 10.sp, color = color, fontFamily = com.zabanyar.app.ui.theme.Vazirmatn))
}

/** نمودار کوچک (sparkline) بدون برچسب. */
@Composable
fun Sparkline(values: List<Int>, modifier: Modifier = Modifier, colors: List<Color> = listOf(Indigo600, Violet500)) {
    if (values.size < 2) return
    LineChart(values, modifier, height = 40.dp, colors = colors, showLabels = false)
}

/** نوار پیشرفت افقی متحرک. */
@Composable
fun AnimatedBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 8.dp) {
    val target = fraction.coerceIn(0f, 1f)
    val started = remember { Animatable(0f) }
    LaunchedEffect(target) { started.animateTo(target, tween(900, easing = FastOutSlowInEasing)) }
    val f by animateFloatAsState(started.value, label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(color.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(f).fillMaxHeight().clip(CircleShape).background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color))))
    }
}
