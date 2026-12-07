package com.zabanyar.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.Indigo400
import com.zabanyar.app.ui.theme.NegativeRoseLight
import com.zabanyar.app.ui.theme.PositiveGreenLight
import com.zabanyar.app.ui.theme.Violet300
import com.zabanyar.app.ui.theme.Violet500
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Particle(
    var x: Float, var y: Float,
    var vx: Float, var vy: Float,
    var rotation: Float, val spin: Float,
    val w: Float, val h: Float,
    val color: Color, val circle: Boolean,
)

private val confettiColors = listOf(Gold, Violet500, Violet300, Indigo400, PositiveGreenLight, NegativeRoseLight, Color.White)

/**
 * لایه‌ی کنفتی. هر بار [trigger] افزایش یابد یک انفجار از بالای صفحه رخ می‌دهد.
 * فیزیک ساده (گرانش + مقاومت هوا) در حلقه‌ی فریم اجرا می‌شود.
 */
@Composable
fun ConfettiOverlay(trigger: Int, modifier: Modifier = Modifier, count: Int = 140) {
    val particles = remember { ArrayList<Particle>() }
    var frame by remember { mutableLongStateOf(0L) }
    val canvasSize = remember { floatArrayOf(0f, 0f) }

    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        val w = canvasSize[0].takeIf { it > 0 } ?: 1080f
        val rnd = Random(System.nanoTime())
        repeat(count) {
            val angle = Math.toRadians(rnd.nextDouble(200.0, 340.0)).toFloat()
            val speed = rnd.nextFloat() * 900f + 700f
            particles += Particle(
                x = w * (0.3f + rnd.nextFloat() * 0.4f), y = -20f,
                vx = cos(angle) * speed * 0.6f, vy = -sin(angle) * speed * 0.55f,
                rotation = rnd.nextFloat() * 360f, spin = rnd.nextFloat() * 600f - 300f,
                w = rnd.nextFloat() * 14f + 10f, h = rnd.nextFloat() * 8f + 6f,
                color = confettiColors[rnd.nextInt(confettiColors.size)], circle = rnd.nextInt(5) == 0,
            )
        }
        var last = withFrameNanos { it }
        while (particles.isNotEmpty()) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
            val it = particles.iterator()
            while (it.hasNext()) {
                val p = it.next()
                p.vy += 1400f * dt          // گرانش
                p.vx *= (1f - 1.2f * dt)    // مقاومت هوا
                p.vy *= (1f - 0.6f * dt)
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.rotation += p.spin * dt
                if (p.y > canvasSize[1] + 60f) it.remove()
            }
            frame = now
        }
    }

    Canvas(modifier) {
        canvasSize[0] = size.width; canvasSize[1] = size.height
        @Suppress("UNUSED_EXPRESSION") frame // خواندن state برای رسم مجدد در هر فریم
        for (p in particles) {
            rotate(p.rotation, Offset(p.x, p.y)) {
                if (p.circle) drawCircle(p.color, p.h * 0.6f, Offset(p.x, p.y))
                else drawRect(p.color, Offset(p.x - p.w / 2, p.y - p.h / 2), Size(p.w, p.h))
            }
        }
    }
}
