package com.zabanyar.app.ui.components

import androidx.core.content.ContextCompat
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * آیا انیمیشن‌های تزئینی (پس‌زمینه، هاله‌ها، تپش‌ها) فعال باشند؟
 * در «حالت کم‌مصرف»، صرفه‌جویی باتری گوشی یا خاموش بودن انیمیشن‌های سیستم، false است.
 */
val LocalDecorativeMotion = staticCompositionLocalOf { true }

/** وضعیت «صرفه‌جویی باتری» گوشی که با تغییرش به‌روز می‌شود. */
@Composable
fun rememberSystemPowerSave(): Boolean {
    val context = LocalContext.current
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var saving by remember { mutableStateOf(pm.isPowerSaveMode) }
    DisposableEffect(pm) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { saving = pm.isPowerSaveMode }
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        saving = pm.isPowerSaveMode
        onDispose { context.unregisterReceiver(receiver) }
    }
    return saving
}

/** اگر کاربر انیمیشن‌های سیستم را خاموش کرده باشد (دسترس‌پذیری/گزینه‌های توسعه‌دهنده). */
fun systemAnimationsOff(context: Context): Boolean =
    runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
        .getOrDefault(false)

/**
 * فاز خطی ۰ تا ۱ با دوره‌ی [periodMs] که فقط [fps] بار در ثانیه به‌روز می‌شود
 * (به جای ۶۰ تا ۱۲۰ فریم). برای حرکت‌های آهسته‌ی تزئینی چشم تفاوتی نمی‌بیند ولی پردازنده و GPU
 * تا ۵ تا ۱۰ برابر کمتر کار می‌کنند. وقتی اپ در پس‌زمینه است، ساعت فریم متوقف و حلقه هم معلق می‌شود.
 * وقتی [enabled] نباشد، فاز روی ۰ ثابت می‌ماند.
 */
@Composable
fun rememberSlowPhase(periodMs: Int, fps: Int = 12, enabled: Boolean = LocalDecorativeMotion.current): State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(enabled, periodMs, fps) {
        if (!enabled) {
            phase.floatValue = 0f
            return@LaunchedEffect
        }
        val frameMs = 1000L / fps.coerceIn(1, 60)
        val start = withInfiniteAnimationFrameMillis { it } - (phase.floatValue * periodMs).toLong()
        while (true) {
            val now = withInfiniteAnimationFrameMillis { it }
            phase.floatValue = ((now - start) % periodMs) / periodMs.toFloat()
            delay(frameMs)
        }
    }
    return phase
}

/** رفت‌وبرگشت: ۰ → ۱ → ۰ در یک دوره (معادل RepeatMode.Reverse). */
fun pingPong(phase: Float): Float = 1f - abs(2f * phase - 1f)

/** درون‌یابی خطی ساده. */
fun lerpF(from: Float, to: Float, f: Float): Float = from + (to - from) * f
