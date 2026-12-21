package com.ludoven.adbtool.pages

import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.ui.icons.IconParkIcons
import adbtool_desktop.composeapp.generated.resources.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.*
import com.ludoven.adbtool.ui.mac.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerButton
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ludoven.adbtool.entity.AdbFunctionType
import com.ludoven.adbtool.entity.AppInfoData
import com.ludoven.adbtool.entity.MsgContent
import com.ludoven.adbtool.util.l10n
import com.ludoven.adbtool.viewmodel.AppViewModel
import com.ludoven.adbtool.viewmodel.ApkBatchExportState
import com.ludoven.adbtool.widget.EmptyStatePanel
import com.ludoven.adbtool.widget.QadbMenu
import com.ludoven.adbtool.widget.QadbMenuItem
import kotlinx.coroutines.flow.distinctUntilChanged
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AppDetailPage(
    appInfo: AppInfoData,
    icon: ImageBitmap?,
    onBack: () -> Unit,
    onAction: (AdbFunctionType) -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit = { type, _, _ -> onAction(type) },
    modifier: Modifier = Modifier
) {
    val detailTabs = listOf(
        DetailTab(l10n("概览", "Overview")),
        DetailTab(l10n("权限", "Permissions")),
        DetailTab(l10n("活动", "Activity")),
        DetailTab(l10n("服务", "Service")),
        DetailTab(l10n("广播", "Receiver")),
        DetailTab(l10n("内容提供者", "Provider")),
        DetailTab(l10n("签名", "Signature"))
    )
    var selectedTab by remember { mutableStateOf(detailTabs.first().title) }

    val scrollState = rememberScrollState()

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(end = UiTokens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = l10n("返回", "Back"), tint = MaterialTheme.colorScheme.onSurface)
                }
                Text(
                    text = l10n("应用详情", "App details"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            DetailHeaderCard(
                appInfo = appInfo,
                icon = icon,
                onAction = onAction,
                onRequestDangerAction = onRequestDangerAction
            )

            val tabListState = rememberLazyListState()
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                LazyRow(
                    state = tabListState,
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(detailTabs) { tab ->
                        DetailTabItem(
                            tab = tab,
                            selected = selectedTab == tab.title,
                            onClick = { selectedTab = tab.title }
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            }

            when (selectedTab) {
                l10n("概览", "Overview") -> AppInfoDetailContent(appInfo)
                l10n("权限", "Permissions") -> PermissionDetailContent(appInfo)
                l10n("活动", "Activity") -> ActivityDetailContent(appInfo)
                l10n("服务", "Service") -> ServiceDetailContent(appInfo)
                l10n("广播", "Receiver") -> ReceiverDetailContent(appInfo)
                l10n("内容提供者", "Provider") -> ProviderDetailContent(appInfo)
                l10n("签名", "Signature") -> SignatureDetailContent(appInfo)
                else -> DetailPlaceholder(selectedTab)
            }
        }

        VerticalScrollbar(
            adapter = rememberScrollbarAdapter(scrollState),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(8.dp)
        )
    }
}

internal data class DetailTab(
    val title: String
)

@Composable
internal fun DetailHeaderCard(
    appInfo: AppInfoData,
    icon: ImageBitmap?,
    onAction: (AdbFunctionType) -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit = { type, _, _ -> onAction(type) }
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(UiTokens.RadiusLarge),
        color = AppVisualTokens.Surface,
        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(UiTokens.SpaceLarge),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge),
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceXLarge),
                    verticalAlignment = Alignment.Top
                ) {
                    AppAvatar(
                        app = AppInfo(appName = appInfo.appName.ifBlank { appInfo.packageName }, packageName = appInfo.packageName),
                        icon = icon,
                        size = 64
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
                        ) {
                            Text(
                                text = appInfo.appName.ifBlank { appInfo.packageName },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = AppVisualTokens.Text,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            StatusPill(appInfo.isRunning)
                        }
                        DetailHeaderRow(l10n("包名", "Package"), appInfo.packageName)
                        DetailHeaderRow(l10n("版本", "Version"), listOf(appInfo.versionName, appInfo.versionCode.takeIf { it != "-" }?.let { "($it)" }).filterNotNull().joinToString(" "))
                        DetailHeaderRow(l10n("类型", "Type"), if (appInfo.isSystemApp) l10n("系统应用", "System app") else l10n("用户应用", "User app"))
                        DetailHeaderRow(l10n("更新于", "Updated"), appInfo.lastUpdateTime)
                        DetailHeaderRow(l10n("数据目录", "Data dir"), appInfo.dataDir.ifBlank { "-" }, maxLines = 2)
                    }
                }

                HeaderStorageUsageCard(
                    appInfo = appInfo,
                    modifier = Modifier.widthIn(min = 248.dp, max = 280.dp)
                )
            }

            DetailActionsPanel(
                appInfo = appInfo,
                onAction = onAction,
                onRequestDangerAction = onRequestDangerAction
            )
        }
    }
}

