package com.zabanyar.app

import com.zabanyar.app.data.db.LectureGrade
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.domain.ReportCalculator
import com.zabanyar.app.domain.ScheduleCalculator
import com.zabanyar.app.domain.SlotTiming
import com.zabanyar.app.ui.home.Greetings
import com.zabanyar.app.util.WeekDays
import com.zabanyar.app.util.clockFa
import com.zabanyar.app.util.minutesText
import com.zabanyar.app.util.scheduleSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ScheduleCalculatorTest {
    private fun slot(cls: Long, day: Int, start: Int, len: Int) = ScheduleSlotEntity(0, cls, day, start, len)

    @Test fun weekStats() {
        val slots = listOf(slot(1, 0, 17 * 60, 90), slot(1, 2, 17 * 60, 90), slot(2, 2, 19 * 60, 120))
        val s = ScheduleCalculator.weekStats(slots)
        assertEquals(300, s.totalMinutes)
        assertEquals(3, s.slotCount)
        assertEquals(2, s.classCount)
        assertEquals(2, s.busiestDay)
        assertEquals(180, s.perClassMinutes[1])
        assertEquals(listOf(90, 0, 210, 0, 0, 0, 0), s.perDayMinutes)
        assertNull(ScheduleCalculator.weekStats(emptyList()).busiestDay)
    }

    @Test fun overlapsAndTiming() {
        val a = slot(1, 3, 600, 90)   // ۱۰:۰۰ تا ۱۱:۳۰
        val b = slot(2, 3, 660, 60)   // ۱۱:۰۰ تا ۱۲:۰۰ ← هم‌پوشانی
        val c = slot(3, 3, 690, 30)   // ۱۱:۳۰ ← فقط با b
        val d = slot(4, 4, 600, 90)   // روز دیگر
        val o = ScheduleCalculator.overlaps(listOf(a, b, c, d))
        assertEquals(setOf(a, b, c), o)
        assertEquals(SlotTiming.UPCOMING, ScheduleCalculator.timing(a, 599))
        assertEquals(SlotTiming.LIVE, ScheduleCalculator.timing(a, 600))
        assertEquals(SlotTiming.DONE, ScheduleCalculator.timing(a, 690))
    }

    @Test fun persianWeekIndex() {
        // ۱۴۰۵/۰۹/۱۴ = شنبه ۵ دسامبر ۲۰۲۶
        val sat = LocalDate.of(2026, 12, 5).atTime(10, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        assertEquals(0, WeekDays.indexOf(sat))
        assertEquals(6, WeekDays.indexOf(sat + 6 * 86_400_000L))
    }

    @Test fun texts() {
        assertEquals("۱۷:۳۰", clockFa(1050))
        assertEquals("۰۰:۱۵", clockFa(1440 + 15))
        assertEquals("۱ ساعت و ۳۰ دقیقه", minutesText(90))
        assertEquals("۲ ساعت", minutesText(120))
        assertEquals("شنبه و دوشنبه · ۱۷:۰۰", scheduleSummary(listOf(slot(1, 2, 1020, 90), slot(1, 0, 1020, 90))))
        assertEquals("شنبه ۱۷:۰۰ · سه‌شنبه ۱۸:۳۰", scheduleSummary(listOf(slot(1, 3, 1110, 90), slot(1, 0, 1020, 90))))
    }

    @Test fun greetingsChangeDaily() {
        val today = LocalDate.of(2026, 12, 7)
        val week = (0L until 7L).map { Greetings.forDate(today.plusDays(it)) }
        assertEquals(7, week.distinct().size)
        assertNotEquals(Greetings.forDate(today), Greetings.forDate(today.plusDays(1)))
        assertEquals(Greetings.forDate(today), Greetings.forDate(today.plusDays(Greetings.count.toLong())))
        assertTrue(week.none { it.contains("سلام") })
    }

    @Test fun lectureAverage() {
        assertNull(ReportCalculator.averageGrade(emptyList()))
        assertEquals(LectureGrade.A, ReportCalculator.averageGrade(listOf(LectureGrade.A_PLUS, LectureGrade.A_MINUS)))
        assertEquals(LectureGrade.B_PLUS, ReportCalculator.averageGrade(listOf(LectureGrade.A, LectureGrade.B, LectureGrade.B_PLUS)))
    }
}
