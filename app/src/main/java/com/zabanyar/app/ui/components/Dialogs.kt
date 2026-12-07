package com.zabanyar.app.ui.components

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.zabanyar.app.ui.theme.ClassPalette
import com.zabanyar.app.ui.theme.NegativeRose

/** دیالوگ تأیید (برای حذف و عملیات برگشت‌ناپذیر). */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
    icon: ImageVector? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = icon?.let { { Icon(it, null, tint = if (destructive) NegativeRose else MaterialTheme.colorScheme.primary) } },
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = { onConfirm(); onDismiss() }) {
                Text(confirmText, color = if (destructive) NegativeRose else MaterialTheme.colorScheme.primary)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
    )
}

/**
 * دیالوگ فرم عمومی با یک یا دو فیلد متنی و انتخاب‌گر رنگ اختیاری.
 * @param onSubmit (متن اول، متن دوم، اندیس رنگ)
 */
@Composable
fun FormDialog(
    title: String,
    label1: String,
    initial1: String = "",
    label2: String? = null,
    initial2: String = "",
    initialColor: Int? = null,
    confirmText: String = "ذخیره",
    onSubmit: (String, String, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var v1 by remember { mutableStateOf(initial1) }
    var v2 by remember { mutableStateOf(initial2) }
    var color by remember { mutableIntStateOf(initialColor ?: 0) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    v1, { v1 = it }, label = { Text(label1) }, singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                if (label2 != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        v2, { v2 = it }, label = { Text(label2) },
                        shape = RoundedCornerShape(16.dp), maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (initialColor != null) {
                    Spacer(Modifier.height(14.dp))
                    Text("رنگ کارت", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    ColorPicker(color) { color = it }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = v1.isNotBlank(), onClick = { onSubmit(v1.trim(), v2.trim(), color); onDismiss() }) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier.padding(8.dp),
    )
}

/** انتخاب‌گر رنگ کارت کلاس از پالت تم. */
@Composable
fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ClassPalette.forEachIndexed { i, (a, b) ->
            Box(
                Modifier.size(34.dp).clip(CircleShape)
                    .background(Brush.linearGradient(listOf(a, b)))
                    .then(if (i == selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), CircleShape) else Modifier)
                    .bounceClick { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) { if (i == selected) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
        }
    }
}
