package com.zabanyar.app.ui

import com.zabanyar.app.data.db.AttendanceStatus
import com.zabanyar.app.ui.classroom.ClassScreen
import com.zabanyar.app.ui.home.HomeScreen
import kotlinx.coroutines.runBlocking
import org.junit.Test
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
        val id = repo.createClass("Evolve 5C", "شنبه و دوشنبه · ساعت ۱۷", 0)
        repo.createClass("Top Notch 2A", "یکشنبه و سه‌شنبه", 2)
        repo.createClass("IELTS Prep", "آمادگی آزمون", 3)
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
        Seed(id, term, last, ids[3])
    }

    private fun seed(): Long = seedAll().classId

    @Test fun home() {
        requireScreenshots(); seed()
        show { HomeScreen({}, {}, {}, {}) }
        snap("home")
    }

    @Test fun homeDark() {
        requireScreenshots(); seed()
        show(dark = true) { HomeScreen({}, {}, {}, {}) }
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
