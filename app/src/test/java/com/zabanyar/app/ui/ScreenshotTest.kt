package com.zabanyar.app.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zabanyar.app.ZabanYarApp
import com.zabanyar.app.data.prefs.ThemeMode
import com.zabanyar.app.ui.components.AnimatedBackground
import com.zabanyar.app.ui.theme.ZabanYarTheme
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * پایه‌ی تست‌های اسکرین‌شات (Robolectric + گرافیک بومی).
 * فقط با `-PscreenshotDir=...` اجرا می‌شوند و در CI عادی رد می‌شوند.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xxhdpi")
abstract class ScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    protected val app: ZabanYarApp get() = ApplicationProvider.getApplicationContext()
    private val dir: String? = System.getProperty("screenshotDir")

    protected fun requireScreenshots() = assumeTrue("screenshotDir not set", dir != null)

    protected fun show(dark: Boolean = false, autoAdvance: Boolean = false, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = autoAdvance
        compose.setContent {
            ZabanYarTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                AnimatedBackground(Modifier.fillMaxSize()) { content() }
            }
        }
    }

    protected fun snap(name: String, advanceMs: Long = 1500) {
        // جریان‌های Room روی نخ‌های پس‌زمینه اجرا می‌شوند؛ چند بار فرصت می‌دهیم
        repeat(6) {
            Thread.sleep(150)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            compose.mainClock.advanceTimeBy(advanceMs / 6)
        }
        val v = compose.activity.window.decorView
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(bmp))
        val f = File(dir!!, "$name.png").apply { parentFile?.mkdirs() }
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