@Composable
internal fun DetailHeaderRow(
    label: String,
    value: String,
    maxLines: Int = 1
) {
    Row(verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            modifier = Modifier.width(84.dp),
            style = MaterialTheme.typography.bodySmall,
            color = AppVisualTokens.Muted
        )
        SelectionContainer {
            SelectableValueText(
                text = value.ifBlank { "-" },
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Text,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun HeaderStorageUsageCard(
    appInfo: AppInfoData,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
    ) {
        Text(
            text = l10n("存储占用", "Storage"),
            style = MaterialTheme.typography.labelMedium,
            color = AppVisualTokens.Muted,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StorageRing(total = appInfo.totalSize, size = 72.dp, innerSize = 50.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
            ) {
                StorageLegend(AppVisualTokens.Primary, l10n("应用大小", "App size"), appInfo.appSize)
                StorageLegend(AppVisualTokens.Muted, l10n("应用数据", "App data"), appInfo.dataSize)
                StorageLegend(AppVisualTokens.Muted, l10n("缓存数据", "Cache"), appInfo.cacheSize)
                HorizontalDivider(color = AppVisualTokens.Divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = l10n("总计", "Total"),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = AppVisualTokens.Text
                    )
                    Text(
                        text = appInfo.totalSize,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = AppVisualTokens.Primary
                    )
                }
            }
        }
    }
}

@Composable
internal fun DetailActionsPanel(
    appInfo: AppInfoData,
    onAction: (AdbFunctionType) -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit = { type, _, _ -> onAction(type) }
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
    ) {
        DetailActionButton(
            icon = if (appInfo.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
            text = if (appInfo.isRunning) l10n("停止应用", "Stop app") else l10n("启动应用", "Launch app"),
            tint = QadbColors.onPrimary,
            bgColor = AppVisualTokens.Primary,
            modifier = Modifier.width(140.dp)
        ) {
            onAction(if (appInfo.isRunning) AdbFunctionType.FORCE_STOP else AdbFunctionType.LAUNCH)
        }
        DetailActionButton(
            icon = IconParkIcons.Refresh,
            text = l10n("刷新", "Refresh"),
            tint = AppVisualTokens.Text,
            bgColor = AppVisualTokens.Surface,
            modifier = Modifier.width(110.dp)
        ) { onAction(AdbFunctionType.APP_INFO) }
        DetailMoreActionMenu(onAction = onAction, onRequestDangerAction = onRequestDangerAction)
    }
}

@Composable
internal fun StatusPill(isRunning: Boolean) {
    val color = if (isRunning) AppVisualTokens.Success else AppVisualTokens.Muted
    Surface(
        color = if (isRunning) QadbColors.successSurface else color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(UiTokens.BadgeRadius)
    ) {
        Text(
            text = if (isRunning) l10n("运行中", "Running") else l10n("未运行", "Stopped"),
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall)
        )
    }
}

