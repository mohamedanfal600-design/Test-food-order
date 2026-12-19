package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.notifications.OrderNotificationManager
import com.example.ui.components.OrderBannerOverlay
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopPortalScreen
import com.example.ui.theme.AnfalOrdersTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.MainViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNotificationIntent(intent)

        setContent {
            AnfalOrdersTheme {
                AnfalOrdersRoot(
                    viewModel = viewModel,
                    onApplyKeepScreenAwake = { keepAwake ->
                        if (keepAwake) {
                            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        } else {
                            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshNotificationPermission()
    }

    private fun handleNotificationIntent(intent: Intent?) {
        when (intent?.getStringExtra(OrderNotificationManager.EXTRA_OPEN_TAB)) {
            OrderNotificationManager.TAB_ALERTS -> viewModel.selectTab(AppTab.ALERTS)
            OrderNotificationManager.TAB_SHOP -> viewModel.selectTab(AppTab.SHOP)
        }
    }
}

@Composable
private fun AnfalOrdersRoot(
    viewModel: MainViewModel,
    onApplyKeepScreenAwake: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val alerts by viewModel.allAlerts.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val alertFilter by viewModel.alertFilter.collectAsStateWithLifecycle()
    val hasNotificationPermission by viewModel.hasNotificationPermission.collectAsStateWithLifecycle()
    val activeBanner by viewModel.activeBanner.collectAsStateWithLifecycle()
    val webState by viewModel.webState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshNotificationPermission()
    }

    // Request runtime notification permission gracefully on first launch (Android 13+)
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Sync FLAG_KEEP_SCREEN_ON for kitchen display use
    DisposableEffect(settings.keepScreenAwake) {
        onApplyKeepScreenAwake(settings.keepScreenAwake)
        onDispose { onApplyKeepScreenAwake(false) }
    }

    // Pressing Back on Alerts or Settings returns to Shop portal
    BackHandler(enabled = currentTab != AppTab.SHOP) {
        viewModel.selectTab(AppTab.SHOP)
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            context.startActivity(intent)
        }
    }

    val openSystemNotificationSettings: () -> Unit = {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        NavigationBarItem(
                            selected = currentTab == AppTab.SHOP,
                            onClick = { viewModel.selectTab(AppTab.SHOP) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.SHOP) {
                                        Icons.Rounded.Storefront
                                    } else {
                                        Icons.Outlined.Storefront
                                    },
                                    contentDescription = stringResource(R.string.nav_shop),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_shop)) },
                            modifier = Modifier.testTag("nav_shop"),
                        )
                        NavigationBarItem(
                            selected = currentTab == AppTab.ALERTS,
                            onClick = { viewModel.selectTab(AppTab.ALERTS) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            ) {
                                                Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.ALERTS) {
                                            Icons.Rounded.Notifications
                                        } else {
                                            Icons.Outlined.Notifications
                                        },
                                        contentDescription = stringResource(R.string.nav_alerts),
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.nav_alerts)) },
                            modifier = Modifier.testTag("nav_alerts"),
                        )
                        NavigationBarItem(
                            selected = currentTab == AppTab.SETTINGS,
                            onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.SETTINGS) {
                                        Icons.Rounded.Settings
                                    } else {
                                        Icons.Outlined.Settings
                                    },
                                    contentDescription = stringResource(R.string.nav_settings),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_settings)) },
                            modifier = Modifier.testTag("nav_settings"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        NavigationRailItem(
                            selected = currentTab == AppTab.SHOP,
                            onClick = { viewModel.selectTab(AppTab.SHOP) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.SHOP) {
                                        Icons.Rounded.Storefront
                                    } else {
                                        Icons.Outlined.Storefront
                                    },
                                    contentDescription = stringResource(R.string.nav_shop),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_shop)) },
                            modifier = Modifier.testTag("nav_rail_shop"),
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.ALERTS,
                            onClick = { viewModel.selectTab(AppTab.ALERTS) },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            ) {
                                                Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentTab == AppTab.ALERTS) {
                                            Icons.Rounded.Notifications
                                        } else {
                                            Icons.Outlined.Notifications
                                        },
                                        contentDescription = stringResource(R.string.nav_alerts),
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.nav_alerts)) },
                            modifier = Modifier.testTag("nav_rail_alerts"),
                        )
                        NavigationRailItem(
                            selected = currentTab == AppTab.SETTINGS,
                            onClick = { viewModel.selectTab(AppTab.SETTINGS) },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == AppTab.SETTINGS) {
                                        Icons.Rounded.Settings
                                    } else {
                                        Icons.Outlined.Settings
                                    },
                                    contentDescription = stringResource(R.string.nav_settings),
                                )
                            },
                            label = { Text(stringResource(R.string.nav_settings)) },
                            modifier = Modifier.testTag("nav_rail_settings"),
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    // Keep ShopPortalScreen permanently mounted so live WebView order listeners never reload when checking Alerts or Settings
                    ShopPortalScreen(
                        settings = settings,
                        webState = webState,
                        hasNotificationPermission = hasNotificationPermission,
                        isVisible = currentTab == AppTab.SHOP,
                        onOrderDetected = viewModel::onOrderDetected,
                        onPageStarted = viewModel::onWebPageStarted,
                        onProgressChanged = viewModel::onWebProgressChanged,
                        onPageFinished = viewModel::onWebPageFinished,
                        onPageError = viewModel::onWebError,
                        onCanGoBackChanged = viewModel::updateCanGoBack,
                        onRefresh = viewModel::requestWebReload,
                        onHome = viewModel::requestWebHome,
                        onToggleKeepAwake = {
                            viewModel.updateKeepScreenAwake(!settings.keepScreenAwake)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(if (currentTab == AppTab.SHOP) 1f else 0f)
                            .alpha(if (currentTab == AppTab.SHOP) 1f else 0f),
                    )

                    if (currentTab == AppTab.ALERTS) {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(2f),
                        ) {
                            AlertsScreen(
                                alerts = alerts,
                                unreadCount = unreadCount,
                                selectedFilter = alertFilter,
                                onSelectFilter = viewModel::selectAlertFilter,
                                onSendTestAlert = viewModel::triggerTestOrderAlert,
                                onMarkRead = viewModel::markAlertRead,
                                onMarkAllRead = viewModel::markAllAlertsRead,
                                onDeleteAlert = viewModel::deleteAlert,
                                onClearAll = viewModel::clearAllAlerts,
                                onOpenShop = { viewModel.selectTab(AppTab.SHOP) },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    if (currentTab == AppTab.SETTINGS) {
                        androidx.compose.material3.Surface(
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier
                                .fillMaxSize()
                                .zIndex(2f),
                        ) {
                            SettingsScreen(
                                settings = settings,
                                hasNotificationPermission = hasNotificationPermission,
                                onRequestPermission = requestNotificationPermission,
                                onOpenAppNotificationSettings = openSystemNotificationSettings,
                                onSoundChanged = viewModel::updateSoundEnabled,
                                onVibrateChanged = viewModel::updateVibrateEnabled,
                                onPopupBannerChanged = viewModel::updatePopupBannerEnabled,
                                onToneChanged = viewModel::updateAlertTone,
                                onSendTestAlert = viewModel::triggerTestOrderAlert,
                                onWebBridgeChanged = viewModel::updateWebBridgeEnabled,
                                onDomWatchChanged = viewModel::updateDomWatchEnabled,
                                onAudioWatchChanged = viewModel::updateAudioWatchEnabled,
                                onTitleWatchChanged = viewModel::updateTitleWatchEnabled,
                                onKeywordsChanged = viewModel::updateOrderKeywords,
                                onKeepAwakeChanged = viewModel::updateKeepScreenAwake,
                                onBackgroundMonitorChanged = viewModel::updateBackgroundMonitorEnabled,
                                onTextZoomChanged = viewModel::updateTextZoomPercent,
                                onSaveShopUrl = viewModel::updateShopUrl,
                                onResetShopUrl = viewModel::resetShopUrlToDefault,
                                onClearCache = viewModel::requestClearCache,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    // Floating heads-up food order banner across tabs
                    OrderBannerOverlay(
                        banner = activeBanner,
                        onViewOrder = {
                            activeBanner?.let { viewModel.markAlertRead(it.id) }
                            viewModel.dismissBanner()
                            viewModel.selectTab(AppTab.SHOP)
                        },
                        onDismiss = viewModel::dismissBanner,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(10f),
                    )
                }
            }
        }
    }
}
