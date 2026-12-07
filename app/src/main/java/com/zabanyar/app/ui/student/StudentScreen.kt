package com.zabanyar.app.ui.student

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.zabanyar.app.ui.classroom.GradeText
import com.zabanyar.app.ui.classroom.LectureDialog
import com.zabanyar.app.ui.classroom.color
import com.zabanyar.app.ui.classroom.meaning
import com.zabanyar.app.ui.components.bounceClick

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.ui.classroom.look
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.ui.components.AnimatedBar
import com.zabanyar.app.ui.components.AnimatedCounter
import com.zabanyar.app.ui.components.Avatar
import com.zabanyar.app.ui.components.EmptyState
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.LineChart
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.reports.StatTile
import com.zabanyar.app.ui.reports.TileRow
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
fun StudentScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, h -> StudentViewModel(h, c.repository) }
    val s by vm.state.collectAsStateWithLifecycle()
    var editLecture by remember { mutableStateOf(false) }
    if (editLecture) s.student?.let { st ->
        LectureDialog(st.name, s.lecture, onSave = vm::setLecture, onDelete = vm::deleteLecture, onDismiss = { editLecture = false })
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            GradientHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 20.dp)) {
                    HeaderBar("پرونده‌ی شاگرد", subtitle = s.className, onBack = onBack)
                    Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.25f)).padding(3.dp)) {
                            Avatar(s.student?.name.orEmpty(), 64.dp)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(s.student?.name.orEmpty(), style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            s.student?.note?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            AnimatedCounter(s.totals.net, style = MaterialTheme.typography.headlineMedium, color = Color.White, signed = true)
                            Text("خالص ترم", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.75f))
                        }
                    }
                }
            }
        }
        if (s.terms.size > 1) item(key = "terms") {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.terms.forEach { t ->
                    FilterChip(
                        selected = t.id == s.selectedTerm?.id, onClick = { vm.selectTerm(t.id) }, label = { Text(t.name) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MaterialTheme.colorScheme.primary, selectedLabelColor = Color.White),
                    )
                }
            }
        }
        item(key = "tiles") {
            TileRow {
                StatTile("مثبت", s.totals.positive.signedFa(), Icons.Rounded.AddCircle, PositiveGreen, Modifier.weight(1f))
                StatTile("منفی", s.totals.negative.signedFa(), Icons.Rounded.RemoveCircle, NegativeRose, Modifier.weight(1f))
                StatTile(
                    "میانگین جلسه",
                    if (s.series.isEmpty()) "۰" else (s.totals.net.toFloat() / s.series.size).fa1(),
                    Icons.Rounded.Functions, Violet600, Modifier.weight(1f),
                )
            }
        }
        item(key = "lecture") {
            LectureCard(s, Modifier.padding(horizontal = 16.dp)) { editLecture = true }
        }
        item(key = "attendance") {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("حضور و غیاب", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(s.attendance.percent.percentFa(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(8.dp))
                AnimatedBar(s.attendance.percent / 100f, if (s.attendance.percent >= 80) PositiveGreen else LateAmber, height = 10.dp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                    AttendanceCount(AttendanceStatus.PRESENT, s.attendance.present)
                    AttendanceCount(AttendanceStatus.LATE, s.attendance.late)
                    AttendanceCount(AttendanceStatus.ABSENT, s.attendance.absent)
                }
            }
        }
        item(key = "chartTitle") { SectionTitle("نمودار پیشرفت در جلسات") }
        item(key = "chart") {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                if (s.series.size < 2) {
                    Text("برای رسم نمودار دست‌کم دو جلسه لازم است.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LineChart(s.series, height = 200.dp, trend = s.slope)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val up = s.slope >= 0
                        Icon(
                            if (up) Icons.Rounded.NorthEast else Icons.Rounded.SouthEast, null,
                            tint = if (up) PositiveGreen else NegativeRose, modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (up) "روند رو به رشد: ${s.slope.fa1()} امتیاز در هر جلسه" else "روند نزولی: ${s.slope.fa1()} امتیاز در هر جلسه",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item(key = "historyTitle") { SectionTitle("تاریخچه‌ی امتیازها") }
        if (s.history.isEmpty() && !s.loading) item(key = "noHistory") {
            EmptyState(Icons.Rounded.History, "امتیازی ثبت نشده", "امتیازهای این ترم اینجا نمایش داده می‌شوند")
        }
        items(s.history, key = { it.entry.id }) { h ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val positive = h.entry.value > 0
                Icon(if (positive) Icons.Rounded.AddCircle else Icons.Rounded.RemoveCircle, null, tint = if (positive) PositiveGreen else NegativeRose)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(h.sessionNumber?.let { "جلسه‌ی ${it.fa()}" } ?: "", style = MaterialTheme.typography.titleSmall)
                    Text("${Jalali.formatShort(h.entry.createdAt)} · ${Jalali.time(h.entry.createdAt)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(h.entry.value.signedFa(), style = MaterialTheme.typography.titleMedium, color = if (positive) PositiveGreen else NegativeRose)
            }
        }
    }
}

@Composable
private fun AttendanceCount(status: AttendanceStatus, count: Int) {
    val l = status.look()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(l.icon, null, tint = l.color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("${l.label} ${count.fa()}", style = MaterialTheme.typography.labelLarge)
    }
}

/** کارت لکچر ترم انتخاب‌شده. */
@Composable
private fun LectureCard(s: StudentUiState, modifier: Modifier, onEdit: () -> Unit) {
    val l = s.lecture
    val c = l?.grade?.color() ?: MaterialTheme.colorScheme.primary
    GlassCard(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).bounceClick(scaleDown = 0.98f, onClick = onEdit)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(52.dp).clip(RoundedCornerShape(16.dp)).background(c.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                if (l != null) GradeText(l.grade, c, MaterialTheme.typography.headlineSmall)
                else Icon(Icons.Rounded.CoPresent, null, tint = c)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("لکچر ${s.selectedTerm?.name.orEmpty()}", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (l == null) "هنوز ارائه نداده؛ برای ثبت نمره بزنید"
                    else "${l.grade.meaning()}${if (l.topic.isNotBlank()) " · \u2068${l.topic}\u2069" else ""} · ${Jalali.format(l.presentedAt)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.Edit, "ثبت نمره‌ی لکچر", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
