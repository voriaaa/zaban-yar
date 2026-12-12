package com.zabanyar.app.ui.settings

import androidx.compose.material.icons.rounded.BatterySaver
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.appContainer
import com.zabanyar.app.data.prefs.ThemeMode
import com.zabanyar.app.export.ShareHelper
import com.zabanyar.app.ui.components.ConfirmDialog
import com.zabanyar.app.ui.components.GlassCard
import com.zabanyar.app.ui.components.GradientHeader
import com.zabanyar.app.ui.components.HeaderBar
import com.zabanyar.app.ui.components.SectionTitle
import com.zabanyar.app.ui.components.bounceClick
import com.zabanyar.app.ui.components.rememberHaptics
import com.zabanyar.app.ui.navigation.appViewModel
import com.zabanyar.app.ui.theme.Indigo600
import com.zabanyar.app.ui.theme.Violet600
import com.zabanyar.app.util.formatDuration
import com.zabanyar.app.util.toFaDigits
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, _ -> SettingsViewModel(c.settings, c.backup) }
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    var pendingRestore by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { vm.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() } }

    val saveLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let { vm.saveBackup(context, it) }
    }
    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { scope.launch { pendingRestore = vm.readBackup(context, it) ?: run { Toast.makeText(context, "خواندن فایل ممکن نشد", Toast.LENGTH_LONG).show(); null } } }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        GradientHeader(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(bottom = 16.dp)) { HeaderBar("تنظیمات", subtitle = "ظاهر، تایمر و پشتیبان‌گیری", onBack = onBack) }
        }
        Spacer(Modifier.height(12.dp))

        SectionTitle("ظاهر")
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 8.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeOption("روشن", Icons.Rounded.LightMode, s.themeMode == ThemeMode.LIGHT, Modifier.weight(1f)) { vm.setTheme(ThemeMode.LIGHT) }
                ThemeOption("تاریک", Icons.Rounded.DarkMode, s.themeMode == ThemeMode.DARK, Modifier.weight(1f)) { vm.setTheme(ThemeMode.DARK) }
                ThemeOption("خودکار", Icons.Rounded.SettingsSuggest, s.themeMode == ThemeMode.SYSTEM, Modifier.weight(1f)) { vm.setTheme(ThemeMode.SYSTEM) }
            }
        }

        SectionTitle("تایمر کلاس")
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Timer, null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("مدت پیش‌فرض کلاس", style = MaterialTheme.typography.titleSmall)
                    Text("گام‌های ۵ دقیقه‌ای", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StepButton(Icons.Rounded.Remove) { haptics.tick(); vm.setClassDuration((s.classDurationMinutes - 5).coerceAtLeast(5)) }
                Text(
                    formatDuration(s.classDurationMinutes * 60L), style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 10.dp),
                )
                StepButton(Icons.Rounded.Add) { haptics.tick(); vm.setClassDuration(s.classDurationMinutes + 5) }
            }
        }

        SectionTitle("صدا و لرزش")
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 6.dp) {
            ToggleRow(Icons.Rounded.VolumeUp, "صدای هشدار تایمر", "بوق دقیقه‌ی آخر و زنگ پایان", s.soundEnabled, vm::setSound)
            ToggleRow(Icons.Rounded.Vibration, "لرزش هشدار تایمر", "لرزش در دقیقه‌ی آخر و پایان", s.vibrationEnabled, vm::setVibration)
            ToggleRow(Icons.Rounded.TouchApp, "بازخورد لمسی دکمه‌ها", "لرزش بسیار کوتاه هنگام لمس", s.hapticsEnabled, vm::setHaptics)
        }

        SectionTitle("باتری")
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 6.dp) {
            ToggleRow(
                Icons.Rounded.BatterySaver, "حالت کم‌مصرف",
                "انیمیشن‌های تزئینی ثابت می‌شوند؛ با روشن بودن صرفه‌جویی باتری گوشی خودکار فعال است",
                s.lowPowerMode, vm::setLowPower,
            )
        }

        SectionTitle("پشتیبان‌گیری و بازیابی")
        GlassCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp), contentPadding = 6.dp) {
            ActionRow(Icons.Rounded.Backup, "ذخیره‌ی فایل پشتیبان", "همه‌ی کلاس‌ها، شاگردان، جلسات و امتیازها (JSON)") {
                saveLauncher.launch(vm.backupFileName())
            }
            ActionRow(Icons.Rounded.Share, "اشتراک‌گذاری پشتیبان", "ارسال به تلگرام، ایمیل، درایو و ...") {
                scope.launch {
                    runCatching { vm.backupForShare(context) }
                        .onSuccess { ShareHelper.share(context, it, "application/json", "پشتیبان زبان‌یار") }
                        .onFailure { Toast.makeText(context, "ساخت پشتیبان ناموفق بود", Toast.LENGTH_LONG).show() }
                }
            }
            ActionRow(Icons.Rounded.Restore, "بازیابی از فایل", "جایگزینی داده‌های فعلی با فایل پشتیبان") {
                openLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
            }
        }
        Spacer(Modifier.height(24.dp))
        Text(
            "زبان‌یار · نسخه‌ی ${context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty().toFaDigits()}",
            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        Spacer(Modifier.height(24.dp))
        Spacer(Modifier.navigationBarsPadding())
    }

    pendingRestore?.let { json ->
        ConfirmDialog(
            "بازیابی پشتیبان؟",
            "همه‌ی داده‌های فعلی اپ با محتوای فایل پشتیبان جایگزین می‌شوند. این کار برگشت‌پذیر نیست؛ اگر لازم است، پیش از آن از داده‌های فعلی پشتیبان بگیرید.",
            "بازیابی", onConfirm = { vm.restore(json) }, onDismiss = { pendingRestore = null },
            icon = Icons.Rounded.Restore,
        )
    }
}

@Composable
private fun ThemeOption(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f), label = "bg")
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (selected) Brush.linearGradient(listOf(Indigo600, Violet600)) else Brush.linearGradient(listOf(bg, bg)))
            .bounceClick(onClick = onClick).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StepButton(icon: ImageVector, onClick: () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)).bounceClick(haptic = false, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) }
}

@Composable
private fun ToggleRow(icon: ImageVector, title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptics = rememberHaptics()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).bounceClick(scaleDown = 0.98f) { onChange(!checked) }.padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked, { haptics.tick(); onChange(it) },
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
        )
    }
}

@Composable
private fun ActionRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).bounceClick(scaleDown = 0.98f, onClick = onClick).padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(40.dp).clip(RoundedCornerShape(14.dp)).background(Brush.linearGradient(listOf(Indigo600, Violet600))),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
