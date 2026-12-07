package com.zabanyar.app

import com.zabanyar.app.data.db.AttendanceEntity
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.db.ScoreEntryEntity
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.domain.ReportCalculator
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.signedFa
import com.zabanyar.app.util.toFaDigits
import com.zabanyar.app.util.toLatinDigits
import org.junit.Assert.assertEquals
import org.junit.Test

class ReportCalculatorTest {

    @Test fun slopeOfIncreasingSeriesIsPositive() {
        assertEquals(10f, ReportCalculator.regressionSlope(listOf(0, 10, 20, 30)), 0.001f)
        assertEquals(0f, ReportCalculator.regressionSlope(listOf(5)), 0.001f)
        assertEquals(-5f, ReportCalculator.regressionSlope(listOf(10, 5, 0)), 0.001f)
    }

    @Test fun halfDeltaComparesHalves() {
        assertEquals(20f, ReportCalculator.halfDelta(listOf(0, 0, 99, 20, 20)), 0.001f)
    }

    @Test fun competitionRanking() {
        assertEquals(listOf(1, 1, 3, 4), ReportCalculator.competitionRanks(listOf(50, 50, 20, 10)) { it })
    }

    @Test fun termReportPicksFirstAndMostImproved() {
        val term = TermEntity(id = 1, classId = 1, name = "t")
        val sessions = (1..4).map { SessionEntity(id = it.toLong(), termId = 1, classId = 1, number = it) }
        val a = StudentEntity(id = 1, classId = 1, name = "A")
        val b = StudentEntity(id = 2, classId = 1, name = "B")
        val scores = listOf(
            // A: ثابت و بالا
            ScoreEntryEntity(sessionId = 1, studentId = 1, value = 30),
            ScoreEntryEntity(sessionId = 2, studentId = 1, value = 30),
            ScoreEntryEntity(sessionId = 3, studentId = 1, value = 30),
            ScoreEntryEntity(sessionId = 4, studentId = 1, value = 30),
            // B: رو به رشد
            ScoreEntryEntity(sessionId = 1, studentId = 2, value = -10),
            ScoreEntryEntity(sessionId = 2, studentId = 2, value = 5),
            ScoreEntryEntity(sessionId = 3, studentId = 2, value = 20),
            ScoreEntryEntity(sessionId = 4, studentId = 2, value = 40),
        )
        val att = listOf(
            AttendanceEntity(1, 2, AttendanceStatus.ABSENT),
            AttendanceEntity(2, 2, AttendanceStatus.LATE),
            AttendanceEntity(3, 2, AttendanceStatus.PRESENT),
            AttendanceEntity(4, 2, AttendanceStatus.PRESENT),
        )
        val r = ReportCalculator.termReport("c", term, sessions, listOf(a, b), scores, att)
        assertEquals("A", r.first?.student?.name)
        assertEquals("B", r.mostImproved?.student?.name)
        val rowB = r.rows.first { it.student.id == 2L }
        assertEquals(62.5f, rowB.attendance.percent, 0.01f)
        assertEquals(55, rowB.totals.net)
        assertEquals(-10, rowB.totals.negative)
    }

    @Test fun persianHelpers() {
        assertEquals("۱۲۳", "123".toFaDigits())
        assertEquals("45", "۴۵".toLatinDigits())
        assertEquals("+۱۰", 10.signedFa(isolate = false))
        assertEquals("−۵", (-5).signedFa(isolate = false))
        assertEquals(Jalali.Date(1405, 9, 16), Jalali.fromGregorian(2026, 12, 7))
        assertEquals(Jalali.Date(1403, 1, 1), Jalali.fromGregorian(2024, 3, 20))
    }
}
