package com.happymax.fcmpushviewer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.happymax.fcmpushviewer.ui.theme.FCMPushViewerTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private data class AppHeaderMetadata(
    val appName: String,
    val packageName: String,
    val icon: Bitmap?,
    val isSystemApp: Boolean,
    val isDisabled: Boolean = false,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(
    packageName: String,
    initialAppInfo: AppInfo?,
    onBackBtnPressed: () -> Unit,
    showBackButton: Boolean = true,
) {
    val context = LocalContext.current
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    var header by remember(packageName, initialAppInfo) {
        mutableStateOf(
            if (initialAppInfo != null) {
                AppHeaderMetadata(
                    appName = initialAppInfo.appName,
                    packageName = initialAppInfo.packageName,
                    icon = initialAppInfo.icon,
                    isSystemApp = initialAppInfo.systemApp,
                    isDisabled = initialAppInfo.isDisabled,
                )
            } else {
                AppHeaderMetadata(
                    appName = packageName,
                    packageName = packageName,
                    icon = null,
                    isSystemApp = false,
                )
            },
        )
    }

    var pushSupport by remember(packageName) {
        mutableStateOf<PushSupportInfo?>(null)
    }

    LaunchedEffect(packageName) {
        val loadedHeader = if (initialAppInfo == null) {
            withContext(Dispatchers.IO) {
                loadAppHeaderMetadata(context, packageName)
            }
        } else {
            null
        }
        if (loadedHeader != null) {
            header = loadedHeader
        }

        val detected = withContext(Dispatchers.IO) {
            PushSupportDetector.detect(
                context = context,
                packageName = packageName,
                fallbackFcmSupport = initialAppInfo?.supportFCM ?: false,
            )
        }
        pushSupport = detected
    }

    val effectiveFcmSupport = pushSupport?.fcm ?: initialAppInfo?.supportFCM ?: false

    AppDetailContent(
        header = header,
        pushSupport = pushSupport,
        effectiveFcmSupport = effectiveFcmSupport,
        showBackButton = showBackButton,
        scrollBehavior = scrollBehavior,
        onBackBtnPressed = onBackBtnPressed,
        onBatterySettingsClick = { openAppBatterySettings(context, packageName) },
        onStoreReviewClick = { openAppStoreForFcmReview(context, packageName) },
        onAppInfoClick = { openAppDetailsSettings(context, packageName) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppDetailContent(
    header: AppHeaderMetadata,
    pushSupport: PushSupportInfo?,
    effectiveFcmSupport: Boolean,
    showBackButton: Boolean = true,
    scrollBehavior: androidx.compose.material3.TopAppBarScrollBehavior =
        TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState()),
    onBackBtnPressed: () -> Unit = {},
    onBatterySettingsClick: () -> Unit = {},
    onStoreReviewClick: () -> Unit = {},
    onAppInfoClick: () -> Unit = {},
) {
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.detail_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBackBtnPressed) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.toolbar_back),
                            )
                        }
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = header.packageName,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 16 }) togetherWith
                    fadeOut(tween(150))
            },
            label = "appDetailContentTransition",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { _ ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                AppHeaderCard(header = header)

                FcmSupportBannerCard(supported = effectiveFcmSupport)

                QuickActionsCard(
                    onBatterySettingsClick = onBatterySettingsClick,
                    onStoreReviewClick = onStoreReviewClick,
                    onAppInfoClick = onAppInfoClick,
                )

                OemPushSupportCard(pushSupport = pushSupport)

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailEmptyPlaceholder(
    showBackButton: Boolean = false,
    onBackBtnPressed: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.detail_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBackBtnPressed) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.toolbar_back),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    modifier = Modifier.size(72.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.cloud_done_24px),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.detail_placeholder_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(R.string.detail_placeholder_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun AppHeaderCard(header: AppHeaderMetadata) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (header.icon != null) {
                Image(
                    bitmap = header.icon.asImageBitmap(),
                    contentDescription = header.appName,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .alpha(if (header.isDisabled) 0.55f else 1f),
                )
            } else {
                Surface(
                    modifier = Modifier.size(64.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.baseline_android),
                            contentDescription = header.appName,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = header.appName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                val context = LocalContext.current
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            copyPackageNameToClipboard(context, header.packageName)
                        }
                        .padding(vertical = 2.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = header.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_content_copy_24),
                        contentDescription = stringResource(R.string.detail_copy_package_desc),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(14.dp),
                    )
                }
                if (header.isSystemApp || header.isDisabled) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (header.isSystemApp) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.detail_system_app),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (header.isDisabled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_app_disabled_24),
                                        contentDescription = stringResource(R.string.app_status_disabled),
                                        tint = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.app_status_disabled),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FcmSupportBannerCard(supported: Boolean) {
    val containerColor = if (supported) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = if (supported) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(
                    if (supported) R.drawable.cloud_done_24px else R.drawable.ic_cloud_off_24,
                ),
                contentDescription = stringResource(R.string.detail_push_fcm),
                tint = contentColor,
                modifier = Modifier.size(32.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.detail_push_fcm),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = contentColor.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = stringResource(
                                if (supported) R.string.detail_push_supported else R.string.detail_push_unsupported,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = contentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        if (supported) {
                            R.string.detail_push_fcm_supported_desc
                        } else {
                            R.string.detail_push_fcm_unsupported_desc
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor.copy(alpha = 0.85f),
                )
            }
        }
    }
}

