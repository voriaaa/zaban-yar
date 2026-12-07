package com.zabanyar.app.ui.reports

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RemoveCircle
import androidx.compose.material.icons.rounded.HowToReg
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.model.SessionReport
import com.zabanyar.app.data.model.SessionRow
import com.zabanyar.app.ui.classroom.look
import com.zabanyar.app.ui.classroom.netColor
import com.zabanyar.app.ui.components.Avatar
import com.zabanyar.app.ui.components.Chip
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.Podium
import com.zabanyar.app.ui.components.PodiumEntry
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.components.rememberStaggerState
import com.zabanyar.app.ui.components.staggered
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.formatDuration
import com.zabanyar.app.util.signedFa

@Composable
fun SessionReportScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, h -> SessionReportViewModel(h, c.repository) }
    val report by vm.report.collectAsStateWithLifecycle()
    val stagger = rememberStaggerState()
    val r = report
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            GradientHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 18.dp)) {
                    HeaderBar(
                        title = r?.let { "گزارش جلسه‌ی ${it.session.number.fa()}" } ?: "گزارش جلسه",
                        subtitle = r?.let { "${it.className} · ${it.termName}" },
                        onBack = onBack,
                    ) { ExportActions(sessionId = vm.sessionId) }
                    if (r != null) SessionMeta(r)
                }
            }
        }
        if (r == null) return@LazyColumn
        item(key = "tiles") {
            TileRow {
                StatTile("مجموع مثبت", r.totalPositive.signedFa(), Icons.Rounded.AddCircle, PositiveGreen, Modifier.weight(1f))
                StatTile("مجموع منفی", r.totalNegative.signedFa(), Icons.Rounded.RemoveCircle, NegativeRose, Modifier.weight(1f))
                StatTile("حاضر", "${(r.presentCount + r.lateCount).fa()} از ${r.rows.size.fa()}", Icons.Rounded.HowToReg, Indigo600, Modifier.weight(1f))
            }
        }
        r.top?.let { top ->
            item(key = "top") {
                HighlightCard(
                    "بیشترین امتیاز جلسه", top.student.name, "امتیاز خالص ${top.totals.net.signedFa()}",
                    Icons.Rounded.EmojiEvents, listOf(GoldDeep, Gold), Modifier.padding(horizontal = 16.dp),
                )
            }
        }
        val podium = r.rows.filter { it.totals.net > 0 }.take(3)
        if (podium.isNotEmpty()) {
            item(key = "podiumTitle") { SectionTitle("سکوی افتخار") }
            item(key = "podium") {
                Podium(podium.map { PodiumEntry(it.student.name, it.totals.net.signedFa(), it.rank) }, Modifier.padding(horizontal = 16.dp))
            }
        }
        item(key = "rankTitle") { SectionTitle("رتبه‌بندی شاگردان") }
        itemsIndexed(r.rows, key = { _, row -> row.student.id }) { i, row ->
            SessionRowCard(row, Modifier.padding(horizontal = 16.dp).staggered(stagger, row.student.id, i))
        }
    }
}

@Composable
private fun SessionMeta(r: SessionReport) {
    val s = r.session
    val end = s.endedAt
    Column(Modifier.padding(horizontal = 20.dp)) {
        Text("${Jalali.weekday(s.startedAt)}، ${Jalali.format(s.startedAt)}", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                buildString {
                    append("ساعت ${Jalali.time(s.startedAt)}")
                    if (end != null) append(" تا ${Jalali.time(end)} · مدت ${formatDuration((end - s.startedAt) / 1000)}")
                },
                style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f),
            )
            Chip(
                if (s.isLocked) "قفل شده" else "در جریان", Color.White,
                icon = if (s.isLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
            )
        }
    }
}

@Composable
private fun SessionRowCard(row: SessionRow, modifier: Modifier) {
    GlassCard(modifier.fillMaxWidth(), corner = 20.dp, contentPadding = 12.dp, elevation = 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RankBadge(row.rank)
            Spacer(Modifier.width(10.dp))
            Avatar(row.student.name, 40.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(row.student.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(row.totals.positive.signedFa(), style = MaterialTheme.typography.labelMedium, color = PositiveGreen)
                    Text(row.totals.negative.signedFa(), style = MaterialTheme.typography.labelMedium, color = NegativeRose)
                }
            }
            row.attendance?.let { a -> val l = a.look(); Chip(l.label, l.color, icon = l.icon); Spacer(Modifier.width(8.dp)) }
            Text(row.totals.net.signedFa(), style = MaterialTheme.typography.titleLarge, color = netColor(row.totals.net))
        }
    }
}
