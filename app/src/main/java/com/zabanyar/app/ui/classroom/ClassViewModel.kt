package com.zabanyar.app.ui.classroom

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.data.model.ScoreTotals
import com.zabanyar.app.data.prefs.SettingsRepository
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.domain.ReportCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.zabanyar.app.util.signedFa

/** دامنه‌ی نمایش امتیاز در کارت شاگردان. */
enum class ScoreScope { SESSION, TERM }

enum class SortMode { NAME, SCORE }

/** اطلاعات یک شاگرد برای کارت صفحه‌ی کلاس. */
data class StudentItem(
    val student: StudentEntity,
    val term: ScoreTotals,
    val session: ScoreTotals,
    val attendance: AttendanceStatus?,
)

data class ClassUiState(
    val loading: Boolean = true,
    val cls: ClassEntity? = null,
    val term: TermEntity? = null,
    val session: SessionEntity? = null,
    val students: List<StudentItem> = emptyList(),
    val sessionEntryCount: Int = 0,
    val scope: ScoreScope = ScoreScope.TERM,
    val sort: SortMode = SortMode.NAME,
)

/** رویدادهای یک‌باره برای UI (پیام، کنفتی، لرزش). */
sealed interface ClassEvent {
    data class Message(val text: String, val undoable: Boolean = false) : ClassEvent
    data class Confetti(val value: Int) : ClassEvent
    data class Shake(val studentId: Long) : ClassEvent
    data object NeedSession : ClassEvent
    data class SessionEnded(val sessionId: Long) : ClassEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class ClassViewModel(
    handle: SavedStateHandle,
    private val repo: ClassroomRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val classId: Long = checkNotNull(handle["classId"])

    private val scopeOverride = MutableStateFlow<ScoreScope?>(null)
    private val sort = MutableStateFlow(SortMode.NAME)
    private val _events = MutableSharedFlow<ClassEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<ClassEvent> = _events

    private val termFlow = repo.observeActiveTerm(classId)
    private val sessionFlow = repo.observeOpenSession(classId)

    private val termTotals = termFlow.flatMapLatest { t ->
        if (t == null) flowOf(emptyMap()) else repo.observeTermScores(t.id).map(ReportCalculator::totalsByStudent)
    }
    private val sessionScores = sessionFlow.flatMapLatest { s ->
        if (s == null) flowOf(emptyList()) else repo.observeSessionScores(s.id)
    }
    private val attendance = sessionFlow.flatMapLatest { s ->
        if (s == null) flowOf(emptyMap()) else repo.observeSessionAttendance(s.id).map { list -> list.associate { it.studentId to it.status } }
    }

    private val base = combine(
        repo.observeClass(classId), termFlow, sessionFlow, repo.observeStudents(classId), termTotals,
    ) { cls, term, session, students, totals -> Base(cls, term, session, students, totals) }

    val state: StateFlow<ClassUiState> = combine(
        base, sessionScores, attendance, scopeOverride, sort,
    ) { b, scores, att, scopeO, sortMode ->
        val sessionTotals = ReportCalculator.totalsByStudent(scores)
        val scope = scopeO ?: if (b.session != null) ScoreScope.SESSION else ScoreScope.TERM
        val items = b.students.map {
            StudentItem(it, b.totals[it.id] ?: ScoreTotals(), sessionTotals[it.id] ?: ScoreTotals(), att[it.id])
        }
        val sorted = when (sortMode) {
            SortMode.NAME -> items
            SortMode.SCORE -> items.sortedByDescending { if (scope == ScoreScope.SESSION) it.session.net else it.term.net }
        }
        ClassUiState(false, b.cls, b.term, b.session, sorted, scores.size, if (b.session == null) ScoreScope.TERM else scope, sortMode)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClassUiState())

    private data class Base(
        val cls: ClassEntity?, val term: TermEntity?, val session: SessionEntity?,
        val students: List<StudentEntity>, val totals: Map<Long, ScoreTotals>,
    )

    fun setScope(s: ScoreScope) { scopeOverride.value = s }
    fun toggleSort() { sort.value = if (sort.value == SortMode.NAME) SortMode.SCORE else SortMode.NAME }

    // ───── جلسه ─────
    fun startSession() = viewModelScope.launch {
        repo.startSession(classId)
        scopeOverride.value = null
        _events.emit(ClassEvent.Message("جلسه شروع شد؛ موفق باشید!"))
    }

    fun endSession() = viewModelScope.launch {
        val s = state.value.session ?: return@launch
        repo.endSession(s.id)
        _events.emit(ClassEvent.SessionEnded(s.id))
    }

    // ───── امتیاز ─────
    fun addScore(studentId: Long, value: Int) = viewModelScope.launch {
        val session = state.value.session
        if (session == null) { _events.emit(ClassEvent.NeedSession); return@launch }
        if (repo.addScore(session.id, studentId, value) == null) return@launch
        val name = state.value.students.firstOrNull { it.student.id == studentId }?.student?.name.orEmpty()
        val threshold = settings.settings.first().confettiThreshold
        if (value >= threshold) _events.emit(ClassEvent.Confetti(value))
        if (value < 0) _events.emit(ClassEvent.Shake(studentId))
        _events.emit(ClassEvent.Message(scoreMessage(name, value), undoable = true))
    }

    fun undo() = viewModelScope.launch {
        val session = state.value.session ?: return@launch
        val removed = repo.undoLastScore(session.id)
        val name = removed?.let { r -> state.value.students.firstOrNull { it.student.id == r.studentId }?.student?.name }
        _events.emit(ClassEvent.Message(if (removed != null) "امتیاز آخر ${name.orEmpty()} برگردانده شد" else "امتیازی برای بازگردانی نیست"))
    }

    // ───── حضور ─────
    fun setAttendance(studentId: Long, status: AttendanceStatus) = viewModelScope.launch {
        val session = state.value.session ?: return@launch
        repo.setAttendance(session.id, studentId, status)
    }

    // ───── شاگردان ─────
    fun addStudent(name: String, note: String) = viewModelScope.launch { repo.addStudent(classId, name, note) }

    /** افزودن گروهی: هر خط یک شاگرد. */
    fun addStudents(names: List<String>) = viewModelScope.launch {
        names.map { it.trim() }.filter { it.isNotEmpty() }.forEach { repo.addStudent(classId, it, "") }
    }

    fun updateStudent(s: StudentEntity, name: String, note: String) = viewModelScope.launch {
        repo.updateStudent(s.copy(name = name, note = note))
    }

    fun deleteStudent(s: StudentEntity) = viewModelScope.launch { repo.deleteStudent(s) }

    fun renameClass(name: String, description: String, color: Int) = viewModelScope.launch {
        state.value.cls?.let { repo.updateClass(it.copy(name = name, description = description, colorIndex = color)) }
    }

    private fun scoreMessage(name: String, value: Int): String {
        val v = value.signedFa()
        return if (value > 0) "$v امتیاز برای $name" else "$v امتیاز منفی برای $name"
    }
}
