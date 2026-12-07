package com.zabanyar.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.ClassSummary
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.data.prefs.SettingsRepository
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.ui.classroom.ClassForm
import com.zabanyar.app.ui.classroom.OtherSlot
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val classes: List<ClassSummary> = emptyList(),
    val studentCount: Int = 0,
    val sessionCount: Int = 0,
    /** همه‌ی نوبت‌های هفتگی همه‌ی کلاس‌ها. */
    val schedule: List<ScheduleSlotEntity> = emptyList(),
    /** مدت پیش‌فرض کلاس از تنظیمات (دقیقه). */
    val defaultDuration: Int = 90,
) {
    fun slotsOf(classId: Long) = schedule.filter { it.classId == classId }

    /** نوبت‌های کلاس‌های دیگر برای هشدار تداخل در فرم. */
    fun otherSlots(exceptClassId: Long?): List<OtherSlot> {
        val names = classes.associate { it.id to it.name }
        return schedule.filter { it.classId != exceptClassId }.map { OtherSlot(names[it.classId].orEmpty(), it) }
    }
}

class HomeViewModel(private val repo: ClassroomRepository, settings: SettingsRepository) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        repo.observeClassSummaries(), repo.observeStudentCount(), repo.observeSessionCount(),
        repo.observeSchedule(), settings.settings.map { it.classDurationMinutes },
    ) { classes, students, sessions, schedule, duration ->
        HomeUiState(false, classes, students, sessions, schedule, duration)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun createClass(form: ClassForm) = viewModelScope.launch {
        repo.createClass(form.name, form.description, form.colorIndex, form.plannedSessions, form.slots)
    }

    fun updateClass(summary: ClassSummary, form: ClassForm) = viewModelScope.launch {
        repo.updateClass(
            ClassEntity(summary.id, form.name, form.description, form.colorIndex, summary.createdAt, form.plannedSessions),
            form.slots,
        )
    }

    fun deleteClass(id: Long) = viewModelScope.launch { repo.deleteClass(id) }
}
