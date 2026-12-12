package com.zabanyar.app.ui.timer

import com.zabanyar.app.ui.components.rememberSlowPhase
import com.zabanyar.app.ui.components.pingPong
import com.zabanyar.app.ui.components.lerpF
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.timer.TimerKind
import com.zabanyar.app.timer.TimerState
import com.zabanyar.app.ui.components.ProgressRing
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Navy800
import com.zabanyar.app.ui.theme.Navy900
import com.zabanyar.app.util.formatDuration

/**
 * نوار تایمر شناور صفحه‌ی کلاس: هر دو تایمر با حلقه‌ی پیشرفت متحرک و دکمه‌ی شروع/توقف.
 * لمس بدنه، صفحه‌ی کامل تایمرها را باز می‌کند.
 */
@Composable
fun FloatingTimerBar(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val vm = appViewModel { c, _ -> TimerViewModel(c.timers, c.settings) }
    val s by vm.state.collectAsStateWithLifecycle()
    val withPermission = rememberWithNotificationPermission()
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier.fillMaxWidth()
            .shadow(16.dp, shape, ambientColor = Navy900, spotColor = Color(0xFF7C3AED))
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(Navy900.copy(alpha = 0.96f), Navy800.copy(alpha = 0.96f))))
            .border(1.dp, Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.25f), Color.White.copy(alpha = 0.05f))), shape)
            .bounceClick(scaleDown = 0.98f, onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MiniTimer(s.classTimer, "کلاس", Modifier.weight(1f)) { withPermission { vm.toggle(TimerKind.CLASS) } }
        Box(Modifier.width(1.dp).height(36.dp).background(Color.White.copy(alpha = 0.15f)))
        MiniTimer(s.taskTimer, "تسک", Modifier.weight(1f)) {
            withPermission { if (s.taskTimer.finished) vm.reset(TimerKind.TASK) else vm.toggle(TimerKind.TASK) }
        }
    }
}

@Composable
private fun MiniTimer(t: TimerState, label: String, modifier: Modifier, onToggle: () -> Unit) {
    val urgent = t.lastMinute && t.running || t.finished
    // پالس فقط در دقیقه‌ی آخر/پایان فعال است
    val pulse = if (urgent) rememberSlowPhase(1000, fps = 20) else null
    Row(modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        ProgressRing(
            t.fraction, size = 42.dp, stroke = 4.dp, colors = ringColors(t),
            trackColor = Color.White.copy(alpha = 0.12f), running = t.running,
            modifier = Modifier.graphicsLayer { pulse?.let { val s = lerpF(1f, 1.08f, pingPong(it.value)); scaleX = s; scaleY = s } },
        ) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).bounceClick(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    when { t.finished -> Icons.Rounded.Replay; t.running -> Icons.Rounded.Pause; else -> Icons.Rounded.PlayArrow },
                    if (t.running) "توقف $label" else "شروع $label", tint = Color.White, modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
            Text(
                if (t.finished) "تمام شد!" else formatDuration(t.remainingSeconds),
                style = MaterialTheme.typography.titleMedium,
                color = if (urgent) ringColors(t).last() else Color.White,
            )
        }
    }
}