@Composable
internal fun DetailActionButton(
    icon: ImageVector,
    text: String,
    tint: Color,
    bgColor: Color = MaterialTheme.colorScheme.surface,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(UiTokens.ControlHeight),
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        color = if (enabled) bgColor else AppVisualTokens.Soft,
        border = BorderStroke(
            1.dp,
            if (bgColor == AppVisualTokens.Surface) AppVisualTokens.Border
            else bgColor
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = UiTokens.SpaceMedium),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = text,
                tint = if (enabled) tint else AppVisualTokens.Muted.copy(alpha = 0.5f),
                modifier = Modifier.size(UiTokens.IconSmall)
            )
            Spacer(Modifier.width(UiTokens.SpaceSmall))
            Text(
                text,
                color = if (enabled) tint else AppVisualTokens.Muted.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
internal fun DetailMoreActionMenu(
    onAction: (AdbFunctionType) -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit = { type, _, _ -> onAction(type) }
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DetailActionButton(
            icon = IconParkIcons.More,
            text = l10n("更多操作", "More"),
            tint = AppVisualTokens.Text,
            bgColor = AppVisualTokens.Surface,
            modifier = Modifier.width(124.dp)
        ) { expanded = true }

        QadbMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            QadbMenuItem(
                text = l10n("清除数据", "Clear data"),
                icon = Icons.Default.DeleteSweep,
                tint = AppVisualTokens.Muted,
                onClick = {
                    expanded = false
                    onRequestDangerAction(
                        AdbFunctionType.CLEAR_DATA,
                        l10n("确认清除数据", "Confirm Clear Data"),
                        l10n("将清除该应用的全部数据，此操作不可撤销。是否继续？", "This will clear all app data. This cannot be undone. Continue?")
                    )
                }
            )
            QadbMenuItem(
                text = l10n("导出 APK", "Export APK"),
                icon = IconParkIcons.Download,
                tint = AppVisualTokens.Muted,
                onClick = {
                    expanded = false
                    onAction(AdbFunctionType.EXPORT_APK)
                }
            )
            QadbMenuItem(
                text = l10n("卸载应用", "Uninstall app"),
                icon = Icons.Default.Delete,
                tint = AppVisualTokens.Danger,
                textColor = AppVisualTokens.Danger,
                dividerAbove = true,
                onClick = {
                    expanded = false
                    onRequestDangerAction(
                        AdbFunctionType.UNINSTALL,
                        l10n("确认卸载", "Confirm Uninstall"),
                        l10n("将卸载此应用，应用数据将被清除。是否继续？", "This app will be uninstalled and its data will be erased. Continue?")
                    )
                }
            )
        }
    }
}

@Composable
internal fun DetailTabItem(
    tab: DetailTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    val textColor = if (selected) AppVisualTokens.Text else AppVisualTokens.Muted
    Column(
        modifier = Modifier
            .widthIn(min = 92.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = when (tab.title) {
                "概览" -> l10n("概览", "Overview")
                "权限" -> l10n("权限", "Permissions")
                "签名" -> l10n("签名", "Signature")
                else -> tab.title
            },
            color = textColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceSmall)
        )
        Box(
            modifier = Modifier
                .height(2.5.dp)
                .fillMaxWidth()
                .background(if (selected) AppVisualTokens.Primary else Color.Transparent)
        )
    }
}

@Composable
internal fun AppInfoDetailContent(appInfo: AppInfoData) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        if (maxWidth < 980.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)) {
                BasicInfoCard(appInfo)
                ProcessInfoCard(appInfo)
                PermissionSummaryCard(appInfo)
                OperationLogCard(appInfo)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)) {
                Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)) {
                    BasicInfoCard(appInfo, Modifier.weight(1.05f))
                    ProcessInfoCard(appInfo, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)) {
                    PermissionSummaryCard(appInfo, Modifier.weight(1f))
                    OperationLogCard(appInfo, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun DetailSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(UiTokens.RadiusLarge),
        color = AppVisualTokens.Surface,
        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(UiTokens.SpaceLarge),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = AppVisualTokens.Text
            )
            content()
        }
    }
}

