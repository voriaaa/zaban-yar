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

    private fun seed(): Long = runBlocking {
        val repo = app.container.repository
        val id = repo.createClass("Evolve 5C", "شنبه و دوشنبه · ساعت ۱۷", 0)
        repo.createClass("Top Notch 2A", "یکشنبه و سه‌شنبه", 2)
        repo.createClass("IELTS Prep", "آمادگی آزمون", 3)
        val names = listOf("سارا احمدی", "Ali Rezaei", "مهسا کریمی", "امیرحسین نوری", "نگار موسوی")
        val ids = names.map { repo.addStudent(id, it, "") }
        repeat(3) { round ->
            val s = repo.startSession(id)
            ids.forEachIndexed { i, sid -> repo.addScore(s, sid, (i + 1) * 5 + round * 10 - (if (i == 3) 25 else 0)) }
            repo.setAttendance(s, ids[4], if (round == 1) AttendanceStatus.ABSENT else AttendanceStatus.LATE)
            if (round < 2) repo.endSession(s)
        }
        id
    }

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
