package com.zabanyar.app.ui.reports

import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.HourglassBottom
import com.zabanyar.app.ui.classroom.GradeText
import com.zabanyar.app.ui.classroom.color

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.model.TermReport
import com.zabanyar.app.data.model.TermRow
import com.zabanyar.app.ui.classroom.netColor
import com.zabanyar.app.ui.components.AnimatedBar
import com.zabanyar.app.ui.components.Avatar
import com.zabanyar.app.ui.components.EmptyState
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.LineChart
import com.zabanyar.app.ui.components.Podium
import com.zabanyar.app.ui.components.PodiumEntry
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.components.Sparkline
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberStaggerState
import com.zabanyar.app.ui.components.staggered
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.LateAmber
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.ui.theme.Violet600
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.fa1
import com.zabanyar.app.util.percentFa
import com.zabanyar.app.util.signedFa

@Composable
fun TermReportScreen(onBack: () -> Unit, onOpenStudent: (Long) -> Unit) {
    val vm = appViewModel { c, h -> TermReportViewModel(h, c.repository) }
    val report by vm.report.collectAsStateWithLifecycle()
    val stagger = rememberStaggerState()
    val r = report
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            GradientHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 18.dp)) {
                    HeaderBar(
                        title = r?.let { "گزارش ${it.term.name}" } ?: "گزارش ترم",
                        subtitle = r?.className,
                        onBack = onBack,
                    ) { ExportActions(termId = vm.termId) }
                    if (r != null) Text(
                        buildString {
                            append("از ${Jalali.format(r.term.startedAt)}")
                            r.term.endedAt?.let { append(" تا ${Jalali.format(it)}") } ?: append(" · ترم جاری")
                        },
                        style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
        if (r == null) return@LazyColumn
        if (r.sessions.isEmpty()) {
            item(key = "empty") { EmptyState(Icons.Rounded.Insights, "هنوز جلسه‌ای در این ترم برگزار نشده", "پس از برگزاری جلسات، گزارش کامل ترم اینجا نمایش داده می‌شود") }
            return@LazyColumn
        }
        item(key = "tiles1") {
            TileRow {
                StatTile(
                    if (r.plannedSessions > 0) "جلسه از ${r.plannedSessions.fa()}" else "جلسه",
                    r.sessions.size.fa(), Icons.AutoMirrored.Rounded.EventNote, Indigo600, Modifier.weight(1f),
                )
                StatTile("مجموع امتیاز", r.totalNet.signedFa(), Icons.Rounded.Functions, Violet600, Modifier.weight(1f))
            }
        }
        item(key = "tiles2") {
            TileRow {
                StatTile("میانگین هر شاگرد", r.classAverage.fa1(), Icons.Rounded.Person, PositiveGreen, Modifier.weight(1f))
                StatTile("میانگین حضور", r.averageAttendance.percentFa(), Icons.Rounded.HowToReg, LateAmber, Modifier.weight(1f))
            }
        }
        item(key = "tiles3") {
            TileRow {
                StatTile(
                    "لکچر ارائه‌شده", "${r.lectureCount.fa()} از ${r.rows.size.fa()}",
                    Icons.Rounded.CoPresent, Color(0xFF6366F1), Modifier.weight(1f),
                )
                StatTile(
                    r.remainingSessions?.let { if (it > 0) "جلسه تا پایان ترم" else "ترم کامل شد" } ?: "میانگین نمره‌ی لکچر",
                    r.remainingSessions?.let { if (it > 0) it.fa() else "🎉" } ?: (r.averageLectureGrade?.let { "\u2066${it.label}\u2069" } ?: "—"),
                    Icons.Rounded.HourglassBottom, Violet600, Modifier.weight(1f),
                )
            }
        }
        r.first?.let { f ->
            item(key = "first") {
                HighlightCard(
                    "نفر اول ترم", f.student.name,
                    "امتیاز خالص ${f.totals.net.signedFa()} · حضور ${f.attendance.percent.percentFa()}",
                    Icons.Rounded.EmojiEvents, listOf(GoldDeep, Gold), Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        r.mostImproved?.let { m ->
            item(key = "improved") {
                HighlightCard(
                    "بیشترین پیشرفت", m.student.name,
                    "روند: ${m.slope.fa1()} امتیاز در هر جلسه · نیمه‌ی دوم ${m.halfDelta.fa1()} بهتر",
                    Icons.Rounded.RocketLaunch, listOf(Color(0xFF059669), Color(0xFF34D399)), Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        val podium = r.rows.filter { it.totals.net > 0 }.take(3)
        if (podium.isNotEmpty()) {
            item(key = "podiumTitle") { SectionTitle("سکوی افتخار ترم") }
            item(key = "podium") {
                Podium(podium.map { PodiumEntry(it.student.name, it.totals.net.signedFa(), it.rank) }, Modifier.padding(horizontal = 16.dp))
            }
        }
        if (r.sessions.size >= 2) {
            item(key = "chartTitle") { SectionTitle("روند کلاس (میانگین امتیاز در هر جلسه)") }
            item(key = "chart") { ClassTrend(r) }
        }
        if (r.rows.isNotEmpty()) {
            item(key = "lectureTitle") { SectionTitle("لکچرها") }
            item(key = "lectures") { LectureSummary(r, Modifier.padding(horizontal = 16.dp)) }
        }
        item(key = "rowsTitle") { SectionTitle("کارنامه‌ی شاگردان") }
        itemsIndexed(r.rows, key = { _, row -> row.student.id }) { i, row ->
            TermRowCard(row, Modifier.padding(horizontal = 16.dp).staggered(stagger, row.student.id, i)) { onOpenStudent(row.student.id) }
        }
    }
}

@Composable
private fun ClassTrend(r: TermReport) {
    val averages = r.sessions.indices.map { i ->
        if (r.rows.isEmpty()) 0 else r.rows.sumOf { it.perSession.getOrElse(i) { 0 } } / r.rows.size
    }
    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        LineChart(averages, trend = com.zabanyar.app.domain.ReportCalculator.regressionSlope(averages))
        Text("محور افقی: شماره‌ی جلسه · خط‌چین: روند", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun TermRowCard(row: TermRow, modifier: Modifier, onOpen: () -> Unit) {
    var expanded by rememberSaveable(row.student.id) { mutableStateOf(false) }
    val arrow by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    GlassCard(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).bounceClick(scaleDown = 0.98f) { expanded = !expanded }, corner = 22.dp, contentPadding = 14.dp, elevation = 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RankBadge(row.rank)
            Spacer(Modifier.width(10.dp))
            Avatar(row.student.name, 42.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(row.student.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "میانگین ${row.average.fa1()} در جلسه · ${row.totals.positive.signedFa()} / ${row.totals.negative.signedFa()}",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            row.lecture?.let {
                Box(Modifier.padding(end = 8.dp).clip(RoundedCornerShape(10.dp)).background(it.grade.color().copy(alpha = 0.14f)).padding(horizontal = 8.dp, vertical = 2.dp)) {
                    GradeText(it.grade, it.grade.color())
                }
            }
            Text(row.totals.net.signedFa(), style = MaterialTheme.typography.titleLarge, color = netColor(row.totals.net))
            Icon(Icons.Rounded.ExpandMore, null, Modifier.rotate(arrow), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("حضور ${row.attendance.percent.percentFa()}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(78.dp))
            AnimatedBar(row.attendance.percent / 100f, if (row.attendance.percent >= 80) PositiveGreen else if (row.attendance.percent >= 50) LateAmber else NegativeRose, Modifier.weight(1f))
        }
        if (!expanded && row.perSession.size >= 2) {
            Spacer(Modifier.height(6.dp))
            Sparkline(row.perSession)
        }
        AnimatedVisibility(expanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            Column {
                Spacer(Modifier.height(10.dp))
                Text(
                    "حاضر ${row.attendance.present.fa()} · تأخیر ${row.attendance.late.fa()} · غایب ${row.attendance.absent.fa()}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                LineChart(row.perSession, height = 160.dp, trend = row.slope)
                Text(
                    "روند: ${row.slope.fa1()} امتیاز در هر جلسه · تفاوت نیمه‌ی دوم با اول: ${row.halfDelta.fa1()}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = onOpen) { Icon(Icons.Rounded.Person, "پرونده‌ی شاگرد", tint = MaterialTheme.colorScheme.primary) }
                }
            }
        }
    }
}

/** خلاصه‌ی لکچرهای ترم: نمره‌ی هر شاگرد و کسانی که هنوز ارائه نداده‌اند. */
@Composable
private fun LectureSummary(r: TermReport, modifier: Modifier) {
    val presented = r.rows.filter { it.lecture != null }.sortedByDescending { it.lecture!!.grade.points }
    val pending = r.rows.filter { it.lecture == null }
    GlassCard(modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${r.lectureCount.fa()} از ${r.rows.size.fa()} شاگرد ارائه داده‌اند", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            r.averageLectureGrade?.let {
                Text("میانگین ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                GradeText(it, it.color())
            }
        }
        Spacer(Modifier.height(8.dp))
        AnimatedBar(if (r.rows.isEmpty()) 0f else r.lectureCount / r.rows.size.toFloat(), Color(0xFF6366F1), Modifier.fillMaxWidth())
        presented.forEach { row ->
            val l = row.lecture!!
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(l.grade.color().copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) { GradeText(l.grade, l.grade.color(), MaterialTheme.typography.titleMedium) }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(row.student.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (if (l.topic.isBlank()) "بدون موضوع" else "\u2068${l.topic}\u2069") + " · " + Jalali.format(l.presentedAt),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        if (pending.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                "هنوز ارائه نداده‌اند: " + pending.joinToString("، ") { it.student.name },
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
