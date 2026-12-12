package com.zabanyar.app.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zabanyar.app.data.backup.BackupManager
import com.zabanyar.app.data.prefs.AppSettings
import com.zabanyar.app.data.prefs.SettingsRepository
import com.zabanyar.app.data.prefs.ThemeMode
import com.zabanyar.app.util.Jalali
import com.zabanyar.app.util.fa
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsViewModel(
    private val settingsRepo: SettingsRepository,
    private val backup: BackupManager,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = settingsRepo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    fun setTheme(m: ThemeMode) = viewModelScope.launch { settingsRepo.setTheme(m) }
    fun setClassDuration(min: Int) = viewModelScope.launch { settingsRepo.setClassDuration(min) }
    fun setSound(on: Boolean) = viewModelScope.launch { settingsRepo.setSound(on) }
    fun setVibration(on: Boolean) = viewModelScope.launch { settingsRepo.setVibration(on) }
    fun setHaptics(on: Boolean) = viewModelScope.launch { settingsRepo.setHaptics(on) }
    fun setLowPower(on: Boolean) = viewModelScope.launch { settingsRepo.setLowPower(on) }

    /** نام پیشنهادی فایل پشتیبان با تاریخ شمسی. */
    fun backupFileName(): String = "zabanyar-backup-${Jalali.formatShort(System.currentTimeMillis()).replace('/', '-')}.json"
        .let { name -> name.map { c -> if (c in '۰'..'۹') '0' + (c - '۰') else c }.joinToString("") }

    /** ذخیره‌ی پشتیبان در مسیری که کاربر انتخاب کرده است. */
    fun saveBackup(context: Context, uri: Uri) = viewModelScope.launch {
        runCatching {
            val json = backup.exportJson()
            withContext(Dispatchers.IO) {
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) } ?: error("open failed")
            }
        }.onSuccess { _messages.emit("فایل پشتیبان ذخیره شد ✓") }
            .onFailure { _messages.emit("ذخیره‌ی پشتیبان ناموفق بود") }
    }

    /** ساخت فایل پشتیبان در کش برای اشتراک‌گذاری. */
    suspend fun backupForShare(context: Context): File = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        File(dir, backupFileName()).apply { writeText(backup.exportJson()) }
    }

    /** خواندن فایل انتخاب‌شده (پیش از تأیید بازیابی). */
    suspend fun readBackup(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching { context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }.getOrNull()
    }

    fun restore(json: String) = viewModelScope.launch {
        runCatching { backup.importJson(json) }
            .onSuccess { _messages.emit("بازیابی انجام شد: ${it.classes.fa()} کلاس، ${it.students.fa()} شاگرد، ${it.sessions.fa()} جلسه") }
            .onFailure { _messages.emit("فایل پشتیبان نامعتبر است") }
    }
}
