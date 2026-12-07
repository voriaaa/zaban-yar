package com.zabanyar.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.ClassSummary
import com.zabanyar.app.data.repository.ClassroomRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val loading: Boolean = true,
    val classes: List<ClassSummary> = emptyList(),
    val studentCount: Int = 0,
    val sessionCount: Int = 0,
)

class HomeViewModel(private val repo: ClassroomRepository) : ViewModel() {

    val state: StateFlow<HomeUiState> = combine(
        repo.observeClassSummaries(), repo.observeStudentCount(), repo.observeSessionCount(),
    ) { classes, students, sessions ->
        HomeUiState(false, classes, students, sessions)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun createClass(name: String, description: String, color: Int) = viewModelScope.launch {
        repo.createClass(name, description, color)
    }

    fun updateClass(summary: ClassSummary, name: String, description: String, color: Int) = viewModelScope.launch {
        repo.updateClass(ClassEntity(summary.id, name, description, color, summary.createdAt))
    }

    fun deleteClass(id: Long) = viewModelScope.launch { repo.deleteClass(id) }
}
