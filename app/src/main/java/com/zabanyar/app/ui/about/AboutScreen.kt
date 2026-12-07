package com.zabanyar.app.ui.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zabanyar.app.ui.components.AppLogo
import com.zabanyar.app.ui.components.ConfettiOverlay
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.animatedHeaderGradient
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.Vazirmatn
import com.zabanyar.app.util.toFaDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.sin

/** سطرهای تقدیم‌نامه؛ سطر «نام» با درخشش طلایی نمایش داده می‌شود. */
private data class DedicationLine(val text: String, val kind: Kind) { enum class Kind { NORMAL, NAME, SIGNATURE } }

private val Dedication = listOf(
    DedicationLine("تقدیم به استاد عزیزم،", DedicationLine.Kind.NORMAL),
    DedicationLine("حمیدرضا بخشعلی", DedicationLine.Kind.NAME),
    DedicationLine("به پاس دانش، صبوری و انرژی‌ای", DedicationLine.Kind.NORMAL),
    DedicationLine("که به هر جلسه‌ی کلاس می‌بخشید.", DedicationLine.Kind.NORMAL),
    DedicationLine("یادگاری کوچک از شاگردتان،", DedicationLine.Kind.NORMAL),
    DedicationLine("وریا", DedicationLine.Kind.SIGNATURE),
)

/**
 * صفحه‌ی «درباره‌ی اپ»: تقدیم‌نامه با ظاهر شدن تدریجی سطرها، درخشش طلایی روی نام استاد،
 * ستاره‌های چشمک‌زن و قلبی که با لمس، کنفتی می‌پاشد.
 */
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val haptics = rememberHaptics()
    var confetti by remember { mutableIntStateOf(0) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }

    // ظاهر شدن تدریجی: لوگو، کارت و سپس سطر به سطر
    val logo = remember { Animatable(0f) }
    val card = remember { Animatable(0f) }
    val lines = remember { Dedication.map { Animatable(0f) } }
    LaunchedEffect(Unit) {
        logo.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        card.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
        lines.forEach { a ->
            delay(140)
            launch { a.animateTo(1f, tween(900, easing = FastOutSlowInEasing)) }
            delay(380)
        }
        delay(300)
        confetti++
    }

    Box(Modifier.fillMaxSize().animatedHeaderGradient()) {
        Sparkles(Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            HeaderBar("درباره‌ی زبان‌یار", onBack = onBack)
            Spacer(Modifier.height(8.dp))
            AppLogo(96.dp, Modifier.graphicsLayer { alpha = logo.value; val s = 0.7f + 0.3f * logo.value; scaleX = s; scaleY = s })
            Text("زبان‌یار", style = MaterialTheme.typography.displaySmall, color = Color.White, modifier = Modifier.graphicsLayer { alpha = logo.value })
            Text(
                "همراه هوشمند کلاس زبان · نسخه‌ی ${version.toFaDigits()}",
                style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.75f),
                modifier = Modifier.graphicsLayer { alpha = logo.value },
            )
            Spacer(Modifier.height(28.dp))

            // کارت شیشه‌ای تقدیم‌نامه
            val shape = RoundedCornerShape(32.dp)
            Column(
                Modifier.padding(horizontal = 20.dp).fillMaxWidth()
                    .graphicsLayer { alpha = card.value; translationY = (1 - card.value) * 60f }
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))))
                    .border(1.dp, Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.05f), Gold.copy(alpha = 0.4f))), shape)
                    .padding(horizontal = 22.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("❝", style = TextStyle(fontSize = 44.sp, color = Gold.copy(alpha = 0.8f)))
                Dedication.forEachIndexed { i, line ->
                    val p = lines[i].value
                    val mod = Modifier.graphicsLayer {
                        alpha = p
                        translationY = (1 - p) * 28f
                        val s = 0.94f + 0.06f * p
                        scaleX = s; scaleY = s
                    }
                    when (line.kind) {
                        DedicationLine.Kind.NAME -> ShimmerText(
                            line.text, mod.padding(vertical = 10.dp),
                            TextStyle(fontFamily = Vazirmatn, fontSize = 34.sp, lineHeight = 50.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Black, textAlign = TextAlign.Center),
                        )
                        DedicationLine.Kind.SIGNATURE -> Column(mod.padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            ShimmerText(
                                line.text, Modifier,
                                TextStyle(fontFamily = Vazirmatn, fontSize = 30.sp, lineHeight = 44.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
                            )
                            // خط امضا که از راست به چپ کشیده می‌شود
                            Box(
                                Modifier.width(120.dp * p).height(2.dp).clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(Color.Transparent, Gold, Color.Transparent)))
                            )
                        }
                        DedicationLine.Kind.NORMAL -> Text(
                            line.text, mod.padding(vertical = 2.dp),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium, lineHeight = 36.sp),
                            color = Color.White.copy(alpha = 0.92f), textAlign = TextAlign.Center,
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
            HeartButton(alpha = lines.last().value) { haptics.confirm(); confetti++ }
            Spacer(Modifier.height(10.dp))
            Text(
                "ساخته‌شده با عشق برای کلاس‌های زبان انگلیسی",
                style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.graphicsLayer { alpha = lines.last().value },
            )
            Spacer(Modifier.height(32.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
        ConfettiOverlay(confetti, Modifier.fillMaxSize(), count = 120)
    }
}

/** متن با گرادیان طلایی و نوار نوری که پیوسته از رویش عبور می‌کند. */
@Composable
private fun ShimmerText(text: String, modifier: Modifier, style: TextStyle) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "x")
    Text(
        text,
        modifier = modifier.drawWithContent { drawContent() },
        style = style.copy(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF59E0B), Gold, Color.White, Gold, Color(0xFFF59E0B)),
                start = Offset(x * 600f - 300f, 0f),
                end = Offset(x * 600f + 300f, 120f),
            ),
        ),
    )
}

@Composable
private fun HeartButton(alpha: Float, onClick: () -> Unit) {
    val t = rememberInfiniteTransition(label = "heart")
    val beat by t.animateFloat(1f, 1.14f, infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "beat")
    Box(
        Modifier.graphicsLayer { this.alpha = alpha; scaleX = beat; scaleY = beat }
            .size(64.dp).clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFFFB7185), Color(0xFFE11D48))))
            .bounceClick(haptic = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Rounded.Favorite, "قلب", tint = Color.White, modifier = Modifier.size(32.dp)) }
}

/** ستاره‌های ریز چشمک‌زن در پس‌زمینه. */
@Composable
private fun Sparkles(modifier: Modifier) {
    val stars = remember {
        val r = kotlin.random.Random(7)
        List(40) { Triple(r.nextFloat(), r.nextFloat(), r.nextFloat() * 6.28f) }
    }
    val t = rememberInfiniteTransition(label = "stars")
    val phase by t.animateFloat(0f, 6.28f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "phase")
    Canvas(modifier) {
        stars.forEachIndexed { i, (sx, sy, off) ->
            val a = (0.25f + 0.75f * ((sin(phase + off) + 1) / 2))
            val r = if (i % 5 == 0) 2.6f else 1.5f
            drawCircle(Color.White.copy(alpha = a * 0.7f), r * density / 2f, Offset(sx * size.width, sy * size.height))
        }
    }
}
