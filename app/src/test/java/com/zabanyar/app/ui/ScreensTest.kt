package com.zabanyar.app.ui

import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.ui.classroom.ClassScreen
import com.zabanyar.app.ui.home.HomeScreen
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Test
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.HasDefaultViewModelProviderFactory
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import androidx.lifecycle.SAVED_STATE_REGISTRY_OWNER_KEY
import androidx.lifecycle.VIEW_MODEL_STORE_OWNER_KEY
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.core.os.bundleOf

/** داده‌ی نمونه و اسکرین‌شات صفحه‌ها برای بازبینی ظاهر. */
class ScreensTest : ScreenshotTest() {

    data class Seed(val classId: Long, val termId: Long, val lastSession: Long, val student: Long)

    private fun seedAll(openLast: Boolean = true): Seed = runBlocking {
        val repo = app.container.repository
        fun slot(d: Int, h: Int, m: Int, len: Int) = com.zabanyar.app.data.db.ScheduleSlotEntity(classId = 0, dayOfWeek = d, startMinute = h * 60 + m, durationMinutes = len)
        val id = repo.createClass("Evolve 5C", "سطح متوسط", 0, 16, listOf(slot(0, 17, 0, 90), slot(2, 17, 0, 90)))
        repo.createClass("Top Notch 2A", "نوجوانان", 2, 12, listOf(slot(1, 18, 30, 90), slot(3, 18, 30, 90)))
        repo.createClass("IELTS Prep", "آمادگی آزمون", 3, 20, listOf(slot(2, 19, 0, 120), slot(4, 10, 0, 120), slot(5, 9, 0, 90)))
        val names = listOf("سارا احمدی", "Ali Rezaei", "مهسا کریمی", "امیرحسین نوری", "نگار موسوی")
        val ids = names.map { repo.addStudent(id, it, "") }
        val pattern = listOf(
            listOf(20, 30, 25, 35, 30, 40), listOf(15, 20, 10, 25, 20, 30), listOf(10, 15, 20, 15, 25, 20),
            listOf(-10, 0, 10, 25, 35, 50), listOf(5, 0, 5, 10, 5, 10),
        )
        var last = 0L
        repeat(6) { round ->
            val s = repo.startSession(id); last = s
            ids.forEachIndexed { i, sid ->
                val v = pattern[i][round]
                if (v != 0) repo.addScore(s, sid, v)
                if (i == 1) repo.addScore(s, sid, -5)
            }
            repo.setAttendance(s, ids[4], if (round % 2 == 1) AttendanceStatus.ABSENT else AttendanceStatus.LATE)
            if (round < 5 || !openLast) repo.endSession(s)
        }
        val term = app.container.database.termDao().active(id)!!.id
        repo.setLecture(term, ids[0], com.zabanyar.app.data.db.LectureGrade.A_PLUS, "My favourite city")
        repo.setLecture(term, ids[1], com.zabanyar.app.data.db.LectureGrade.B, "Football")
        repo.setLecture(term, ids[3], com.zabanyar.app.data.db.LectureGrade.A_MINUS, "Climate change")
        Seed(id, term, last, ids[3])
    }

    private fun seed(): Long = seedAll().classId

    @Test fun home() {
        requireScreenshots(); seed()
        show { HomeScreen({}, {}, {}, {}, {}) }
        snap("home")
    }

    @Test fun homeDark() {
        requireScreenshots(); seed()
        show(dark = true) { HomeScreen({}, {}, {}, {}, {}) }
        snap("home_dark")
    }

    @Test fun classroom() {
        requireScreenshots(); val id = seed()
        show { WithArgs("classId" to id) { ClassScreen({}, {}, {}, {}, {}, {}) } }
        snap("class")
    }

    @Test fun classroomDark() {
        requireScreenshots(); val id = seed()
        show(dark = true) { WithArgs("classId" to id) { ClassScreen({}, {}, {}, {}, {}, {}) } }
        snap("class_dark")
    }

    @Test fun sessionReport() {
        requireScreenshots(); val s = seedAll(openLast = false)
        show { WithArgs("sessionId" to s.lastSession) { com.zabanyar.app.ui.reports.SessionReportScreen({}) } }
        snap("session_report", 4000)
    }

