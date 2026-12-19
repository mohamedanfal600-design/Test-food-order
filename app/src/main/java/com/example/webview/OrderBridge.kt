package com.example.webview

import android.webkit.JavascriptInterface
import com.example.data.AlertSource

class OrderBridge(
    private val isPermissionGranted: () -> Boolean,
    private val onOrderDetected: (title: String, body: String, source: AlertSource, url: String) -> Unit,
) {
    @JavascriptInterface
    fun showOrderNotification(
        title: String?,
        body: String?,
        source: String?,
        url: String?,
    ) {
        val alertSource = when (source?.lowercase()) {
            "audio" -> AlertSource.AUDIO_BELL
            "title" -> AlertSource.PAGE_TITLE
            "dom" -> AlertSource.DOM_ORDER
            else -> AlertSource.WEB_NOTIFICATION
        }
        dispatch(title, body, alertSource, url)
    }

    @JavascriptInterface
    fun showNotification(title: String?, body: String?) {
        dispatch(title, body, AlertSource.WEB_NOTIFICATION, null)
    }

    @JavascriptInterface
    fun notifyOrder(title: String?, body: String?) {
        dispatch(title, body, AlertSource.WEB_NOTIFICATION, null)
    }

    @JavascriptInterface
    fun isNotificationPermissionGranted(): Boolean = isPermissionGranted()

    private fun dispatch(
        rawTitle: String?,
        rawBody: String?,
        source: AlertSource,
        rawUrl: String?,
    ) {
        val cleanTitle = rawTitle?.replace(Regex("\\s+"), " ")?.trim()?.take(120).orEmpty()
            .ifEmpty { "New Food Order" }
        val cleanBody = rawBody?.replace(Regex("\\s+"), " ")?.trim()?.take(360).orEmpty()
            .ifEmpty { "A new order update arrived in your shop portal." }
        val cleanUrl = rawUrl?.trim()?.take(500).orEmpty()
        onOrderDetected(cleanTitle, cleanBody, source, cleanUrl)
    }
}
