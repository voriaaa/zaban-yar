package com.zabanyar.app.ui.reports

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.data.repository.ClassroomRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class SessionReportViewModel(handle: SavedStateHandle, repo: ClassroomRepository) : ViewModel() {
    val sessionId: Long = checkNotNull(handle["sessionId"])
    val report: StateFlow<SessionReport?> = repo.observeSessionReport(sessionId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

class TermReportViewModel(handle: SavedStateHandle, repo: ClassroomRepository) : ViewModel() {
    val termId: Long = checkNotNull(handle["termId"])
    val report: StateFlow<TermReport?> = repo.observeTermReport(termId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
