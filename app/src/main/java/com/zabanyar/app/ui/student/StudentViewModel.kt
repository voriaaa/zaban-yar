package com.zabanyar.app.ui.student

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.LectureEntity
import com.zabanyar.app.data.db.LectureGrade
import com.zabanyar.app.data.db.ScoreEntryEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.data.model.AttendanceStats
import com.zabanyar.app.data.model.ScoreTotals
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.domain.ReportCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** یک امتیاز در تاریخچه به همراه شماره‌ی جلسه. */
data class HistoryItem(val entry: ScoreEntryEntity, val sessionNumber: Int?)

data class StudentUiState(
    val loading: Boolean = true,
    val student: StudentEntity? = null,
    val className: String = "",
    val terms: List<TermEntity> = emptyList(),
    val selectedTerm: TermEntity? = null,
    val sessions: List<SessionEntity> = emptyList(),
    val totals: ScoreTotals = ScoreTotals(),
    val series: List<Int> = emptyList(),
    val slope: Float = 0f,
    val attendance: AttendanceStats = AttendanceStats(),
    val history: List<HistoryItem> = emptyList(),
    /** لکچر ترم انتخاب‌شده. */
    val lecture: LectureEntity? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StudentViewModel(handle: SavedStateHandle, private val repo: ClassroomRepository) : ViewModel() {
    private val studentId: Long = checkNotNull(handle["studentId"])
    private val selectedTermId = MutableStateFlow<Long?>(null)

    val state: StateFlow<StudentUiState> = repo.observeStudent(studentId).filterNotNull().flatMapLatest { student ->
        val meta = combine(repo.observeClass(student.classId), repo.observeTerms(student.classId), repo.observeClassSessions(student.classId)) { c, t, s -> Triple(c, t, s) }
        combine(
            meta, repo.observeStudentScores(studentId), repo.observeStudentAttendance(studentId), selectedTermId,
            repo.observeStudentLectures(studentId),
        ) { (cls, terms, allSessions), scores, att, selId, lectures ->
            val term = terms.firstOrNull { it.id == selId } ?: terms.firstOrNull { it.isActive } ?: terms.firstOrNull()
            val sessions = allSessions.filter { it.termId == term?.id }.sortedBy { it.number }
            val sessionIds = sessions.map { it.id }.toSet()
            val termScores = scores.filter { it.sessionId in sessionIds }
            val bySession = termScores.groupBy { it.sessionId }.mapValues { e -> e.value.sumOf { it.value } }
            val series = sessions.map { bySession[it.id] ?: 0 }
            val numbers = allSessions.associate { it.id to it.number }
            StudentUiState(
                loading = false,
                student = student,
                className = cls?.name.orEmpty(),
                terms = terms,
                selectedTerm = term,
                sessions = sessions,
                totals = ReportCalculator.totalsByStudent(termScores)[studentId] ?: ScoreTotals(),
                series = series,
                slope = ReportCalculator.regressionSlope(series),
                attendance = att.filter { it.sessionId in sessionIds }.fold(AttendanceStats()) { a, e -> a + e.status },
                history = termScores.sortedByDescending { it.createdAt }.take(60).map { HistoryItem(it, numbers[it.sessionId]) },
                lecture = lectures.firstOrNull { it.termId == term?.id },
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StudentUiState())

    fun selectTerm(id: Long) { selectedTermId.value = id }

    fun setLecture(grade: LectureGrade, topic: String) = viewModelScope.launch {
        val s = state.value
        val term = s.selectedTerm ?: return@launch
        repo.setLecture(term.id, studentId, grade, topic, s.lecture?.presentedAt ?: System.currentTimeMillis())
    }

    fun deleteLecture() = viewModelScope.launch {
        val term = state.value.selectedTerm ?: return@launch
        repo.deleteLecture(term.id, studentId)
    }
}
