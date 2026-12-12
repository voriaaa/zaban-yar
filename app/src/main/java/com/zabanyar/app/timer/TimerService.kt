package com.zabanyar.app.timer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.zabanyar.app.MainActivity
import com.zabanyar.app.R
import com.zabanyar.app.appContainer
import com.zabanyar.app.util.formatDuration
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * سرویس پیش‌زمینه‌ی تایمرها: نوتیفیکیشن دائمی با زمان باقی‌مانده و دکمه‌های کنترل.
 *
 * برای صرفه‌جویی در باتری WakeLock نگه نمی‌دارد و نوتیفیکیشن را هر ثانیه از نو نمی‌سازد:
 * شمارش معکوس داخل نوتیفیکیشن را Chronometer خود سیستم انجام می‌دهد و نوتیفیکیشن فقط
 * وقتی ساخته می‌شود که وضعیت واقعاً عوض شود (شروع، توقف، ریست، پایان).
 * هشدارها را [TimerAlarms] زمان‌بندی می‌کند.
 */
class TimerService : LifecycleService() {
    private val controller get() = appContainer.timers

    override fun onCreate() {
        super.onCreate()
        TimerAlerts.ensureChannels(this)
        goForeground(buildNotification(controller.state.value))
        lifecycleScope.launch {
            controller.state
                .map { it to structureKey(it) }
                .distinctUntilChangedBy { it.second }
                .collect { (s, _) ->
                    if (!s.anyActive) {
                        running = false
                        ServiceCompat.stopForeground(this@TimerService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                        stopSelf()
                        return@collect
                    }
                    runCatching { NotificationManagerCompat.from(this@TimerService).notify(NOTIFICATION_ID, buildNotification(s)) }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        // هر startForegroundService باید با startForeground پاسخ داده شود
        goForeground(buildNotification(controller.state.value))
        when (intent?.action) {
            ACTION_TOGGLE_CLASS -> controller.toggle(TimerKind.CLASS)
            ACTION_TOGGLE_TASK -> controller.toggle(TimerKind.TASK)
            ACTION_RESET_TASK -> controller.reset(TimerKind.TASK)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        super.onDestroy()
    }

    private fun goForeground(n: Notification) {
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
    }

    /** بخشی از وضعیت که نمایش نوتیفیکیشن به آن وابسته است (بدون زمان باقی‌مانده‌ی در حال تغییر). */
    private data class TimerKey(val running: Boolean, val finished: Boolean, val active: Boolean, val endAt: Long, val pausedSec: Long)

    private fun TimerState.key() = TimerKey(running, finished, isActive, if (running) endAtElapsed else 0L, if (running) 0L else remainingSeconds)
    private fun structureKey(s: TimersState) = s.classTimer.key() to s.taskTimer.key()

    /** متن وضعیت وقتی تایمر در حال اجرا نیست. */
    private fun status(t: TimerState): String = when {
        t.finished -> "تمام شد ✓"
        t.isPaused -> "${formatDuration(t.remainingSeconds)} · متوقف"
        else -> "آماده"
    }

    /** متن ساده (برای صفحه‌ی قفل و دسترس‌پذیری). */
    private fun line(t: TimerState): String =
        "${t.kind.title}: " + if (t.running) "در حال اجرا" else status(t)

    private fun RemoteViews.bind(t: TimerState, time: Int, statusId: Int) {
        if (t.running) {
            setViewVisibility(time, View.VISIBLE)
            setViewVisibility(statusId, View.GONE)
            // شمارش معکوس تا endAtElapsed را خود سیستم نمایش می‌دهد
            setChronometer(time, t.endAtElapsed, null, true)
            setChronometerCountDown(time, true)
        } else {
            setChronometer(time, SystemClock.elapsedRealtime(), null, false)
            setViewVisibility(time, View.GONE)
            setViewVisibility(statusId, View.VISIBLE)
            setTextViewText(statusId, status(t))
        }
    }

    private fun buildNotification(s: TimersState): Notification {
        val title = line(s.classTimer)
        val text = line(s.taskTimer)
        val views = RemoteViews(packageName, R.layout.notification_timers).apply {
            bind(s.classTimer, R.id.class_time, R.id.class_status)
            bind(s.taskTimer, R.id.task_time, R.id.task_status)
        }
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TIMERS, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        fun action(action: String, label: String, req: Int) = NotificationCompat.Action(
            0, label,
            PendingIntent.getService(this, req, Intent(this, TimerService::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE),
        )
        return NotificationCompat.Builder(this, TimerAlerts.CHANNEL_ONGOING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views)
            .setColor(0xFF7C3AED.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(open)
            .addAction(action(ACTION_TOGGLE_CLASS, if (s.classTimer.running) "توقف کلاس" else "ادامه‌ی کلاس", 1))
            .addAction(action(ACTION_TOGGLE_TASK, if (s.taskTimer.running) "توقف تسک" else "شروع تسک", 2))
            .apply { if (s.taskTimer.isActive) addAction(action(ACTION_RESET_TASK, "ریست تسک", 3)) }
            .build()
    }

    companion object {
        private const val NOTIFICATION_ID = 1001
        const val ACTION_TOGGLE_CLASS = "com.zabanyar.app.TOGGLE_CLASS"
        const val ACTION_TOGGLE_TASK = "com.zabanyar.app.TOGGLE_TASK"
        const val ACTION_RESET_TASK = "com.zabanyar.app.RESET_TASK"

        @Volatile private var running = false

        /** شروع سرویس وقتی تایمری فعال است (توقف را خود سرویس انجام می‌دهد). */
        fun sync(context: Context, state: TimersState) {
            if (state.anyActive && !running) {
                running = true
                runCatching {
                    ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
                }.onFailure { running = false }
            }
        }
    }
}
