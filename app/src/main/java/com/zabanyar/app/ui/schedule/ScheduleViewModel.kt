package com.zabanyar.app.ui.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.ClassSummary
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.domain.ScheduleCalculator
import com.zabanyar.app.domain.WeekStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class ScheduleUiState(
    val loading: Boolean = true,
    val slots: List<ScheduleSlotEntity> = emptyList(),
    val classes: Map<Long, ClassSummary> = emptyMap(),
    val stats: WeekStats = ScheduleCalculator.weekStats(emptyList()),
    /** نوبت‌هایی که با نوبت دیگری هم‌زمان‌اند. */
    val overlaps: Set<ScheduleSlotEntity> = emptySet(),
)

class ScheduleViewModel(repo: ClassroomRepository) : ViewModel() {
    val state: StateFlow<ScheduleUiState> = combine(repo.observeSchedule(), repo.observeClassSummaries()) { slots, classes ->
        ScheduleUiState(
            loading = false,
            slots = slots,
            classes = classes.associateBy { it.id },
            stats = ScheduleCalculator.weekStats(slots),
            overlaps = ScheduleCalculator.overlaps(slots),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleUiState())
}
