package com.zabanyar.app.ui.sessions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.data.repository.ClassroomRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TermWithSessions(val term: TermEntity, val sessions: List<SessionEntity>)

data class TermsUiState(val loading: Boolean = true, val cls: ClassEntity? = null, val terms: List<TermWithSessions> = emptyList())

class TermsViewModel(handle: SavedStateHandle, private val repo: ClassroomRepository) : ViewModel() {
    val classId: Long = checkNotNull(handle["classId"])

    val state: StateFlow<TermsUiState> = combine(
        repo.observeClass(classId), repo.observeTerms(classId), repo.observeClassSessions(classId),
    ) { cls, terms, sessions ->
        val byTerm = sessions.groupBy { it.termId }
        TermsUiState(false, cls, terms.map { t -> TermWithSessions(t, byTerm[t.id].orEmpty().sortedByDescending { it.number }) })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TermsUiState())

    fun newTerm(name: String) = viewModelScope.launch { repo.startNewTerm(classId, name) }
    fun renameTerm(t: TermEntity, name: String) = viewModelScope.launch { repo.renameTerm(t, name) }
    fun deleteTerm(t: TermEntity) = viewModelScope.launch { repo.deleteTerm(t) }
    fun deleteSession(s: SessionEntity) = viewModelScope.launch { repo.deleteSession(s) }
}
