package com.zabanyar.app.util

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

private const val FA_DIGITS = "۰۱۲۳۴۵۶۷۸۹"

/** تبدیل ارقام لاتین به ارقام فارسی. */
fun String.toFaDigits(): String = buildString(length) {
    for (c in this@toFaDigits) append(if (c in '0'..'9') FA_DIGITS[c - '0'] else c)
}

/** تبدیل ارقام فارسی/عربی به لاتین (برای ورودی کاربر). */
fun String.toLatinDigits(): String = buildString(length) {
    for (c in this@toLatinDigits) append(
        when (c) {
            in '۰'..'۹' -> '0' + (c - '۰')
            in '٠'..'٩' -> '0' + (c - '٠')
            else -> c
        }
    )
}

/** عدد با ارقام فارسی؛ عدد منفی در بخش LTR جدا می‌شود تا علامت منفی سمت چپ بماند. */
fun Int.fa(): String = if (this < 0) "\u2066−${abs(this).toString().toFaDigits()}\u2069" else toString().toFaDigits()
fun Long.fa(): String = if (this < 0) "\u2066−${abs(this).toString().toFaDigits()}\u2069" else toString().toFaDigits()

/**
 * عدد با علامت: «+۱۰» یا «−۵».
 * با [isolate] متن داخل یک بخش LTR جداشده (LRI…PDI) قرار می‌گیرد تا در متن راست‌چین
 * علامت سمت چپ عدد بماند.
 */
fun Int.signedFa(isolate: Boolean = true): String {
    val s = when {
        this > 0 -> "+${fa()}"
        this < 0 -> "−${abs(this).fa()}"
        else -> "۰"
    }
    return if (isolate && this != 0) "\u2066$s\u2069" else s
}

/** عدد اعشاری با حداکثر یک رقم اعشار و ممیز فارسی. */
fun Float.fa1(): String {
    val r = (this * 10).roundToInt() / 10f
    val s = if (r == r.toInt().toFloat()) r.toInt().toString() else "%.1f".format(java.util.Locale.US, r)
    val out = s.replace('.', '٫').replace("-", "−").toFaDigits()
    return if (r < 0) "\u2066$out\u2069" else out
}

fun Float.percentFa(): String = "٪${roundToInt().fa()}"

/** نمایش ثانیه به‌صورت «۰۱:۲۹:۵۹» یا «۲۹:۵۹». */
fun formatDuration(totalSeconds: Long, fa: Boolean = true): String {
    val s = totalSeconds.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    val text = if (h > 0) "%d:%02d:%02d".format(java.util.Locale.US, h, m, sec)
    else "%02d:%02d".format(java.util.Locale.US, m, sec)
    return if (fa) text.toFaDigits() else text
}

/** تبدیل تاریخ میلادی به شمسی (الگوریتم استاندارد jalaali). */
object Jalali {
    private val monthNames = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند",
    )
    private val weekDays = listOf("یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه")

    data class Date(val year: Int, val month: Int, val day: Int)

    fun fromGregorian(gy: Int, gm: Int, gd: Int): Date {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + 365 * gy + (gy2 + 3) / 4 - (gy2 + 99) / 100 + (gy2 + 399) / 400 + gd + gdm[gm - 1]
        var jy = -1595 + 33 * (days / 12053)
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + days / 31; jd = 1 + days % 31
        } else {
            jm = 7 + (days - 186) / 30; jd = 1 + (days - 186) % 30
        }
        return Date(jy, jm, jd)
    }

    fun of(millis: Long): Date {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return fromGregorian(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    /** «۱۶ آذر ۱۴۰۵» */
    fun format(millis: Long): String {
        val d = of(millis)
        return "${d.day.fa()} ${monthNames[d.month - 1]} ${d.year.fa()}"
    }

    /** «۱۴۰۵/۰۹/۱۶» */
    fun formatShort(millis: Long): String {
        val d = of(millis)
        return "%d/%02d/%02d".format(java.util.Locale.US, d.year, d.month, d.day).toFaDigits()
    }

    fun weekday(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return weekDays[c.get(Calendar.DAY_OF_WEEK) - 1]
    }

    /** «۱۴:۰۵» */
    fun time(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return "%02d:%02d".format(java.util.Locale.US, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)).toFaDigits()
    }
}
