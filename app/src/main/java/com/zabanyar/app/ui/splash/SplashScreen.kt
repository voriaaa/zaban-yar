package com.zabanyar.app.ui.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.components.AppLogo
import com.zabanyar.app.ui.components.animatedHeaderGradient
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** اسپلش انیمیشنی: ظاهر شدن فنری لوگو، سپس عنوان و زیرعنوان. */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val logo = remember { Animatable(0f) }
    val title = remember { Animatable(0f) }
    val sub = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logo.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 220f)) }
        delay(280); launch { title.animateTo(1f, tween(600)) }
        delay(260); launch { sub.animateTo(1f, tween(600)) }
        delay(1250)
        onFinished()
    }
    Box(Modifier.fillMaxSize().animatedHeaderGradient(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppLogo(
                120.dp,
                Modifier.graphicsLayer {
                    val s = 0.5f + 0.5f * logo.value
                    scaleX = s; scaleY = s; alpha = logo.value.coerceIn(0f, 1f)
                },
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "زبان‌یار",
                style = MaterialTheme.typography.displayMedium,
                color = Color.White,
                modifier = Modifier.graphicsLayer { alpha = title.value; translationY = (1 - title.value) * 40f },
            )
            Text(
                "همراه هوشمند کلاس زبان",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.graphicsLayer { alpha = sub.value; translationY = (1 - sub.value) * 30f },
            )
        }
        Text(
            "تقدیم به استاد حمیدرضا بخشعلی",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 28.dp)
                .graphicsLayer { alpha = sub.value },
        )
    }
}