/** API level -> Android 版本名，例如 24 -> Android 7.0（API 24）。 */
private fun formatMinAndroidVersion(sdk: String): String {
    val api = sdk.trim().toIntOrNull() ?: return sdk.ifBlank { "-" }
    val name = when (api) {
        21, 22 -> "Android 5.0/5.1"
        23 -> "Android 6.0"
        24, 25 -> "Android 7.0/7.1"
        26, 27 -> "Android 8.0/8.1"
        28 -> "Android 9"
        29 -> "Android 10"
        30 -> "Android 11"
        31, 32 -> "Android 12"
        33 -> "Android 13"
        34 -> "Android 14"
        35 -> "Android 15"
        36 -> "Android 16"
        else -> "Android API $api"
    }
    return "$name（API $api）"
}

/** primaryCpuAbi -> 应用位数。纯 Java 应用没有 native 库时该字段为空，显示未知。 */
private fun formatAppArchitecture(abi: String): String {
    val value = abi.trim().lowercase()
    if (value.isBlank() || value == "-" || value == "null") return l10n("未知", "Unknown")
    return when {
        value.contains("64") -> "64 位"
        value.startsWith("armeabi") || value.startsWith("x86") || value.startsWith("mips") -> "32 位"
        else -> l10n("未知", "Unknown")
    }
}

@Composable
internal fun BasicInfoCard(appInfo: AppInfoData, modifier: Modifier = Modifier) {
    val infoItems = listOf(
        l10n("应用名称", "App name") to appInfo.appName.ifBlank { appInfo.packageName },
        l10n("包名", "Package") to appInfo.packageName,
        l10n("版本名称", "Version name") to appInfo.versionName,
        l10n("版本号", "Version code") to appInfo.versionCode,
        l10n("最低版本", "Min version") to formatMinAndroidVersion(appInfo.minSdk),
        l10n("目标 SDK", "Target SDK") to appInfo.targetSdk,
        l10n("安装位置", "Install location") to appInfo.installLocation,
        l10n("应用类型", "App type") to if (appInfo.isSystemApp) l10n("系统应用", "System app") else l10n("用户应用", "User app"),
        l10n("应用大小", "App size") to appInfo.appSize,
        l10n("应用位数", "Architecture") to formatAppArchitecture(appInfo.supportedAbi),
        l10n("数据目录", "Data dir") to appInfo.dataDir,
        l10n("APK 路径", "APK path") to appInfo.apkPath
    )
    DetailSectionCard(title = l10n("基本信息", "Basic info"), modifier = modifier) {
        DetailInfoGrid(items = infoItems)
    }
}

@Composable
internal fun DetailInfoGrid(items: List<Pair<String, String>>) {
    val rows = items.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        rows.forEachIndexed { index, row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceXLarge)
            ) {
                row.forEach { (label, value) ->
                    DetailInfoGridCell(
                        label = label,
                        value = value,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            if (index != rows.lastIndex) {
                HorizontalDivider(color = AppVisualTokens.Divider)
            }
        }
    }
}

