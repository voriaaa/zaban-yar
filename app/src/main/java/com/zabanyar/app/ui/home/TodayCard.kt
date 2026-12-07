package com.zabanyar.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.domain.ScheduleCalculator
import com.zabanyar.app.domain.SlotTiming
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.Violet600
import com.zabanyar.app.ui.theme.classColors
import com.zabanyar.app.util.WeekDays
import com.zabanyar.app.util.clockFa
import com.zabanyar.app.util.hoursFa
import com.zabanyar.app.util.minutesText
import kotlinx.coroutines.delay

/** لحظه‌ی فعلی به‌صورت (روز هفته، دقیقه‌ی روز) که هر ۳۰ ثانیه به‌روز می‌شود. */
@Composable
fun rememberNow(): Pair<Int, Int> {
    val now by produceState(WeekDays.indexOf() to WeekDays.minuteOfDay()) {
        while (true) {
            delay(30_000)
            value = WeekDays.indexOf() to WeekDays.minuteOfDay()
        }
    }
    return now
}

/** کارت «برنامه‌ی امروز» در صفحه‌ی اصلی. */
@Composable
fun TodayCard(state: HomeUiState, modifier: Modifier, onOpenSchedule: () -> Unit, onOpenClass: (Long) -> Unit) {
    val (today, nowMinute) = rememberNow()
    val names = state.classes.associate { it.id to it.name }
    val colors = state.classes.associate { it.id to it.colorIndex }
    val todaySlots = state.schedule.filter { it.dayOfWeek == today }.sortedBy { it.startMinute }
    val weekMinutes = state.schedule.sumOf { it.durationMinutes }

    GlassCard(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).bounceClick(scaleDown = 0.98f, onClick = onOpenSchedule), contentPadding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Indigo600, Violet600))),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.CalendarMonth, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("برنامه‌ی امروز · ${WeekDays.names[today]}", style = MaterialTheme.typography.titleSmall)
                Text(
                    if (weekMinutes > 0) "${hoursFa(weekMinutes)} ساعت تدریس در هفته · تقویم هفتگی" else "تقویم هفتگی",
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
        }
        Spacer(Modifier.height(10.dp))
        when {
            state.schedule.isEmpty() -> Hint("روز و ساعت کلاس‌ها رو تو «ویرایش کلاس» مشخص کنید تا برنامه‌ی هفتگی ساخته بشه")
            todaySlots.isEmpty() -> {
                Hint("امروز کلاسی ندارید؛ حسابی استراحت کنید 😌")
                nextSlot(state.schedule, today)?.let { (dayOffset, slot) ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "کلاس بعدی: ${if (dayOffset == 1) "فردا" else WeekDays.names[slot.dayOfWeek]} ${clockFa(slot.startMinute)} · ${names[slot.classId].orEmpty()}",
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            else -> todaySlots.forEach { slot ->
                TodaySlotRow(slot, names[slot.classId].orEmpty(), colors[slot.classId] ?: 0, nowMinute) { onOpenClass(slot.classId) }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun TodaySlotRow(slot: ScheduleSlotEntity, name: String, colorIndex: Int, nowMinute: Int, onClick: () -> Unit) {
    val (a, b) = classColors(colorIndex)
    val timing = ScheduleCalculator.timing(slot, nowMinute)
    val done = timing == SlotTiming.DONE
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
            .background(a.copy(alpha = if (done) 0.04f else 0.1f))
            .bounceClick(scaleDown = 0.98f, onClick = onClick).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(width = 4.dp, height = 30.dp).clip(CircleShape).background(Brush.verticalGradient(listOf(a, b))))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text("${clockFa(slot.startMinute)} تا ${clockFa(slot.endMinute)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        when (timing) {
            SlotTiming.LIVE -> LiveBadge("الان سر کلاس")
            SlotTiming.UPCOMING -> Text(
                "${minutesText(slot.startMinute - nowMinute)} دیگه",
                style = MaterialTheme.typography.labelMedium, color = a,
            )
            SlotTiming.DONE -> Text("تموم شد ✓", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** نزدیک‌ترین نوبت در روزهای آینده: (فاصله‌ی روز، نوبت). */
private fun nextSlot(slots: List<ScheduleSlotEntity>, today: Int): Pair<Int, ScheduleSlotEntity>? {
    for (offset in 1..7) {
        val d = (today + offset) % 7
        slots.filter { it.dayOfWeek == d }.minByOrNull { it.startMinute }?.let { return offset to it }
    }
    return null
}
