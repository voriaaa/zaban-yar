package com.zabanyar.app.ui.sessions

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.db.SessionEntity
import com.zabanyar.app.data.db.TermEntity
import com.zabanyar.app.ui.components.Chip
import com.zabanyar.app.ui.components.ConfirmDialog
import com.zabanyar.app.ui.components.FormDialog
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientButton
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.components.rememberStaggerState
import com.zabanyar.app.ui.components.staggered
import com.zabanyar.app.ui.home.LiveBadge
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa

@Composable
fun TermsScreen(onBack: () -> Unit, onOpenSessionReport: (Long) -> Unit, onOpenTermReport: (Long) -> Unit) {
    val vm = appViewModel { c, h -> TermsViewModel(h, c.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val stagger = rememberStaggerState()
    var newTerm by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<TermEntity?>(null) }
    var deletingTerm by remember { mutableStateOf<TermEntity?>(null) }
    var deletingSession by remember { mutableStateOf<SessionEntity?>(null) }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item(key = "header") {
            GradientHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 18.dp)) {
                    HeaderBar("ترم‌ها و جلسات", subtitle = state.cls?.name, onBack = onBack)
                    Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "شروع ترم جدید، ترم فعلی و جلسه‌ی باز را می‌بندد.",
                            style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.weight(1f),
                        )
                        GradientButton("ترم جدید", icon = Icons.Rounded.Add, colors = listOf(GoldDeep, Gold), height = 44.dp) { newTerm = true }
                    }
                }
            }
        }
        itemsIndexed(state.terms, key = { _, t -> t.term.id }) { i, t ->
            TermCard(
                t, Modifier.padding(horizontal = 16.dp).staggered(stagger, t.term.id, i),
                onReport = { onOpenTermReport(t.term.id) },
                onSession = onOpenSessionReport,
                onRename = { renaming = t.term },
                onDelete = { deletingTerm = t.term },
                onDeleteSession = { deletingSession = it },
            )
        }
    }

    if (newTerm) FormDialog(
        "ترم جدید", "نام ترم", "ترم ${(state.terms.size + 1).fa()}", confirmText = "شروع ترم",
        onSubmit = { n, _, _ -> vm.newTerm(n) }, onDismiss = { newTerm = false },
    )
    renaming?.let { t ->
        FormDialog("تغییر نام ترم", "نام ترم", t.name, onSubmit = { n, _, _ -> vm.renameTerm(t, n) }, onDismiss = { renaming = null })
    }
    deletingTerm?.let { t ->
        ConfirmDialog("حذف «${t.name}»؟", "همه‌ی جلسات، امتیازها و حضور و غیاب این ترم حذف می‌شوند.", "حذف ترم",
            onConfirm = { vm.deleteTerm(t) }, onDismiss = { deletingTerm = null }, icon = Icons.Rounded.Delete)
    }
    deletingSession?.let { s ->
        ConfirmDialog("حذف جلسه‌ی ${s.number.fa()}؟", "امتیازها و حضور و غیاب این جلسه حذف می‌شوند.", "حذف جلسه",
            onConfirm = { vm.deleteSession(s) }, onDismiss = { deletingSession = null }, icon = Icons.Rounded.Delete)
    }
}

@Composable
private fun TermCard(
    t: TermWithSessions,
    modifier: Modifier,
    onReport: () -> Unit,
    onSession: (Long) -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    onDeleteSession: (SessionEntity) -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    GlassCard(modifier.fillMaxWidth(), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t.term.name, style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(8.dp))
                    if (t.term.isActive) Chip("فعال", PositiveGreen)
                }
                Text(
                    "${Jalali.formatShort(t.term.startedAt)}${t.term.endedAt?.let { " تا " + Jalali.formatShort(it) } ?: ""} · ${t.sessions.size.fa()} جلسه",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "گزینه‌ها") }
                DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(16.dp)) {
                    DropdownMenuItem({ Text("تغییر نام") }, { menu = false; onRename() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    DropdownMenuItem({ Text("حذف ترم") }, { menu = false; onDelete() }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        GradientButton("گزارش پایان ترم", icon = Icons.Rounded.Insights, height = 44.dp, modifier = Modifier.fillMaxWidth(), onClick = onReport)
        if (t.sessions.isNotEmpty()) Spacer(Modifier.height(8.dp))
        t.sessions.forEach { s -> SessionRow(s, onClick = { onSession(s.id) }, onLongClick = { onDeleteSession(s) }) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SessionRow(s: SessionEntity, onClick: () -> Unit, onLongClick: () -> Unit) {
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .combinedClickable(onClick = { haptics.click(); onClick() }, onLongClick = { haptics.heavy(); onLongClick() })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("جلسه‌ی ${s.number.fa()}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(78.dp))
        Text(
            "${Jalali.weekday(s.startedAt)} ${Jalali.formatShort(s.startedAt)} · ${Jalali.time(s.startedAt)}",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
        )
        if (s.isLocked) Icon(Icons.Rounded.Lock, "قفل", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        else LiveBadge()
        Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
