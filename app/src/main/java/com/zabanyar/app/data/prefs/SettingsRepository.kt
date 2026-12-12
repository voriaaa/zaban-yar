package com.zabanyar.app.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** تنظیمات کاربر. */
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    /** مدت پیش‌فرض تایمر کل کلاس به دقیقه (۱ ساعت و ۳۰ دقیقه). */
    val classDurationMinutes: Int = 90,
    /** آخرین زمان دلخواه تایمر تسک به ثانیه. */
    val customTaskSeconds: Int = 120,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    /** کنفتی برای امتیاز مثبت بزرگ (≥ این مقدار). */
    val confettiThreshold: Int = 20,
    /** حالت کم‌مصرف: انیمیشن‌های تزئینی ثابت می‌شوند. */
    val lowPowerMode: Boolean = false,
)

/** مخزن تنظیمات مبتنی بر DataStore. */
class SettingsRepository(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val classDuration = intPreferencesKey("class_duration")
        val customTask = intPreferencesKey("custom_task")
        val sound = booleanPreferencesKey("sound")
        val vibration = booleanPreferencesKey("vibration")
        val haptics = booleanPreferencesKey("haptics")
        val lowPower = booleanPreferencesKey("low_power")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            themeMode = p[Keys.theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM,
            classDurationMinutes = p[Keys.classDuration] ?: 90,
            customTaskSeconds = p[Keys.customTask] ?: 120,
            soundEnabled = p[Keys.sound] ?: true,
            vibrationEnabled = p[Keys.vibration] ?: true,
            hapticsEnabled = p[Keys.haptics] ?: true,
            lowPowerMode = p[Keys.lowPower] ?: false,
        )
    }

    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setClassDuration(minutes: Int) = context.dataStore.edit { it[Keys.classDuration] = minutes.coerceIn(1, 600) }
    suspend fun setCustomTask(seconds: Int) = context.dataStore.edit { it[Keys.customTask] = seconds.coerceIn(5, 6 * 3600) }
    suspend fun setSound(on: Boolean) = context.dataStore.edit { it[Keys.sound] = on }
    suspend fun setVibration(on: Boolean) = context.dataStore.edit { it[Keys.vibration] = on }
    suspend fun setHaptics(on: Boolean) = context.dataStore.edit { it[Keys.haptics] = on }
    suspend fun setLowPower(on: Boolean) = context.dataStore.edit { it[Keys.lowPower] = on }
}
