package com.zabanyar.app.export

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.zabanyar.app.R
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.domain.ReportCalculator
import com.zabanyar.app.ui.classroom.look
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.fa1
import com.zabanyar.app.util.formatDuration
import com.zabanyar.app.util.percentFa
import com.zabanyar.app.util.signedFa
import java.io.OutputStream
import kotlin.math.max
import kotlin.math.min

/**
 * ساخت گزارش PDF راست‌چین با فونت وزیرمتن (A4).
 * متن‌ها با StaticLayout رسم می‌شوند تا شکل‌دهی حروف فارسی و جهت‌دهی درست باشد.
 */
class PdfReportWriter(
    private val context: Context,
    /** اگر مقدار داشته باشد، صفحات به‌جای PDF روی Bitmap رسم می‌شوند (پیش‌نمایش/تست). */
    private val preview: MutableList<Bitmap>? = null,
) {
    private val regular: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_regular) ?: Typeface.DEFAULT
    private val bold: Typeface = ResourcesCompat.getFont(context, R.font.vazirmatn_bold) ?: Typeface.DEFAULT_BOLD

    private companion object {
        const val W = 595f
        const val H = 842f
        const val M = 34f
        const val NAVY = 0xFF0B1240.toInt()
        const val VIOLET = 0xFF7C3AED.toInt()
        const val INDIGO = 0xFF4F46E5.toInt()
        const val LAVENDER = 0xFFF5F3FF.toInt()
        const val LINE = 0xFFDCD7EE.toInt()
        const val TEXT = 0xFF1E1B4B.toInt()
        const val MUTED = 0xFF6B6F8E.toInt()
        const val GREEN = 0xFF059669.toInt()
        const val RED = 0xFFE11D48.toInt()
        const val GOLD = 0xFFF59E0B.toInt()
    }

    /** وضعیت صفحه‌بندی. */
    private inner class Doc(val title: String) {
        val pdf: PdfDocument? = if (preview == null) PdfDocument() else null
        var pageNo = 0
        var page: PdfDocument.Page? = null
        lateinit var c: Canvas
        var y = M

        fun newPage() {
            if (pageNo > 0) endPage()
            pageNo++
            if (pdf != null) {
                page = pdf.startPage(PdfDocument.PageInfo.Builder(W.toInt(), H.toInt(), pageNo).create())
                c = page!!.canvas
            } else {
                // حالت پیش‌نمایش (برای تست): رسم روی Bitmap با مقیاس ۲
                val bmp = Bitmap.createBitmap((W * 2).toInt(), (H * 2).toInt(), Bitmap.Config.ARGB_8888)
                bmp.eraseColor(0xFFFFFFFF.toInt())
                preview!!.add(bmp)
                c = Canvas(bmp).apply { scale(2f, 2f) }
            }
            y = M
            if (pageNo > 1) {
                text(title, M, y, W - 2 * M, 10f, MUTED, bold); y += 22f
            }
        }

        fun ensure(h: Float) { if (y + h > H - 50f) newPage() }

        fun footer() {
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LINE; strokeWidth = 0.8f }
            c.drawLine(M, H - 36f, W - M, H - 36f, p)
            text("ساخته‌شده با زبان‌یار · ${Jalali.format(System.currentTimeMillis())}", M, H - 30f, W - 2 * M, 8f, MUTED)
            text("صفحه‌ی ${pageNo.fa()}", M, H - 30f, W - 2 * M, 8f, MUTED, align = Layout.Alignment.ALIGN_OPPOSITE)
        }

        private fun endPage() {
            footer()
            page?.let { pdf?.finishPage(it) }
        }

        fun finish(out: OutputStream) {
            endPage()
            pdf?.let { it.writeTo(out); it.close() }
        }

        /** رسم متن راست‌چین در کادر [x, x+w]. ارتفاع رسم‌شده را برمی‌گرداند. */
        fun text(
            s: String, x: Float, top: Float, w: Float, size: Float, color: Int,
            face: Typeface = regular, align: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL, maxLines: Int = 1,
        ): Float {
            val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { textSize = size; this.color = color; typeface = face }
            val layout = StaticLayout.Builder.obtain(s, 0, s.length, paint, max(1, w.toInt()))
                .setAlignment(align)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setMaxLines(maxLines)
                .setEllipsize(TextUtils.TruncateAt.END)
                .setIncludePad(false)
                .build()
            c.save(); c.translate(x, top); layout.draw(c); c.restore()
            return layout.height.toFloat()
        }
    }

    // ───────────── اجزای مشترک ─────────────

    private fun Doc.header(title: String, subtitle: String) {
        val r = RectF(M, y, W - M, y + 92f)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(r.left, r.bottom, r.right, r.top, intArrayOf(NAVY, 0xFF3B2A9B.toInt(), VIOLET), null, Shader.TileMode.CLAMP)
        }
        c.drawRoundRect(r, 18f, 18f, p)
        // درخشش تزئینی
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22FFFFFF }
        c.drawCircle(r.left + 60f, r.top + 10f, 70f, glow)
        text(title, r.left + 20f, r.top + 18f, r.width() - 40f, 20f, 0xFFFFFFFF.toInt(), bold)
        text(subtitle, r.left + 20f, r.top + 52f, r.width() - 140f, 10.5f, 0xDDFFFFFF.toInt())
        text("زبان‌یار", r.left + 20f, r.top + 54f, 100f, 11f, 0xFFFFC857.toInt(), bold, Layout.Alignment.ALIGN_OPPOSITE)
        y = r.bottom + 16f
    }

    private fun Doc.statBoxes(items: List<Triple<String, String, Int>>) {
        ensure(64f)
        val gap = 8f
        val w = (W - 2 * M - gap * (items.size - 1)) / items.size
        items.forEachIndexed { i, (label, value, color) ->
            // اولین کاشی سمت راست
            val right = W - M - i * (w + gap)
            val r = RectF(right - w, y, right, y + 56f)
            c.drawRoundRect(r, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = LAVENDER })
            c.drawRoundRect(RectF(r.right - 4f, r.top + 12f, r.right, r.bottom - 12f), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
            text(value, r.left + 8f, r.top + 8f, r.width() - 18f, 15f, TEXT, bold)
            text(label, r.left + 8f, r.top + 33f, r.width() - 18f, 9f, MUTED)
        }
        y += 68f
    }

    private fun Doc.highlight(title: String, body: String, color: Int) {
        ensure(46f)
        val r = RectF(M, y, W - M, y + 40f)
        c.drawRoundRect(r, 12f, 12f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = (color and 0x00FFFFFF) or 0x1F000000 })
        c.drawCircle(r.right - 18f, r.centerY(), 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        text(title, r.left + 12f, r.top + 6f, r.width() - 44f, 9f, color, bold)
        text(body, r.left + 12f, r.top + 20f, r.width() - 44f, 11f, TEXT, bold)
        y = r.bottom + 8f
    }

    private fun Doc.sectionTitle(s: String) {
        ensure(34f)
        y += 6f
        c.drawRoundRect(RectF(W - M - 4f, y + 2f, W - M, y + 18f), 2f, 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VIOLET })
        text(s, M, y, W - 2 * M - 12f, 13f, TEXT, bold)
        y += 26f
    }

    /** ستون جدول: عنوان، وزن عرض و رنگ اختیاری برای هر سلول. */
    private class Col(val title: String, val weight: Float, val center: Boolean = true)

    private fun Doc.table(cols: List<Col>, rows: List<List<Pair<String, Int>>>) {
        val total = cols.sumOf { it.weight.toDouble() }.toFloat()
        val widths = cols.map { (W - 2 * M) * it.weight / total }
        val rowH = 22f
        fun headerRow() {
            ensure(rowH * 2)
            val r = RectF(M, y, W - M, y + rowH + 2f)
            c.drawRoundRect(r, 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(r.left, 0f, r.right, 0f, INDIGO, VIOLET, Shader.TileMode.CLAMP)
            })
            var right = W - M
            cols.forEachIndexed { i, col ->
                text(col.title, right - widths[i] + 4f, y + 5f, widths[i] - 8f, 9f, 0xFFFFFFFF.toInt(), bold, Layout.Alignment.ALIGN_CENTER)
                right -= widths[i]
            }
            y += rowH + 4f
        }
        headerRow()
        rows.forEachIndexed { idx, cells ->
            if (y + rowH > H - 50f) { newPage(); headerRow() }
            if (idx % 2 == 0) c.drawRoundRect(RectF(M, y, W - M, y + rowH), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = LAVENDER })
            var right = W - M
            cells.forEachIndexed { i, (value, color) ->
                text(
                    value, right - widths[i] + 4f, y + 5f, widths[i] - 8f, 9.5f, color,
                    if (i == 1) bold else regular,
                    if (cols[i].center) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL,
                )
                right -= widths[i]
            }
            y += rowH
        }
        y += 10f
    }

    /** نمودار خطی ساده (محور افقی از چپ به راست: جلسه‌ی ۱ تا n). */
    private fun Doc.lineChart(values: List<Int>, rect: RectF, color: Int = VIOLET, labels: Boolean = true) {
        if (values.isEmpty()) return
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = LAVENDER }
        c.drawRoundRect(rect, 10f, 10f, bg)
        val padL = if (labels) 26f else 8f
        val padB = if (labels) 16f else 8f
        val inner = RectF(rect.left + padL, rect.top + 10f, rect.right - 10f, rect.bottom - padB)
        val maxV = max(values.max(), 0).toFloat()
        val minV = min(values.min(), 0).toFloat()
        val range = (maxV - minV).takeIf { it > 0 } ?: 1f
        fun x(i: Int) = inner.left + if (values.size == 1) inner.width() / 2 else inner.width() * i / (values.size - 1)
        fun yv(v: Float) = inner.top + inner.height() * (1 - (v - minV) / range)
        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = LINE; strokeWidth = 0.7f }
        listOf(maxV, minV, 0f).distinct().forEach { g ->
            c.drawLine(inner.left, yv(g), inner.right, yv(g), grid)
            if (labels) text(g.toInt().fa(), rect.left + 2f, yv(g) - 6f, padL - 4f, 7f, MUTED, align = Layout.Alignment.ALIGN_CENTER)
        }
        val path = Path()
        values.forEachIndexed { i, v -> if (i == 0) path.moveTo(x(i), yv(v.toFloat())) else path.lineTo(x(i), yv(v.toFloat())) }
        val fill = Path(path).apply { lineTo(x(values.lastIndex), inner.bottom); lineTo(x(0), inner.bottom); close() }
        c.drawPath(fill, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, inner.top, 0f, inner.bottom, (color and 0x00FFFFFF) or 0x55000000, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
        })
        c.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2f; this.color = color; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
        })
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        values.forEachIndexed { i, v ->
            c.drawCircle(x(i), yv(v.toFloat()), 2.4f, dot)
            if (labels) text((i + 1).fa(), x(i) - 8f, inner.bottom + 3f, 16f, 7f, MUTED, align = Layout.Alignment.ALIGN_CENTER)
        }
        // خط روند
        if (values.size >= 2) {
            val slope = ReportCalculator.regressionSlope(values)
            val mean = values.average().toFloat()
            val mx = (values.size - 1) / 2f
            c.drawLine(x(0), yv(mean - slope * mx), x(values.lastIndex), yv(mean + slope * mx), Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.color = (color and 0x00FFFFFF) or 0x88000000.toInt(); strokeWidth = 1.2f
                pathEffect = android.graphics.DashPathEffect(floatArrayOf(5f, 4f), 0f)
            })
        }
    }

    // ───────────── گزارش جلسه ─────────────

    fun writeSession(r: SessionReport, out: OutputStream) {
        val title = "گزارش جلسه‌ی ${r.session.number.fa()} — ${r.className}"
        val d = Doc(title)
        d.newPage()
        val s = r.session
        d.header(
            title,
            buildString {
                append("${r.termName} · ${Jalali.weekday(s.startedAt)} ${Jalali.format(s.startedAt)} · ساعت ${Jalali.time(s.startedAt)}")
                s.endedAt?.let { append(" تا ${Jalali.time(it)} (${formatDuration((it - s.startedAt) / 1000)})") }
            },
        )
        d.statBoxes(
            listOf(
                Triple("مجموع مثبت", r.totalPositive.signedFa(), GREEN),
                Triple("مجموع منفی", r.totalNegative.signedFa(), RED),
                Triple("حاضر", r.presentCount.fa(), INDIGO),
                Triple("تأخیر", r.lateCount.fa(), GOLD),
                Triple("غایب", r.absentCount.fa(), RED),
            )
        )
        r.top?.let { d.highlight("بیشترین امتیاز جلسه", "${it.student.name} — امتیاز خالص ${it.totals.net.signedFa()}", GOLD) }
        d.sectionTitle("رتبه‌بندی شاگردان")
        d.table(
            listOf(Col("رتبه", 0.7f), Col("نام شاگرد", 3f, center = false), Col("حضور", 1.2f), Col("مثبت", 1f), Col("منفی", 1f), Col("خالص", 1.1f)),
            r.rows.map { row ->
                listOf(
                    row.rank.fa() to TEXT,
                    row.student.name to TEXT,
                    (row.attendance?.look()?.label ?: "—") to MUTED,
                    row.totals.positive.signedFa() to GREEN,
                    row.totals.negative.signedFa() to RED,
                    row.totals.net.signedFa() to if (row.totals.net >= 0) GREEN else RED,
                )
            },
        )
        d.finish(out)
    }

    // ───────────── گزارش ترم ─────────────

    private fun gradeColor(g: com.zabanyar.app.data.db.LectureGrade): Int = when (g.letter) {
        'A' -> GREEN
        'B' -> INDIGO
        'C', 'D' -> GOLD
        else -> RED
    }

    fun writeTerm(r: TermReport, out: OutputStream) {
        val title = "گزارش پایان ${r.term.name} — ${r.className}"
        val d = Doc(title)
        d.newPage()
        d.header(
            title,
            "از ${Jalali.format(r.term.startedAt)}${r.term.endedAt?.let { " تا " + Jalali.format(it) } ?: " (ترم جاری)"} · " +
                (if (r.plannedSessions > 0) "${r.sessions.size.fa()} از ${r.plannedSessions.fa()} جلسه" else "${r.sessions.size.fa()} جلسه") +
                " · ${r.rows.size.fa()} شاگرد · لکچر ${r.lectureCount.fa()} از ${r.rows.size.fa()}",
        )
        d.statBoxes(
            listOf(
                Triple("تعداد جلسات", r.sessions.size.fa(), INDIGO),
                Triple("مجموع امتیاز کلاس", r.totalNet.signedFa(), VIOLET),
                Triple("میانگین هر شاگرد", r.classAverage.fa1(), GREEN),
                Triple("میانگین حضور", r.averageAttendance.percentFa(), GOLD),
            )
        )
        r.first?.let { d.highlight("نفر اول ترم", "${it.student.name} — امتیاز خالص ${it.totals.net.signedFa()} · حضور ${it.attendance.percent.percentFa()}", GOLD) }
        r.mostImproved?.let {
            d.highlight("بیشترین پیشرفت", "${it.student.name} — روند ${it.slope.fa1()} امتیاز در هر جلسه · نیمه‌ی دوم ${it.halfDelta.fa1()} بهتر", GREEN)
        }
        if (r.sessions.size >= 2) {
            d.sectionTitle("روند کلاس (میانگین امتیاز در هر جلسه)")
            d.ensure(130f)
            val averages = r.sessions.indices.map { i -> if (r.rows.isEmpty()) 0 else r.rows.sumOf { it.perSession.getOrElse(i) { 0 } } / r.rows.size }
            d.lineChart(averages, RectF(M, d.y, W - M, d.y + 120f))
            d.y += 132f
        }
        d.sectionTitle("کارنامه‌ی شاگردان")
        d.table(
            listOf(
                Col("رتبه", 0.6f), Col("نام شاگرد", 2.6f, center = false), Col("مثبت", 0.9f), Col("منفی", 0.9f),
                Col("خالص", 0.9f), Col("میانگین", 0.9f), Col("حضور", 0.9f), Col("ح/ت/غ", 1.1f), Col("روند", 0.9f), Col("لکچر", 0.8f),
            ),
            r.rows.map { row ->
                listOf(
                    row.rank.fa() to TEXT,
                    row.student.name to TEXT,
                    row.totals.positive.signedFa() to GREEN,
                    row.totals.negative.signedFa() to RED,
                    row.totals.net.signedFa() to if (row.totals.net >= 0) GREEN else RED,
                    row.average.fa1() to TEXT,
                    row.attendance.percent.percentFa() to TEXT,
                    "${row.attendance.present.fa()}/${row.attendance.late.fa()}/${row.attendance.absent.fa()}" to MUTED,
                    row.slope.fa1() to if (row.slope >= 0) GREEN else RED,
                    (row.lecture?.grade?.let { "\u2066${it.label}\u2069" } ?: "—") to (row.lecture?.grade?.let { gradeColor(it) } ?: MUTED),
                )
            },
        )
        r.averageLectureGrade?.let { avg ->
            d.highlight(
                "لکچرها",
                "${r.lectureCount.fa()} از ${r.rows.size.fa()} شاگرد ارائه داده‌اند · میانگین نمره \u2066${avg.label}\u2069",
                VIOLET,
            )
            val presented = r.rows.filter { it.lecture != null }.sortedByDescending { it.lecture!!.grade.points }
            d.table(
                listOf(Col("نمره", 0.8f), Col("نام شاگرد", 2.4f, center = false), Col("موضوع", 4f, center = false), Col("تاریخ", 1.4f)),
                presented.map { row ->
                    val l = row.lecture!!
                    listOf(
                        "\u2066${l.grade.label}\u2069" to gradeColor(l.grade),
                        row.student.name to TEXT,
                        l.topic.ifBlank { "—" } to TEXT,
                        Jalali.format(l.presentedAt) to MUTED,
                    )
                },
            )
        }
        if (r.sessions.size >= 2 && r.rows.isNotEmpty()) {
            d.sectionTitle("نمودار پیشرفت هر شاگرد")
            val gap = 10f
            val cw = (W - 2 * M - gap) / 2
            r.rows.chunked(2).forEach { pair ->
                d.ensure(104f)
                pair.forEachIndexed { i, row ->
                    val right = W - M - i * (cw + gap)
                    d.text("${row.rank.fa()}. ${row.student.name} (${row.totals.net.signedFa()})", right - cw, d.y, cw, 9.5f, TEXT, bold)
                    d.lineChart(row.perSession, RectF(right - cw, d.y + 16f, right, d.y + 92f), if (row.slope >= 0) VIOLET else RED, labels = false)
                }
                d.y += 102f
            }
        }
        d.finish(out)
    }
}
