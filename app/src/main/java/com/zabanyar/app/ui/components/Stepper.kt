package com.zabanyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zabanyar.app.util.fa
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** دکمه‌ی دایره‌ای که با نگه‌داشتن، عمل را با شتاب تکرار می‌کند. */
@Composable
fun RepeatIconButton(
    icon: ImageVector,
    description: String,
    color: Color,
    haptics: Haptics,
    size: Dp = 56.dp,
    iconSize: Dp = 32.dp,
    onStep: () -> Unit,
) {
    val step by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        Modifier.size(size).clip(CircleShape).background(color.copy(alpha = 0.15f))
            .pointerInput(Unit) {
                detectTapGestures(onPress = {
                    haptics.tick(); step()
                    val job = scope.launch {
                        delay(420)
                        var d = 120L
                        while (true) { step(); haptics.tick(); delay(d); d = (d * 0.88).toLong().coerceAtLeast(35) }
                    }
                    tryAwaitRelease()
                    job.cancel()
                })
            },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = color, modifier = Modifier.size(iconSize)) }
}

/**
 * شمارنده‌ی [+] مقدار [−] با تکرار هنگام نگه‌داشتن.
 * @param wrap اگر true باشد، با عبور از انتهای بازه به ابتدای آن برمی‌گردد (مثل ساعت).
 */
@Composable
fun NumberStepper(
    value: Int,
    onChange: (Int) -> Unit,
    range: IntRange,
    modifier: Modifier = Modifier,
    step: Int = 1,
    wrap: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary,
    style: TextStyle = MaterialTheme.typography.headlineSmall,
    buttonSize: Dp = 40.dp,
    valueWidth: Dp = 64.dp,
    format: (Int) -> String = { it.fa() },
) {
    val haptics = rememberHaptics()
    val current by rememberUpdatedState(value)
    fun move(delta: Int) {
        var v = current + delta
        if (wrap) {
            val span = range.last - range.first + step
            v = range.first + Math.floorMod(v - range.first, span)
        } else v = v.coerceIn(range)
        if (v != current) onChange(v)
    }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        RepeatIconButton(Icons.Rounded.Add, "بیشتر", color, haptics, buttonSize, buttonSize * 0.55f) { move(step) }
        Text(
            format(value), style = style, color = color, textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = valueWidth),
        )
        RepeatIconButton(Icons.Rounded.Remove, "کمتر", color, haptics, buttonSize, buttonSize * 0.55f) { move(-step) }
    }
}
