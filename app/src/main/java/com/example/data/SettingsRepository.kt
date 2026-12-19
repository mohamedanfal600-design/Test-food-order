package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "anfal_orders_settings"
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SHOP_URL = stringPreferencesKey("shop_url")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val VIBRATE_ENABLED = booleanPreferencesKey("vibrate_enabled")
        val POPUP_BANNER_ENABLED = booleanPreferencesKey("popup_banner_enabled")
        val ALERT_TONE = stringPreferencesKey("alert_tone")
        val WEB_BRIDGE_ENABLED = booleanPreferencesKey("web_bridge_enabled")
        val DOM_WATCH_ENABLED = booleanPreferencesKey("dom_watch_enabled")
        val AUDIO_WATCH_ENABLED = booleanPreferencesKey("audio_watch_enabled")
        val TITLE_WATCH_ENABLED = booleanPreferencesKey("title_watch_enabled")
        val ORDER_KEYWORDS = stringPreferencesKey("order_keywords")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val BACKGROUND_MONITOR_ENABLED = booleanPreferencesKey("background_monitor_enabled")
        val TEXT_ZOOM_PERCENT = intPreferencesKey("text_zoom_percent")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            shopUrl = prefs[Keys.SHOP_URL] ?: ShopConstants.DEFAULT_SHOP_URL,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            vibrateEnabled = prefs[Keys.VIBRATE_ENABLED] ?: true,
            popupBannerEnabled = prefs[Keys.POPUP_BANNER_ENABLED] ?: true,
            alertTone = AlertTone.fromId(prefs[Keys.ALERT_TONE]),
            webNotificationBridgeEnabled = prefs[Keys.WEB_BRIDGE_ENABLED] ?: true,
            domOrderWatchEnabled = prefs[Keys.DOM_WATCH_ENABLED] ?: true,
            audioBellWatchEnabled = prefs[Keys.AUDIO_WATCH_ENABLED] ?: true,
            titleWatchEnabled = prefs[Keys.TITLE_WATCH_ENABLED] ?: true,
            orderKeywords = prefs[Keys.ORDER_KEYWORDS] ?: ShopConstants.DEFAULT_KEYWORDS,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            backgroundMonitorEnabled = prefs[Keys.BACKGROUND_MONITOR_ENABLED] ?: false,
            textZoomPercent = (prefs[Keys.TEXT_ZOOM_PERCENT] ?: 100).coerceIn(80, 140),
        )
    }

    suspend fun updateShopUrl(url: String) {
        context.settingsDataStore.edit { it[Keys.SHOP_URL] = url.trim() }
    }

    suspend fun updateSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun updateVibrateEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.VIBRATE_ENABLED] = enabled }
    }

    suspend fun updatePopupBannerEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.POPUP_BANNER_ENABLED] = enabled }
    }

    suspend fun updateAlertTone(tone: AlertTone) {
        context.settingsDataStore.edit { it[Keys.ALERT_TONE] = tone.id }
    }

    suspend fun updateWebBridgeEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.WEB_BRIDGE_ENABLED] = enabled }
    }

    suspend fun updateDomWatchEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DOM_WATCH_ENABLED] = enabled }
    }

    suspend fun updateAudioWatchEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUDIO_WATCH_ENABLED] = enabled }
    }

    suspend fun updateTitleWatchEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.TITLE_WATCH_ENABLED] = enabled }
    }

    suspend fun updateOrderKeywords(keywords: String) {
        context.settingsDataStore.edit { it[Keys.ORDER_KEYWORDS] = keywords }
    }

    suspend fun updateKeepScreenAwake(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.KEEP_SCREEN_AWAKE] = enabled }
    }

    suspend fun updateBackgroundMonitorEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.BACKGROUND_MONITOR_ENABLED] = enabled }
    }

    suspend fun updateTextZoomPercent(zoom: Int) {
        context.settingsDataStore.edit { it[Keys.TEXT_ZOOM_PERCENT] = zoom.coerceIn(80, 140) }
    }
}
