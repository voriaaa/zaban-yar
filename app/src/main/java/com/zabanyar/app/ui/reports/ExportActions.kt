package com.zabanyar.app.ui.reports

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.TableView
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.zabanyar.app.appContainer
import com.zabanyar.app.export.ExportFormat
import com.zabanyar.app.export.ShareHelper
import com.zabanyar.app.ui.components.bounceClick
import kotlinx.coroutines.launch

/** دکمه‌های خروجی Excel و PDF در هدر گزارش؛ فایل ساخته و از طریق Share ارسال می‌شود. */
@Composable
fun ExportActions(sessionId: Long? = null, termId: Long? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf<ExportFormat?>(null) }

    fun export(format: ExportFormat) {
        if (busy != null) return
        busy = format
        scope.launch {
            runCatching {
                val exporter = context.appContainer.exporter
                val file = when {
                    sessionId != null -> exporter.exportSession(sessionId, format)
                    termId != null -> exporter.exportTerm(termId, format)
                    else -> error("no report")
                }
                ShareHelper.share(context, file, format.mime, file.nameWithoutExtension)
            }.onFailure { Toast.makeText(context, "ساخت فایل ناموفق بود: ${it.message}", Toast.LENGTH_LONG).show() }
            busy = null
        }
    }

    ExportButton(Icons.Rounded.TableView, "خروجی Excel", busy == ExportFormat.XLSX) { export(ExportFormat.XLSX) }
    ExportButton(Icons.Rounded.PictureAsPdf, "خروجی PDF", busy == ExportFormat.PDF) { export(ExportFormat.PDF) }
}

@Composable
private fun ExportButton(icon: ImageVector, description: String, loading: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 3.dp).size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(loading, label = "export") { l ->
            if (l) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
            else Icon(icon, description, tint = Color.White, modifier = Modifier.size(22.dp))
        }
    }
}
