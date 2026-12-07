package com.zabanyar.app.export

import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * نویسنده‌ی سبک فایل Excel (.xlsx / SpreadsheetML) بدون وابستگی خارجی.
 * برگه‌ها راست‌چین هستند و از چند سبک ساده (عنوان، سرستون، مثبت، منفی، ...) پشتیبانی می‌کند.
 */
class XlsxWriter {

    /** سبک‌های سلول؛ اندیس‌ها با cellXfs در styles.xml یکی هستند. */
    enum class Style(val index: Int) { NORMAL(0), HEADER(1), TITLE(2), CENTER(3), POSITIVE(4), NEGATIVE(5), SUBTITLE(6), BOLD(7), DECIMAL(8) }

    sealed interface Cell { val style: Style }
    data class Text(val value: String, override val style: Style = Style.NORMAL) : Cell
    data class Num(val value: Number, override val style: Style = Style.CENTER) : Cell
    data object Empty : Cell { override val style = Style.NORMAL }

    inner class Sheet internal constructor(val name: String, val widths: List<Double>) {
        internal val rows = mutableListOf<List<Cell>>()
        internal val merges = mutableListOf<String>()
        fun row(vararg cells: Cell) { rows += cells.toList() }
        fun row(cells: List<Cell>) { rows += cells }
        /** ادغام سلول‌های ردیف جاری از ستون اول تا [toCol] (برای عنوان‌ها). */
        fun mergeLastRow(toCol: Int) { merges += "A${rows.size}:${col(toCol)}${rows.size}" }
    }

    private val sheets = mutableListOf<Sheet>()

    fun sheet(name: String, widths: List<Double>): Sheet = Sheet(name.take(31), widths).also { sheets += it }

    fun write(out: OutputStream) {
        ZipOutputStream(out).use { zip ->
            fun put(path: String, content: String) {
                zip.putNextEntry(ZipEntry(path)); zip.write(content.toByteArray(Charsets.UTF_8)); zip.closeEntry()
            }
            put("[Content_Types].xml", contentTypes())
            put("_rels/.rels", RELS)
            put("xl/workbook.xml", workbook())
            put("xl/_rels/workbook.xml.rels", workbookRels())
            put("xl/styles.xml", STYLES)
            sheets.forEachIndexed { i, s -> put("xl/worksheets/sheet${i + 1}.xml", sheetXml(s)) }
        }
    }

    private fun contentTypes() = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        sheets.indices.forEach {
            append("""<Override PartName="/xl/worksheets/sheet${it + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun workbook() = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("""<bookViews><workbookView/></bookViews><sheets>""")
        sheets.forEachIndexed { i, s -> append("""<sheet name="${esc(s.name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>""") }
        append("</sheets></workbook>")
    }

    private fun workbookRels() = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        sheets.indices.forEach {
            append("""<Relationship Id="rId${it + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${it + 1}.xml"/>""")
        }
        append("""<Relationship Id="rId${sheets.size + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun sheetXml(s: Sheet) = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        append("""<sheetViews><sheetView rightToLeft="1" workbookViewId="0"/></sheetViews>""")
        append("""<sheetFormatPr defaultRowHeight="20"/>""")
        if (s.widths.isNotEmpty()) {
            append("<cols>")
            s.widths.forEachIndexed { i, w -> append("""<col min="${i + 1}" max="${i + 1}" width="$w" customWidth="1"/>""") }
            append("</cols>")
        }
        append("<sheetData>")
        s.rows.forEachIndexed { r, cells ->
            val rowNum = r + 1
            val height = if (cells.any { it.style == Style.TITLE }) """ ht="30" customHeight="1"""" else ""
            append("""<row r="$rowNum"$height>""")
            cells.forEachIndexed { c, cell ->
                val ref = "${col(c)}$rowNum"
                when (cell) {
                    is Text -> append("""<c r="$ref" s="${cell.style.index}" t="inlineStr"><is><t xml:space="preserve">${esc(cell.value)}</t></is></c>""")
                    is Num -> append("""<c r="$ref" s="${cell.style.index}"><v>${cell.value}</v></c>""")
                    Empty -> Unit
                }
            }
            append("</row>")
        }
        append("</sheetData>")
        if (s.merges.isNotEmpty()) {
            append("""<mergeCells count="${s.merges.size}">""")
            s.merges.forEach { append("""<mergeCell ref="$it"/>""") }
            append("</mergeCells>")
        }
        append("</worksheet>")
    }

    companion object {
        /** شماره‌ی ستون (از ۰) به حرف ستون Excel. */
        fun col(index: Int): String {
            var n = index + 1
            val sb = StringBuilder()
            while (n > 0) { val m = (n - 1) % 26; sb.insert(0, ('A' + m)); n = (n - 1) / 26 }
            return sb.toString()
        }

        private fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
            .filter { it == '\t' || it == '\n' || it >= ' ' }

        private const val RELS = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""

        private const val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
<numFmts count="1"><numFmt numFmtId="164" formatCode="0.0"/></numFmts>
<fonts count="7">
<font><sz val="11"/><name val="Vazirmatn"/><family val="2"/></font>
<font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Vazirmatn"/><family val="2"/></font>
<font><b/><sz val="16"/><color rgb="FF1E1B6B"/><name val="Vazirmatn"/><family val="2"/></font>
<font><b/><sz val="11"/><color rgb="FF059669"/><name val="Vazirmatn"/><family val="2"/></font>
<font><b/><sz val="11"/><color rgb="FFE11D48"/><name val="Vazirmatn"/><family val="2"/></font>
<font><sz val="10"/><color rgb="FF555A7A"/><name val="Vazirmatn"/><family val="2"/></font>
<font><b/><sz val="11"/><name val="Vazirmatn"/><family val="2"/></font>
</fonts>
<fills count="4">
<fill><patternFill patternType="none"/></fill>
<fill><patternFill patternType="gray125"/></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FF6D28D9"/><bgColor indexed="64"/></patternFill></fill>
<fill><patternFill patternType="solid"><fgColor rgb="FFF5F3FF"/><bgColor indexed="64"/></patternFill></fill>
</fills>
<borders count="2">
<border><left/><right/><top/><bottom/><diagonal/></border>
<border><left style="thin"><color rgb="FFDCD7EE"/></left><right style="thin"><color rgb="FFDCD7EE"/></right><top style="thin"><color rgb="FFDCD7EE"/></top><bottom style="thin"><color rgb="FFDCD7EE"/></bottom><diagonal/></border>
</borders>
<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
<cellXfs count="9">
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
<xf numFmtId="0" fontId="1" fillId="2" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center" wrapText="1" readingOrder="2"/></xf>
<xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
<xf numFmtId="0" fontId="0" fillId="0" borderId="1" xfId="0" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
<xf numFmtId="0" fontId="3" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
<xf numFmtId="0" fontId="4" fillId="0" borderId="1" xfId="0" applyFont="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
<xf numFmtId="0" fontId="5" fillId="0" borderId="0" xfId="0" applyFont="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
<xf numFmtId="0" fontId="6" fillId="3" borderId="1" xfId="0" applyFont="1" applyFill="1" applyBorder="1" applyAlignment="1"><alignment horizontal="right" vertical="center" readingOrder="2"/></xf>
<xf numFmtId="164" fontId="0" fillId="0" borderId="1" xfId="0" applyNumberFormat="1" applyBorder="1" applyAlignment="1"><alignment horizontal="center" vertical="center"/></xf>
</cellXfs>
<cellStyles count="1"><cellStyle name="Normal" xfId="0" builtinId="0"/></cellStyles>
</styleSheet>"""
    }
}
