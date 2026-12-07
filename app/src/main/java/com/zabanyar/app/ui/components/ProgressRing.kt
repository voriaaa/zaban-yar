package com.zabanyar.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * حلقه‌ی پیشرفت گرادیانی با انیمیشن نرم. وقتی [running] باشد یک هاله‌ی چرخان
 * و نقطه‌ی درخشان سر کمان نمایش داده می‌شود.
 */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    stroke: Dp = 6.dp,
    colors: List<Color>,
    trackColor: Color,
    running: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(450, easing = LinearEasing), label = "ring")
    // انیمیشن بی‌نهایت فقط وقتی تایمر در حال اجراست ساخته می‌شود (صرفه‌جویی در فریم و باتری)
    val spinState = if (running) {
        rememberInfiniteTransition(label = "ringGlow")
            .animateFloat(0f, 360f, infiniteRepeatable(tween(3000, easing = LinearEasing)), label = "spin")
    } else null
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2 + 1
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            drawArc(trackColor, 0f, 360f, false, topLeft, arcSize, style = Stroke(sw))
            if (spinState != null) {
                // هاله‌ی چرخان کم‌رنگ دور حلقه
                rotate(spinState.value) {
                    drawArc(
                        Brush.sweepGradient(listOf(Color.Transparent, colors.last().copy(alpha = 0.35f), Color.Transparent)),
                        0f, 360f, false, topLeft, arcSize, style = Stroke(sw * 0.6f),
                    )
                }
            }
            val sweep = 360f * animated
            if (sweep > 0.5f) {
                rotate(-90f) {
                    drawArc(
                        Brush.sweepGradient(colors + colors.first()),
                        0f, sweep, false, topLeft, arcSize, style = Stroke(sw, cap = StrokeCap.Round),
                    )
                }
                if (running) {
                    val angle = Math.toRadians((sweep - 90f).toDouble())
                    val r = arcSize.width / 2
                    val c = Offset(center.x + (r * cos(angle)).toFloat(), center.y + (r * sin(angle)).toFloat())
                    drawCircle(Color.White.copy(alpha = 0.9f), sw * 0.42f, c)
                    drawCircle(colors.last().copy(alpha = 0.35f), sw * 1.1f, c)
                }
            }
        }
        content()
    }
}
