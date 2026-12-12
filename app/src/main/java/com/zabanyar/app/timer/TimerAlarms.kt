package com.zabanyar.app.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import com.zabanyar.app.appContainer

/**
 * زمان‌بندی رویدادهای تایمر (هشدار دقیقه‌ی آخر و پایان) با AlarmManager.
 * به جای بیدار نگه‌داشتن پردازنده با WakeLock و شمارش مداوم، فقط در همان لحظه‌ها
 * گوشی بیدار می‌شود؛ بنابراین با صفحه‌ی خاموش تقریباً هیچ باتری مصرف نمی‌شود.
 */
class TimerAlarms(private val context: Context) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    /** لغو همه‌ی آلارم‌ها و زمان‌بندی رویداد بعدیِ هر تایمرِ در حال اجرا. */
    fun sync(state: TimersState) {
        TimerKind.entries.forEach { kind ->
            val pi = pendingIntent(kind)
            alarmManager.cancel(pi)
            val t = state[kind]
            if (!t.running) return@forEach
            val at = nextEventAt(t)
            if (canExact()) alarmManager.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
            else alarmManager.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
        }
    }

    private fun canExact(): Boolean = Build.VERSION.SDK_INT < 31 || alarmManager.canScheduleExactAlarms()

    private fun pendingIntent(kind: TimerKind): PendingIntent = PendingIntent.getBroadcast(
        context, REQUEST_BASE + kind.ordinal,
        Intent(context, TimerAlarmReceiver::class.java).setAction(ACTION_ALARM).putExtra(EXTRA_KIND, kind.name),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val ACTION_ALARM = "com.zabanyar.app.TIMER_ALARM"
        const val EXTRA_KIND = "kind"
        private const val REQUEST_BASE = 300

        /** لحظه‌ی رویداد بعدی (بر حسب elapsedRealtime): هشدار دقیقه‌ی آخر یا پایان. */
        fun nextEventAt(t: TimerState): Long =
            if (!t.warned && t.totalMs > 60_000 && t.endAtElapsed - 60_000 > android.os.SystemClock.elapsedRealtime()) t.endAtElapsed - 60_000
            else t.endAtElapsed
    }
}

/** دریافت آلارم تایمر: وضعیت را به‌روز می‌کند و هشدار را پخش می‌کند. */
class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TimerAlarms.ACTION_ALARM) return
        // بیدار ماندن کوتاه برای پخش کامل صدا و لرزش هشدار
        context.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ZabanYar:alert")
            .acquire(10_000L)
        context.appContainer.timers.onAlarm()
    }
}
