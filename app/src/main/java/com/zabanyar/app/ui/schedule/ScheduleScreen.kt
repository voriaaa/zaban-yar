package com.zabanyar.app.ui.schedule

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.ui.components.AnimatedBar
import com.zabanyar.app.ui.components.AnimatedCounter
import com.zabanyar.app.ui.components.EmptyState
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.HeaderStat
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.home.LiveBadge
import com.zabanyar.app.ui.home.rememberNow
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.Violet600
import com.zabanyar.app.ui.theme.classColors
import com.zabanyar.app.util.WeekDays
import com.zabanyar.app.util.clockFa
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.hoursFa
import com.zabanyar.app.util.minutesText
import com.zabanyar.app.util.scheduleSummary
import kotlin.math.ceil
import kotlin.math.floor

/** تقویم هفتگی استاد: جدول زمانی، بار تدریس هر روز و برنامه‌ی روزبه‌روز. */
@Composable
fun ScheduleScreen(onBack: () -> Unit, onOpenClass: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> ScheduleViewModel(c.repository) }
    val state by vm.state.collectAsStateWithLifecycle()
    val (today, nowMinute) = rememberNow()
    val stats = state.stats

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 40.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item(key = "header") {
            GradientHeader(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(bottom = 20.dp)) {
                    HeaderBar(
                        "برنامه‌ی هفتگی",
                        onBack = onBack,
                        subtitle = if (stats.totalMinutes > 0) "${minutesText(stats.totalMinutes)} تدریس در هفته" else null,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        val big = MaterialTheme.typography.headlineSmall
                        HeaderStat({ Text(hoursFa(stats.totalMinutes), style = big, color = Color.White) }, "ساعت در هفته", Icons.Rounded.Schedule, Modifier.weight(1f))
                        HeaderStat({ AnimatedCounter(stats.slotCount, style = big, color = Color.White) }, "جلسه در هفته", Icons.AutoMirrored.Rounded.EventNote, Modifier.weight(1f))
                        HeaderStat({ AnimatedCounter(stats.classCount, style = big, color = Color.White) }, "کلاس", Icons.Rounded.School, Modifier.weight(1f))
                    }
                }
            }
        }
        if (state.slots.isEmpty()) {
            if (!state.loading) item(key = "empty") {
                EmptyState(
                    Icons.Rounded.CalendarMonth, "هنوز برنامه‌ای ثبت نشده",
                    "از صفحه‌ی اصلی روی «⋮» هر کلاس بزنید و در «ویرایش»، روزها و ساعت کلاس را مشخص کنید",
                )
            }
            return@LazyColumn
        }
        if (state.overlaps.isNotEmpty()) item(key = "overlap") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp))
                    .background(NegativeRose.copy(alpha = 0.12f)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.WarningAmber, null, tint = NegativeRose)
                Spacer(Modifier.width(8.dp))
                Text("بعضی کلاس‌ها هم‌زمان‌اند؛ ساعت‌شون رو چک کنید", style = MaterialTheme.typography.bodyMedium, color = NegativeRose)
            }
        }
        item(key = "gridTitle") { SectionTitle("جدول هفته") }
        item(key = "grid") {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 10.dp) {
                WeekGrid(state, today, nowMinute, onOpenClass)
            }
        }
        item(key = "loadTitle") { SectionTitle("بار تدریس هر روز") }
        item(key = "load") {
            GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 14.dp) {
                val max = (stats.perDayMinutes.maxOrNull() ?: 0).coerceAtLeast(1)
                WeekDays.names.forEachIndexed { d, name ->
                    val minutes = stats.perDayMinutes[d]
                    val busiest = d == stats.busiestDay
                    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(76.dp),
                            color = if (d == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        AnimatedBar(minutes / max.toFloat(), if (busiest) Gold else Violet600, Modifier.weight(1f), height = 10.dp)
                        Text(
                            if (minutes == 0) "آزاد" else "${hoursFa(minutes)} ساعت",
                            style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End,
                            color = if (minutes == 0) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(64.dp),
                        )
                    }
                }
                stats.busiestDay?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "شلوغ‌ترین روز: ${WeekDays.names[it]} (${minutesText(stats.perDayMinutes[it])})",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item(key = "agendaTitle") { SectionTitle("روزبه‌روز") }
        // از امروز شروع می‌شود تا روزهای پیش رو اول دیده شوند
        val days = (0..6).map { (today + it) % 7 }.filter { d -> state.slots.any { it.dayOfWeek == d } }
        items(days, key = { "day$it" }) { d ->
            DayAgenda(d, d == today, state, nowMinute, onOpenClass, Modifier.padding(horizontal = 16.dp))
        }
        val free = (0..6).filter { d -> state.slots.none { it.dayOfWeek == d } }
        if (free.isNotEmpty()) item(key = "free") {
            Text(
                "روزهای آزاد: " + free.joinToString("، ") { WeekDays.names[it] } + " 🌿",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
        item(key = "classesTitle") { SectionTitle("هر کلاس در هفته") }
        val byClass = state.slots.groupBy { it.classId }.toList().sortedByDescending { (id, _) -> stats.perClassMinutes[id] ?: 0 }
        items(byClass, key = { "class${it.first}" }) { (classId, slots) ->
            val c = state.classes[classId]
            val (a, b) = classColors(c?.colorIndex ?: 0)
            GlassCard(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(22.dp)).bounceClick(scaleDown = 0.98f) { onOpenClass(classId) },
                corner = 22.dp, contentPadding = 12.dp, elevation = 4.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(12.dp).clip(CircleShape).background(Brush.linearGradient(listOf(a, b))))
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c?.name.orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(scheduleSummary(slots), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        c?.remainingSessions?.let {
                            Text(
                                if (it > 0) "${it.fa()} جلسه تا پایان ترم" else "جلسات ترم تموم شده",
                                style = MaterialTheme.typography.labelMedium, color = a,
                            )
                        }
                    }
                    Text("${hoursFa(stats.perClassMinutes[classId] ?: 0)} ساعت", style = MaterialTheme.typography.titleSmall, color = a)
                }
            }
        }
    }
}

