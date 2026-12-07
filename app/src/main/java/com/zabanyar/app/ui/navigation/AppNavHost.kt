package com.zabanyar.app.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zabanyar.app.ui.about.AboutScreen
import com.zabanyar.app.ui.classroom.ClassScreen
import com.zabanyar.app.ui.home.HomeScreen
import com.zabanyar.app.ui.reports.SessionReportScreen
import com.zabanyar.app.ui.schedule.ScheduleScreen
import com.zabanyar.app.ui.reports.TermReportScreen
import com.zabanyar.app.ui.sessions.TermsScreen
import com.zabanyar.app.ui.settings.SettingsScreen
import com.zabanyar.app.ui.splash.SplashScreen
import com.zabanyar.app.ui.student.StudentScreen
import com.zabanyar.app.ui.timer.TimerScreen

private const val DURATION = 380

/** میزبان ناوبری با گذارهای نرم (لغزش در جهت راست‌چین + محوشدگی). */
@Composable
fun AppNavHost(startOnTimers: Boolean = false, openTimerRequests: Flow<Unit> = emptyFlow()) {
    val nav = rememberNavController()
    LaunchedEffect(Unit) {
        openTimerRequests.collect {
            if (nav.currentDestination?.route !in listOf(Routes.SPLASH, Routes.TIMERS)) nav.navigate(Routes.TIMERS) { launchSingleTop = true }
        }
    }
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(
        navController = nav,
        startDestination = Routes.SPLASH,
        enterTransition = {
            slideIntoContainer(SlideDirection.Start, tween(DURATION)) { it / 4 } + fadeIn(tween(DURATION))
        },
        exitTransition = {
            scaleOut(tween(DURATION), targetScale = 0.94f) + fadeOut(tween(DURATION / 2))
        },
        popEnterTransition = {
            scaleIn(tween(DURATION), initialScale = 0.94f) + fadeIn(tween(DURATION))
        },
        popExitTransition = {
            slideOutOfContainer(SlideDirection.End, tween(DURATION)) { it / 4 } + fadeOut(tween(DURATION / 2))
        },
    ) {
        composable(Routes.SPLASH, exitTransition = { fadeOut(tween(500)) }) {
            SplashScreen(onFinished = {
                nav.navigate(Routes.HOME) { popUpTo(Routes.SPLASH) { inclusive = true } }
                if (startOnTimers) nav.navigate(Routes.TIMERS)
            })
        }
        composable(Routes.HOME, enterTransition = { fadeIn(tween(600)) + scaleIn(tween(600), initialScale = 1.04f) }) {
            HomeScreen(
                onOpenClass = { nav.navigate(Routes.classRoute(it)) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onOpenAbout = { nav.navigate(Routes.ABOUT) },
                onOpenTimers = { nav.navigate(Routes.TIMERS) },
                onOpenSchedule = { nav.navigate(Routes.SCHEDULE) },
            )
        }
        composable(Routes.SCHEDULE) {
            ScheduleScreen(onBack = back, onOpenClass = { nav.navigate(Routes.classRoute(it)) })
        }
        composable(Routes.CLASS, listOf(navArgument("classId") { type = NavType.LongType })) {
            ClassScreen(
                onBack = back,
                onOpenStudent = { nav.navigate(Routes.student(it)) },
                onOpenTerms = { nav.navigate(Routes.terms(it)) },
                onOpenSessionReport = { nav.navigate(Routes.sessionReport(it)) },
                onOpenTermReport = { nav.navigate(Routes.termReport(it)) },
                onOpenTimers = { nav.navigate(Routes.TIMERS) },
            )
        }
        composable(Routes.STUDENT, listOf(navArgument("studentId") { type = NavType.LongType })) {
            StudentScreen(onBack = back)
        }
        composable(Routes.TERMS, listOf(navArgument("classId") { type = NavType.LongType })) {
            TermsScreen(
                onBack = back,
                onOpenSessionReport = { nav.navigate(Routes.sessionReport(it)) },
                onOpenTermReport = { nav.navigate(Routes.termReport(it)) },
            )
        }
        composable(Routes.SESSION_REPORT, listOf(navArgument("sessionId") { type = NavType.LongType })) {
            SessionReportScreen(onBack = back)
        }
        composable(Routes.TERM_REPORT, listOf(navArgument("termId") { type = NavType.LongType })) {
            TermReportScreen(onBack = back, onOpenStudent = { nav.navigate(Routes.student(it)) })
        }
        composable(Routes.TIMERS) { TimerScreen(onBack = back) }
        composable(Routes.SETTINGS) { SettingsScreen(onBack = back) }
        composable(Routes.ABOUT) { AboutScreen(onBack = back) }
    }
}