    @Test fun termReport() {
        requireScreenshots(); val s = seedAll()
        show { WithArgs("termId" to s.termId) { com.zabanyar.app.ui.reports.TermReportScreen({}, {}) } }
        snap("term_report", 4000)
    }

    @Test fun termReportDark() {
        requireScreenshots(); val s = seedAll()
        show(dark = true) { WithArgs("termId" to s.termId) { com.zabanyar.app.ui.reports.TermReportScreen({}, {}) } }
        snap("term_report_dark", 4000)
    }

    @Test fun student() {
        requireScreenshots(); val s = seedAll()
        show { WithArgs("studentId" to s.student) { com.zabanyar.app.ui.student.StudentScreen({}) } }
        snap("student", 3000)
    }

    @Test fun schedule() {
        requireScreenshots(); seed()
        show { com.zabanyar.app.ui.schedule.ScheduleScreen({}, {}) }
        snap("schedule", 3000)
    }

    @Test fun scheduleDark() {
        requireScreenshots(); seed()
        show(dark = true) { com.zabanyar.app.ui.schedule.ScheduleScreen({}, {}) }
        snap("schedule_dark", 3000)
    }

    @Test fun classForm() {
        requireScreenshots()
        val slots = listOf(
            com.zabanyar.app.data.db.ScheduleSlotEntity(classId = 1, dayOfWeek = 0, startMinute = 1020, durationMinutes = 90),
            com.zabanyar.app.data.db.ScheduleSlotEntity(classId = 1, dayOfWeek = 2, startMinute = 1020, durationMinutes = 90),
        )
        val other = listOf(com.zabanyar.app.ui.classroom.OtherSlot("IELTS Prep", com.zabanyar.app.data.db.ScheduleSlotEntity(classId = 2, dayOfWeek = 2, startMinute = 1080, durationMinutes = 120)))
        show {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { com.zabanyar.app.ui.classroom.ClassFormPanel(
                "ویرایش کلاس", "ذخیره", com.zabanyar.app.ui.classroom.ClassForm("Evolve 5C", "سطح متوسط", 0, 16, slots), 90, other, {}, {},
            ) }
        }
        snap("class_form", 1500)
    }

    @Test fun lectureDialog() {
        requireScreenshots()
        show {
            androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) { com.zabanyar.app.ui.classroom.LecturePanel(
                "سارا احمدی", com.zabanyar.app.data.db.LectureEntity(1, 1, com.zabanyar.app.data.db.LectureGrade.A_PLUS, "My favourite city"), { _, _ -> }, {}, {},
            ) }
        }
        snap("lecture", 1500)
    }

    @Test fun terms() {
        requireScreenshots(); val s = seedAll()
        show { WithArgs("classId" to s.classId) { com.zabanyar.app.ui.sessions.TermsScreen({}, {}, {}) } }
        snap("terms", 2000)
    }
}

