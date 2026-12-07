package com.zabanyar.app.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.theme.LocalHapticsEnabled
import kotlinx.coroutines.delay

/** بازخورد لمسی با احترام به تنظیمات کاربر. */
class Haptics(private val view: View, private val enabled: Boolean) {
    private fun perform(c: Int) { if (enabled) view.performHapticFeedback(c) }
    fun tick() = perform(HapticFeedbackConstants.CLOCK_TICK)
    fun click() = perform(HapticFeedbackConstants.VIRTUAL_KEY)
    fun confirm() = perform(if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS)
    fun reject() = perform(if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS)
    fun heavy() = perform(HapticFeedbackConstants.LONG_PRESS)
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { Haptics(view, enabled) }
}

/**
 * کلیک فنری: هنگام فشار کمی کوچک می‌شود، ripple دارد و بازخورد لمسی می‌دهد.
 */
fun Modifier.bounceClick(
    enabled: Boolean = true,
    scaleDown: Float = 0.95f,
    haptic: Boolean = true,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) scaleDown else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "bounce",
    )
    val haptics = rememberHaptics()
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, ripple(), enabled = enabled) {
            if (haptic) haptics.click()
            onClick()
        }
}

/** لرزش افقی ملایم هر بار که [trigger] تغییر کند (برای امتیاز منفی). */
fun Modifier.shake(trigger: Int): Modifier = composed {
    val offset = remember { Animatable(0f) }
    val density = LocalDensity.current
    LaunchedEffect(trigger) {
        if (trigger == 0) return@LaunchedEffect
        offset.animateTo(0f, keyframes {
            durationMillis = 420
            -10f at 50; 9f at 110; -7f at 170; 5f at 230; -3f at 290; 1.5f at 350
        })
    }
    this.graphicsLayer { translationX = with(density) { offset.value.dp.toPx() } }
}

/** وضعیت ورود پله‌ای که می‌داند کدام آیتم‌ها قبلاً نمایش داده شده‌اند. */
class StaggerState {
    internal val seen = mutableStateMapOf<Any, Boolean>()
}

@Composable
fun rememberStaggerState() = remember { StaggerState() }

/**
 * ورود پله‌ای آیتم‌های لیست: محو و بالا آمدن با تأخیر بر اساس [index].
 * هر کلید فقط یک بار انیمیت می‌شود تا هنگام اسکرول آزاردهنده نباشد.
 */
fun Modifier.staggered(state: StaggerState, key: Any, index: Int): Modifier = composed {
    val already = state.seen[key] == true
    val progress = remember(key) { Animatable(if (already) 1f else 0f) }
    LaunchedEffect(key) {
        if (!already) {
            delay((index.coerceAtMost(10) * 55L))
            progress.animateTo(1f, tween(420))
            state.seen[key] = true
        }
    }
    val density = LocalDensity.current
    this.graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * with(density) { 24.dp.toPx() }
        val s = 0.96f + 0.04f * progress.value
        scaleX = s; scaleY = s
    }
}
