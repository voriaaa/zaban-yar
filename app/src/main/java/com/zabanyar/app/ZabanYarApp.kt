package com.zabanyar.app

import android.app.Application
import android.content.Context
import com.zabanyar.app.data.backup.BackupManager
import com.zabanyar.app.data.db.AppDatabase
import com.zabanyar.app.data.prefs.SettingsRepository
import com.zabanyar.app.data.repository.ClassroomRepository
import com.zabanyar.app.timer.TimerController
import com.zabanyar.app.export.ReportExporter

/** نگه‌دارنده‌ی وابستگی‌ها (تزریق وابستگی دستی و سبک). */
class AppContainer(context: Context) {
    val database: AppDatabase by lazy { AppDatabase.build(context) }
    val repository: ClassroomRepository by lazy { ClassroomRepository(database) }
    val settings: SettingsRepository by lazy { SettingsRepository(context) }
    val backup: BackupManager by lazy { BackupManager(database) }
    val exporter: ReportExporter by lazy { ReportExporter(context.applicationContext, repository) }
    val timers: TimerController by lazy { TimerController(context.applicationContext, settings) }
}

class ZabanYarApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** دسترسی کوتاه به Container از هر Context. */
val Context.appContainer: AppContainer get() = (applicationContext as ZabanYarApp).container
