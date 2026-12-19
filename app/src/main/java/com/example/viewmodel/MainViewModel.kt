package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AnfalOrdersApp
import com.example.data.AlertSource
import com.example.data.AlertTone
import com.example.data.AppSettings
import com.example.data.OrderAlertEntity
import com.example.data.ShopConstants
import com.example.service.OrderMonitorService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    SHOP,
    ALERTS,
    SETTINGS,
}

enum class AlertFilter {
    ALL,
    UNREAD,
}

data class ActiveOrderBanner(
    val id: Long,
    val title: String,
    val body: String,
    val source: String,
)

data class WebViewUiState(
    val isLoading: Boolean = true,
    val progress: Int = 0,
    val hasError: Boolean = false,
    val errorDescription: String = "",
    val pageTitle: String = "",
    val canGoBack: Boolean = false,
    val reloadCounter: Int = 0,
    val homeCounter: Int = 0,
    val clearCacheCounter: Int = 0,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as AnfalOrdersApp
    private val alertRepository = app.orderAlertRepository
    private val settingsRepository = app.settingsRepository
    private val notificationManager = app.notificationManager

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AppSettings(),
    )

    val allAlerts: StateFlow<List<OrderAlertEntity>> = alertRepository.allAlerts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val unreadCount: StateFlow<Int> = alertRepository.unreadCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0,
    )

    private val _currentTab = MutableStateFlow(AppTab.SHOP)
    val currentTab: StateFlow<AppTab> = _currentTab.asStateFlow()

    private val _alertFilter = MutableStateFlow(AlertFilter.ALL)
    val alertFilter: StateFlow<AlertFilter> = _alertFilter.asStateFlow()

    private val _hasNotificationPermission = MutableStateFlow(
        notificationManager.hasNotificationPermission()
    )
    val hasNotificationPermission: StateFlow<Boolean> = _hasNotificationPermission.asStateFlow()

    private val _activeBanner = MutableStateFlow<ActiveOrderBanner?>(null)
    val activeBanner: StateFlow<ActiveOrderBanner?> = _activeBanner.asStateFlow()

    private val _webState = MutableStateFlow(WebViewUiState())
    val webState: StateFlow<WebViewUiState> = _webState.asStateFlow()

    private var bannerAutoDismissJob: Job? = null

    fun selectTab(tab: AppTab) {
        _currentTab.value = tab
    }

    fun selectAlertFilter(filter: AlertFilter) {
        _alertFilter.value = filter
    }

    fun refreshNotificationPermission() {
        _hasNotificationPermission.value = notificationManager.hasNotificationPermission()
    }

    fun onOrderDetected(
        title: String,
        body: String,
        source: AlertSource,
        url: String = "",
    ) {
        if (!notificationManager.shouldAccept(title, body, source)) return
        val currentSettings = settings.value
        viewModelScope.launch {
            val insertedId = alertRepository.recordAlert(
                title = title,
                body = body,
                source = source,
                url = url.ifEmpty { currentSettings.shopUrl },
            )
            notificationManager.postOrderNotification(
                title = title,
                body = body,
                source = source,
                settings = currentSettings,
            )
            if (currentSettings.popupBannerEnabled) {
                showBanner(
                    ActiveOrderBanner(
                        id = insertedId,
                        title = title,
                        body = body,
                        source = source.label,
                    )
                )
            }
        }
    }

    fun triggerTestOrderAlert() {
        val sampleNumber = (101..999).random()
        onOrderDetected(
            title = "New Food Order #$sampleNumber",
            body = "2x Chicken Biryani, 1x Fresh Lime Soda — Counter pickup",
            source = AlertSource.TEST_ALERT,
        )
    }

    private fun showBanner(banner: ActiveOrderBanner) {
        bannerAutoDismissJob?.cancel()
        _activeBanner.value = banner
        bannerAutoDismissJob = viewModelScope.launch {
            delay(6500L)
            if (_activeBanner.value?.id == banner.id) {
                _activeBanner.value = null
            }
        }
    }

    fun dismissBanner() {
        bannerAutoDismissJob?.cancel()
        _activeBanner.value = null
    }

    fun markAlertRead(id: Long) {
        viewModelScope.launch { alertRepository.markRead(id) }
    }

    fun markAllAlertsRead() {
        viewModelScope.launch { alertRepository.markAllRead() }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { alertRepository.deleteById(id) }
    }

    fun clearAllAlerts() {
        viewModelScope.launch { alertRepository.clearAll() }
    }

    // WebView UI state updates
    fun onWebPageStarted() {
        _webState.update { it.copy(isLoading = true, hasError = false, errorDescription = "") }
    }

    fun onWebProgressChanged(progress: Int) {
        _webState.update { it.copy(progress = progress, isLoading = progress < 100) }
    }

    fun onWebPageFinished(title: String, canGoBack: Boolean) {
        _webState.update {
            it.copy(
                isLoading = false,
                progress = 100,
                pageTitle = title,
                canGoBack = canGoBack,
            )
        }
    }

    fun onWebError(description: String) {
        _webState.update {
            it.copy(
                isLoading = false,
                hasError = true,
                errorDescription = description,
            )
        }
    }

    fun updateCanGoBack(canGoBack: Boolean) {
        _webState.update { it.copy(canGoBack = canGoBack) }
    }

    fun requestWebReload() {
        _webState.update { it.copy(hasError = false, reloadCounter = it.reloadCounter + 1) }
    }

    fun requestWebHome() {
        _webState.update { it.copy(hasError = false, homeCounter = it.homeCounter + 1) }
    }

    fun requestClearCache() {
        _webState.update { it.copy(clearCacheCounter = it.clearCacheCounter + 1) }
    }

    // Settings updates
    fun updateSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSoundEnabled(enabled) }
    }

    fun updateVibrateEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateVibrateEnabled(enabled) }
    }

    fun updatePopupBannerEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updatePopupBannerEnabled(enabled) }
    }

    fun updateAlertTone(tone: AlertTone) {
        viewModelScope.launch { settingsRepository.updateAlertTone(tone) }
    }

    fun updateWebBridgeEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateWebBridgeEnabled(enabled) }
    }

    fun updateDomWatchEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateDomWatchEnabled(enabled) }
    }

    fun updateAudioWatchEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateAudioWatchEnabled(enabled) }
    }

    fun updateTitleWatchEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateTitleWatchEnabled(enabled) }
    }

    fun updateOrderKeywords(keywords: String) {
        viewModelScope.launch { settingsRepository.updateOrderKeywords(keywords) }
    }

    fun updateKeepScreenAwake(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateKeepScreenAwake(enabled) }
    }

    fun updateTextZoomPercent(zoom: Int) {
        viewModelScope.launch { settingsRepository.updateTextZoomPercent(zoom) }
    }

    fun updateBackgroundMonitorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateBackgroundMonitorEnabled(enabled)
            if (enabled) {
                OrderMonitorService.start(app)
            } else {
                OrderMonitorService.stop(app)
            }
        }
    }

    fun updateShopUrl(url: String): Boolean {
        if (!ShopConstants.isValidShopUrl(url)) return false
        viewModelScope.launch {
            settingsRepository.updateShopUrl(url.trim())
            _webState.update { it.copy(hasError = false, homeCounter = it.homeCounter + 1) }
        }
        return true
    }

    fun resetShopUrlToDefault() {
        viewModelScope.launch {
            settingsRepository.updateShopUrl(ShopConstants.DEFAULT_SHOP_URL)
            _webState.update { it.copy(hasError = false, homeCounter = it.homeCounter + 1) }
        }
    }
}