@Composable
internal fun DetailInfoGridCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 42.dp)
            .padding(vertical = UiTokens.SpaceSmall),
        verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = AppVisualTokens.Muted
        )
        SelectionContainer {
            SelectableValueText(
                text = value.ifBlank { "-" },
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun StorageInfoCard(appInfo: AppInfoData, modifier: Modifier = Modifier) {
    DetailSectionCard(title = l10n("存储占用", "Storage"), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StorageRing(total = appInfo.totalSize)
            Column(
                modifier = Modifier.weight(1f).padding(start = UiTokens.SpaceXLarge),
                verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
            ) {
                StorageLegend(AppVisualTokens.Primary, l10n("应用大小", "App size"), appInfo.appSize)
                StorageLegend(AppVisualTokens.Success, l10n("应用数据", "App data"), appInfo.dataSize)
                StorageLegend(AppVisualTokens.Warning, l10n("缓存数据", "Cache"), appInfo.cacheSize)
                HorizontalDivider(color = AppVisualTokens.Divider)
                DetailInfoRow(l10n("总计", "Total"), appInfo.totalSize)
            }
        }
    }
}

@Composable
internal fun StorageRing(
    total: String,
    size: Dp = 126.dp,
    innerSize: Dp = 92.dp
) {
    val compact = size <= 92.dp
    val normalized = total.takeIf { it.isNotBlank() && it != "-" } ?: "-"
    val valueText = normalized.substringBefore(" ").ifBlank { normalized }
    val unitText = normalized.substringAfter(" ", "")

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(AppVisualTokens.Selected),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(innerSize)
                .clip(CircleShape)
                .background(AppVisualTokens.Surface),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = if (compact) 3.dp else 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = valueText,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AppVisualTokens.Text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (unitText.isNotBlank()) {
                    Text(
                        text = unitText,
                        style = MaterialTheme.typography.labelSmall,
                        color = AppVisualTokens.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
internal fun StorageLegend(color: Color, label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(7.dp).background(color, CircleShape))
            Spacer(Modifier.width(UiTokens.SpaceSmall))
            Text(label, style = MaterialTheme.typography.bodySmall, color = AppVisualTokens.Muted)
        }
        Text(value, style = MaterialTheme.typography.bodySmall, color = AppVisualTokens.Text)
    }
}

@Composable
internal fun ProcessInfoCard(appInfo: AppInfoData, modifier: Modifier = Modifier) {
    DetailSectionCard(title = l10n("进程信息", "Process info"), modifier = modifier) {
        DetailInfoRow(l10n("主进程", "Main process"), appInfo.packageName)
        DetailInfoRow(l10n("进程 ID (PID)", "Process ID (PID)"), appInfo.processId)
        DetailInfoRow(l10n("内存占用", "Memory usage"), appInfo.memoryUsage)
        DetailInfoRow(l10n("状态", "Status"), if (appInfo.isRunning) l10n("运行中", "Running") else l10n("未运行", "Stopped"))
        DetailInfoRow(l10n("启动时间", "Start time"), appInfo.startTime)
    }
}

@Composable
internal fun PermissionSummaryCard(appInfo: AppInfoData, modifier: Modifier = Modifier) {
    DetailSectionCard(title = l10n("权限统计", "Permission summary"), modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)
        ) {
            PermissionTile(l10n("危险权限", "Dangerous"), appInfo.dangerousPermissionCount, Icons.Default.GppMaybe, AppVisualTokens.Danger, Modifier.weight(1f))
            PermissionTile(l10n("隐私权限", "Privacy"), appInfo.privacyPermissionCount, Icons.Default.Lock, AppVisualTokens.Primary, Modifier.weight(1f))
            PermissionTile(l10n("普通权限", "Normal"), appInfo.normalPermissionCount, IconParkIcons.Info, AppVisualTokens.Muted, Modifier.weight(1f))
            PermissionTile(l10n("全部权限", "All"), appInfo.totalPermissionCount, IconParkIcons.Application, AppVisualTokens.Muted, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun PermissionTile(
    label: String,
    value: Int,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(76.dp),
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        color = AppVisualTokens.Surface,
        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceSmall),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall, Alignment.CenterVertically)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(17.dp)
            )
            Text(label, style = MaterialTheme.typography.labelSmall, color = AppVisualTokens.Muted)
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = AppVisualTokens.Text,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun OperationLogCard(appInfo: AppInfoData, modifier: Modifier = Modifier) {
    DetailSectionCard(title = l10n("操作记录", "Operation log"), modifier = modifier) {
        OperationRow(l10n("安装应用", "Install app"), appInfo.firstInstallTime)
        OperationRow(l10n("更新应用", "Update app"), appInfo.lastUpdateTime)
        OperationRow(l10n("读取详情", "Read details"), l10n("当前会话", "Current session"))
        OperationRow(l10n("运行状态", "Run status"), if (appInfo.isRunning) l10n("运行中", "Running") else l10n("未运行", "Stopped"))
    }
}

@Composable
internal fun OperationRow(action: String, time: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(action, style = MaterialTheme.typography.bodySmall, color = AppVisualTokens.Text)
        Text(time, style = MaterialTheme.typography.bodySmall, color = AppVisualTokens.Muted)
    }
}

