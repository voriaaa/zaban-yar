package com.zabanyar.app.timer

import android.content.Context
import android.os.SystemClock
import com.zabanyar.app.data.prefs.AppSettings
import com.zabanyar.app.data.prefs.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * منطق دو تایمر هم‌زمان (singleton در سطح اپ).
 *
 * صرفه‌جویی در باتری:
 * - زمان باقی‌مانده همیشه از روی `endAtElapsed` محاسبه می‌شود؛ پس لازم نیست مداوم شمرد.
 * - شمارش ۲۰۰ میلی‌ثانیه‌ای فقط وقتی اپ روی صفحه است انجام می‌شود ([setUiVisible]).
 * - هشدار دقیقه‌ی آخر و پایان با [TimerAlarms] (AlarmManager) زمان‌بندی می‌شوند؛
 *   هیچ WakeLock دائمی‌ای نگه داشته نمی‌شود.
 * - [TimerService] فقط نوتیفیکیشن را نشان می‌دهد و شمارش معکوس آن را خود سیستم انجام می‌دهد.
 */
class TimerController(
    private val context: Context,
    settingsRepo: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val alerts = TimerAlerts(context)
    private val alarms = TimerAlarms(context)
    private var uiVisible = false
    private var settings = AppSettings()

    private val _state = MutableStateFlow(
        TimersState(
            TimerState(TimerKind.CLASS, 90 * 60_000L),
            TimerState(TimerKind.TASK, 5 * 60_000L),
        )
    )
    val state: StateFlow<TimersState> = _state.asStateFlow()

    private var ticker: Job? = null

    init {
        scope.launch {
            settingsRepo.settings.collect { s ->
                settings = s
                alerts.soundEnabled = s.soundEnabled
                alerts.vibrationEnabled = s.vibrationEnabled
                // مدت پیش‌فرض کلاس فقط وقتی تایمر کلاس شروع نشده اعمال می‌شود
                val cls = _state.value.classTimer
                if (!cls.isActive) update(TimerKind.CLASS) { TimerState(TimerKind.CLASS, s.classDurationMinutes * 60_000L) }
            }
        }
    }

    fun start(kind: TimerKind) {
        val t = _state.value[kind]
        if (t.running) return
        val base = if (t.finished || t.remainingMs <= 0) t.copy(remainingMs = t.totalMs, finished = false, warned = false) else t
        update(kind) {
            base.copy(running = true, endAtElapsed = SystemClock.elapsedRealtime() + base.remainingMs)
        }
        alerts.stop()
        ensureTicker()
    }

    fun pause(kind: TimerKind) {
        val t = _state.value[kind]
        if (!t.running) return
        update(kind) { it.copy(running = false, remainingMs = (it.endAtElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0)) }
        syncExternal()
    }

    fun toggle(kind: TimerKind) = if (_state.value[kind].running) pause(kind) else start(kind)

    fun reset(kind: TimerKind) {
        update(kind) { TimerState(kind, it.totalMs) }
        if (!_state.value.anyRunning) alerts.stop()
        syncExternal()
    }

    /** تنظیم مدت تایمر؛ تایمر ریست می‌شود. */
    fun setDuration(kind: TimerKind, ms: Long, autoStart: Boolean = false) {
        update(kind) { TimerState(kind, ms.coerceIn(1_000L, 12 * 3_600_000L)) }
        if (autoStart) start(kind) else syncExternal()
    }

    /** اضافه‌کردن زمان به تایمر (مثلاً +۱ دقیقه). */
    fun addTime(kind: TimerKind, ms: Long) {
        update(kind) { t ->
            if (t.running) t.copy(endAtElapsed = t.endAtElapsed + ms, totalMs = t.totalMs + ms, warned = false)
            else t.copy(remainingMs = t.remainingMs + ms, totalMs = maxOf(t.totalMs, t.remainingMs + ms), finished = false, warned = false)
        }
        syncExternal()
    }

    /**
     * اپ روی صفحه آمد یا از آن رفت (از MainActivity). شمارش پیوسته فقط برای نمایش روان
     * روی صفحه لازم است؛ در پس‌زمینه آلارم‌ها رویدادها را مدیریت می‌کنند.
     */
    fun setUiVisible(visible: Boolean) {
        uiVisible = visible
        if (visible) {
            tick()
            if (_state.value.anyRunning) ensureTicker()
        } else {
            ticker?.cancel()
            ticker = null
        }
    }

    /** آلارم سیستم رسید (هشدار دقیقه‌ی آخر یا پایان). */
    fun onAlarm() {
        tick()
        // اگر آلارم کمی زودتر رسیده و رویدادی رخ نداده، رویداد بعدی دوباره زمان‌بندی شود
        alarms.sync(_state.value)
    }

    /** همگام‌سازی نوتیفیکیشن و آلارم‌ها با وضعیت فعلی. */
    private fun syncExternal() {
        TimerService.sync(context, _state.value)
        alarms.sync(_state.value)
    }

    fun stopAlert() = alerts.stop()

    private fun update(kind: TimerKind, f: (TimerState) -> TimerState) = _state.update { s ->
        if (kind == TimerKind.CLASS) s.copy(classTimer = f(s.classTimer)) else s.copy(taskTimer = f(s.taskTimer))
    }

    private fun ensureTicker() {
        syncExternal()
        if (!uiVisible || ticker?.isActive == true) return
        ticker = scope.launch {
            while (isActive) {
                tick()
                if (!_state.value.anyRunning) break
                delay(200)
            }
        }
    }

    private fun tick() {
        val now = SystemClock.elapsedRealtime()
        var event = false
        TimerKind.entries.forEach { kind ->
            val t = _state.value[kind]
            if (!t.running) return@forEach
            val rem = (t.endAtElapsed - now).coerceAtLeast(0)
            var next = t.copy(remainingMs = rem)
            if (!t.warned && rem in 1..60_000 && t.totalMs > 60_000) {
                next = next.copy(warned = true)
                alerts.lastMinute(kind)
                event = true
            }
            if (rem <= 0) {
                next = next.copy(running = false, finished = true, remainingMs = 0)
                alerts.finished(kind)
                event = true
            }
            update(kind) { next }
        }
        if (event) syncExternal()
    }
}
