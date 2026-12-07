package com.zabanyar.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import com.zabanyar.app.util.fa
import com.zabanyar.app.util.signedFa

/**
 * شمارنده‌ی متحرک: هر رقم جداگانه با حرکت عمودی عوض می‌شود
 * (افزایش ← از پایین بالا می‌آید، کاهش ← از بالا پایین می‌آید).
 */
@Composable
fun AnimatedCounter(
    value: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    signed: Boolean = false,
) {
    var previous by remember { mutableIntStateOf(value) }
    val increasing = value >= previous
    SideEffect { previous = value }
    val text = if (signed || value < 0) value.signedFa(isolate = false) else value.fa()
    // ارقام از چپ به راست چیده می‌شوند (حتی در RTL) تا ترتیب عدد درست بماند
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier) {
            // کلید هر رقم بر اساس جایگاه از سمت راست، تا با تغییر طول عدد درست انیمیت شود
            text.forEachIndexed { i, ch ->
                key(text.length - i) { AnimatedContent(
                    targetState = ch,
                    transitionSpec = {
                        val dir = if (increasing) 1 else -1
                        (slideInVertically(spring(stiffness = 500f)) { h -> h * dir } + fadeIn(tween(160)))
                            .togetherWith(slideOutVertically(tween(180)) { h -> -h * dir } + fadeOut(tween(120)))
                    },
                    label = "digit${text.length - i}",
                ) { c -> Text(c.toString(), style = style, color = color) } }
            }
        }
    }
}
