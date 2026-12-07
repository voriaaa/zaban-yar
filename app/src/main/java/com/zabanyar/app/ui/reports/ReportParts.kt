package com.zabanyar.app.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.theme.Bronze
import com.zabanyar.app.ui.theme.Gold
import com.zabanyar.app.ui.theme.GoldDeep
import com.zabanyar.app.ui.theme.Silver
import com.zabanyar.app.util.fa

/** کاشی آمار در گزارش‌ها. */
@Composable
fun StatTile(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, corner = 20.dp, contentPadding = 12.dp, elevation = 6.dp) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

/** کارت برجسته (نفر اول، بیشترین پیشرفت، ...). */
@Composable
fun HighlightCard(title: String, name: String, detail: String, icon: ImageVector, colors: List<Color>, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(colors)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Text(name, style = MaterialTheme.typography.titleLarge, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
        }
    }
}

/** نشان رتبه با رنگ مدال برای سه نفر اول. */
@Composable
fun RankBadge(rank: Int) {
    val colors = when (rank) {
        1 -> listOf(GoldDeep, Gold)
        2 -> listOf(Color(0xFF94A3B8), Silver)
        3 -> listOf(Color(0xFFB45309), Bronze)
        else -> null
    }
    Box(
        Modifier.size(30.dp).clip(CircleShape)
            .background(colors?.let { Brush.linearGradient(it) } ?: Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))),
        contentAlignment = Alignment.Center,
    ) {
        Text(rank.fa(), style = MaterialTheme.typography.labelLarge, color = if (colors != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** ردیف سه‌تایی کاشی‌ها. */
@Composable
fun TileRow(content: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), content = content)
}
