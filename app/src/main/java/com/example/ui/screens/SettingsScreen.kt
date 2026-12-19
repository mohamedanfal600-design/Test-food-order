package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AlertTone
import com.example.data.AppSettings
import com.example.data.ShopConstants
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasNotificationPermission: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppNotificationSettings: () -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onVibrateChanged: (Boolean) -> Unit,
    onPopupBannerChanged: (Boolean) -> Unit,
    onToneChanged: (AlertTone) -> Unit,
    onSendTestAlert: () -> Unit,
    onWebBridgeChanged: (Boolean) -> Unit,
    onDomWatchChanged: (Boolean) -> Unit,
    onAudioWatchChanged: (Boolean) -> Unit,
    onTitleWatchChanged: (Boolean) -> Unit,
    onKeywordsChanged: (String) -> Unit,
    onKeepAwakeChanged: (Boolean) -> Unit,
    onBackgroundMonitorChanged: (Boolean) -> Unit,
    onTextZoomChanged: (Int) -> Unit,
    onSaveShopUrl: (String) -> Boolean,
    onResetShopUrl: () -> Unit,
    onClearCache: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var keywordsDraft by remember(settings.orderKeywords) { mutableStateOf(settings.orderKeywords) }
    var urlDraft by remember(settings.shopUrl) { mutableStateOf(settings.shopUrl) }
    var urlError by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            kotlinx.coroutines.delay(2500L)
            feedbackMessage = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            item {
                Column {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Transient confirmation pill
            if (feedbackMessage != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = feedbackMessage.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // Notification Permission Status Card
            item {
                if (!hasNotificationPermission) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(R.string.settings_perm_needed_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Text(
                                text = stringResource(R.string.settings_perm_needed_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onRequestPermission,
                                    modifier = Modifier.testTag("settings_enable_notif_button"),
                                ) {
                                    Text(stringResource(R.string.settings_perm_enable))
                                }
                                TextButton(onClick = onOpenAppNotificationSettings) {
                                    Text(stringResource(R.string.settings_perm_open_settings))
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_perm_granted),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
            }

            // Order Notifications Section
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_alerts)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_sound_title),
                        subtitle = stringResource(R.string.settings_sound_subtitle),
                        checked = settings.soundEnabled,
                        onCheckedChange = onSoundChanged,
                        testTag = "switch_sound",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_vibrate_title),
                        subtitle = stringResource(R.string.settings_vibrate_subtitle),
                        checked = settings.vibrateEnabled,
                        onCheckedChange = onVibrateChanged,
                        testTag = "switch_vibrate",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_popup_title),
                        subtitle = stringResource(R.string.settings_popup_subtitle),
                        checked = settings.popupBannerEnabled,
                        onCheckedChange = onPopupBannerChanged,
                        testTag = "switch_popup",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_tone_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AlertTone.entries.forEach { tone ->
                                FilterChip(
                                    selected = settings.alertTone == tone,
                                    onClick = { onToneChanged(tone) },
                                    label = {
                                        Text(
                                            text = tone.label.substringBefore(' '),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("tone_${tone.id}"),
                                )
                            }
                        }
                    }
                    Button(
                        onClick = onSendTestAlert,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                            .testTag("settings_test_alert_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_send_test))
                    }
                }
            }

            // Smart Detection Section
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_detection)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_web_bridge_title),
                        subtitle = stringResource(R.string.settings_web_bridge_subtitle),
                        checked = settings.webNotificationBridgeEnabled,
                        onCheckedChange = onWebBridgeChanged,
                        testTag = "switch_web_bridge",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_dom_watch_title),
                        subtitle = stringResource(R.string.settings_dom_watch_subtitle),
                        checked = settings.domOrderWatchEnabled,
                        onCheckedChange = onDomWatchChanged,
                        testTag = "switch_dom_watch",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_audio_watch_title),
                        subtitle = stringResource(R.string.settings_audio_watch_subtitle),
                        checked = settings.audioBellWatchEnabled,
                        onCheckedChange = onAudioWatchChanged,
                        testTag = "switch_audio_watch",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_title_watch_title),
                        subtitle = stringResource(R.string.settings_title_watch_subtitle),
                        checked = settings.titleWatchEnabled,
                        onCheckedChange = onTitleWatchChanged,
                        testTag = "switch_title_watch",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = keywordsDraft,
                            onValueChange = { keywordsDraft = it },
                            label = { Text(stringResource(R.string.settings_keywords_label)) },
                            supportingText = { Text(stringResource(R.string.settings_keywords_hint)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_keywords"),
                            shape = RoundedCornerShape(14.dp),
                            maxLines = 2,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    keywordsDraft = ShopConstants.DEFAULT_KEYWORDS
                                    onKeywordsChanged(ShopConstants.DEFAULT_KEYWORDS)
                                    feedbackMessage = "Default keywords restored"
                                },
                                modifier = Modifier.testTag("reset_keywords_button"),
                            ) {
                                Text(stringResource(R.string.settings_reset_url))
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    onKeywordsChanged(keywordsDraft.trim())
                                    feedbackMessage = "Order keywords saved"
                                },
                                modifier = Modifier.testTag("save_keywords_button"),
                            ) {
                                Text("Save")
                            }
                        }
                    }
                }
            }

            // Kitchen Display Section
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_kitchen)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_keep_awake_title),
                        subtitle = stringResource(R.string.settings_keep_awake_subtitle),
                        checked = settings.keepScreenAwake,
                        onCheckedChange = onKeepAwakeChanged,
                        testTag = "switch_keep_awake",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_bg_monitor_title),
                        subtitle = stringResource(R.string.settings_bg_monitor_subtitle),
                        checked = settings.backgroundMonitorEnabled,
                        onCheckedChange = onBackgroundMonitorChanged,
                        testTag = "switch_bg_monitor",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_zoom_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${settings.textZoomPercent}%",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Slider(
                            value = settings.textZoomPercent.toFloat(),
                            onValueChange = { onTextZoomChanged(it.roundToInt()) },
                            valueRange = 80f..140f,
                            steps = 5,
                            modifier = Modifier.testTag("slider_text_zoom"),
                        )
                    }
                }
            }

            // Shop Connection Section
            item {
                SettingsGroupCard(title = stringResource(R.string.settings_section_shop)) {
                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = {
                            urlDraft = it
                            urlError = false
                        },
                        label = { Text(stringResource(R.string.settings_url_label)) },
                        isError = urlError,
                        supportingText = if (urlError) {
                            { Text(stringResource(R.string.settings_url_invalid)) }
                        } else {
                            { Text("ID: ${ShopConstants.extractShopId(urlDraft)}") }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_shop_url"),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = {
                                val saved = onSaveShopUrl(urlDraft)
                                if (saved) {
                                    urlError = false
                                    feedbackMessage = "Shop URL saved and reloading"
                                } else {
                                    urlError = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_url_button"),
                        ) {
                            Text(stringResource(R.string.settings_save_url))
                        }
                        OutlinedButton(
                            onClick = {
                                urlDraft = ShopConstants.DEFAULT_SHOP_URL
                                urlError = false
                                onResetShopUrl()
                                feedbackMessage = "Default shop URL restored"
                            },
                            modifier = Modifier.testTag("reset_url_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.settings_reset_url))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onClearCache()
                            feedbackMessage = "Web cache cleared and refreshing"
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("clear_cache_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CleaningServices,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_clear_cache))
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun SettingsGroupCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            content()
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
