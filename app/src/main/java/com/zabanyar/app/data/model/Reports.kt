package com.zabanyar.app.data.model

import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.db.LectureEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity

/** امتیاز مثبت، منفی و خالص یک شاگرد (منفی به‌صورت عدد منفی نگه‌داری می‌شود). */
data class ScoreTotals(val positive: Int = 0, val negative: Int = 0) {
    val net: Int get() = positive + negative
    operator fun plus(value: Int): ScoreTotals =
        if (value >= 0) copy(positive = positive + value) else copy(negative = negative + value)
}

/** آمار حضور یک شاگرد. حاضر = ۱، تأخیر = ۰٫۵ و غایب = ۰ محاسبه می‌شود. */
data class AttendanceStats(val present: Int = 0, val late: Int = 0, val absent: Int = 0) {
    val total: Int get() = present + late + absent
    /** درصد حضور (۰ تا ۱۰۰). اگر رکوردی نباشد ۱۰۰ فرض می‌شود. */
    val percent: Float get() = if (total == 0) 100f else (present + late * 0.5f) * 100f / total
    operator fun plus(s: AttendanceStatus): AttendanceStats = when (s) {
        AttendanceStatus.PRESENT -> copy(present = present + 1)
        AttendanceStatus.LATE -> copy(late = late + 1)
        AttendanceStatus.ABSENT -> copy(absent = absent + 1)
    }
}

/** ردیف گزارش جلسه. */
data class SessionRow(
    val student: StudentEntity,
    val totals: ScoreTotals,
    val rank: Int,
    val attendance: AttendanceStatus?,
)

data class SessionReport(
    val className: String,
    val termName: String,
    val session: SessionEntity,
    val rows: List<SessionRow>,
) {
    val top: SessionRow? get() = rows.firstOrNull()?.takeIf { it.totals.net > 0 }
    val totalPositive: Int get() = rows.sumOf { it.totals.positive }
    val totalNegative: Int get() = rows.sumOf { it.totals.negative }
    val presentCount: Int get() = rows.count { it.attendance == AttendanceStatus.PRESENT }
    val lateCount: Int get() = rows.count { it.attendance == AttendanceStatus.LATE }
    val absentCount: Int get() = rows.count { it.attendance == AttendanceStatus.ABSENT }
}

/** ردیف گزارش ترم برای یک شاگرد. */
data class TermRow(
    val student: StudentEntity,
    val totals: ScoreTotals,
    /** امتیاز خالص در هر جلسه به ترتیب شماره‌ی جلسه. */
    val perSession: List<Int>,
    val average: Float,
    val attendance: AttendanceStats,
    /** شیب خط رگرسیون امتیاز خالص در طول جلسات. */
    val slope: Float,
    /** میانگین نیمه‌ی دوم منهای میانگین نیمه‌ی اول ترم. */
    val halfDelta: Float,
    val rank: Int,
    /** لکچر این ترم (اگر ارائه داده باشد). */
    val lecture: LectureEntity? = null,
)

data class TermReport(
    val className: String,
    val term: TermEntity,
    val sessions: List<SessionEntity>,
    val rows: List<TermRow>,
    /** تعداد جلسات برنامه‌ریزی‌شده‌ی ترم (۰ = نامشخص). */
    val plannedSessions: Int = 0,
) {
    /** تعداد شاگردانی که لکچر ارائه داده‌اند. */
    val lectureCount: Int get() = rows.count { it.lecture != null }

    /** میانگین نمره‌ی لکچرهای کلاس (نزدیک‌ترین نمره‌ی حرفی). */
    val averageLectureGrade: com.zabanyar.app.data.db.LectureGrade?
        get() = com.zabanyar.app.domain.ReportCalculator.averageGrade(rows.mapNotNull { it.lecture?.grade })

    /** جلسات باقی‌مانده تا پایان ترم؛ null اگر تعداد جلسات مشخص نشده باشد. */
    val remainingSessions: Int? get() = if (plannedSessions > 0) (plannedSessions - sessions.size).coerceAtLeast(0) else null
    val first: TermRow? get() = rows.firstOrNull()?.takeIf { it.totals.net > 0 }
    val totalNet: Int get() = rows.sumOf { it.totals.net }
    val classAverage: Float get() = if (rows.isEmpty()) 0f else rows.map { it.totals.net }.average().toFloat()
    val averageAttendance: Float get() = if (rows.isEmpty()) 0f else rows.map { it.attendance.percent }.average().toFloat()

    /** بیشترین پیشرفت: بزرگ‌ترین شیب مثبت (با معیار تکمیلی نیمه‌ی اول/دوم). */
    val mostImproved: TermRow?
        get() = if (sessions.size < 2) null else rows
            .filter { it.slope > 0f }
            .maxWithOrNull(compareBy<TermRow> { it.slope }.thenBy { it.halfDelta })
}
