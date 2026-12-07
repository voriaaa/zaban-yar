package com.zabanyar.app.data.repository

import androidx.room.withTransaction
import com.zabanyar.app.data.db.AppDatabase
import com.zabanyar.app.data.db.AttendanceEntity
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.ScoreEntryEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.domain.ReportCalculator
import com.zabanyar.app.util.toFaDigits
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf

/**
 * تنها منبع حقیقت داده‌های کلاس. همه‌ی قواعد کسب‌وکار (ترم فعال، قفل جلسه، ...)
 * اینجا پیاده شده‌اند تا ViewModel ها ساده بمانند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ClassroomRepository(private val db: AppDatabase) {
    private val classDao = db.classDao()
    private val studentDao = db.studentDao()
    private val termDao = db.termDao()
    private val sessionDao = db.sessionDao()
    private val scoreDao = db.scoreDao()
    private val attendanceDao = db.attendanceDao()

    // ───────────── کلاس‌ها ─────────────
    fun observeClassSummaries() = classDao.observeSummaries()
    fun observeClass(id: Long) = classDao.observe(id)
    fun observeStudentCount() = studentDao.observeCount()
    fun observeSessionCount() = sessionDao.observeCount()

    /** ساخت کلاس جدید به همراه «ترم ۱». */
    suspend fun createClass(name: String, description: String, colorIndex: Int): Long = db.withTransaction {
        val id = classDao.insert(ClassEntity(name = name.trim(), description = description.trim(), colorIndex = colorIndex))
        termDao.insert(TermEntity(classId = id, name = "ترم ${"1".toFaDigits()}"))
        id
    }

    suspend fun updateClass(entity: ClassEntity) = classDao.update(entity.copy(name = entity.name.trim()))
    suspend fun deleteClass(id: Long) { classDao.get(id)?.let { classDao.delete(it) } }

    // ───────────── شاگردان ─────────────
    fun observeStudents(classId: Long) = studentDao.observeByClass(classId)
    fun observeStudent(id: Long) = studentDao.observe(id)

    /** افزودن شاگرد؛ اگر جلسه‌ای باز باشد، حضورش «حاضر» ثبت می‌شود. */
    suspend fun addStudent(classId: Long, name: String, note: String): Long = db.withTransaction {
        val id = studentDao.insert(StudentEntity(classId = classId, name = name.trim(), note = note.trim()))
        sessionDao.open(classId)?.let {
            attendanceDao.upsert(AttendanceEntity(it.id, id, AttendanceStatus.PRESENT))
        }
        id
    }

    suspend fun updateStudent(entity: StudentEntity) = studentDao.update(entity.copy(name = entity.name.trim()))
    suspend fun deleteStudent(entity: StudentEntity) = studentDao.delete(entity)

    // ───────────── ترم‌ها ─────────────
    fun observeTerms(classId: Long) = termDao.observeByClass(classId)
    fun observeActiveTerm(classId: Long) = termDao.observeActive(classId)
    fun observeTerm(id: Long) = termDao.observe(id)

    /** پایان ترم فعلی (و جلسه‌ی باز) و شروع ترم تازه. */
    suspend fun startNewTerm(classId: Long, name: String): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        sessionDao.open(classId)?.let { sessionDao.update(it.copy(isLocked = true, endedAt = now)) }
        termDao.active(classId)?.let { termDao.update(it.copy(isActive = false, endedAt = now)) }
        val title = name.ifBlank { "ترم ${(termDao.countByClass(classId) + 1).toString().toFaDigits()}" }
        termDao.insert(TermEntity(classId = classId, name = title.trim()))
    }

    suspend fun renameTerm(term: TermEntity, name: String) = termDao.update(term.copy(name = name.trim()))

    /** حذف ترم؛ اگر ترم فعال حذف شود، ترم دیگری فعال یا ساخته می‌شود. */
    suspend fun deleteTerm(term: TermEntity) = db.withTransaction {
        termDao.delete(term)
        if (term.isActive && termDao.active(term.classId) == null) {
            termDao.insert(TermEntity(classId = term.classId, name = "ترم ${(termDao.countByClass(term.classId) + 1).toString().toFaDigits()}"))
        }
    }

    // ───────────── جلسات ─────────────
    fun observeOpenSession(classId: Long) = sessionDao.observeOpen(classId)
    fun observeSessions(termId: Long) = sessionDao.observeByTerm(termId)
    fun observeClassSessions(classId: Long) = sessionDao.observeByClass(classId)

    /** شروع جلسه در ترم فعال؛ همه‌ی شاگردان «حاضر» ثبت می‌شوند. */
    suspend fun startSession(classId: Long): Long = db.withTransaction {
        sessionDao.open(classId)?.let { return@withTransaction it.id }
        val term = termDao.active(classId)
            ?: TermEntity(classId = classId, name = "ترم ${"1".toFaDigits()}").let { it.copy(id = termDao.insert(it)) }
        val number = sessionDao.maxNumber(term.id) + 1
        val sessionId = sessionDao.insert(SessionEntity(termId = term.id, classId = classId, number = number))
        attendanceDao.upsertAll(studentDao.byClass(classId).map {
            AttendanceEntity(sessionId, it.id, AttendanceStatus.PRESENT)
        })
        sessionId
    }

    /** پایان و قفل جلسه. */
    suspend fun endSession(sessionId: Long) {
        sessionDao.get(sessionId)?.takeIf { !it.isLocked }?.let {
            sessionDao.update(it.copy(isLocked = true, endedAt = System.currentTimeMillis()))
        }
    }

    suspend fun deleteSession(session: SessionEntity) = sessionDao.delete(session)

    // ───────────── امتیاز ─────────────
    fun observeSessionScores(sessionId: Long) = scoreDao.observeBySession(sessionId)
    fun observeTermScores(termId: Long) = scoreDao.observeByTerm(termId)
    fun observeStudentScores(studentId: Long) = scoreDao.observeByStudent(studentId)

    /** ثبت امتیاز فقط در جلسه‌ی باز ممکن است؛ در غیر این صورت null برمی‌گردد. */
    suspend fun addScore(sessionId: Long, studentId: Long, value: Int): Long? {
        if (value == 0) return null
        val session = sessionDao.get(sessionId) ?: return null
        if (session.isLocked) return null
        return scoreDao.insert(ScoreEntryEntity(sessionId = sessionId, studentId = studentId, value = value))
    }

    /** حذف آخرین امتیاز جلسه‌ی باز (Undo). */
    suspend fun undoLastScore(sessionId: Long): ScoreEntryEntity? = db.withTransaction {
        val session = sessionDao.get(sessionId)
        if (session == null || session.isLocked) return@withTransaction null
        scoreDao.lastInSession(sessionId)?.also { scoreDao.delete(it) }
    }

    // ───────────── حضور و غیاب ─────────────
    fun observeSessionAttendance(sessionId: Long) = attendanceDao.observeBySession(sessionId)
    fun observeTermAttendance(termId: Long) = attendanceDao.observeByTerm(termId)
    fun observeStudentAttendance(studentId: Long) = attendanceDao.observeByStudent(studentId)

    suspend fun setAttendance(sessionId: Long, studentId: Long, status: AttendanceStatus) {
        val session = sessionDao.get(sessionId) ?: return
        if (session.isLocked) return
        attendanceDao.upsert(AttendanceEntity(sessionId, studentId, status))
    }

    // ───────────── گزارش‌ها ─────────────
    fun observeSessionReport(sessionId: Long): Flow<SessionReport> =
        sessionDao.observe(sessionId).filterNotNull().flatMapLatest { session ->
            combine(
                classDao.observe(session.classId),
                termDao.observe(session.termId),
                studentDao.observeByClass(session.classId),
                scoreDao.observeBySession(session.id),
                attendanceDao.observeBySession(session.id),
            ) { cls, term, students, scores, att ->
                ReportCalculator.sessionReport(cls?.name.orEmpty(), term?.name.orEmpty(), session, students, scores, att)
            }
        }

    fun observeTermReport(termId: Long): Flow<TermReport> =
        termDao.observe(termId).flatMapLatest { term ->
            if (term == null) return@flatMapLatest flowOf()
            combine(
                classDao.observe(term.classId),
                sessionDao.observeByTerm(term.id),
                studentDao.observeByClass(term.classId),
                scoreDao.observeByTerm(term.id),
                attendanceDao.observeByTerm(term.id),
            ) { cls, sessions, students, scores, att ->
                ReportCalculator.termReport(cls?.name.orEmpty(), term, sessions, students, scores, att)
            }
        }
}
