package com.zabanyar.app.ui.timer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * برگرداندن تابعی که پیش از اجرای [action]، در صورت نیاز مجوز نوتیفیکیشن (اندروید ۱۳+) را می‌گیرد.
 * عمل در هر صورت اجرا می‌شود؛ مجوز فقط برای نمایش نوتیفیکیشن تایمر لازم است.
 */
@Composable
fun rememberWithNotificationPermission(): (() -> Unit) -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    return remember(context) {
        { action ->
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) runCatching { launcher.launch(Manifest.permission.POST_NOTIFICATIONS) }
            action()
        }
    }
}
