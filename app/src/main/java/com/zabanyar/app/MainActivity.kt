package com.zabanyar.app

import com.zabanyar.app.ui.components.systemAnimationsOff
import com.zabanyar.app.ui.components.rememberSystemPowerSave
import com.zabanyar.app.ui.components.LocalDecorativeMotion
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zabanyar.app.data.prefs.AppSettings
import com.zabanyar.app.ui.components.AnimatedBackground
import com.zabanyar.app.ui.navigation.AppNavHost
import com.zabanyar.app.ui.theme.ZabanYarTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableSharedFlow

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val openTimers = intent?.getBooleanExtra(EXTRA_OPEN_TIMERS, false) == true
        setContent {
            val settings by appContainer.settings.settings.collectAsStateWithLifecycle(AppSettings())
            val powerSave = rememberSystemPowerSave()
            val animationsOff = remember { systemAnimationsOff(this) }
            val decorativeMotion = !settings.lowPowerMode && !powerSave && !animationsOff
            ZabanYarTheme(themeMode = settings.themeMode, hapticsEnabled = settings.hapticsEnabled) {
                CompositionLocalProvider(LocalDecorativeMotion provides decorativeMotion) {
                    AnimatedBackground(Modifier.fillMaxSize()) {
                        AppNavHost(startOnTimers = openTimers, openTimerRequests = openTimerRequests)
                    }
                }
            }
        }
    }

    // شمارش روان تایمر فقط وقتی اپ روی صفحه است؛ در پس‌زمینه آلارم‌ها کار را انجام می‌دهند
    override fun onStart() {
        super.onStart()
        appContainer.timers.setUiVisible(true)
    }

    override fun onStop() {
        appContainer.timers.setUiVisible(false)
        super.onStop()
    }

    /** درخواست‌های باز کردن صفحه‌ی تایمر از نوتیفیکیشن، وقتی اپ از قبل باز است. */
    private val openTimerRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_TIMERS, false)) openTimerRequests.tryEmit(Unit)
    }

    companion object {
        /** وقتی از نوتیفیکیشن تایمر باز می‌شود، مستقیم صفحه‌ی تایمر نمایش داده شود. */
        const val EXTRA_OPEN_TIMERS = "open_timers"
    }
}
