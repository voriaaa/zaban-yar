package com.zabanyar.app.ui.classroom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.CoPresent
import androidx.compose.material3.Surface
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.zabanyar.app.data.db.LectureEntity
import com.zabanyar.app.data.db.LectureGrade
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa1

/** رنگ هر گروه نمره‌ی لکچر. */
fun LectureGrade.color(): Color = when (letter) {
    'A' -> Color(0xFF10B981)
    'B' -> Color(0xFF6366F1)
    'C' -> Color(0xFFF59E0B)
    'D' -> Color(0xFFF97316)
    else -> Color(0xFFF43F5E)
}

/** توضیح کوتاه فارسی نمره. */
fun LectureGrade.meaning(): String = when (letter) {
    'A' -> "عالی"
    'B' -> "خوب"
    'C' -> "متوسط"
    'D' -> "ضعیف"
    else -> "مردود"
}

/** نشان کوچک وضعیت لکچر در کارت شاگرد. */
@Composable
fun LectureBadge(lecture: LectureEntity?, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val color = lecture?.grade?.color() ?: MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier.clip(CircleShape)
            .then(
                if (lecture != null) Modifier.background(color.copy(alpha = 0.14f))
                else Modifier.border(1.dp, color.copy(alpha = 0.35f), CircleShape)
            )
            .bounceClick(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.CoPresent, null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        if (lecture != null) {
            Text("لکچر ", style = MaterialTheme.typography.labelMedium, color = color)
            GradeText(lecture.grade, color)
        } else {
            Text("لکچر نداده", style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

/** نمره‌ی حرفی همیشه چپ‌به‌راست (A+ نه +A). */
@Composable
fun GradeText(grade: LectureGrade, color: Color, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelLarge) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Text("⁦${grade.label}⁩", style = style, color = color)
    }
}

/**
 * ثبت/ویرایش نمره‌ی لکچر: شبکه‌ی نمره‌ها (A+ تا F) و موضوع ارائه.
 */
@Composable
fun LectureDialog(
    studentName: String,
    existing: LectureEntity?,
    onSave: (LectureGrade, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        LecturePanel(studentName, existing, onSave, onDelete, onDismiss)
    }
}

/** محتوای دیالوگ لکچر (جدا از پنجره تا در تست‌ها هم قابل نمایش باشد). */
@Composable
fun LecturePanel(
    studentName: String,
    existing: LectureEntity?,
    onSave: (LectureGrade, String) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var grade by remember { mutableStateOf(existing?.grade) }
    var topic by remember { mutableStateOf(existing?.topic.orEmpty()) }
    val haptics = rememberHaptics()
    run {
        Surface(
            Modifier.fillMaxWidth(0.92f).imePadding(),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 8.dp)) {
                Icon(
                    Icons.Rounded.CoPresent, null, tint = grade?.color() ?: MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.CenterHorizontally).size(26.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text("لکچر $studentName", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.align(Alignment.CenterHorizontally))
                existing?.let {
                    Text(
                        "ارائه شده در ${Jalali.format(it.presentedAt)}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    topic, { topic = it }, label = { Text("موضوع لکچر (اختیاری)") }, singleLine = true,
                    shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Text("نمره", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                // ردیف‌ها: A+ A A- / B+ B B- / C+ C C- / D F — چپ‌به‌راست مثل کارنامه‌های خارجی
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LectureGrade.entries.chunked(3).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { g ->
                                    GradeCell(g, g == grade, Modifier.weight(1f)) { haptics.tick(); grade = g }
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    grade?.let { "${it.meaning()} · امتیاز ${it.points.fa1()}" } ?: "یک نمره انتخاب کنید",
                    style = MaterialTheme.typography.bodySmall, color = grade?.color() ?: MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (existing != null) TextButton(onClick = { onDelete(); onDismiss() }) { Text("حذف", color = NegativeRose) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text("انصراف") }
                    TextButton(enabled = grade != null, onClick = { grade?.let { onSave(it, topic) }; onDismiss() }) { Text("ثبت نمره") }
                }
            }
        }
    }
}

@Composable
private fun GradeCell(grade: LectureGrade, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = grade.color()
    val bg by animateColorAsState(if (selected) c else c.copy(alpha = 0.1f), label = "gradeBg")
    val fg by animateColorAsState(if (selected) Color.White else c, label = "gradeFg")
    val scale by animateFloatAsState(if (selected) 1.06f else 1f, spring(dampingRatio = 0.45f), label = "gradeScale")
    Box(
        modifier.height(48.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(14.dp))
            .background(if (selected) Brush.linearGradient(listOf(c, c.copy(alpha = 0.75f))) else Brush.linearGradient(listOf(bg, bg)))
            .bounceClick(haptic = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(grade.label, style = MaterialTheme.typography.titleLarge, color = fg) }
}
