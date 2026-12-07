package com.zabanyar.app.ui.timer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.prefs.AppSettings
import com.zabanyar.app.data.prefs.SettingsRepository
import com.zabanyar.app.timer.TimerController
import com.zabanyar.app.timer.TimerKind
import com.zabanyar.app.timer.TimersState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TimerViewModel(private val timers: TimerController, private val settingsRepo: SettingsRepository) : ViewModel() {
    val state: StateFlow<TimersState> = timers.state
    val settings: StateFlow<AppSettings> = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun toggle(kind: TimerKind) = timers.toggle(kind)
    fun reset(kind: TimerKind) = timers.reset(kind)
    fun addMinute(kind: TimerKind) = timers.addTime(kind, 60_000)

    /** انتخاب زمان آماده‌ی تسک و شروع فوری آن. */
    fun preset(minutes: Int) = timers.setDuration(TimerKind.TASK, minutes * 60_000L, autoStart = true)

    fun setCustomTask(seconds: Int) {
        timers.setDuration(TimerKind.TASK, seconds * 1000L, autoStart = true)
        viewModelScope.launch { settingsRepo.setCustomTask(seconds) }
    }

    /** تغییر مدت کلاس؛ به‌عنوان پیش‌فرض جدید هم ذخیره می‌شود. */
    fun setClassDuration(minutes: Int) {
        timers.setDuration(TimerKind.CLASS, minutes * 60_000L)
        viewModelScope.launch { settingsRepo.setClassDuration(minutes) }
    }
}
