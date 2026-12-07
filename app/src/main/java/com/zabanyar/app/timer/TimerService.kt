package com.zabanyar.app.timer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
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
import kotlinx.coroutines.launch

/**
 * سرویس پیش‌زمینه‌ی تایمرها: نوتیفیکیشن دائمی با زمان باقی‌مانده و دکمه‌های کنترل،
 * و WakeLock جزئی تا شمارش در حالت قفل گوشی هم دقیق ادامه یابد.
 */
class TimerService : LifecycleService() {
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastText: String? = null
    private val controller get() = appContainer.timers

    override fun onCreate() {
        super.onCreate()
        TimerAlerts.ensureChannels(this)
        goForeground(buildNotification(controller.state.value))
        lifecycleScope.launch {
            controller.state.collect { s ->
                if (!s.anyActive) {
                    running = false
                    ServiceCompat.stopForeground(this@TimerService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    return@collect
                }
                updateWakeLock(s.anyRunning)
                val n = buildNotification(s)
                val text = lastBuiltText
                if (text != lastText) {
                    lastText = text
                    runCatching { NotificationManagerCompat.from(this@TimerService).notify(NOTIFICATION_ID, n) }
                }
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
        updateWakeLock(false)
        running = false
        super.onDestroy()
    }

    private fun goForeground(n: Notification) {
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, n,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0,
        )
    }

    private fun updateWakeLock(hold: Boolean) {
        if (hold && wakeLock?.isHeld != true) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ZabanYar:timer")
                .apply { setReferenceCounted(false); acquire(4 * 60 * 60_000L) }
        } else if (!hold && wakeLock?.isHeld == true) {
            wakeLock?.release()
            wakeLock = null
        }
    }

    private var lastBuiltText = ""

    private fun line(t: TimerState): String = when {
        t.finished -> "${t.kind.title}: تمام شد"
        t.running -> "${t.kind.title}: ${formatDuration(t.remainingSeconds)}"
        t.isPaused -> "${t.kind.title}: ${formatDuration(t.remainingSeconds)} (متوقف)"
        else -> "${t.kind.title}: آماده"
    }

    private fun buildNotification(s: TimersState): Notification {
        val title = line(s.classTimer)
        val text = line(s.taskTimer)
        lastBuiltText = "$title|$text"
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
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title\n$text"))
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
