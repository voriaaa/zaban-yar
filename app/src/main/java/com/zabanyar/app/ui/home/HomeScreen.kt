package com.zabanyar.app.ui.home

import com.zabanyar.app.ui.components.rememberSlowPhase
import com.zabanyar.app.ui.components.pingPong
import com.zabanyar.app.ui.components.lerpF
import com.zabanyar.app.ui.components.LocalDecorativeMotion
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.db.ClassSummary
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.ui.classroom.ClassForm
import com.zabanyar.app.ui.classroom.ClassFormDialog
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.util.scheduleSummary
import com.zabanyar.app.ui.components.AnimatedCounter
import com.zabanyar.app.ui.components.AppLogo
import com.zabanyar.app.ui.components.Chip
import com.zabanyar.app.ui.components.ConfirmDialog
import com.zabanyar.app.ui.components.EmptyState
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientButton
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderIconButton
import com.zabanyar.app.ui.components.HeaderStat
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.components.rememberStaggerState
import com.zabanyar.app.ui.components.staggered
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.ui.theme.classColors
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa

@Composable
fun HomeScreen(
    onOpenClass: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTimers: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    val vm = appViewModel { c, _ -> HomeViewModel(c.repository, c.settings) }
    val state by vm.state.collectAsStateWithLifecycle()
    var showCreate by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ClassSummary?>(null) }
    var deleting by remember { mutableStateOf<ClassSummary?>(null) }
    val stagger = rememberStaggerState()

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                HomeHeader(state, onOpenSettings, onOpenAbout, onOpenTimers, onOpenSchedule)
            }
            if (state.classes.isNotEmpty()) item(key = "today") {
                TodayCard(state, Modifier.padding(horizontal = 16.dp), onOpenSchedule, onOpenClass)
            }
            item(key = "title") {
                SectionTitle("کلاس‌های من", Modifier.padding(top = 4.dp)) {
                    if (state.classes.isNotEmpty()) Chip("${state.classes.size.fa()} کلاس", MaterialTheme.colorScheme.primary)
                }
            }
            if (!state.loading && state.classes.isEmpty()) {
                item(key = "empty") {
                    EmptyState(
                        Icons.Rounded.School, "هنوز کلاسی نساخته‌اید",
                        "اولین کلاس خود را بسازید؛ مثلاً Evolve 5C",
                    ) { GradientButton("ساخت کلاس", icon = Icons.Rounded.Add) { showCreate = true } }
                }
            }
            itemsIndexed(state.classes, key = { _, c -> c.id }) { i, c ->
                ClassCard(
                    c, state.slotsOf(c.id),
                    Modifier.padding(horizontal = 16.dp).staggered(stagger, c.id, i).animateItem(),
                    onClick = { onOpenClass(c.id) },
                    onEdit = { editing = c },
                    onDelete = { deleting = c },
                )
            }
        }
        if (state.classes.isNotEmpty()) {
            GradientButton(
                "کلاس جدید", icon = Icons.Rounded.Add,
                modifier = Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(20.dp),
            ) { showCreate = true }
        }
    }

    if (showCreate) ClassFormDialog(
        "کلاس جدید", "ساخت", ClassForm(colorIndex = state.classes.size % 6), state.defaultDuration,
        state.otherSlots(null), onSubmit = vm::createClass, onDismiss = { showCreate = false },
    )
    editing?.let { c ->
        ClassFormDialog(
            "ویرایش کلاس", "ذخیره",
            ClassForm(c.name, c.description, c.colorIndex, c.plannedSessions, state.slotsOf(c.id)),
            state.defaultDuration, state.otherSlots(c.id),
            onSubmit = { vm.updateClass(c, it) }, onDismiss = { editing = null },
        )
    }
    deleting?.let { c ->
        ConfirmDialog(
            "حذف «${c.name}»؟",
            "همه‌ی شاگردان، ترم‌ها، جلسات و امتیازهای این کلاس برای همیشه حذف می‌شوند.",
            "حذف کلاس", onConfirm = { vm.deleteClass(c.id) }, onDismiss = { deleting = null },
            icon = Icons.Rounded.Delete,
        )
    }
}

