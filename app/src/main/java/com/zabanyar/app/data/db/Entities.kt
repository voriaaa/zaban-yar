package com.zabanyar.app.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * جدول کلاس‌ها (مثلاً Evolve 5C).
 * @property colorIndex اندیس رنگ تزئینی کارت کلاس در پالت تم.
 * @property plannedSessions تعداد جلسات برنامه‌ریزی‌شده‌ی هر ترم (۰ = نامشخص).
 */
@Entity(tableName = "classes")
data class ClassEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0") val plannedSessions: Int = 0,
)

/**
 * یک نوبت ثابت کلاس در برنامه‌ی هفتگی.
 * @property dayOfWeek روز هفته به ترتیب ایرانی: ۰ = شنبه … ۶ = جمعه.
 * @property startMinute ساعت شروع به دقیقه از نیمه‌شب (مثلاً ۱۷:۳۰ = ۱۰۵۰).
 */
@Entity(
    tableName = "class_schedule",
    foreignKeys = [ForeignKey(
        entity = ClassEntity::class, parentColumns = ["id"], childColumns = ["classId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("classId")],
)
data class ScheduleSlotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val dayOfWeek: Int,
    val startMinute: Int,
    val durationMinutes: Int,
) {
    val endMinute: Int get() = startMinute + durationMinutes
}

/** شاگردِ یک کلاس. با حذف کلاس، شاگردانش هم حذف می‌شوند. */
@Entity(
    tableName = "students",
    foreignKeys = [ForeignKey(
        entity = ClassEntity::class, parentColumns = ["id"], childColumns = ["classId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("classId")],
)
data class StudentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val name: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/** ترم آموزشی. هر کلاس حداکثر یک ترم فعال دارد. */
@Entity(
    tableName = "terms",
    foreignKeys = [ForeignKey(
        entity = ClassEntity::class, parentColumns = ["id"], childColumns = ["classId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("classId")],
)
data class TermEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val classId: Long,
    val name: String,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val isActive: Boolean = true,
)

/**
 * جلسه‌ی کلاس. پس از «پایان جلسه» [isLocked] می‌شود و دیگر قابل ویرایش نیست.
 * @property number شماره‌ی جلسه در ترم (از ۱).
 */
@Entity(
    tableName = "sessions",
    foreignKeys = [
        ForeignKey(
            entity = TermEntity::class, parentColumns = ["id"], childColumns = ["termId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("termId"), Index("classId")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val termId: Long,
    val classId: Long,
    val number: Int,
    val startedAt: Long = System.currentTimeMillis(),
    val endedAt: Long? = null,
    val isLocked: Boolean = false,
)

/** یک امتیاز ثبت‌شده؛ [value] مثبت یا منفی است. */
@Entity(
    tableName = "score_entries",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("sessionId"), Index("studentId")],
)
data class ScoreEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val studentId: Long,
    val value: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

/** وضعیت حضور شاگرد در یک جلسه. */
enum class AttendanceStatus { PRESENT, LATE, ABSENT;

    /** چرخه‌ی یک‌لمسی: حاضر ← تأخیر ← غایب ← حاضر */
    fun next(): AttendanceStatus = when (this) {
        PRESENT -> LATE
        LATE -> ABSENT
        ABSENT -> PRESENT
    }
}

@Entity(
    tableName = "attendance",
    primaryKeys = ["sessionId", "studentId"],
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class, parentColumns = ["id"], childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("studentId")],
)
data class AttendanceEntity(
    val sessionId: Long,
    val studentId: Long,
    val status: AttendanceStatus,
    val updatedAt: Long = System.currentTimeMillis(),
)

/** نمره‌ی لکچر به سبک نمره‌دهی حرفی (A+ تا F). */
enum class LectureGrade(val label: String, val points: Float) {
    A_PLUS("A+", 4.3f), A("A", 4.0f), A_MINUS("A-", 3.7f),
    B_PLUS("B+", 3.3f), B("B", 3.0f), B_MINUS("B-", 2.7f),
    C_PLUS("C+", 2.3f), C("C", 2.0f), C_MINUS("C-", 1.7f),
    D("D", 1.0f), F("F", 0f);

    /** گروه حرفی (A، B، C، D، F) برای رنگ‌بندی. */
    val letter: Char get() = label.first()
}

/**
 * لکچر (ارائه‌ی کلاسی) یک شاگرد در یک ترم؛ هر شاگرد در هر ترم یک لکچر دارد.
 */
@Entity(
    tableName = "lectures",
    primaryKeys = ["termId", "studentId"],
    foreignKeys = [
        ForeignKey(
            entity = TermEntity::class, parentColumns = ["id"], childColumns = ["termId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = StudentEntity::class, parentColumns = ["id"], childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("studentId")],
)
data class LectureEntity(
    val termId: Long,
    val studentId: Long,
    val grade: LectureGrade,
    val topic: String = "",
    val presentedAt: Long = System.currentTimeMillis(),
)