@Composable
internal fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            modifier = Modifier.width(96.dp),
            style = MaterialTheme.typography.bodySmall,
            color = AppVisualTokens.Muted
        )
        SelectionContainer(modifier = Modifier.weight(1f)) {
            SelectableValueText(
                text = value.ifBlank { "-" },
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Text,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun PermissionDetailContent(appInfo: AppInfoData) {
    var selectedFilter by remember { mutableStateOf("全部") }

    val dangerousKeywords = listOf(
        "CAMERA", "LOCATION", "RECORD_AUDIO", "CONTACTS", "SMS", "PHONE",
        "CALENDAR", "BODY_SENSORS", "STORAGE", "BLUETOOTH"
    )
    val privacyKeywords = listOf("CAMERA", "LOCATION", "RECORD_AUDIO", "CONTACTS", "SMS", "PHONE")

    val filteredPermissions = remember(appInfo.permissionDetails, selectedFilter) {
        when (selectedFilter) {
            "危险权限" -> appInfo.permissionDetails.filter { permission ->
                dangerousKeywords.any { keyword -> permission.contains(keyword) }
            }
            "隐私权限" -> appInfo.permissionDetails.filter { permission ->
                privacyKeywords.any { keyword -> permission.contains(keyword) }
            }
            "普通权限" -> appInfo.permissionDetails.filter { permission ->
                dangerousKeywords.none { keyword -> permission.contains(keyword) }
            }
            else -> appInfo.permissionDetails
        }
    }

    DetailSectionCard(title = l10n("权限信息", "Permission info"), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = l10n(
                "已解析到 ${appInfo.totalPermissionCount} 项权限，其中 ${appInfo.dangerousPermissionCount} 项可能涉及敏感能力。",
                "Detected ${appInfo.totalPermissionCount} permissions, ${appInfo.dangerousPermissionCount} of them may be sensitive."
            ),
            style = MaterialTheme.typography.bodySmall,
            color = AppVisualTokens.Muted
        )
        Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)) {
            PermissionTile(l10n("危险权限", "Dangerous"), appInfo.dangerousPermissionCount, Icons.Default.GppMaybe, AppVisualTokens.Danger, Modifier.width(132.dp))
            PermissionTile(l10n("隐私权限", "Privacy"), appInfo.privacyPermissionCount, Icons.Default.Lock, AppVisualTokens.Primary, Modifier.width(132.dp))
            PermissionTile(l10n("普通权限", "Normal"), appInfo.normalPermissionCount, IconParkIcons.Info, AppVisualTokens.Muted, Modifier.width(132.dp))
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf("全部", "危险权限", "隐私权限", "普通权限").forEach { filter ->
                val selected = selectedFilter == filter
                Surface(
                    shape = RoundedCornerShape(UiTokens.RadiusMedium),
                    color = if (selected) AppVisualTokens.Selected else AppVisualTokens.Surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) QadbColors.selectedBorder else AppVisualTokens.Border
                    ),
                    modifier = Modifier.clickable { selectedFilter = filter }
                ) {
                    Text(
                        text = when (filter) {
                            "全部" -> l10n("全部", "All")
                            "危险权限" -> l10n("危险权限", "Dangerous")
                            "隐私权限" -> l10n("隐私权限", "Privacy")
                            "普通权限" -> l10n("普通权限", "Normal")
                            else -> filter
                        },
                        modifier = Modifier.padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) AppVisualTokens.Primary else AppVisualTokens.Muted,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }

        DetailItemList(
            title = l10n("权限明细 (${filteredPermissions.size})", "Permissions (${filteredPermissions.size})"),
            items = filteredPermissions,
            emptyText = l10n("当前筛选条件下无权限", "No permissions under current filter")
        )
    }
}