@Composable
private fun HomeHeader(state: HomeUiState, onSettings: () -> Unit, onAbout: () -> Unit, onTimers: () -> Unit, onSchedule: () -> Unit) {
    val now = remember { System.currentTimeMillis() }
    val greeting = remember { Greetings.forDate() }
    GradientHeader(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 22.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppLogo(34.dp, glow = false)
                Column(Modifier.weight(1f)) {
                    Text("زبان‌یار", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("${Jalali.weekday(now)}، ${Jalali.format(now)}", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                }
                HeaderIconButton(Icons.Rounded.CalendarMonth, "برنامه‌ی هفتگی", onSchedule)
                HeaderIconButton(Icons.Rounded.Timer, "تایمرها", onTimers)
                HeaderIconButton(Icons.Rounded.Favorite, "درباره", onAbout)
                HeaderIconButton(Icons.Rounded.Settings, "تنظیمات", onSettings)
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "استاد بخشعلی،",
                style = MaterialTheme.typography.headlineSmall, color = Color.White,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Text(
                greeting,
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
            Spacer(Modifier.height(18.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val big = MaterialTheme.typography.headlineSmall
                HeaderStat({ AnimatedCounter(state.classes.size, style = big, color = Color.White) }, "کلاس", Icons.Rounded.School, Modifier.weight(1f))
                HeaderStat({ AnimatedCounter(state.studentCount, style = big, color = Color.White) }, "شاگرد", Icons.Rounded.Groups, Modifier.weight(1f))
                HeaderStat({ AnimatedCounter(state.sessionCount, style = big, color = Color.White) }, "جلسه", Icons.AutoMirrored.Rounded.EventNote, Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun ClassCard(c: ClassSummary, slots: List<ScheduleSlotEntity>, modifier: Modifier, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val (a, b) = classColors(c.colorIndex)
    GlassCard(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = { haptics.click(); onClick() }, onLongClick = { haptics.heavy(); menu = true }),
        contentPadding = 0.dp,
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(56.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(a, b))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.AutoStories, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (c.description.isNotBlank()) {
                    Text(c.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (slots.isNotEmpty()) {
                    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccessTime, null, tint = a, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(scheduleSummary(slots), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("${c.studentCount.fa()} شاگرد", a, icon = Icons.Rounded.Groups)
                    Chip("${c.sessionCount.fa()} جلسه", b, icon = Icons.AutoMirrored.Rounded.EventNote)
                    c.remainingSessions?.let { left ->
                        if (left > 0) Chip("${left.fa()} جلسه مانده", GoldDeep, icon = Icons.Rounded.HourglassBottom)
                        else Chip("پایان ترم", PositiveGreen, icon = Icons.Rounded.Flag)
                    }
                    if (c.hasOpenSession) LiveBadge()
                }
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "گزینه‌ها", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(16.dp)) {
                    DropdownMenuItem({ Text("ویرایش") }, { menu = false; onEdit() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    DropdownMenuItem({ Text("حذف") }, { menu = false; onDelete() }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
            Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        }
    }
}

/** نشان «در جریان» با نقطه‌ی تپنده. [onDark] برای نمایش روی هدر گرادیانی. */
@Composable
fun LiveBadge(text: String = "در جریان", onDark: Boolean = false) {
    val color = if (onDark) Color(0xFF6EE7B7) else PositiveGreen
    val motion = LocalDecorativeMotion.current
    val pulse = rememberSlowPhase(1600)
    Row(
        Modifier.clip(CircleShape).background(if (onDark) Color.Black.copy(alpha = 0.18f) else color.copy(alpha = 0.15f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).graphicsLayer { alpha = if (motion) lerpF(0.3f, 1f, pingPong(pulse.value)) else 1f }.clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, softWrap = false)
    }
}
