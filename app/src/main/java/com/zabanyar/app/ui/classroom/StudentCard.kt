package com.zabanyar.app.ui.classroom

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.data.model.ScoreTotals
import com.zabanyar.app.ui.components.AnimatedCounter
import com.zabanyar.app.ui.components.Avatar
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.components.shake
import com.zabanyar.app.ui.theme.LateAmber
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.NegativeRoseLight
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.ui.theme.PositiveGreenLight
import com.zabanyar.app.util.signedFa

/** مشخصات نمایشی وضعیت حضور. */
data class AttendanceLook(val label: String, val icon: ImageVector, val color: Color)

fun AttendanceStatus.look(): AttendanceLook = when (this) {
    AttendanceStatus.PRESENT -> AttendanceLook("حاضر", Icons.Rounded.CheckCircle, PositiveGreen)
    AttendanceStatus.LATE -> AttendanceLook("تأخیر", Icons.Rounded.Schedule, LateAmber)
    AttendanceStatus.ABSENT -> AttendanceLook("غایب", Icons.Rounded.Cancel, NegativeRose)
}

/** رنگ عدد خالص بر اساس علامت. */
@Composable
fun netColor(net: Int): Color = when {
    net > 0 -> PositiveGreen
    net < 0 -> NegativeRose
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** کارت شاگرد در صفحه‌ی کلاس. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun StudentCard(
    item: StudentItem,
    scope: ScoreScope,
    shakeTrigger: Int,
    modifier: Modifier = Modifier,
    onPositive: () -> Unit,
    onNegative: () -> Unit,
    onAttendance: ((AttendanceStatus) -> Unit)?,
    onLecture: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val totals: ScoreTotals = if (scope == ScoreScope.SESSION) item.session else item.term
    var menu by remember { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val absent = item.attendance == AttendanceStatus.ABSENT
    GlassCard(
        modifier.fillMaxWidth().shake(shakeTrigger).clip(RoundedCornerShape(24.dp))
            .combinedClickable(onClick = { haptics.click(); onOpen() }, onLongClick = { haptics.heavy(); menu = true }),
        contentPadding = 14.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box {
                Avatar(item.student.name, 48.dp)
                DropdownMenu(menu, { menu = false }, shape = RoundedCornerShape(16.dp)) {
                    DropdownMenuItem({ Text("ویرایش") }, { menu = false; onEdit() }, leadingIcon = { Icon(Icons.Rounded.Edit, null) })
                    DropdownMenuItem({ Text("حذف") }, { menu = false; onDelete() }, leadingIcon = { Icon(Icons.Rounded.Delete, null) })
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.student.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    color = if (absent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScorePill(totals.positive.signedFa(), PositiveGreen)
                    ScorePill(totals.negative.signedFa(), NegativeRose)
                }
                Spacer(Modifier.height(6.dp))
                LectureBadge(item.lecture, onClick = onLecture)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val c by animateColorAsState(netColor(totals.net), tween(400), label = "net")
                AnimatedCounter(totals.net, style = MaterialTheme.typography.headlineMedium, color = c, signed = true)
                Text("خالص", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (item.attendance != null && onAttendance != null) {
            Spacer(Modifier.height(10.dp))
            AttendanceToggle(item.attendance) { haptics.tick(); onAttendance(it) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ScoreButton("افزودن مثبت", Icons.Rounded.Add, listOf(PositiveGreen, PositiveGreenLight), Modifier.weight(1f), onPositive)
            ScoreButton("افزودن منفی", Icons.Rounded.Remove, listOf(NegativeRose, NegativeRoseLight), Modifier.weight(1f), onNegative)
        }
    }
}

@Composable
private fun ScorePill(text: String, color: Color) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = color,
        modifier = Modifier.clip(CircleShape).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 2.dp),
    )
}

@Composable
private fun ScoreButton(text: String, icon: ImageVector, colors: List<Color>, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.height(42.dp).clip(RoundedCornerShape(14.dp))
            .background(Brush.horizontalGradient(colors.map { it.copy(alpha = 0.16f) }))
            .bounceClick(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(Brush.linearGradient(colors)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.labelLarge, color = colors.first())
    }
}

/** انتخاب‌گر یک‌لمسی حضور: حاضر | تأخیر | غایب. */
@Composable
fun AttendanceToggle(status: AttendanceStatus, onSelect: (AttendanceStatus) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        AttendanceStatus.entries.forEach { s ->
            val look = s.look()
            val selected = s == status
            val bg by animateColorAsState(if (selected) look.color.copy(alpha = 0.18f) else Color.Transparent, label = "attBg")
            val fg by animateColorAsState(if (selected) look.color else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f), label = "attFg")
            Row(
                Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(12.dp)).background(bg)
                    .bounceClick(haptic = false) { if (!selected) onSelect(s) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                AnimatedContent(selected, transitionSpec = { (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut()) }, label = "attIcon") { sel ->
                    Icon(look.icon, null, tint = fg, modifier = Modifier.size(if (sel) 18.dp else 16.dp))
                }
                Spacer(Modifier.width(4.dp))
                Text(look.label, style = MaterialTheme.typography.labelMedium, color = fg)
            }
        }
    }
}
