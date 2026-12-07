package com.zabanyar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.theme.LocalIsDark
import com.zabanyar.app.ui.theme.Violet600

/** رنگ‌های سطح شیشه‌ای بر اساس تم. */
@Composable
fun glassFill(strong: Boolean = false): Brush {
    val dark = LocalIsDark.current
    return if (dark) Brush.linearGradient(
        listOf(Color.White.copy(alpha = if (strong) 0.12f else 0.08f), Color.White.copy(alpha = if (strong) 0.06f else 0.03f))
    ) else Brush.linearGradient(
        listOf(Color.White.copy(alpha = 0.92f), Color.White.copy(alpha = 0.78f))
    )
}

@Composable
fun glassBorder(): BorderStroke {
    val dark = LocalIsDark.current
    return BorderStroke(
        1.dp,
        Brush.linearGradient(
            if (dark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.04f))
            else listOf(Color.White, Violet600.copy(alpha = 0.10f))
        ),
    )
}

/**
 * کارت شیشه‌ای (Glassmorphism): پرشدگی نیمه‌شفاف، حاشیه‌ی نوری و سایه‌ی نرم.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    corner: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    elevation: Dp = 10.dp,
    strong: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val dark = LocalIsDark.current
    Column(
        modifier
            .then(
                if (!dark && elevation > 0.dp) Modifier.shadow(
                    elevation, shape, clip = false,
                    ambientColor = Violet600.copy(alpha = 0.18f), spotColor = Violet600.copy(alpha = 0.22f),
                ) else Modifier
            )
            .clip(shape)
            .background(glassFill(strong))
            .border(glassBorder(), shape)
            .padding(contentPadding),
        content = content,
    )
}