@Composable
internal fun ActivityDetailContent(appInfo: AppInfoData) {
    DetailSectionCard(title = l10n("活动（Activity）", "Activities"), modifier = Modifier.fillMaxWidth()) {
        DetailItemList(
            title = null,
            items = appInfo.activityDetails,
            emptyText = l10n("当前未解析到 Activity 信息", "No Activity information parsed")
        )
    }
}

@Composable
internal fun ServiceDetailContent(appInfo: AppInfoData) {
    DetailSectionCard(title = l10n("服务（Service）", "Services"), modifier = Modifier.fillMaxWidth()) {
        DetailItemList(
            title = null,
            items = appInfo.serviceDetails,
            emptyText = l10n("当前未解析到 Service 信息", "No Service information parsed")
        )
    }
}

@Composable
internal fun ReceiverDetailContent(appInfo: AppInfoData) {
    DetailSectionCard(title = l10n("广播接收器（Receiver）", "Receivers"), modifier = Modifier.fillMaxWidth()) {
        DetailItemList(
            title = null,
            items = appInfo.receiverDetails,
            emptyText = l10n("当前未解析到 Receiver 信息", "No Receiver information parsed")
        )
    }
}

@Composable
internal fun ProviderDetailContent(appInfo: AppInfoData) {
    DetailSectionCard(title = l10n("内容提供者（Provider）", "Providers"), modifier = Modifier.fillMaxWidth()) {
        DetailItemList(
            title = null,
            items = appInfo.providerDetails,
            emptyText = l10n("当前未解析到 Provider 信息", "No Provider information parsed")
        )
    }
}

@Composable
internal fun SignatureDetailContent(appInfo: AppInfoData) {
    DetailSectionCard(title = l10n("签名信息（Signature）", "Signature"), modifier = Modifier.fillMaxWidth()) {
        DetailItemList(
            title = null,
            items = appInfo.signatureDetails,
            emptyText = l10n("当前未解析到签名信息", "No signature information parsed"),
            maxLines = 4
        )
    }
}

@Composable
internal fun DetailItemList(
    title: String?,
    items: List<String>,
    emptyText: String,
    maxLines: Int = 2
) {
    if (title != null) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = AppVisualTokens.Text
        )
    }
    if (items.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = UiTokens.SpaceLarge),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Muted
            )
        }
    } else {
        Surface(
            shape = RoundedCornerShape(UiTokens.RadiusMedium),
            color = AppVisualTokens.Surface,
            border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall)
            ) {
                items.forEachIndexed { index, item ->
                    SelectionContainer {
                        SelectableValueText(
                            text = item,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = UiTokens.SpaceSmall),
                            style = MaterialTheme.typography.bodySmall,
                            color = AppVisualTokens.Text,
                            maxLines = maxLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (index != items.lastIndex) {
                        HorizontalDivider(color = AppVisualTokens.Divider)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SelectableValueText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    maxLines: Int,
    overflow: TextOverflow,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier,
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = overflow
    )
}

@Composable
internal fun DetailPlaceholder(title: String) {
    DetailSectionCard(title = title, modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth().height(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = l10n("当前版本暂未解析该分类数据", "This category is not parsed in current version"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
