package com.example.service

import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.AnfalOrdersApp
import com.example.MainActivity
import com.example.R
import com.example.data.AlertSource
import com.example.data.ShopConstants
import com.example.notifications.OrderNotificationManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

class OrderMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var lastTitle: String? = null
    private var lastOrderSignal: String? = null

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    companion object {
        const val ACTION_START = "com.example.service.ACTION_START_MONITOR"
        const val ACTION_STOP = "com.example.service.ACTION_STOP_MONITOR"
        private const val MONITOR_NOTIFICATION_ID = 9001
        private const val POLL_INTERVAL_MS = 45_000L

        fun start(context: Context) {
            val intent = Intent(context, OrderMonitorService::class.java).apply {
                action = ACTION_START
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, OrderMonitorService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as AnfalOrdersApp
        if (intent?.action == ACTION_STOP) {
            serviceScope.launch {
                app.settingsRepository.updateBackgroundMonitorEnabled(false)
            }
            stopMonitoring()
            return START_NOT_STICKY
        }

        app.notificationManager.ensureChannels()
        startForegroundCompat()
        startPollingLoop(app)
        return START_STICKY
    }

    override fun onTimeout(startId: Int, fgsType: Int) {
        // Android 15+ compliance for dataSync foreground service runtime limit
        val app = application as AnfalOrdersApp
        serviceScope.launch {
            app.settingsRepository.updateBackgroundMonitorEnabled(false)
        }
        stopMonitoring()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(OrderNotificationManager.EXTRA_OPEN_TAB, OrderNotificationManager.TAB_SHOP)
        }
        val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openPendingIntent = PendingIntent.getActivity(this, 10, openIntent, pendingFlags)

        val stopIntent = Intent(this, OrderMonitorService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(this, 11, stopIntent, pendingFlags)

        val notification = NotificationCompat.Builder(this, OrderNotificationManager.CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_stat_order_bell)
            .setContentTitle(getString(R.string.service_monitor_title))
            .setContentText(getString(R.string.service_monitor_body))
            .setColor(0xFFC84B1D.toInt())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPendingIntent)
            .addAction(0, getString(R.string.service_monitor_stop), stopPendingIntent)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        ServiceCompat.startForeground(this, MONITOR_NOTIFICATION_ID, notification, fgsType)
    }

    private fun startPollingLoop(app: AnfalOrdersApp) {
        monitorJob?.cancel()
        monitorJob = serviceScope.launch {
            while (isActive) {
                try {
                    val settings = app.settingsRepository.settingsFlow.first()
                    if (ShopConstants.isValidShopUrl(settings.shopUrl)) {
                        checkShopPage(app, settings.shopUrl, settings.orderKeywords)
                    }
                } catch (_: Exception) {
                    // Network unreachable; retry next cycle silently
                }
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    private suspend fun checkShopPage(app: AnfalOrdersApp, url: String, keywordsCsv: String) {
        val request = Request.Builder()
            .url(url)
            .header("Cache-Control", "no-cache")
            .build()

        val html = httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            response.body?.string()?.take(60_000) ?: return
        }

        val titleRegex = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val currentTitle = titleRegex.find(html)?.groupValues?.get(1)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(80)
            .orEmpty()

        val keywords = keywordsCsv
            .split(',')
            .map { it.trim().lowercase() }
            .filter { it.length >= 3 }

        val plainText = html.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").lowercase()
        val matchedSnippet = keywords.firstOrNull { kw -> plainText.contains(kw) } ?: ""

        val previousTitle = lastTitle
        val previousSignal = lastOrderSignal
        lastTitle = currentTitle
        lastOrderSignal = matchedSnippet

        val titleChanged = previousTitle != null &&
            currentTitle.isNotEmpty() &&
            currentTitle != previousTitle

        val newOrderKeyword = previousSignal != null &&
            matchedSnippet.isNotEmpty() &&
            matchedSnippet != previousSignal

        if (titleChanged || newOrderKeyword) {
            val settings = app.settingsRepository.settingsFlow.first()
            val alertTitle = "New Shop Update"
            val alertBody = when {
                newOrderKeyword -> "Detected \"$matchedSnippet\" on the shop page. Tap to check orders."
                else -> "Shop title changed to: $currentTitle"
            }
            if (app.notificationManager.shouldAccept(alertTitle, alertBody, AlertSource.BACKGROUND_SYNC)) {
                app.orderAlertRepository.recordAlert(alertTitle, alertBody, AlertSource.BACKGROUND_SYNC, url)
                app.notificationManager.postOrderNotification(
                    title = alertTitle,
                    body = alertBody,
                    source = AlertSource.BACKGROUND_SYNC,
                    settings = settings,
                )
            }
        }
    }

    private fun stopMonitoring() {
        monitorJob?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }
}
