package com.zabanyar.app.domain

import com.zabanyar.app.data.db.ScheduleSlotEntity

/** آمار برنامه‌ی هفتگی استاد. */
data class WeekStats(
    /** مجموع دقیقه‌های تدریس در هفته. */
    val totalMinutes: Int,
    /** تعداد نوبت‌های کلاس در هفته. */
    val slotCount: Int,
    /** تعداد کلاس‌هایی که برنامه‌ی هفتگی دارند. */
    val classCount: Int,
    /** دقیقه‌های تدریس هر روز (۰ = شنبه). */
    val perDayMinutes: List<Int>,
    /** شلوغ‌ترین روز (اندیس) یا null اگر برنامه‌ای نباشد. */
    val busiestDay: Int?,
    /** دقیقه‌های تدریس هر کلاس در هفته. */
    val perClassMinutes: Map<Long, Int>,
)

/** وضعیت یک نوبت امروز نسبت به ساعت فعلی. */
enum class SlotTiming { UPCOMING, LIVE, DONE }

object ScheduleCalculator {

    fun weekStats(slots: List<ScheduleSlotEntity>): WeekStats {
        val perDay = (0..6).map { d -> slots.filter { it.dayOfWeek == d }.sumOf { it.durationMinutes } }
        return WeekStats(
            totalMinutes = slots.sumOf { it.durationMinutes },
            slotCount = slots.size,
            classCount = slots.map { it.classId }.distinct().size,
            perDayMinutes = perDay,
            busiestDay = perDay.withIndex().filter { it.value > 0 }.maxByOrNull { it.value }?.index,
            perClassMinutes = slots.groupBy { it.classId }.mapValues { (_, l) -> l.sumOf { it.durationMinutes } },
        )
    }

    fun timing(slot: ScheduleSlotEntity, nowMinute: Int): SlotTiming = when {
        nowMinute < slot.startMinute -> SlotTiming.UPCOMING
        nowMinute < slot.endMinute -> SlotTiming.LIVE
        else -> SlotTiming.DONE
    }

    /** نوبت‌هایی از یک روز که هم‌پوشانی زمانی دارند (برای هشدار در فرم و تقویم). */
    fun overlaps(slots: List<ScheduleSlotEntity>): Set<ScheduleSlotEntity> {
        val result = mutableSetOf<ScheduleSlotEntity>()
        slots.groupBy { it.dayOfWeek }.values.forEach { day ->
            val sorted = day.sortedBy { it.startMinute }
            for (i in sorted.indices) for (j in i + 1 until sorted.size) {
                if (sorted[j].startMinute < sorted[i].endMinute) { result += sorted[i]; result += sorted[j] }
            }
        }
        return result
    }
}
