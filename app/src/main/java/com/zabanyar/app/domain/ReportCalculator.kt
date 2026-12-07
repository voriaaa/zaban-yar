package com.zabanyar.app.domain

import com.zabanyar.app.data.db.AttendanceEntity
import com.zabanyar.app.data.db.ScoreEntryEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.data.model.AttendanceStats
import com.zabanyar.app.data.model.ScoreTotals
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.SessionRow
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.data.model.TermRow

/** محاسبات خالص (بدون وابستگی به اندروید) برای گزارش‌های جلسه و ترم. */
object ReportCalculator {

    /** جمع امتیازها به تفکیک شاگرد. */
    fun totalsByStudent(entries: List<ScoreEntryEntity>): Map<Long, ScoreTotals> =
        entries.groupingBy { it.studentId }.fold(ScoreTotals()) { acc, e -> acc + e.value }

    /**
     * رتبه‌بندی رقابتی (۱، ۱، ۳): هم‌امتیازها رتبه‌ی یکسان می‌گیرند.
     * ورودی باید از قبل به‌صورت نزولی مرتب شده باشد.
     */
    fun <T> competitionRanks(sorted: List<T>, key: (T) -> Int): List<Int> {
        val ranks = ArrayList<Int>(sorted.size)
        sorted.forEachIndexed { i, item ->
            ranks += if (i > 0 && key(sorted[i - 1]) == key(item)) ranks[i - 1] else i + 1
        }
        return ranks
    }

    fun sessionReport(
        className: String,
        termName: String,
        session: SessionEntity,
        students: List<StudentEntity>,
        entries: List<ScoreEntryEntity>,
        attendance: List<AttendanceEntity>,
    ): SessionReport {
        val totals = totalsByStudent(entries)
        val att = attendance.associateBy { it.studentId }
        val sorted = students
            .map { it to (totals[it.id] ?: ScoreTotals()) }
            .sortedWith(compareByDescending<Pair<StudentEntity, ScoreTotals>> { it.second.net }
                .thenByDescending { it.second.positive }
                .thenBy { it.first.name })
        val ranks = competitionRanks(sorted) { it.second.net }
        val rows = sorted.mapIndexed { i, (s, t) -> SessionRow(s, t, ranks[i], att[s.id]?.status) }
        return SessionReport(className, termName, session, rows)
    }

    fun termReport(
        className: String,
        term: TermEntity,
        sessions: List<SessionEntity>,
        students: List<StudentEntity>,
        entries: List<ScoreEntryEntity>,
        attendance: List<AttendanceEntity>,
    ): TermReport {
        val orderedSessions = sessions.sortedBy { it.number }
        // امتیاز خالص هر شاگرد در هر جلسه
        val perStudentSession: Map<Long, Map<Long, Int>> = entries
            .groupBy { it.studentId }
            .mapValues { (_, list) -> list.groupBy { it.sessionId }.mapValues { e -> e.value.sumOf { it.value } } }
        val totals = totalsByStudent(entries)
        val attByStudent = attendance.groupBy { it.studentId }

        val unsorted = students.map { s ->
            val bySession = perStudentSession[s.id].orEmpty()
            val series = orderedSessions.map { bySession[it.id] ?: 0 }
            val t = totals[s.id] ?: ScoreTotals()
            val stats = attByStudent[s.id].orEmpty().fold(AttendanceStats()) { acc, a -> acc + a.status }
            TermRow(
                student = s,
                totals = t,
                perSession = series,
                average = if (series.isEmpty()) 0f else t.net.toFloat() / series.size,
                attendance = stats,
                slope = regressionSlope(series),
                halfDelta = halfDelta(series),
                rank = 0,
            )
        }
        val sorted = unsorted.sortedWith(
            compareByDescending<TermRow> { it.totals.net }
                .thenByDescending { it.attendance.percent }
                .thenBy { it.student.name }
        )
        val ranks = competitionRanks(sorted) { it.totals.net }
        return TermReport(className, term, orderedSessions, sorted.mapIndexed { i, r -> r.copy(rank = ranks[i]) })
    }

    /** شیب رگرسیون خطی حداقل مربعات برای y بر حسب x = 0..n-1. */
    fun regressionSlope(y: List<Int>): Float {
        val n = y.size
        if (n < 2) return 0f
        val meanX = (n - 1) / 2.0
        val meanY = y.average()
        var num = 0.0
        var den = 0.0
        y.forEachIndexed { x, v ->
            num += (x - meanX) * (v - meanY)
            den += (x - meanX) * (x - meanX)
        }
        return if (den == 0.0) 0f else (num / den).toFloat()
    }

    /** میانگین نیمه‌ی دوم منهای نیمه‌ی اول (در تعداد فرد، جلسه‌ی وسط حذف می‌شود). */
    fun halfDelta(y: List<Int>): Float {
        if (y.size < 2) return 0f
        val half = y.size / 2
        val first = y.take(half).average()
        val second = y.takeLast(half).average()
        return (second - first).toFloat()
    }

    /** میانگین نمره‌های لکچر بر اساس امتیاز عددی و گرد کردن به نزدیک‌ترین نمره‌ی حرفی. */
    fun averageGrade(grades: List<com.zabanyar.app.data.db.LectureGrade>): com.zabanyar.app.data.db.LectureGrade? {
        if (grades.isEmpty()) return null
        val avg = grades.map { it.points }.average()
        return com.zabanyar.app.data.db.LectureGrade.entries.minBy { kotlin.math.abs(it.points - avg) }
    }
}
