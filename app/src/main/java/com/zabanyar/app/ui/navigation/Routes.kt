package com.zabanyar.app.ui.navigation

/** مسیرهای ناوبری اپ. */
object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CLASS = "class/{classId}"
    const val STUDENT = "student/{studentId}"
    const val TERMS = "terms/{classId}"
    const val SESSION_REPORT = "session_report/{sessionId}"
    const val TERM_REPORT = "term_report/{termId}"
    const val TIMERS = "timers"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val SCHEDULE = "schedule"

    fun classRoute(id: Long) = "class/$id"
    fun student(id: Long) = "student/$id"
    fun terms(classId: Long) = "terms/$classId"
    fun sessionReport(id: Long) = "session_report/$id"
    fun termReport(id: Long) = "term_report/$id"
}
