package com.zabanyar.app.ui.classroom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.zabanyar.app.data.db.ScheduleSlotEntity
import com.zabanyar.app.ui.components.ColorPicker
import com.zabanyar.app.ui.components.Haptics
import com.zabanyar.app.ui.components.NumberStepper
import com.zabanyar.app.ui.components.RepeatIconButton
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.Violet600
import com.zabanyar.app.ui.theme.classColors
import com.zabanyar.app.util.WeekDays
import com.zabanyar.app.util.clockFa
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.minutesText
import com.zabanyar.app.util.toFaDigits
import kotlin.math.ceil

/** مقادیر فرم کلاس. */
data class ClassForm(
    val name: String = "",
    val description: String = "",
    val colorIndex: Int = 0,
    val plannedSessions: Int = 0,
    val slots: List<ScheduleSlotEntity> = emptyList(),
)

/** نوبتی از یک کلاس دیگر (برای هشدار تداخل زمانی). */
data class OtherSlot(val className: String, val slot: ScheduleSlotEntity)

private const val DEFAULT_START = 17 * 60

/**
 * فرم کامل ساخت/ویرایش کلاس: نام، توضیح، رنگ، روزها و ساعت‌های هفتگی و تعداد جلسات ترم.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassFormDialog(
    title: String,
    confirmText: String,
    initial: ClassForm,
    defaultDuration: Int,
    otherSlots: List<OtherSlot>,
    onSubmit: (ClassForm) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        ClassFormPanel(title, confirmText, initial, defaultDuration, otherSlots, onSubmit, onDismiss)
    }
}

/** محتوای فرم کلاس (جدا از پنجره‌ی دیالوگ تا در تست‌ها هم قابل نمایش باشد). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassFormPanel(
    title: String,
    confirmText: String,
    initial: ClassForm,
    defaultDuration: Int,
    otherSlots: List<OtherSlot>,
    onSubmit: (ClassForm) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial.name) }
    var description by remember { mutableStateOf(initial.description) }
    var color by remember { mutableIntStateOf(initial.colorIndex) }
    var planned by remember { mutableIntStateOf(initial.plannedSessions) }
    // روز ← (ساعت شروع، مدت)
    val slots = remember {
        mutableStateMapOf<Int, Pair<Int, Int>>().apply {
            initial.slots.forEach { put(it.dayOfWeek, it.startMinute to it.durationMinutes) }
        }
    }
    var lastTemplate by remember { mutableStateOf(initial.slots.lastOrNull()?.let { it.startMinute to it.durationMinutes } ?: (DEFAULT_START to defaultDuration)) }
    var editingDay by remember { mutableStateOf<Int?>(null) }
    val haptics = rememberHaptics()
    val accent = classColors(color).first

    fun result() = ClassForm(
        name.trim(), description.trim(), color, planned,
        slots.entries.sortedBy { it.key }.map { (d, v) -> ScheduleSlotEntity(classId = 0, dayOfWeek = d, startMinute = v.first, durationMinutes = v.second) },
    )

    run {
        Surface(
            Modifier.fillMaxWidth(0.94f).heightIn(max = 760.dp).imePadding(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 8.dp))
                Column(
                    Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                ) {
                    OutlinedTextField(
                        name, { name = it }, label = { Text("نام کلاس (مثلاً Evolve 5C)") }, singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        description, { description = it }, label = { Text("توضیحات (اختیاری)") },
                        shape = RoundedCornerShape(16.dp), maxLines = 3, modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                    FormLabel("رنگ کارت")
                    ColorPicker(color) { color = it }

                    // ───── روزها و ساعت ─────
                    Spacer(Modifier.height(18.dp))
                    FormLabel("روزهای کلاس")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        WeekDays.names.forEachIndexed { d, dayName ->
                            DayChip(dayName, d in slots, accent) {
                                haptics.tick()
                                if (d in slots) slots.remove(d) else slots[d] = lastTemplate
                            }
                        }
                    }
                    Column(Modifier.animateContentSize()) {
                        val current = result().slots
                        current.forEach { slot ->
                            val conflict = otherSlots.firstOrNull { o ->
                                o.slot.dayOfWeek == slot.dayOfWeek && o.slot.startMinute < slot.endMinute && slot.startMinute < o.slot.endMinute
                            }
                            Spacer(Modifier.height(8.dp))
                            SlotRow(slot, conflict, accent) { editingDay = slot.dayOfWeek }
                        }
                        if (current.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "مجموع: ${minutesText(current.sumOf { it.durationMinutes })} در هفته · برای تغییر ساعت روی هر روز بزنید",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // ───── تعداد جلسات ترم ─────
                    Spacer(Modifier.height(18.dp))
                    FormLabel("تعداد جلسات ترم")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NumberStepper(
                            planned, { planned = it }, 0..200, color = accent, valueWidth = 96.dp,
                            style = MaterialTheme.typography.titleLarge,
                            format = { if (it == 0) "نامشخص" else "${it.fa()} جلسه" },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(8, 10, 12, 16, 20, 24).forEach { n ->
                            DayChip(n.fa(), planned == n, accent) { haptics.tick(); planned = n }
                        }
                    }
                    if (planned > 0 && slots.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "با ${slots.size.fa()} جلسه در هفته، حدود ${ceil(planned / slots.size.toDouble()).toInt().fa()} هفته طول می‌کشد",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("انصراف") }
                    TextButton(enabled = name.isNotBlank(), onClick = { onSubmit(result()); onDismiss() }) { Text(confirmText) }
                }
            }
        }
    }

    editingDay?.let { day ->
        val (start, duration) = slots[day] ?: lastTemplate
        SlotEditorDialog(
            day = day, start = start, duration = duration, accent = accent, canApplyAll = slots.size > 1,
            onApply = { s, d, all ->
                if (all) slots.keys.toList().forEach { slots[it] = s to d } else slots[day] = s to d
                lastTemplate = s to d
            },
            onDismiss = { editingDay = null },
        )
    }
}

@Composable
private fun FormLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun DayChip(text: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) accent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f), label = "chipBg")
    val fg by animateColorAsState(if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant, label = "chipFg")
    Box(
        Modifier.clip(CircleShape).background(bg).bounceClick(haptic = false, onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    ) { Text(text, style = MaterialTheme.typography.labelLarge, color = fg) }
}

@Composable
private fun SlotRow(slot: ScheduleSlotEntity, conflict: OtherSlot?, accent: Color, onEdit: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = 0.08f)).bounceClick(scaleDown = 0.98f, onClick = onEdit)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(WeekDays.names[slot.dayOfWeek], style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(78.dp))
            Icon(Icons.Rounded.AccessTime, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                "${clockFa(slot.startMinute)} تا ${clockFa(slot.endMinute)}",
                style = MaterialTheme.typography.bodyLarge, color = accent, modifier = Modifier.weight(1f),
            )
            Icon(Icons.Rounded.Edit, "ویرایش ساعت", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
        if (conflict != null) {
            Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.WarningAmber, null, tint = NegativeRose, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    "با کلاس «\u2068${conflict.className}\u2069» ساعت ${clockFa(conflict.slot.startMinute)} هم‌زمان است",
                    style = MaterialTheme.typography.labelMedium, color = NegativeRose,
                )
            }
        }
    }
}

/** ویرایش ساعت شروع و مدت یک نوبت. */
@Composable
private fun SlotEditorDialog(
    day: Int,
    start: Int,
    duration: Int,
    accent: Color,
    canApplyAll: Boolean,
    onApply: (start: Int, duration: Int, applyAll: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    var hour by remember { mutableIntStateOf(start / 60) }
    var minute by remember { mutableIntStateOf(start % 60 / 5 * 5) }
    var length by remember { mutableIntStateOf(duration) }
    var applyAll by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("کلاس ${WeekDays.names[day]}") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                Text("ساعت شروع", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                // ساعت همیشه چپ‌به‌راست خوانده می‌شود: ساعت : دقیقه
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ClockColumn(hour, accent, haptics, { hour = (hour + 1) % 24 }, { hour = (hour + 23) % 24 })
                        Text(":", style = MaterialTheme.typography.displaySmall, color = accent, modifier = Modifier.padding(horizontal = 6.dp))
                        ClockColumn(minute, accent, haptics, { minute = (minute + 5) % 60 }, { minute = (minute + 55) % 60 })
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("مدت کلاس", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                NumberStepper(
                    length, { length = it }, 15..360, step = 15, color = accent, valueWidth = 120.dp,
                    style = MaterialTheme.typography.titleMedium, format = { "${it.fa()} دقیقه" },
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(60, 90, 120).forEach { m -> DayChip(minutesText(m), length == m, accent) { haptics.tick(); length = m } }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "پایان کلاس: ${clockFa(hour * 60 + minute + length)}",
                    style = MaterialTheme.typography.bodyMedium, color = Violet600,
                )
                if (canApplyAll) {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(12.dp)).bounceClick(haptic = false, scaleDown = 1f) { applyAll = !applyAll },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(applyAll, { applyAll = it })
                        Text("همین ساعت برای همه‌ی روزها", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(hour * 60 + minute, length, applyAll); onDismiss() }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
    )
}

@Composable
private fun ClockColumn(value: Int, accent: Color, haptics: Haptics, onUp: () -> Unit, onDown: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RepeatIconButton(Icons.Rounded.KeyboardArrowUp, "بیشتر", accent, haptics, 44.dp, 28.dp, onUp)
        Box(
            Modifier.padding(vertical = 4.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(accent.copy(alpha = 0.16f), accent.copy(alpha = 0.06f))))
                .padding(horizontal = 14.dp, vertical = 4.dp),
        ) { Text("%02d".format(java.util.Locale.US, value).toFaDigits(), style = MaterialTheme.typography.displaySmall, color = accent) }
        RepeatIconButton(Icons.Rounded.KeyboardArrowDown, "کمتر", accent, haptics, 44.dp, 28.dp, onDown)
    }
}

