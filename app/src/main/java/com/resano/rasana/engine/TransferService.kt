package com.resano.rasana.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import com.resano.rasana.MainActivity
import com.resano.rasana.R
import com.resano.rasana.transport.TransferHost

/**
 * سرویس پس‌زمینه‌ی انتقال: مالک اعلان ماندگار است تا انتقال با بستن برنامه زنده بماند.
 * اکشن «لغو» از اعلان مستقیم به TransferHost (مالک سطح-فرایند) می‌رسد —
 * بدون وابستگی به رابط کاربری (یافتهٔ #2).
 */
class TransferService : Service() {

    private var wakeLock: PowerManager.WakeLock? = null
    private var wifiLock: WifiManager.WifiLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL) {
            // یافتهٔ #2: لغو مستقیم از مالک سطح-فرایند — حتی وقتی رابط کاربری از بین رفته است
            TransferHost.cancelActiveTransfers()
            stopSelf()
            return START_NOT_STICKY
        }
        createChannel()
        acquireLocks()
        val notification = buildNotification("آماده انتقال", "انتقال در حال انجام است")
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        running = true
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        runCatching { wakeLock?.release() }
        runCatching { wifiLock?.release() }
        wakeLock = null
        wifiLock = null
        super.onDestroy()
    }

    /** R1-2: نگه‌داشتن CPU و وای‌فای هنگام انتقال با صفحهٔ خاموش — وگرنه انتقال بزرگ می‌خوابد. */
    @Suppress("DEPRECATION")
    private fun acquireLocks() {
        if (wakeLock == null) {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "rasana:transfer").apply {
                    setReferenceCounted(false)
                    acquire(10 * 60 * 60 * 1000L) // سقف ایمن ۱۰ ساعت
                }
        }
        if (wifiLock == null) {
            wifiLock = getSystemService(WifiManager::class.java)
                .createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, "rasana:transfer").apply {
                    setReferenceCounted(false)
                    acquire()
                }
        }
    }

    private fun createChannel() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "انتقال فایل", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun buildNotification(title: String, text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val cancelIntent = PendingIntent.getService(
            this, 1,
            Intent(this, TransferService::class.java).setAction(ACTION_CANCEL),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_rasana)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(0, "لغو انتقال", cancelIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "rasana_transfer"
        private const val NOTIF_ID = 1001
        private const val ACTION_CANCEL = "com.resano.rasana.CANCEL_TRANSFER"

        /** فقط تا زمانی که سرویس واقعاً foreground است (onCreate→onDestroy)؛ برای درِ بستهٔ updateProgress. */
        @Volatile
        private var running = false

        fun start(context: Context) {
            val intent = Intent(context, TransferService::class.java)
            if (Build.VERSION.SDK_INT >= 26) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, TransferService::class.java))
            // کمربند ایمنی در برابر اعلان یتیم: اگر سرویس از قبل مرده/در حال مرگ است،
            // notify دیرهنگامِ بعدی (یا ماندهٔ قبلی) با همین شناسه لغو شود.
            if (!running) runCatching {
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIF_ID)
            }
        }

        fun updateProgress(context: Context, title: String, text: String, percent: Int = -1) {
            // مسابقهٔ stop ← پاسخ پیشرفت: پست اعلان بعد از تخریب سرویس یک اعلان
            // بدون مالک می‌سازد که تا ابد می‌ماند؛ فقط وقتی سرویس زنده است اجازهٔ نوشتن.
            if (!running) return
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_rasana)
                .setContentTitle(title)
                .setContentText(text)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .addAction(0, "لغو انتقال", cancelPendingIntent(context))
            if (percent in 0..100) builder.setProgress(100, percent, false)
            context.getSystemService(NotificationManager::class.java).notify(NOTIF_ID, builder.build())
        }

        private fun cancelPendingIntent(context: Context): PendingIntent =
            PendingIntent.getService(
                context, 1,
                Intent(context, TransferService::class.java).setAction(ACTION_CANCEL),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
    }
}
