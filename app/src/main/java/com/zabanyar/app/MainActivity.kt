package com.zabanyar.app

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

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val openTimers = intent?.getBooleanExtra(EXTRA_OPEN_TIMERS, false) == true
        setContent {
            val settings by appContainer.settings.settings.collectAsStateWithLifecycle(AppSettings())
            ZabanYarTheme(themeMode = settings.themeMode, hapticsEnabled = settings.hapticsEnabled) {
                AnimatedBackground(Modifier.fillMaxSize()) {
                    AppNavHost(startOnTimers = openTimers)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        /** وقتی از نوتیفیکیشن تایمر باز می‌شود، مستقیم صفحه‌ی تایمر نمایش داده شود. */
        const val EXTRA_OPEN_TIMERS = "open_timers"
    }
}
