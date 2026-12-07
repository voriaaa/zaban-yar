package com.zabanyar.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zabanyar.app.R
import com.zabanyar.app.ui.theme.Navy900
import com.zabanyar.app.ui.theme.Violet500
import com.zabanyar.app.ui.theme.Violet600

/** لوگوی زبان‌یار: کاشی گرادیانی با هاله‌ی تپنده. */
@Composable
fun AppLogo(size: Dp, modifier: Modifier = Modifier, glow: Boolean = true) {
    val pulse = if (glow) rememberInfiniteTransition(label = "logo")
        .animateFloat(0.85f, 1.15f, infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Reverse), label = "pulse") else null
    val shape = RoundedCornerShape(size * 0.3f)
    Box(modifier.size(size * 1.5f), contentAlignment = Alignment.Center) {
        if (pulse != null) {
            Box(Modifier.fillMaxSize().drawBehind {
                val r = this.size.minDimension / 2 * pulse.value
                drawCircle(Brush.radialGradient(listOf(Violet500.copy(alpha = 0.55f), Color.Transparent), center, r), r)
            })
        }
        Box(
            Modifier.size(size)
                .shadow(18.dp, shape, ambientColor = Violet600, spotColor = Violet600)
                .clip(shape)
                .background(Brush.linearGradient(listOf(Navy900, Color(0xFF3B2A9B), Violet500))),
            contentAlignment = Alignment.Center,
        ) {
            // فورگراند آیکون در viewport ۱۰۸ طراحی شده؛ کمی بزرگ‌تر نمایش می‌دهیم تا حباب کادر را پر کند
            Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.requiredSize(size * 1.45f))
        }
    }
}
