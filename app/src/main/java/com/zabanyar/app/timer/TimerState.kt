package com.zabanyar.app.timer

import kotlin.math.ceil

/** نوع تایمر: کل کلاس یا تسک. */
enum class TimerKind(val title: String) { CLASS("تایمر کلاس"), TASK("تایمر تسک") }

/**
 * وضعیت یک تایمر. زمان پایان بر اساس `elapsedRealtime` نگه‌داری می‌شود تا
 * تغییر ساعت گوشی یا خواب CPU باعث خطای شمارش نشود.
 */
data class TimerState(
    val kind: TimerKind,
    val totalMs: Long,
    val remainingMs: Long = totalMs,
    val running: Boolean = false,
    val endAtElapsed: Long = 0L,
    val warned: Boolean = false,
    val finished: Boolean = false,
) {
    /** کسر باقی‌مانده (۱ = پر، ۰ = تمام). */
    val fraction: Float get() = if (totalMs <= 0) 0f else (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
    val remainingSeconds: Long get() = ceil(remainingMs / 1000.0).toLong()
    /** شروع شده و هنوز ریست نشده (در حال اجرا، متوقف یا تمام‌شده). */
    val isActive: Boolean get() = running || finished || remainingMs < totalMs
    val isPaused: Boolean get() = !running && !finished && remainingMs < totalMs
    /** دقیقه‌ی آخر (فقط برای تایمرهای بلندتر از یک دقیقه معنا دارد). */
    val lastMinute: Boolean get() = !finished && remainingMs <= 60_000 && (totalMs > 60_000 || remainingMs <= 10_000) && isActive
}

data class TimersState(val classTimer: TimerState, val taskTimer: TimerState) {
    operator fun get(kind: TimerKind) = if (kind == TimerKind.CLASS) classTimer else taskTimer
    val anyRunning: Boolean get() = classTimer.running || taskTimer.running
    val anyActive: Boolean get() = classTimer.isActive || taskTimer.isActive
}
