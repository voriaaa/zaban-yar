package com.zabanyar.app.ui.timer

import androidx.compose.ui.graphics.Color
import com.zabanyar.app.timer.TimerKind
import com.zabanyar.app.timer.TimerState
import com.zabanyar.app.ui.theme.LateAmber
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.PositiveGreen

/** رنگ‌های حلقه‌ی هر تایمر؛ در دقیقه‌ی آخر کهربایی/قرمز و پس از پایان سبز. */
fun ringColors(t: TimerState): List<Color> = when {
    t.finished -> listOf(PositiveGreen, Color(0xFF34D399))
    t.lastMinute -> listOf(LateAmber, NegativeRose)
    t.kind == TimerKind.CLASS -> listOf(Color(0xFF6366F1), Color(0xFFA78BFA))
    else -> listOf(Color(0xFF06B6D4), Color(0xFF38BDF8))
}
