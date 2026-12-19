package com.example.data

import android.net.Uri

object ShopConstants {
    const val DEFAULT_SHOP_URL =
        "https://anfalapps.in/hotel/shop.html?shop=shop_1797528523347&key=562138"
    const val DEFAULT_KEYWORDS =
        "new order,order received,incoming order,pending order,order placed,kitchen order,token #"

    fun extractShopId(url: String): String {
        return try {
            Uri.parse(url).getQueryParameter("shop")?.takeIf { it.isNotBlank() } ?: "Shop Portal"
        } catch (_: Exception) {
            "Shop Portal"
        }
    }

    fun isValidShopUrl(url: String): Boolean {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return false
        val uri = try {
            Uri.parse(trimmed)
        } catch (_: Exception) {
            return false
        }
        val scheme = uri.scheme?.lowercase()
        return (scheme == "https" || scheme == "http") && !uri.host.isNullOrBlank()
    }
}

enum class AlertTone(val id: String, val label: String) {
    NOTIFICATION("notification", "Standard Chime"),
    RINGTONE("ringtone", "Kitchen Ring"),
    ALARM("alarm", "Urgent Alarm");

    companion object {
        fun fromId(id: String?): AlertTone =
            entries.firstOrNull { it.id == id } ?: NOTIFICATION
    }
}

data class AppSettings(
    val shopUrl: String = ShopConstants.DEFAULT_SHOP_URL,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val popupBannerEnabled: Boolean = true,
    val alertTone: AlertTone = AlertTone.NOTIFICATION,
    val webNotificationBridgeEnabled: Boolean = true,
    val domOrderWatchEnabled: Boolean = true,
    val audioBellWatchEnabled: Boolean = true,
    val titleWatchEnabled: Boolean = true,
    val orderKeywords: String = ShopConstants.DEFAULT_KEYWORDS,
    val keepScreenAwake: Boolean = true,
    val backgroundMonitorEnabled: Boolean = false,
    val textZoomPercent: Int = 100,
)
