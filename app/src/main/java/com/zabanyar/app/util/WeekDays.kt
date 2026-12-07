package com.zabanyar.app.util

import java.util.Calendar

/** روزهای هفته به ترتیب ایرانی (۰ = شنبه … ۶ = جمعه) و ابزار ساعت. */
object WeekDays {
    val names = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val short = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    /** اندیس روز جاری (یا زمان داده‌شده) در ترتیب ایرانی. */
    fun indexOf(millis: Long = System.currentTimeMillis()): Int {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        // Calendar: یکشنبه=۱ … شنبه=۷ ← شنبه=۰ … جمعه=۶
        return c.get(Calendar.DAY_OF_WEEK) % 7
    }

    /** دقیقه‌ی گذشته از نیمه‌شب برای زمان داده‌شده. */
    fun minuteOfDay(millis: Long = System.currentTimeMillis()): Int {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }
}

/** «۱۷:۳۰» از دقیقه‌ی روز. */
fun clockFa(minuteOfDay: Int): String {
    val m = ((minuteOfDay % 1440) + 1440) % 1440
    return "%02d:%02d".format(java.util.Locale.US, m / 60, m % 60).toFaDigits()
}

/** مدت به‌صورت «۴۵ دقیقه»، «۲ ساعت» یا «۱ ساعت و ۳۰ دقیقه». */
fun minutesText(minutes: Int): String {
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0 -> "${m.fa()} دقیقه"
        m == 0 -> "${h.fa()} ساعت"
        else -> "${h.fa()} ساعت و ${m.fa()} دقیقه"
    }
}

/** ساعت اعشاری کوتاه مثل «۷٫۵» برای آمار. */
fun hoursFa(minutes: Int): String = (minutes / 60f).fa1()

/**
 * خلاصه‌ی برنامه‌ی هفتگی یک کلاس؛ مثل «شنبه و دوشنبه · ۱۷:۰۰»
 * یا اگر ساعت‌ها متفاوت باشند «شنبه ۱۷:۰۰ · دوشنبه ۱۸:۳۰».
 */
fun scheduleSummary(slots: List<com.zabanyar.app.data.db.ScheduleSlotEntity>): String {
    if (slots.isEmpty()) return ""
    val sorted = slots.sortedWith(compareBy({ it.dayOfWeek }, { it.startMinute }))
    return if (sorted.map { it.startMinute }.distinct().size == 1) {
        val days = sorted.map { WeekDays.names[it.dayOfWeek] }.distinct()
        val joined = if (days.size == 1) days[0] else days.dropLast(1).joinToString("، ") + " و " + days.last()
        "$joined · ${clockFa(sorted[0].startMinute)}"
    } else sorted.joinToString(" · ") { "${WeekDays.names[it.dayOfWeek]} ${clockFa(it.startMinute)}" }
}
