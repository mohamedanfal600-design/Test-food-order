package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlertSource
import com.example.data.AlertTone
import com.example.data.AppSettings
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class OrderNotificationManager(private val context: Context) {
    private val notificationIdCounter = AtomicInteger(1000)
    private val recentSignatures = ConcurrentHashMap<String, Long>()

    companion object {
        const val CHANNEL_NOTIFICATION = "food_orders_notification_v1"
        const val CHANNEL_RINGTONE = "food_orders_ringtone_v1"
        const val CHANNEL_ALARM = "food_orders_alarm_v1"
        const val CHANNEL_SILENT = "food_orders_silent_v1"
        const val CHANNEL_MONITOR = "shop_monitor_status_v1"

        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val TAB_SHOP = "shop"
        const val TAB_ALERTS = "alerts"
        const val DEDUP_WINDOW_MS = 4500L

        private val ORDER_VIBRATION_PATTERN = longArrayOf(0, 280, 140, 280, 140, 420)
    }

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelName = context.getString(R.string.channel_orders_name)
        val channelDesc = context.getString(R.string.channel_orders_desc)

        fun createOrderChannel(
            id: String,
            nameSuffix: String,
            soundUri: Uri?,
            usage: Int,
        ) {
            val channel = NotificationChannel(
                id,
                if (nameSuffix.isEmpty()) channelName else "$channelName ($nameSuffix)",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = channelDesc
                enableVibration(true)
                vibrationPattern = ORDER_VIBRATION_PATTERN
                enableLights(true)
                lightColor = 0xFFC84B1D.toInt()
                setShowBadge(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                if (soundUri != null) {
                    val attrs = AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(usage)
                        .build()
                    setSound(soundUri, attrs)
                } else {
                    setSound(null, null)
                }
            }
            nm.createNotificationChannel(channel)
        }

        createOrderChannel(
            id = CHANNEL_NOTIFICATION,
            nameSuffix = "",
            soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            usage = AudioAttributes.USAGE_NOTIFICATION,
        )
        createOrderChannel(
            id = CHANNEL_RINGTONE,
            nameSuffix = "Ring",
            soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            usage = AudioAttributes.USAGE_NOTIFICATION_RINGTONE,
        )
        createOrderChannel(
            id = CHANNEL_ALARM,
            nameSuffix = "Alarm",
            soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
            usage = AudioAttributes.USAGE_ALARM,
        )
        createOrderChannel(
            id = CHANNEL_SILENT,
            nameSuffix = "Silent",
            soundUri = null,
            usage = AudioAttributes.USAGE_NOTIFICATION,
        )

        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            context.getString(R.string.channel_monitor_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.channel_monitor_desc)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        nm.createNotificationChannel(monitorChannel)
    }

    fun hasNotificationPermission(): Boolean {
        val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        return runtimeGranted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun shouldAccept(title: String, body: String, source: AlertSource): Boolean {
        if (source == AlertSource.TEST_ALERT) return true
        val now = System.currentTimeMillis()
        // Prune expired entries occasionally
        if (recentSignatures.size > 60) {
            recentSignatures.entries.removeIf { now - it.value > DEDUP_WINDOW_MS * 2 }
        }
        val key = "${title.trim().lowercase()}|${body.trim().lowercase()}"
        val last = recentSignatures[key]
        if (last != null && now - last < DEDUP_WINDOW_MS) {
            return false
        }
        recentSignatures[key] = now
        return true
    }

    fun postOrderNotification(
        title: String,
        body: String,
        source: AlertSource,
        settings: AppSettings,
    ) {
        ensureChannels()

        if (settings.soundEnabled && source == AlertSource.TEST_ALERT) {
            playShortChime(settings.alertTone)
        }
        if (settings.vibrateEnabled) {
            triggerVibration()
        }

        if (!hasNotificationPermission()) return

        val channelId = when {
            !settings.soundEnabled -> CHANNEL_SILENT
            settings.alertTone == AlertTone.ALARM -> CHANNEL_ALARM
            settings.alertTone == AlertTone.RINGTONE -> CHANNEL_RINGTONE
            else -> CHANNEL_NOTIFICATION
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, TAB_SHOP)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPendingIntent = PendingIntent.getActivity(
            context,
            notificationIdCounter.get(),
            openIntent,
            pendingFlags,
        )

        val safeTitle = title.trim().ifEmpty { "New Food Order" }
        val safeBody = body.trim().ifEmpty { "Tap to open the shop portal and prepare this order." }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_order_bell)
            .setContentTitle(safeTitle)
            .setContentText(safeBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(safeBody))
            .setSubText(source.label)
            .setColor(0xFFC84B1D.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .addAction(
                R.drawable.ic_stat_order_bell,
                context.getString(R.string.notif_action_open_shop),
                openPendingIntent,
            )

        if (!settings.vibrateEnabled) {
            builder.setVibrate(longArrayOf(0L))
        } else {
            builder.setVibrate(ORDER_VIBRATION_PATTERN)
        }

        if (!settings.soundEnabled) {
            builder.setSilent(true)
        }

        val notificationId = notificationIdCounter.incrementAndGet()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked between check and post
        }
    }

    private fun playShortChime(tone: AlertTone) {
        try {
            val type = when (tone) {
                AlertTone.NOTIFICATION -> RingtoneManager.TYPE_NOTIFICATION
                AlertTone.RINGTONE -> RingtoneManager.TYPE_RINGTONE
                AlertTone.ALARM -> RingtoneManager.TYPE_ALARM
            }
            val uri = RingtoneManager.getDefaultUri(type)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) {
                val ringtone = RingtoneManager.getRingtone(context, uri)
                ringtone?.play()
            }
        } catch (_: Exception) {
            // Ignore audio errors on headless devices
        }
    }

    @Suppress("DEPRECATION")
    private fun triggerVibration() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(ORDER_VIBRATION_PATTERN, -1)
                )
            } else {
                vibrator.vibrate(ORDER_VIBRATION_PATTERN, -1)
            }
        } catch (_: Exception) {
            // Ignore on devices without vibrator
        }
    }
}
