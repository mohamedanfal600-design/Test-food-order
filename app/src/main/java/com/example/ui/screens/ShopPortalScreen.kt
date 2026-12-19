package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.AlertDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.AlertSource
import com.example.data.AppSettings
import com.example.data.ShopConstants
import com.example.viewmodel.WebViewUiState
import com.example.webview.OrderBridge
import com.example.webview.OrderDetectorScript

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ShopPortalScreen(
    settings: AppSettings,
    webState: WebViewUiState,
    hasNotificationPermission: Boolean,
    isVisible: Boolean,
    onOrderDetected: (title: String, body: String, source: AlertSource, url: String) -> Unit,
    onPageStarted: () -> Unit,
    onProgressChanged: (Int) -> Unit,
    onPageFinished: (title: String, canGoBack: Boolean) -> Unit,
    onPageError: (String) -> Unit,
    onCanGoBackChanged: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onHome: () -> Unit,
    onToggleKeepAwake: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val latestSettings by rememberUpdatedState(settings)
    val latestPermission by rememberUpdatedState(hasNotificationPermission)
    val latestOnOrder by rememberUpdatedState(onOrderDetected)

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var filePathCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    var handledReload by remember { mutableIntStateOf(webState.reloadCounter) }
    var handledHome by remember { mutableIntStateOf(webState.homeCounter) }
    var handledClearCache by remember { mutableIntStateOf(webState.clearCacheCounter) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        filePathCallback?.onReceiveValue(if (uris.isNotEmpty()) uris.toTypedArray() else null)
        filePathCallback = null
    }

    // Handle back button inside WebView when Shop tab is visible
    BackHandler(enabled = isVisible && webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
        onCanGoBackChanged(webViewRef?.canGoBack() == true)
    }

    // Trigger reload / home / cache clear cleanly
    LaunchedEffect(webState.reloadCounter) {
        if (webState.reloadCounter != handledReload) {
            handledReload = webState.reloadCounter
            webViewRef?.reload()
        }
    }
    LaunchedEffect(webState.homeCounter, settings.shopUrl) {
        if (webState.homeCounter != handledHome) {
            handledHome = webState.homeCounter
            webViewRef?.loadUrl(settings.shopUrl)
        }
    }
    LaunchedEffect(webState.clearCacheCounter) {
        if (webState.clearCacheCounter != handledClearCache) {
            handledClearCache = webState.clearCacheCounter
            webViewRef?.clearCache(true)
            webViewRef?.reload()
        }
    }

    // Live-sync detection config & zoom level without reloading the page
    LaunchedEffect(
        settings.textZoomPercent,
        settings.webNotificationBridgeEnabled,
        settings.domOrderWatchEnabled,
        settings.audioBellWatchEnabled,
        settings.titleWatchEnabled,
        settings.orderKeywords,
        hasNotificationPermission,
    ) {
        webViewRef?.let { wv ->
            wv.settings.textZoom = settings.textZoomPercent
            val script = OrderDetectorScript.buildInjectionScript(settings, hasNotificationPermission)
            wv.evaluateJavascript(script, null)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    val shopIdLabel = remember(settings.shopUrl) {
        ShopConstants.extractShopId(settings.shopUrl)
    }
    val alertsLive = hasNotificationPermission && (
        settings.webNotificationBridgeEnabled ||
            settings.domOrderWatchEnabled ||
            settings.audioBellWatchEnabled ||
            settings.titleWatchEnabled
        )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Compact Kitchen Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            tonalElevation = 1.dp,
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.shop_portal_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (alertsLive) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.tertiaryContainer
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (alertsLive) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.tertiary
                                            }
                                        ),
                                )
                                Text(
                                    text = if (alertsLive) {
                                        stringResource(R.string.shop_live_status)
                                    } else {
                                        stringResource(R.string.shop_paused_status)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (alertsLive) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                )
                            }
                        }
                    }
                    Text(
                        text = shopIdLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onToggleKeepAwake,
                    modifier = Modifier.testTag("shop_keep_awake_button"),
                ) {
                    Icon(
                        imageVector = if (settings.keepScreenAwake) {
                            Icons.Rounded.WbSunny
                        } else {
                            Icons.Outlined.WbSunny
                        },
                        contentDescription = stringResource(
                            if (settings.keepScreenAwake) {
                                R.string.shop_keep_awake_on
                            } else {
                                R.string.shop_keep_awake_off
                            }
                        ),
                        tint = if (settings.keepScreenAwake) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("shop_home_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Home,
                        contentDescription = stringResource(R.string.shop_home),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("shop_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.shop_refresh),
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }

        // Thin loading bar
        AnimatedVisibility(
            visible = webState.isLoading && !webState.hasError,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            LinearProgressIndicator(
                progress = { (webState.progress.coerceIn(0, 100)) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
            )
        }

        // Main WebView Container with Offline Fallback Overlay
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("shop_webview"),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        isFocusable = true
                        isFocusableInTouchMode = true

                        val webView = this
                        webView.settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            builtInZoomControls = true
                            displayZoomControls = false
                            setSupportZoom(true)
                            mediaPlaybackRequiresUserGesture = false
                            cacheMode = WebSettings.LOAD_DEFAULT
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            textZoom = latestSettings.textZoomPercent
                            allowFileAccess = false
                            allowContentAccess = true
                            javaScriptCanOpenWindowsAutomatically = true
                        }

                        CookieManager.getInstance().apply {
                            setAcceptCookie(true)
                            setAcceptThirdPartyCookies(webView, true)
                        }

                        val bridge = OrderBridge(
                            isPermissionGranted = { latestPermission },
                            onOrderDetected = { title, body, source, url ->
                                post {
                                    latestOnOrder(title, body, source, url)
                                }
                            },
                        )
                        addJavascriptInterface(bridge, "AndroidOrderBridge")

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                onPageStarted()
                                view?.evaluateJavascript(
                                    OrderDetectorScript.buildInjectionScript(
                                        latestSettings,
                                        latestPermission,
                                    ),
                                    null,
                                )
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                view?.evaluateJavascript(
                                    OrderDetectorScript.buildInjectionScript(
                                        latestSettings,
                                        latestPermission,
                                    ),
                                    null,
                                )
                                onPageFinished(
                                    view?.title.orEmpty(),
                                    view?.canGoBack() == true,
                                )
                                CookieManager.getInstance().flush()
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?,
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    onPageError(error?.description?.toString().orEmpty())
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?,
                            ): Boolean {
                                val targetUri = request?.url ?: return false
                                val scheme = targetUri.scheme?.lowercase().orEmpty()
                                val host = targetUri.host?.lowercase().orEmpty()

                                if (scheme == "http" || scheme == "https") {
                                    val isWhatsApp = host.contains("wa.me") ||
                                        host.contains("api.whatsapp.com")
                                    if (!isWhatsApp) {
                                        return false
                                    }
                                }

                                return try {
                                    val intent = Intent(Intent.ACTION_VIEW, targetUri).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    ctx.startActivity(intent)
                                    true
                                } catch (_: Exception) {
                                    true
                                }
                            }
                        }

                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                onProgressChanged(newProgress)
                            }

                            override fun onReceivedTitle(view: WebView?, title: String?) {
                                super.onReceivedTitle(view, title)
                                onCanGoBackChanged(view?.canGoBack() == true)
                            }

                            override fun onPermissionRequest(request: PermissionRequest?) {
                                request?.deny()
                            }

                            override fun onShowFileChooser(
                                webView: WebView?,
                                callback: ValueCallback<Array<Uri>>?,
                                fileChooserParams: FileChooserParams?,
                            ): Boolean {
                                filePathCallback?.onReceiveValue(null)
                                filePathCallback = callback
                                return try {
                                    val mimeTypes = fileChooserParams?.acceptTypes
                                        ?.filter { it.isNotBlank() }
                                        ?.toTypedArray()
                                        ?.takeIf { it.isNotEmpty() }
                                        ?: arrayOf("image/*", "*/*")
                                    filePickerLauncher.launch(mimeTypes)
                                    true
                                } catch (_: Exception) {
                                    filePathCallback = null
                                    false
                                }
                            }

                            override fun onJsAlert(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?,
                            ): Boolean {
                                if (message == null || result == null) return false
                                AlertDialog.Builder(ctx)
                                    .setTitle(R.string.app_name)
                                    .setMessage(message)
                                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                                    .setOnCancelListener { result.cancel() }
                                    .show()
                                return true
                            }

                            override fun onJsConfirm(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                result: JsResult?,
                            ): Boolean {
                                if (message == null || result == null) return false
                                AlertDialog.Builder(ctx)
                                    .setTitle(R.string.app_name)
                                    .setMessage(message)
                                    .setPositiveButton(android.R.string.ok) { _, _ -> result.confirm() }
                                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                                    .setOnCancelListener { result.cancel() }
                                    .show()
                                return true
                            }

                            override fun onJsPrompt(
                                view: WebView?,
                                url: String?,
                                message: String?,
                                defaultValue: String?,
                                result: JsPromptResult?,
                            ): Boolean {
                                if (message == null || result == null) return false
                                val input = EditText(ctx).apply {
                                    setText(defaultValue.orEmpty())
                                }
                                AlertDialog.Builder(ctx)
                                    .setTitle(R.string.app_name)
                                    .setMessage(message)
                                    .setView(input)
                                    .setPositiveButton(android.R.string.ok) { _, _ ->
                                        result.confirm(input.text?.toString().orEmpty())
                                    }
                                    .setNegativeButton(android.R.string.cancel) { _, _ -> result.cancel() }
                                    .setOnCancelListener { result.cancel() }
                                    .show()
                                return true
                            }
                        }

                        webViewRef = this
                        loadUrl(latestSettings.shopUrl)
                    }
                },
            )

            // Warm editorial offline / connection error overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = webState.hasError,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 380.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_offline_kitchen_1797674276149),
                            contentDescription = stringResource(R.string.shop_offline_image_desc),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(24.dp)),
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = stringResource(R.string.shop_offline_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.shop_offline_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        if (webState.errorDescription.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = webState.errorDescription,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(modifier = Modifier.height(24.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier.testTag("offline_retry_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.shop_retry))
                            }
                            OutlinedButton(
                                onClick = {
                                    try {
                                        val intent = Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(settings.shopUrl),
                                        )
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                    }
                                },
                                modifier = Modifier.testTag("offline_browser_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInBrowser,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.shop_open_external))
                            }
                        }
                    }
                }
            }
        }
    }
}
