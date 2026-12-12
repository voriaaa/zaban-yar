package com.zabanyar.app

import android.app.AlarmManager
import android.content.Context
import android.os.SystemClock
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zabanyar.app.timer.TimerAlarms
import com.zabanyar.app.timer.TimerKind
import com.zabanyar.app.timer.TimerState
import com.zabanyar.app.timer.TimersState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** زمان‌بندی آلارم‌های تایمر به جای WakeLock دائمی. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TimerAlarmsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val am = context.getSystemService(AlarmManager::class.java)

    private fun running(kind: TimerKind, totalMs: Long, remainingMs: Long, warned: Boolean = false): TimerState {
        val now = SystemClock.elapsedRealtime()
        return TimerState(kind, totalMs, remainingMs, running = true, endAtElapsed = now + remainingMs, warned = warned)
    }

    @Test fun nextEvent_isLastMinuteWarningThenEnd() {
        val t = running(TimerKind.CLASS, 90 * 60_000L, 30 * 60_000L)
        assertEquals(t.endAtElapsed - 60_000, TimerAlarms.nextEventAt(t))
        assertEquals(t.endAtElapsed, TimerAlarms.nextEventAt(t.copy(warned = true)))
        // تایمر کوتاه‌تر از یک دقیقه هشدار دقیقه‌ی آخر ندارد
        val short = running(TimerKind.TASK, 30_000L, 30_000L)
        assertEquals(short.endAtElapsed, TimerAlarms.nextEventAt(short))
    }

    @Test fun sync_schedulesOnlyRunningTimers_andCancelsOnPause() {
        val alarms = TimerAlarms(context)
        val cls = running(TimerKind.CLASS, 90 * 60_000L, 90 * 60_000L)
        val task = TimerState(TimerKind.TASK, 5 * 60_000L)
        alarms.sync(TimersState(cls, task))
        val scheduled = shadowOf(am).scheduledAlarms
        assertEquals(1, scheduled.size)
        assertEquals(cls.endAtElapsed - 60_000, scheduled.single().triggerAtTime)

        alarms.sync(TimersState(cls.copy(running = false), task))
        assertNull(shadowOf(am).nextScheduledAlarm)
    }
}
