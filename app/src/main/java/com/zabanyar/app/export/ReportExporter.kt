package com.zabanyar.app.export

import android.content.Context
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.export.XlsxWriter.Cell
import com.zabanyar.app.export.XlsxWriter.Empty
import com.zabanyar.app.export.XlsxWriter.Num
import com.zabanyar.app.export.XlsxWriter.Style
import com.zabanyar.app.export.XlsxWriter.Text
import com.zabanyar.app.ui.classroom.look
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

enum class ExportFormat(val ext: String, val mime: String) {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    PDF("pdf", "application/pdf"),
}

/** ساخت فایل‌های خروجی گزارش‌ها در پوشه‌ی کش اپ (برای اشتراک‌گذاری). */
class ReportExporter(private val context: Context, private val repo: ClassroomRepository) {

    suspend fun exportSession(sessionId: Long, format: ExportFormat): File = withContext(Dispatchers.IO) {
        val r = repo.observeSessionReport(sessionId).first()
        val file = target("${safe(r.className)}-جلسه-${r.session.number}", format)
        file.outputStream().use { out ->
            when (format) {
                ExportFormat.XLSX -> sessionWorkbook(r).write(out)
                ExportFormat.PDF -> PdfReportWriter(context).writeSession(r, out)
            }
        }
        file
    }

    suspend fun exportTerm(termId: Long, format: ExportFormat): File = withContext(Dispatchers.IO) {
        val r = repo.observeTermReport(termId).first()
        val file = target("${safe(r.className)}-${safe(r.term.name)}", format)
        file.outputStream().use { out ->
            when (format) {
                ExportFormat.XLSX -> termWorkbook(r).write(out)
                ExportFormat.PDF -> PdfReportWriter(context).writeTerm(r, out)
            }
        }
        file
    }