/** فهرست کلاس‌های یک روز. */
@Composable
private fun DayAgenda(day: Int, isToday: Boolean, state: ScheduleUiState, nowMinute: Int, onOpenClass: (Long) -> Unit, modifier: Modifier) {
    val slots = state.slots.filter { it.dayOfWeek == day }.sortedBy { it.startMinute }
    GlassCard(modifier.fillMaxWidth(), corner = 22.dp, contentPadding = 12.dp, elevation = 4.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(WeekDays.names[day], style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (isToday) LiveBadge("امروز")
            Spacer(Modifier.width(6.dp))
            Text(minutesText(slots.sumOf { it.durationMinutes }), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        slots.forEach { slot ->
            val c = state.classes[slot.classId]
            val (a, _) = classColors(c?.colorIndex ?: 0)
            val live = isToday && nowMinute in slot.startMinute until slot.endMinute
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp))
                    .background(a.copy(alpha = if (live) 0.2f else 0.08f))
                    .bounceClick(scaleDown = 0.98f) { onOpenClass(slot.classId) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${clockFa(slot.startMinute)}\n${clockFa(slot.endMinute)}",
                    style = MaterialTheme.typography.labelMedium, color = a, textAlign = TextAlign.Center, modifier = Modifier.width(48.dp),
                )
                Box(Modifier.padding(horizontal = 8.dp).size(width = 3.dp, height = 30.dp).clip(CircleShape).background(a))
                Column(Modifier.weight(1f)) {
                    Text(c?.name.orEmpty(), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(minutesText(slot.durationMinutes), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (slot in state.overlaps) Icon(Icons.Rounded.WarningAmber, "تداخل زمانی", tint = NegativeRose, modifier = Modifier.size(18.dp))
                if (live) LiveBadge("الان")
            }
        }
    }
}

/**
 * جدول زمانی هفته: ستون‌ها روزها (شنبه در سمت راست) و ردیف‌ها ساعت‌ها.
 * نوبت‌های هم‌زمانِ یک روز کنار هم در خط‌های جدا رسم می‌شوند.
 */
@Composable
private fun WeekGrid(state: ScheduleUiState, today: Int, nowMinute: Int, onOpenClass: (Long) -> Unit) {
    val slots = state.slots
    val startHour = floor((slots.minOf { it.startMinute }) / 60f).toInt().coerceAtLeast(0)
    val endHour = ceil((slots.maxOf { it.endMinute }) / 60f).toInt().coerceAtMost(24).coerceAtLeast(startHour + 3)
    val hourHeight = 46.dp
    val axisWidth = 34.dp
    val headerHeight = 30.dp
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    val nowColor = NegativeRose
    // ورود نرم بلوک‌ها
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(700)) }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val colWidth = (maxWidth - axisWidth) / 7
        val bodyHeight = hourHeight * (endHour - startHour)
        Column {
            // سرستون روزها
            Row(Modifier.height(headerHeight)) {
                Spacer(Modifier.width(axisWidth))
                WeekDays.short.forEachIndexed { d, s ->
                    Box(Modifier.width(colWidth).height(headerHeight), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(26.dp).clip(CircleShape)
                                .then(if (d == today) Modifier.background(Brush.linearGradient(listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary))) else Modifier),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s, style = MaterialTheme.typography.labelLarge, color = if (d == today) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxWidth().height(bodyHeight).drawBehind {
                    val hh = hourHeight.toPx()
                    for (i in 0..(endHour - startHour)) {
                        drawLine(lineColor, Offset(0f, i * hh), Offset(size.width, i * hh), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                    }
                }
            ) {
                // برچسب ساعت‌ها
                for (h in startHour until endHour) {
                    Text(
                        clockFa(h * 60), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.offset(y = hourHeight * (h - startHour) + 2.dp).width(axisWidth), textAlign = TextAlign.Center,
                    )
                }
                // ستون امروز کمی برجسته
                Box(
                    Modifier.offset(x = axisWidth + colWidth * today).width(colWidth).height(bodyHeight)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.06f))
                )
                // بلوک‌های کلاس
                for (day in 0..6) {
                    val daySlots = slots.filter { it.dayOfWeek == day }.sortedBy { it.startMinute }
                    val lanes = assignLanes(daySlots)
                    val laneCount = (lanes.values.maxOrNull() ?: 0) + 1
                    daySlots.forEach { slot ->
                        val c = state.classes[slot.classId]
                        val (a, b) = classColors(c?.colorIndex ?: 0)
                        val laneW = colWidth / laneCount
                        val top = hourHeight * ((slot.startMinute - startHour * 60) / 60f)
                        val height = hourHeight * (slot.durationMinutes / 60f)
                        Box(
                            Modifier
                                .offset(x = axisWidth + colWidth * day + laneW * (lanes[slot] ?: 0), y = top)
                                .width(laneW).height(height).padding(1.5.dp)
                                .graphicsLayer { alpha = appear.value; scaleY = 0.6f + 0.4f * appear.value }
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.verticalGradient(listOf(a, b)))
                                .then(if (slot in state.overlaps) Modifier.border(1.5.dp, NegativeRose, RoundedCornerShape(8.dp)) else Modifier)
                                .bounceClick(haptic = true) { onOpenClass(slot.classId) }
                                .padding(horizontal = 2.dp, vertical = 3.dp),
                        ) {
                            Column {
                                Text(
                                    c?.name.orEmpty(), color = Color.White, fontSize = 9.sp, lineHeight = 11.sp,
                                    maxLines = if (height > 60.dp) 3 else 2, overflow = TextOverflow.Ellipsis,
                                )
                                if (height > 50.dp) Text(clockFa(slot.startMinute), color = Color.White.copy(alpha = 0.85f), fontSize = 8.sp)
                            }
                        }
                    }
                }
                // خط «الان» در ستون امروز
                if (nowMinute in startHour * 60 until endHour * 60) {
                    val y = hourHeight * ((nowMinute - startHour * 60) / 60f)
                    Box(Modifier.offset(x = axisWidth + colWidth * today - 3.dp, y = y - 3.dp).size(6.dp).clip(CircleShape).background(nowColor))
                    Box(Modifier.offset(x = axisWidth + colWidth * today, y = y - 1.dp).width(colWidth).height(2.dp).background(nowColor))
                }
            }
        }
    }
}

/** تخصیص خط (lane) به نوبت‌های هم‌پوشان یک روز به روش حریصانه. */
private fun assignLanes(daySlots: List<ScheduleSlotEntity>): Map<ScheduleSlotEntity, Int> {
    val laneEnds = mutableListOf<Int>()
    val result = mutableMapOf<ScheduleSlotEntity, Int>()
    daySlots.forEach { s ->
        val lane = laneEnds.indexOfFirst { it <= s.startMinute }.takeIf { it >= 0 } ?: laneEnds.size.also { laneEnds += 0 }
        laneEnds[lane] = s.endMinute
        result[s] = lane
    }
    return result
}
