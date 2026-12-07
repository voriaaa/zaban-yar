package com.zabanyar.app.data.backup

import androidx.room.withTransaction
import com.zabanyar.app.data.db.AppDatabase
import com.zabanyar.app.data.db.AttendanceEntity
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.db.ClassEntity
import com.zabanyar.app.data.db.LectureEntity
import com.zabanyar.app.data.db.LectureGrade
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.data.db.ScoreEntryEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** قالب فایل پشتیبان (نسخه‌پذیر). */
@Serializable
data class BackupFile(
    val app: String = "ZabanYar",
    val formatVersion: Int = 2,
    val exportedAt: Long,
    val classes: List<ClassDto>,
    val students: List<StudentDto>,
    val terms: List<TermDto>,
    val sessions: List<SessionDto>,
    val scores: List<ScoreDto>,
    val attendance: List<AttendanceDto>,
    // از نسخه‌ی ۲ (در فایل‌های قدیمی خالی است)
    val schedule: List<ScheduleDto> = emptyList(),
    val lectures: List<LectureDto> = emptyList(),
)

@Serializable data class ClassDto(val id: Long, val name: String, val description: String = "", val colorIndex: Int = 0, val createdAt: Long, val plannedSessions: Int = 0)
@Serializable data class StudentDto(val id: Long, val classId: Long, val name: String, val note: String = "", val createdAt: Long)
@Serializable data class TermDto(val id: Long, val classId: Long, val name: String, val startedAt: Long, val endedAt: Long? = null, val isActive: Boolean)
@Serializable data class SessionDto(val id: Long, val termId: Long, val classId: Long, val number: Int, val startedAt: Long, val endedAt: Long? = null, val isLocked: Boolean)
@Serializable data class ScoreDto(val id: Long, val sessionId: Long, val studentId: Long, val value: Int, val createdAt: Long)
@Serializable data class AttendanceDto(val sessionId: Long, val studentId: Long, val status: String, val updatedAt: Long)
@Serializable data class ScheduleDto(val id: Long, val classId: Long, val dayOfWeek: Int, val startMinute: Int, val durationMinutes: Int)
@Serializable data class LectureDto(val termId: Long, val studentId: Long, val grade: String, val topic: String = "", val presentedAt: Long)

/** خلاصه‌ی بازیابی برای نمایش به کاربر. */
data class RestoreResult(val classes: Int, val students: Int, val sessions: Int)

/** پشتیبان‌گیری و بازیابی کامل داده‌ها با JSON. */
class BackupManager(private val db: AppDatabase) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun exportJson(): String {
        val file = BackupFile(
            exportedAt = System.currentTimeMillis(),
            classes = db.classDao().all().map { ClassDto(it.id, it.name, it.description, it.colorIndex, it.createdAt, it.plannedSessions) },
            students = db.studentDao().all().map { StudentDto(it.id, it.classId, it.name, it.note, it.createdAt) },
            terms = db.termDao().all().map { TermDto(it.id, it.classId, it.name, it.startedAt, it.endedAt, it.isActive) },
            sessions = db.sessionDao().all().map { SessionDto(it.id, it.termId, it.classId, it.number, it.startedAt, it.endedAt, it.isLocked) },
            scores = db.scoreDao().all().map { ScoreDto(it.id, it.sessionId, it.studentId, it.value, it.createdAt) },
            attendance = db.attendanceDao().all().map { AttendanceDto(it.sessionId, it.studentId, it.status.name, it.updatedAt) },
            schedule = db.scheduleDao().all().map { ScheduleDto(it.id, it.classId, it.dayOfWeek, it.startMinute, it.durationMinutes) },
            lectures = db.lectureDao().all().map { LectureDto(it.termId, it.studentId, it.grade.name, it.topic, it.presentedAt) },
        )
        return json.encodeToString(BackupFile.serializer(), file)
    }

    /** جایگزینی کامل داده‌ها با محتوای فایل پشتیبان. در صورت خطا هیچ تغییری اعمال نمی‌شود. */
    suspend fun importJson(text: String): RestoreResult {
        val file = json.decodeFromString(BackupFile.serializer(), text)
        require(file.app == "ZabanYar") { "این فایل پشتیبان زبان‌یار نیست" }
        db.withTransaction {
            db.classDao().clear() // حذف آبشاری همه‌ی جداول وابسته
            db.classDao().insertAll(file.classes.map { ClassEntity(it.id, it.name, it.description, it.colorIndex, it.createdAt, it.plannedSessions) })
            db.studentDao().insertAll(file.students.map { StudentEntity(it.id, it.classId, it.name, it.note, it.createdAt) })
            db.termDao().insertAll(file.terms.map { TermEntity(it.id, it.classId, it.name, it.startedAt, it.endedAt, it.isActive) })
            db.sessionDao().insertAll(file.sessions.map { SessionEntity(it.id, it.termId, it.classId, it.number, it.startedAt, it.endedAt, it.isLocked) })
            db.scoreDao().insertAll(file.scores.map { ScoreEntryEntity(it.id, it.sessionId, it.studentId, it.value, it.createdAt) })
            db.attendanceDao().upsertAll(file.attendance.mapNotNull { a ->
                runCatching { AttendanceStatus.valueOf(a.status) }.getOrNull()
                    ?.let { AttendanceEntity(a.sessionId, a.studentId, it, a.updatedAt) }
            })
            db.scheduleDao().insertAll(file.schedule.filter { it.dayOfWeek in 0..6 }.map {
                ScheduleSlotEntity(it.id, it.classId, it.dayOfWeek, it.startMinute, it.durationMinutes)
            })
            db.lectureDao().upsertAll(file.lectures.mapNotNull { l ->
                runCatching { LectureGrade.valueOf(l.grade) }.getOrNull()
                    ?.let { LectureEntity(l.termId, l.studentId, it, l.topic, l.presentedAt) }
            })
        }
        return RestoreResult(file.classes.size, file.students.size, file.sessions.size)
    }
}