    private fun target(name: String, format: ExportFormat): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000L }?.forEach { it.delete() }
        return File(dir, "$name.${format.ext}")
    }

    private fun safe(s: String) = s.replace(Regex("""[\\/:*?"<>|\s]+"""), "_").trim('_').ifEmpty { "report" }

    // ───────────── Excel ─────────────

    private fun sessionWorkbook(r: SessionReport) = XlsxWriter().apply {
        val s = sheet("جلسه ${r.session.number.fa()}", listOf(8.0, 28.0, 12.0, 12.0, 12.0, 12.0))
        s.row(Text("گزارش جلسه‌ی ${r.session.number.fa()} — ${r.className}", Style.TITLE)); s.mergeLastRow(5)
        s.row(
            Text(
                "${r.termName} · ${Jalali.weekday(r.session.startedAt)} ${Jalali.format(r.session.startedAt)} · ساعت ${Jalali.time(r.session.startedAt)}" +
                    (r.session.endedAt?.let { " تا ${Jalali.time(it)}" } ?: ""),
                Style.SUBTITLE,
            )
        ); s.mergeLastRow(5)
        s.row(Empty)
        s.row(listOf("رتبه", "نام شاگرد", "حضور", "مثبت", "منفی", "خالص").map { Text(it, Style.HEADER) })
        r.rows.forEach { row ->
            s.row(
                Num(row.rank), Text(row.student.name),
                Text(row.attendance?.look()?.label ?: "—", Style.CENTER),
                Num(row.totals.positive, Style.POSITIVE), Num(row.totals.negative, Style.NEGATIVE),
                Num(row.totals.net, if (row.totals.net >= 0) Style.POSITIVE else Style.NEGATIVE),
            )
        }
        s.row(Empty)
        s.row(Empty, Text("جمع", Style.BOLD), Empty, Num(r.totalPositive, Style.POSITIVE), Num(r.totalNegative, Style.NEGATIVE), Num(r.totalPositive + r.totalNegative))
        s.row(Empty, Text("حاضر / تأخیر / غایب", Style.BOLD), Text("${r.presentCount} / ${r.lateCount} / ${r.absentCount}", Style.CENTER))
        r.top?.let { s.row(Empty, Text("بیشترین امتیاز", Style.BOLD), Text("${it.student.name} (${it.totals.net})")) }
    }

    private fun termWorkbook(r: TermReport) = XlsxWriter().apply {
        val sum = sheet("خلاصه ترم", listOf(7.0, 26.0, 10.0, 10.0, 10.0, 12.0, 9.0, 9.0, 9.0, 12.0, 14.0, 10.0, 26.0))
        sum.row(Text("گزارش پایان ${r.term.name} — ${r.className}", Style.TITLE)); sum.mergeLastRow(12)
        sum.row(
            Text(
                "از ${Jalali.format(r.term.startedAt)}${r.term.endedAt?.let { " تا " + Jalali.format(it) } ?: " (ترم جاری)"} · ${r.sessions.size.fa()} جلسه",
                Style.SUBTITLE,
            )
        ); sum.mergeLastRow(12)
        sum.row(Empty)
        sum.row(
            listOf("رتبه", "نام شاگرد", "مثبت", "منفی", "خالص", "میانگین جلسه", "حاضر", "تأخیر", "غایب", "درصد حضور", "روند (شیب)", "نمره‌ی لکچر", "موضوع لکچر")
                .map { Text(it, Style.HEADER) }
        )
        r.rows.forEach { row ->
            sum.row(
                Num(row.rank), Text(row.student.name),
                Num(row.totals.positive, Style.POSITIVE), Num(row.totals.negative, Style.NEGATIVE),
                Num(row.totals.net, if (row.totals.net >= 0) Style.POSITIVE else Style.NEGATIVE),
                Num(round1(row.average), Style.DECIMAL),
                Num(row.attendance.present), Num(row.attendance.late), Num(row.attendance.absent),
                Num(row.attendance.percent.roundToInt()),
                Num(round1(row.slope), Style.DECIMAL),
                Text(row.lecture?.grade?.label ?: "—", Style.CENTER),
                Text(row.lecture?.topic.orEmpty()),
            )
        }
        sum.row(Empty)
        sum.row(Empty, Text("مجموع امتیاز کلاس", Style.BOLD), Num(r.totalNet))
        sum.row(Empty, Text("میانگین هر شاگرد", Style.BOLD), Num(round1(r.classAverage), Style.DECIMAL))
        sum.row(Empty, Text("میانگین حضور (٪)", Style.BOLD), Num(r.averageAttendance.roundToInt()))
        if (r.plannedSessions > 0) sum.row(Empty, Text("جلسات برگزارشده", Style.BOLD), Text("${r.sessions.size.fa()} از ${r.plannedSessions.fa()}"))
        sum.row(Empty, Text("لکچرهای ارائه‌شده", Style.BOLD), Text("${r.lectureCount.fa()} از ${r.rows.size.fa()}"))
        r.averageLectureGrade?.let { sum.row(Empty, Text("میانگین نمره‌ی لکچر", Style.BOLD), Text(it.label, Style.CENTER)) }
        r.first?.let { sum.row(Empty, Text("نفر اول", Style.BOLD), Text("${it.student.name} (${it.totals.net})")) }
        r.mostImproved?.let { sum.row(Empty, Text("بیشترین پیشرفت", Style.BOLD), Text("${it.student.name} (شیب ${round1(it.slope)})")) }

        // برگه‌ی دوم: امتیاز خالص هر شاگرد در هر جلسه
        val perSession = sheet("امتیاز جلسات", listOf(26.0) + r.sessions.map { 10.0 } + listOf(10.0))
        perSession.row(Text("امتیاز خالص در هر جلسه", Style.TITLE)); perSession.mergeLastRow(r.sessions.size + 1)
        perSession.row(Empty)
        perSession.row(
            listOf<Cell>(Text("نام شاگرد", Style.HEADER)) +
                r.sessions.map { Text("جلسه‌ی ${it.number.fa()}\n${Jalali.formatShort(it.startedAt)}", Style.HEADER) } +
                Text("جمع", Style.HEADER)
        )
        r.rows.forEach { row ->
            perSession.row(
                listOf<Cell>(Text(row.student.name)) +
                    row.perSession.map { Num(it, if (it > 0) Style.POSITIVE else if (it < 0) Style.NEGATIVE else Style.CENTER) } +
                    Num(row.totals.net, Style.BOLD)
            )
        }
    }

    private fun round1(f: Float) = (f * 10).roundToInt() / 10.0
}