@Composable
private fun QuickActionsCard(
    onBatterySettingsClick: () -> Unit,
    onStoreReviewClick: () -> Unit,
    onAppInfoClick: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_section_actions),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                ActionRowItem(
                    title = stringResource(R.string.detail_action_battery),
                    subtitle = stringResource(R.string.detail_action_battery_desc),
                    iconPainter = painterResource(R.drawable.ic_battery_settings_24),
                    onClick = onBatterySettingsClick,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                ActionRowItem(
                    title = stringResource(R.string.detail_action_store_review),
                    subtitle = stringResource(R.string.detail_action_store_review_desc),
                    iconPainter = painterResource(R.drawable.ic_rate_review_24),
                    onClick = onStoreReviewClick,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )
                ActionRowItem(
                    title = stringResource(R.string.detail_action_app_info),
                    subtitle = stringResource(R.string.detail_action_app_info_desc),
                    iconVector = Icons.Default.Settings,
                    onClick = onAppInfoClick,
                )
            }
        }
    }
}

@Composable
private fun ActionRowItem(
    title: String,
    subtitle: String,
    iconPainter: Painter? = null,
    iconVector: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(40.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (iconPainter != null) {
                    Icon(
                        painter = iconPainter,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                } else if (iconVector != null) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = title,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun OemPushSupportCard(pushSupport: PushSupportInfo?) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.detail_section_oem_push),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            if (pushSupport == null) {
                MaterialYouDetailPushSkeleton()
            } else {
                val oemChannels = listOf(
                    stringResource(R.string.detail_push_huawei) to pushSupport.huawei,
                    stringResource(R.string.detail_push_mipush) to pushSupport.miPush,
                    stringResource(R.string.detail_push_oppo) to pushSupport.oppo,
                    stringResource(R.string.detail_push_vivo) to pushSupport.vivo,
                    stringResource(R.string.detail_push_honor) to pushSupport.honor,
                    stringResource(R.string.detail_push_meizu) to pushSupport.meizu,
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    oemChannels.forEachIndexed { index, (label, supported) ->
                        PushChannelRow(name = label, supported = supported)
                        if (index < oemChannels.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PushChannelRow(
    name: String,
    supported: Boolean,
) {
    val badgeContainerColor = if (supported) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val badgeContentColor = if (supported) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = badgeContainerColor,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (supported) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = null,
                    tint = badgeContentColor,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(
                        if (supported) R.string.detail_push_supported else R.string.detail_push_unsupported,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = badgeContentColor,
                )
            }
        }
    }
}

private fun loadAppHeaderMetadata(
    context: Context,
    packageName: String,
): AppHeaderMetadata? {
    val pm = context.packageManager
    return try {
        val appInfo = pm.getApplicationInfo(packageName, 0)
        val appName = appInfo.loadLabel(pm).toString()
        val drawable = appInfo.loadIcon(pm)
        val icon = drawable?.let { drawableToBitmap(it) }
        val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
        val isDisabled = !appInfo.enabled
        AppHeaderMetadata(
            appName = appName,
            packageName = packageName,
            icon = icon,
            isSystemApp = isSystemApp,
            isDisabled = isDisabled,
        )
    } catch (_: Exception) {
        null
    }
}

fun copyPackageNameToClipboard(context: Context, packageName: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("package_name", packageName))
    Toast.makeText(
        context,
        context.getString(R.string.detail_package_copied_toast, packageName),
        Toast.LENGTH_SHORT,
    ).show()
}

fun openAppBatterySettings(context: Context, packageName: String) {
    val packageUri = Uri.fromParts("package", packageName, null)
    val directBatteryIntent = Intent("android.settings.VIEW_ADVANCED_POWER_USAGE_DETAIL").apply {
        data = packageUri
    }
    try {
        context.startActivity(directBatteryIntent)
    } catch (_: Exception) {
        openAppDetailsSettings(context, packageName)
    }
}

fun openAppDetailsSettings(context: Context, packageName: String) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            R.string.detail_open_settings_failed_toast,
            Toast.LENGTH_SHORT,
        ).show()
    }
}

fun openAppStoreForFcmReview(context: Context, packageName: String) {
    val reviewTemplate = context.getString(R.string.detail_review_template)
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("fcm_review_template", reviewTemplate))
    Toast.makeText(
        context,
        R.string.detail_review_copied_toast,
        Toast.LENGTH_LONG,
    ).show()

    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=$packageName"),
    )
    try {
        context.startActivity(marketIntent)
    } catch (_: Exception) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$packageName"),
        )
        try {
            context.startActivity(webIntent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                R.string.detail_open_store_failed_toast,
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true)
@Composable
private fun AppDetailPreview() {
    FCMPushViewerTheme {
        AppDetailContent(
            header = AppHeaderMetadata(
                appName = "Sample App",
                packageName = "com.example.sampleapp",
                icon = null,
                isSystemApp = false,
            ),
            pushSupport = PushSupportInfo(
                fcm = true,
                huawei = true,
                miPush = true,
                oppo = false,
                vivo = true,
                honor = false,
                meizu = false,
            ),
            effectiveFcmSupport = true,
        )
    }
}