/** فراهم‌کردن آرگومان مسیر برای SavedStateHandle در تست (بدون NavHost). */
@androidx.compose.runtime.Composable
fun WithArgs(vararg args: Pair<String, Any?>, content: @androidx.compose.runtime.Composable () -> Unit) {
    val parent = LocalViewModelStoreOwner.current!!
    val registryOwner = parent as androidx.savedstate.SavedStateRegistryOwner
    val owner = androidx.compose.runtime.remember {
        object : ViewModelStoreOwner, HasDefaultViewModelProviderFactory {
            override val viewModelStore = ViewModelStore()
            override val defaultViewModelProviderFactory =
                (parent as HasDefaultViewModelProviderFactory).defaultViewModelProviderFactory
            override val defaultViewModelCreationExtras: CreationExtras = MutableCreationExtras().apply {
                set(SAVED_STATE_REGISTRY_OWNER_KEY, registryOwner)
                set(VIEW_MODEL_STORE_OWNER_KEY, parent)
                set(DEFAULT_ARGS_KEY, bundleOf(*args))
            }
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}

class TimerScreensTest : ScreenshotTest() {
    @org.junit.Test fun timers() {
        requireScreenshots()
        val t = app.container.timers
        t.setDuration(com.zabanyar.app.timer.TimerKind.TASK, 50_000)
        t.start(com.zabanyar.app.timer.TimerKind.CLASS)
        t.start(com.zabanyar.app.timer.TimerKind.TASK)
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofSeconds(14))
        show { com.zabanyar.app.ui.timer.TimerScreen({}) }
        snap("timers", 2000)
    }

    @org.junit.Test fun timersDark() {
        requireScreenshots()
        show(dark = true) { com.zabanyar.app.ui.timer.TimerScreen({}) }
        snap("timers_dark", 1500)
    }
}

class ExportTest : ScreenshotTest() {
    @org.junit.Test fun exports() {
        requireScreenshots()
        val out = java.io.File(System.getProperty("screenshotDir")!!).apply { mkdirs() }
        val repo = app.container.repository
        val (termId, sessionId) = kotlinx.coroutines.runBlocking {
            val id = repo.createClass(
                "Evolve 5C", "", 0, 16,
                listOf(com.zabanyar.app.data.db.ScheduleSlotEntity(classId = 0, dayOfWeek = 0, startMinute = 1020, durationMinutes = 90)),
            )
            val ids = listOf("سارا احمدی", "Ali Rezaei", "مهسا کریمی", "امیرحسین نوری", "نگار موسوی").map { repo.addStudent(id, it, "") }
            val tId = app.container.database.termDao().active(id)!!.id
            repo.setLecture(tId, ids[0], com.zabanyar.app.data.db.LectureGrade.A_PLUS, "My favourite city")
            repo.setLecture(tId, ids[3], com.zabanyar.app.data.db.LectureGrade.B_MINUS, "")
            var last = 0L
            repeat(5) { round ->
                val s = repo.startSession(id); last = s
                ids.forEachIndexed { i, sid -> repo.addScore(s, sid, (i + 1) * 5 + round * (i - 1) * 4); if (i == 2) repo.addScore(s, sid, -5) }
                repo.setAttendance(s, ids[4], if (round % 2 == 1) AttendanceStatus.ABSENT else AttendanceStatus.LATE)
                repo.endSession(s)
            }
            app.container.database.termDao().active(id)!!.id to last
        }
        kotlinx.coroutines.runBlocking {
            val ex = app.container.exporter
            val pages = mutableListOf<android.graphics.Bitmap>()
            val w = com.zabanyar.app.export.PdfReportWriter(app, pages)
            w.writeSession(repo.observeSessionReport(sessionId).first(), java.io.ByteArrayOutputStream())
            w.writeTerm(repo.observeTermReport(termId).first(), java.io.ByteArrayOutputStream())
            pages.forEachIndexed { i, b -> java.io.File(out, "pdf_page$i.png").outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) } }
            listOf(
                ex.exportSession(sessionId, com.zabanyar.app.export.ExportFormat.XLSX),
                ex.exportTerm(termId, com.zabanyar.app.export.ExportFormat.XLSX),
            ).forEach { it.copyTo(java.io.File(out, "export_" + it.name.replace(Regex("[^A-Za-z0-9.]"), "") ), overwrite = true) }
            java.io.File(out, "backup.json").writeText(app.container.backup.exportJson())
            // بازیابی و مقایسه
            val json = app.container.backup.exportJson()
            val res = app.container.backup.importJson(json)
            org.junit.Assert.assertEquals(1, res.classes)
            org.junit.Assert.assertEquals(5, res.sessions)
            // داده‌های نسخه‌ی ۲ هم بازیابی می‌شوند
            org.junit.Assert.assertEquals(json, app.container.backup.exportJson().replace(Regex("\"exportedAt\": \\d+"), Regex("\"exportedAt\": \\d+").find(json)!!.value))
            org.junit.Assert.assertEquals(2, app.container.database.lectureDao().all().size)
            org.junit.Assert.assertEquals(16, app.container.database.classDao().all().single().plannedSessions)
            org.junit.Assert.assertEquals(1, app.container.database.scheduleDao().all().size)
        }
    }
}

class MiscScreensTest : ScreenshotTest() {
    @org.junit.Test fun about() {
        requireScreenshots()
        show(dark = true) { com.zabanyar.app.ui.about.AboutScreen({}) }
        snap("about", 7000)
    }

    @org.junit.Test fun settings() {
        requireScreenshots()
        show { com.zabanyar.app.ui.settings.SettingsScreen({}) }
        snap("settings", 1500)
    }

    @org.junit.Test fun splash() {
        requireScreenshots()
        show { com.zabanyar.app.ui.splash.SplashScreen({}) }
        snap("splash", 1400)
    }
}
