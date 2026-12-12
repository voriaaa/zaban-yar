package com.zabanyar.app.ui.timer

import com.zabanyar.app.ui.components.rememberSlowPhase
import com.zabanyar.app.ui.components.pingPong
import com.zabanyar.app.ui.components.lerpF
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreTime
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.timer.TimerKind
import com.zabanyar.app.timer.TimerState
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.ProgressRing
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.formatDuration
import com.zabanyar.app.util.toLatinDigits

/** زمان‌های آماده‌ی تایمر تسک (دقیقه). */
private val TaskPresets = listOf(1, 3, 5, 10)

@Composable
fun TimerScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> TimerViewModel(c.timers, c.settings) }
    val s by vm.state.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val withPermission = rememberWithNotificationPermission()
    val haptics = rememberHaptics()
    var editClass by remember { mutableStateOf(false) }
    var customTask by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 16.dp)) {
                HeaderBar("تایمرها", subtitle = "با قفل گوشی هم ادامه می‌دهند", onBack = onBack)
            }
        }
        Spacer(Modifier.height(16.dp))
        TimerCard(
            t = s.classTimer,
            title = "تایمر کل کلاس",
            subtitle = "مدت: ${formatDuration(s.classTimer.totalMs / 1000)}",
            ringSize = 230.dp,
            onToggle = { haptics.confirm(); withPermission { vm.toggle(TimerKind.CLASS) } },
            onReset = { haptics.click(); vm.reset(TimerKind.CLASS) },
            onAdd = { haptics.click(); vm.addMinute(TimerKind.CLASS) },
            extraIcon = Icons.Rounded.Edit, extraLabel = "تنظیم مدت", onExtra = { editClass = true },
        )
        Spacer(Modifier.height(16.dp))
        TimerCard(
            t = s.taskTimer,
            title = "تایمر تسک",
            subtitle = "مدت: ${formatDuration(s.taskTimer.totalMs / 1000)}",
            ringSize = 200.dp,
            onToggle = { haptics.confirm(); withPermission { vm.toggle(TimerKind.TASK) } },
            onReset = { haptics.click(); vm.reset(TimerKind.TASK) },
            onAdd = { haptics.click(); vm.addMinute(TimerKind.TASK) },
            extraIcon = Icons.Rounded.Tune, extraLabel = "زمان دلخواه", onExtra = { customTask = true },
        ) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TaskPresets.forEach { m ->
                    val selected = s.taskTimer.totalMs == m * 60_000L
                    Box(
                        Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selected) Brush.horizontalGradient(listOf(Color(0xFF06B6D4), Color(0xFF38BDF8)))
                                else Brush.horizontalGradient(listOf(Color(0x2206B6D4), Color(0x2238BDF8)))
                            )
                            .bounceClick { withPermission { vm.preset(m) } },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${m.fa()} دقیقه", style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else Color(0xFF0891B2))
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "در دقیقه‌ی آخر هشدار داده می‌شود و در پایان، صدا و لرزش پخش می‌شود (قابل تنظیم در تنظیمات).",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.navigationBarsPadding())
    }

    if (editClass) DurationDialog(
        title = "مدت کلاس", firstLabel = "ساعت", secondLabel = "دقیقه",
        initialFirst = settings.classDurationMinutes / 60, initialSecond = settings.classDurationMinutes % 60,
        onDismiss = { editClass = false },
    ) { h, m -> (h * 60 + m).takeIf { it > 0 }?.let(vm::setClassDuration) }
    if (customTask) DurationDialog(
        title = "زمان دلخواه تسک", firstLabel = "دقیقه", secondLabel = "ثانیه",
        initialFirst = settings.customTaskSeconds / 60, initialSecond = settings.customTaskSeconds % 60,
        onDismiss = { customTask = false },
    ) { m, sec -> (m * 60 + sec).takeIf { it > 0 }?.let { withPermission { vm.setCustomTask(it) } } }
}

@Composable
private fun TimerCard(
    t: TimerState,
    title: String,
    subtitle: String,
    ringSize: Dp,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onAdd: () -> Unit,
    extraIcon: ImageVector,
    extraLabel: String,
    onExtra: () -> Unit,
    footer: @Composable () -> Unit = {},
) {
    val urgent = (t.lastMinute && t.running) || t.finished
    // پالس فقط در دقیقه‌ی آخر/پایان فعال است
    val pulse = if (urgent) rememberSlowPhase(1200, fps = 20) else null
    val colors = ringColors(t)
    GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    .bounceClick(onClick = onExtra).padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(extraIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(extraLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressRing(
                t.fraction, size = ringSize, stroke = 14.dp, colors = colors,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f), running = t.running,
                modifier = Modifier.graphicsLayer { pulse?.let { val s = lerpF(1f, 1.04f, pingPong(it.value)); scaleX = s; scaleY = s } },
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(t.finished, transitionSpec = { (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut()) }, label = "done") { done ->
                        Text(
                            if (done) "تمام شد!" else formatDuration(t.remainingSeconds),
                            style = if (ringSize > 210.dp) MaterialTheme.typography.displaySmall else MaterialTheme.typography.headlineLarge,
                            color = if (urgent) colors.last() else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Text(
                        when { t.finished -> "برای شروع دوباره لمس کنید"; t.running && t.lastMinute -> "دقیقه‌ی آخر!"; t.running -> "در حال اجرا"; t.isPaused -> "متوقف"; else -> "آماده" },
                        style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            RoundAction(Icons.Rounded.Replay, "ریست", MaterialTheme.colorScheme.onSurfaceVariant, 52.dp, onReset)
            Box(
                Modifier.size(76.dp).clip(CircleShape).background(Brush.linearGradient(colors)).bounceClick(haptic = false, onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(t.running, transitionSpec = { (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut()) }, label = "play") { running ->
                    Icon(
                        if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        when { running -> "توقف"; t.isPaused -> "ادامه"; else -> "شروع" },
                        tint = Color.White, modifier = Modifier.size(40.dp),
                    )
                }
            }
            RoundAction(Icons.Rounded.MoreTime, "\u2066+۱\u2069 دقیقه", MaterialTheme.colorScheme.onSurfaceVariant, 52.dp, onAdd)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            Text("ریست", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(when { t.running -> "توقف"; t.isPaused -> "ادامه"; else -> "شروع" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("\u2066+۱\u2069 دقیقه", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        footer()
    }
}

@Composable
private fun RoundAction(icon: ImageVector, description: String, tint: Color, size: Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)).bounceClick(haptic = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = tint) }
}

/** دیالوگ انتخاب مدت با دو فیلد عددی (ارقام فارسی هم پذیرفته می‌شوند). */
@Composable
private fun DurationDialog(
    title: String, firstLabel: String, secondLabel: String,
    initialFirst: Int, initialSecond: Int,
    onDismiss: () -> Unit, onConfirm: (Int, Int) -> Unit,
) {
    var a by remember { mutableStateOf(initialFirst.toString()) }
    var b by remember { mutableStateOf(initialSecond.toString()) }
    fun parse(v: String) = v.toLatinDigits().filter(Char::isDigit).take(3).toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(a, { a = it }, label = { Text(firstLabel) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                OutlinedTextField(b, { b = it }, label = { Text(secondLabel) }, singleLine = true, shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
            }
        },
        confirmButton = { TextButton(onClick = { onConfirm(parse(a), parse(b).coerceIn(0, 59)); onDismiss() }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
    )
}
