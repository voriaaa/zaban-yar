package com.zabanyar.app.ui.classroom

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zabanyar.app.data.db.StudentEntity
import com.zabanyar.app.ui.components.AnimatedCounter
import com.zabanyar.app.ui.components.Avatar
import com.zabanyar.app.ui.components.GradientButton
import com.zabanyar.app.ui.components.Haptics
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.theme.NegativeRose
import com.zabanyar.app.ui.theme.NegativeRoseLight
import com.zabanyar.app.ui.theme.PositiveGreen
import com.zabanyar.app.ui.theme.PositiveGreenLight
import com.zabanyar.app.util.fa
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** مقادیر دکمه‌های سریع امتیاز. */
val QuickScores = listOf(5, 10, 20, 30, 40, 50)

/**
 * برگه‌ی امتیازدهی: دکمه‌های سریع (ثبت فوری) و مقدار دلخواه با فلش‌های ±۱.
 * @param onSubmit مقدار علامت‌دار (منفی برای امتیاز منفی)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScoreSheet(
    student: StudentEntity,
    initialPositive: Boolean,
    onSubmit: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var positive by remember { mutableStateOf(initialPositive) }
    var custom by remember { mutableIntStateOf(1) }
    val haptics = rememberHaptics()
    val colors = if (positive) listOf(PositiveGreen, PositiveGreenLight) else listOf(NegativeRose, NegativeRoseLight)
    val accent by animateColorAsState(colors.first(), label = "accent")

    fun submit(v: Int) {
        if (positive) haptics.confirm() else haptics.reject()
        onSubmit(if (positive) v else -v)
        scope.launch { sheet.hide() }.invokeOnCompletion { onDismiss() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(student.name, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(student.name, style = MaterialTheme.typography.titleMedium)
                    Text(if (positive) "ثبت امتیاز مثبت" else "ثبت امتیاز منفی", style = MaterialTheme.typography.bodySmall, color = accent)
                }
            }
            Spacer(Modifier.height(16.dp))
            SignToggle(positive) { if (it != positive) { haptics.tick(); positive = it } }
            Spacer(Modifier.height(18.dp))
            Text("ثبت سریع", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            // شبکه‌ی ۳×۲ دکمه‌های سریع
            QuickScores.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { v ->
                        Box(
                            Modifier.weight(1f).height(58.dp).clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(colors.map { it.copy(alpha = 0.14f) }))
                                .bounceClick(haptic = false) { submit(v) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text((if (positive) "+" else "−") + v.fa(), style = MaterialTheme.typography.titleLarge, color = accent)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("مقدار دلخواه", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RepeatButton(Icons.Rounded.KeyboardArrowUp, "یکی بیشتر", accent, haptics) { custom = (custom + 1).coerceAtMost(999) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    AnimatedCounter(custom, style = MaterialTheme.typography.displaySmall, color = accent)
                }
                RepeatButton(Icons.Rounded.KeyboardArrowDown, "یکی کمتر", accent, haptics) { custom = (custom - 1).coerceAtLeast(1) }
            }
            Spacer(Modifier.height(16.dp))
            GradientButton(
                "ثبت ${if (positive) "+" else "−"}${custom.fa()}",
                colors = colors, modifier = Modifier.fillMaxWidth(),
            ) { submit(custom) }
            Spacer(Modifier.height(4.dp))
            Text(
                "با لمس دکمه‌های سریع، امتیاز فوراً ثبت می‌شود. نگه‌داشتن فلش‌ها مقدار را پیوسته تغییر می‌دهد.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

/** کلید دوحالته‌ی مثبت/منفی با نشانگر لغزان. */
@Composable
private fun SignToggle(positive: Boolean, onChange: (Boolean) -> Unit) {
    BoxWithConstraints(
        Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(4.dp)
    ) {
        val half = maxWidth / 2
        val x by animateDpAsState(if (positive) 0.dp else half, label = "toggle")
        val colors = if (positive) listOf(PositiveGreen, PositiveGreenLight) else listOf(NegativeRose, NegativeRoseLight)
        Box(Modifier.offset(x = x).width(half).height(40.dp).clip(RoundedCornerShape(12.dp)).background(Brush.horizontalGradient(colors)))
        Row(Modifier.fillMaxWidth()) {
            listOf(true to "مثبت", false to "منفی").forEach { (value, label) ->
                Box(
                    Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(12.dp)).pointerInput(value) { detectTapGestures { onChange(value) } },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = MaterialTheme.typography.titleSmall, color = if (value == positive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** دکمه‌ی فلش که با نگه‌داشتن، عمل را با شتاب تکرار می‌کند. */
@Composable
private fun RepeatButton(icon: ImageVector, description: String, color: Color, haptics: Haptics, onStep: () -> Unit) {
    val step by rememberUpdatedState(onStep)
    val scope = rememberCoroutineScope()
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(color.copy(alpha = 0.15f))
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
    ) { Icon(icon, description, tint = color, modifier = Modifier.size(32.dp)) }
}
