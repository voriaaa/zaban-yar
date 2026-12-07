package com.zabanyar.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.zabanyar.app.ui.theme.Bronze
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.Silver
import com.zabanyar.app.util.fa
import kotlinx.coroutines.delay

/** یک نفر روی سکو. */
data class PodiumEntry(val name: String, val score: String, val rank: Int)

/**
 * سکوی نفرات اول تا سوم: ستون‌ها با فنر بالا می‌آیند (ابتدا سوم، بعد دوم، در آخر اول)
 * و تاج نفر اول می‌درخشد. چیدمان ۲-۱-۳ است.
 */
@Composable
fun Podium(entries: List<PodiumEntry>, modifier: Modifier = Modifier) {
    if (entries.isEmpty()) return
    val byPlace = entries.take(3)
    // ترتیب نمایش: دوم، اول، سوم (در هر جهت چیدمان، اول وسط است)
    val order = listOf(1, 0, 2).filter { it < byPlace.size }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.Bottom) {
            order.forEach { place ->
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    PodiumColumn(byPlace[place], place = place, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(e: PodiumEntry, place: Int, modifier: Modifier) {
    val heights = listOf(150.dp, 112.dp, 86.dp)
    val colors = listOf(listOf(GoldDeep, Gold), listOf(Color(0xFF94A3B8), Silver), listOf(Color(0xFFB45309), Bronze))
    val rise = remember { Animatable(0f) }
    val pop = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(250L + (2 - place) * 260L)
        rise.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessLow))
    }
    LaunchedEffect(Unit) {
        delay(600L + (2 - place) * 260L)
        pop.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow))
    }
    val shine = rememberInfiniteTransition(label = "crown")
    val glow by shine.animateFloat(0.6f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse), label = "glow")

    Column(modifier.padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; alpha = pop.value.coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (place == 0) {
                Icon(
                    Icons.Rounded.EmojiEvents, null, tint = Gold,
                    modifier = Modifier.size(30.dp).graphicsLayer { alpha = glow; scaleX = 0.9f + glow * 0.15f; scaleY = 0.9f + glow * 0.15f },
                )
            }
            Box(Modifier.border(3.dp, Brush.linearGradient(colors[place]), CircleShape).padding(3.dp)) {
                Avatar(e.name, if (place == 0) 62.dp else 52.dp)
            }
            Spacer(Modifier.height(6.dp))
            Text(e.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            Text(e.score, style = MaterialTheme.typography.labelLarge, color = colors[place][0])
            Spacer(Modifier.height(6.dp))
        }
        Box(
            Modifier.fillMaxWidth()
                .height(heights[place] * rise.value)
                .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                .background(Brush.verticalGradient(listOf(colors[place][1], colors[place][0].copy(alpha = 0.85f)))),
            contentAlignment = Alignment.TopCenter,
        ) {
            Text(
                e.rank.fa(), style = MaterialTheme.typography.displaySmall, color = Color.White,
                modifier = Modifier.padding(top = 8.dp).graphicsLayer { alpha = rise.value.coerceIn(0f, 1f) },
            )
        }
    }
}
