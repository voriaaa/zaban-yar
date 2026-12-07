package com.zabanyar.app.timer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.zabanyar.app.MainActivity
import com.zabanyar.app.R

/** پخش صدا، لرزش و نوتیفیکیشن هشدار تایمرها. */
class TimerAlerts(private val context: Context) {
    var soundEnabled = true
    var vibrationEnabled = true
    private var ringtone: Ringtone? = null
    private val handler = Handler(Looper.getMainLooper())

    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= 31) context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") context.getSystemService(Vibrator::class.java)
    }

    /** هشدار دقیقه‌ی آخر: دو بوق کوتاه و یک لرزش ملایم. */
    fun lastMinute(kind: TimerKind) {
        if (soundEnabled) runCatching {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 70)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 450)
            handler.postDelayed({ tg.release() }, 700)
        }
        vibrate(longArrayOf(0, 120, 120, 120))
        notify(kind, "یک دقیقه تا پایان ${kind.title}", "زمان رو به پایان است ⏳", ID_WARN + kind.ordinal)
    }

    /** پایان تایمر: صدای زنگ (حدود ۶ ثانیه)، لرزش الگو‌دار و نوتیفیکیشن. */
    fun finished(kind: TimerKind) {
        if (soundEnabled) runCatching {
            stop()
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
                play()
            }
            handler.postDelayed({ stop() }, 6_000)
        }
        vibrate(longArrayOf(0, 500, 200, 500, 200, 900))
        NotificationManagerCompat.from(context).cancel(ID_WARN + kind.ordinal)
        notify(kind, "${kind.title} به پایان رسید", "برای شروع دوباره، تایمر را باز کنید", ID_DONE + kind.ordinal)
    }

    fun stop() {
        runCatching { ringtone?.stop() }
        ringtone = null
    }

    private fun vibrate(pattern: LongArray) {
        if (!vibrationEnabled) return
        runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(pattern, -1)) }
    }

    private fun notify(kind: TimerKind, title: String, text: String, id: Int) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val open = PendingIntent.getActivity(
            context, 10 + kind.ordinal,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TIMERS, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(title)
            .setContentText(text)
            .setColor(0xFF7C3AED.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }

    companion object {
        const val CHANNEL_ONGOING = "timers_ongoing"
        const val CHANNEL_ALERTS = "timers_alerts"
        private const val ID_WARN = 2001
        private const val ID_DONE = 2101

        /** ساخت کانال‌های نوتیفیکیشن (صدای کانال خاموش است؛ صدا را خود اپ پخش می‌کند). */
        fun ensureChannels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ONGOING) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ONGOING, "تایمرهای در حال اجرا", NotificationManager.IMPORTANCE_LOW).apply {
                        description = "نمایش زمان باقی‌مانده‌ی تایمر کلاس و تسک"
                        setShowBadge(false)
                    }
                )
            }
            if (nm.getNotificationChannel(CHANNEL_ALERTS) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ALERTS, "هشدار تایمر", NotificationManager.IMPORTANCE_HIGH).apply {
                        description = "هشدار دقیقه‌ی آخر و پایان تایمر"
                        setSound(null, null)
                        enableVibration(false)
                    }
                )
            }
        }
    }
}
