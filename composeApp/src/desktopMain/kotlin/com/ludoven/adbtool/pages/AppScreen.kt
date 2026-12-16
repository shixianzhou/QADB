package com.ludoven.adbtool.pages

import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.ui.icons.IconParkIcons
import com.ludoven.adbtool.ui.hoverOutline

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

data class AppInfo(
    val appName: String,
    val packageName: String,
    val apkPath: String = "",
    val isSystemApp: Boolean = false,
    val isDebuggable: Boolean = false,
    val isDisabled: Boolean = false,
    val versionName: String = "-",
    val installTime: String = "-",
    val size: String = "-",
    val sizeBytes: Long? = null,
    val installTimestamp: Long? = null,
    val lastUsedTimestamp: Long? = null,
    val isRunning: Boolean = false
)

private fun AppInfoData.toAppInfo(): AppInfo = AppInfo(
    appName = appName,
    packageName = packageName,
    apkPath = apkPath,
    isSystemApp = isSystemApp,
    isRunning = isRunning
)

internal enum class AppFilter(val key: String) {
    ALL("all"),
    USER("user"),
    SYSTEM("system"),
    DEBUGGABLE("debug"),
    RECENT("recent"),
    RUNNING("running");

    fun matches(app: AppInfo): Boolean {
        return when (this) {
            ALL -> true
            USER -> !app.isSystemApp
            SYSTEM -> app.isSystemApp
            DEBUGGABLE -> app.isDebuggable
            RECENT -> (app.lastUsedTimestamp ?: app.installTimestamp ?: 0L) > 0L
            RUNNING -> app.isRunning
        }
    }

    companion object {
        fun fromKey(value: String): AppFilter {
            return entries.firstOrNull { it.key == value } ?: when (value) {
                "全部应用" -> ALL
                "用户应用" -> USER
                "系统应用" -> SYSTEM
                "可调试应用" -> DEBUGGABLE
                "最近使用" -> RECENT
                "运行中" -> RUNNING
                else -> ALL
            }
        }
    }
}

private enum class AppSortMode {
    Name,
    Size,
    Version,
    InstallTime,
    Recent
}

internal enum class AppListEmptyReason {
    NO_DEVICE,
    NO_RESULTS
}

internal object AppVisualTokens {
    val Primary: Color @Composable get() = QadbColors.primary
    val Text: Color @Composable get() = QadbColors.textPrimary
    val Muted: Color @Composable get() = QadbColors.textSecondary
    val Border: Color @Composable get() = QadbColors.border
    val BorderStrong: Color @Composable get() = QadbColors.borderStrong
    val Divider: Color @Composable get() = QadbColors.divider
    val Surface: Color @Composable get() = QadbColors.surface
    val Soft: Color @Composable get() = QadbColors.surfaceVariant
    val Selected: Color @Composable get() = QadbColors.surfaceSelected
    val Success: Color @Composable get() = QadbColors.success
    val Warning: Color @Composable get() = QadbColors.warning
    val Danger: Color @Composable get() = QadbColors.danger
}

internal fun appListEmptyReason(
    hasSelectedDevice: Boolean,
    displayedListIsEmpty: Boolean,
    isLoading: Boolean
): AppListEmptyReason? {
    if (isLoading || !displayedListIsEmpty) return null
    return if (hasSelectedDevice) AppListEmptyReason.NO_RESULTS else AppListEmptyReason.NO_DEVICE
}

internal fun filterApps(
    apps: List<AppInfo>,
    selectedFilter: AppFilter,
    searchText: String
): List<AppInfo> {
    val query = searchText.trim()
    return apps.filter { app ->
        val matchesSearch = query.isBlank() ||
            app.appName.contains(query, ignoreCase = true) ||
            app.packageName.contains(query, ignoreCase = true)
        matchesSearch && selectedFilter.matches(app)
    }
}

internal fun appFilterCounts(apps: List<AppInfo>): Map<AppFilter, Int> {
    return AppFilter.entries.associateWith { filter ->
        apps.count { app -> filter.matches(app) }
    }
}

@Composable
internal fun AppAvatar(app: AppInfo, icon: ImageBitmap?, size: Int = 44) {
    val shape = RoundedCornerShape((size * 0.22f).dp)
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(shape)
            .background(AppVisualTokens.Soft),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = app.appName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppVisualTokens.Soft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.appName.take(1).uppercase(),
                    color = QadbColors.textSecondary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size * 0.34).sp
                )
            }
        }
    }
}

@Composable
private fun AppSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(UiTokens.RadiusMedium)
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodySmall.copy(color = AppVisualTokens.Text),
        interactionSource = interactionSource,
        modifier = modifier
            .height(UiTokens.ControlHeight)
            .clip(shape)
            .background(AppVisualTokens.Surface)
            .border(
                width = 1.dp,
                color = if (isFocused) AppVisualTokens.Primary.copy(alpha = 0.45f) else AppVisualTokens.BorderStrong,
                shape = shape
            ),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = UiTokens.SpaceMedium),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    IconParkIcons.Search,
                    contentDescription = null,
                    tint = AppVisualTokens.Muted,
                    modifier = Modifier.size(UiTokens.IconSmall)
                )
                Spacer(Modifier.width(UiTokens.SpaceSmall))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (value.isBlank()) {
                        Text(
                            text = l10n("搜索应用名称或包名", "Search app name or package"),
                            color = AppVisualTokens.Muted,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        }
    )
}

@Composable
fun AppScreen(
    viewModel: AppViewModel,
    selectedDevice: String?
) {
    val appList by viewModel.appList.collectAsState()
    val searchText by viewModel.searchText.collectAsState()
    val selectedTab by viewModel.selectedTab.collectAsState()
    val isGridView by viewModel.isGridView.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val appIcons by viewModel.appIcons.collectAsState()
    val dialogMessage by viewModel.dialogMessage.collectAsState()
    val showDialog by viewModel.showDialog.collectAsState()
    val appInfo by viewModel.appInfo.collectAsState()
    val selectedPackages by viewModel.selectedPackages.collectAsState()
    val splitPackages by viewModel.splitPackages.collectAsState()
    val batchExport by viewModel.batchExport.collectAsState()

    var sortMenuExpanded by remember { mutableStateOf(false) }
    var pendingDangerAction by remember { mutableStateOf<Pair<AdbFunctionType, AppInfo>?>(null) }
    var confirmActionLabel by remember { mutableStateOf("") }
    var confirmActionMessage by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf(AppSortMode.Name) }

    val hasSelectedDevice = !selectedDevice.isNullOrBlank()

    LaunchedEffect(selectedDevice) { viewModel.getAppList(selectedDevice) }
    DisposableEffect(Unit) {
        onDispose {
            viewModel.cancelPageLoads()
        }
    }

    val tabs = remember { AppFilter.entries.toList() }
    val selectedFilter = remember(selectedTab) { AppFilter.fromKey(selectedTab) }
    LaunchedEffect(selectedFilter, selectedDevice) {
        if (selectedFilter == AppFilter.RUNNING && hasSelectedDevice) {
            viewModel.refreshRunningStatusAsync()
        }
    }
    val filteredList = remember(appList, selectedFilter, searchText) {
        filterApps(appList, selectedFilter, searchText)
    }
    val displayedList = remember(filteredList, sortMode) {
        when (sortMode) {
            AppSortMode.Name -> filteredList.sortedBy { it.appName.lowercase() }
            AppSortMode.Size -> filteredList.sortedByDescending { it.sizeBytes ?: -1L }
            AppSortMode.Version -> filteredList.sortedByDescending { it.versionName }
            AppSortMode.InstallTime -> filteredList.sortedByDescending { it.installTimestamp ?: 0L }
            AppSortMode.Recent -> filteredList.sortedByDescending { it.lastUsedTimestamp ?: it.installTimestamp ?: 0L }
        }
    }
    val tabCountMap = remember(appList) {
        appFilterCounts(appList)
    }

    val allDisplayedSelected = displayedList.isNotEmpty() && displayedList.all { selectedPackages.contains(it.packageName) }
    val isBatchExporting = batchExport?.isRunning == true

    LaunchedEffect(appList, selectedDevice) {
        if (!selectedDevice.isNullOrBlank() && appList.isNotEmpty()) {
            viewModel.scanAppSplits(appList)
        }
    }

    Scaffold(containerColor = Color.Transparent) { paddingValues ->
        if (appInfo != null) {
            AppDetailPage(
                appInfo = appInfo!!,
                icon = appIcons[appInfo!!.packageName],
                onBack = { viewModel.clearAppInfo() },
                onAction = { type -> viewModel.executeAdbAction(type, appInfo!!.packageName) },
                onRequestDangerAction = { type, label, message ->
                    pendingDangerAction = type to (appInfo!!.toAppInfo())
                    confirmActionLabel = label
                    confirmActionMessage = message
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(UiTokens.PagePaddingCompact)
            )
            if (showDialog) {
                dialogMessage?.let {
                    TipDialog(
                        dialogText = when (it) {
                            is MsgContent.Resource -> stringResource(it.stringResource, *it.args.toTypedArray())
                            is MsgContent.Text -> it.text
                        }
                    ) { viewModel.dismissTipDialog() }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = UiTokens.PagePadding, vertical = UiTokens.PagePaddingCompact),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceLarge)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.getAppList(selectedDevice, forceRefresh = true)
                        },
                        enabled = hasSelectedDevice,
                        shape = RoundedCornerShape(UiTokens.RadiusMedium),
                        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.BorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = AppVisualTokens.Surface,
                            contentColor = AppVisualTokens.Text,
                            disabledContentColor = AppVisualTokens.Muted.copy(alpha = 0.45f)
                        ),
                        contentPadding = PaddingValues(horizontal = UiTokens.SpaceMedium, vertical = 0.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(IconParkIcons.Refresh, contentDescription = null, modifier = Modifier.size(UiTokens.IconSmall))
                        Spacer(Modifier.width(UiTokens.SpaceSmall))
                        Text(
                            text = l10n("刷新", "Refresh"),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                AppSearchField(
                    value = searchText,
                    onValueChange = { viewModel.setSearchText(it) },
                    modifier = Modifier.widthIn(min = 380.dp, max = 460.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)) {
                    items(tabs, key = { it.key }) { tab ->
                        val selected = selectedFilter == tab
                        Surface(
                            shape = RoundedCornerShape(UiTokens.RadiusMedium),
                            color = if (selected) AppVisualTokens.Selected else AppVisualTokens.Surface,
                            border = BorderStroke(
                                1.dp,
                                if (selected) QadbColors.selectedBorder else AppVisualTokens.Border
                            ),
                            modifier = Modifier.clickable { viewModel.setSelectedTab(tab.key) }
                        ) {
                            Text(
                                text = "${appTabLabel(tab)} ${tabCountMap[tab] ?: 0}",
                                modifier = Modifier.padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (selected) AppVisualTokens.Primary else QadbColors.textSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(UiTokens.RadiusMedium),
                            border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = AppVisualTokens.Surface,
                                contentColor = AppVisualTokens.Text
                            ),
                            contentPadding = PaddingValues(horizontal = UiTokens.SpaceMedium, vertical = 0.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = null, modifier = Modifier.size(UiTokens.IconSmall))
                            Spacer(Modifier.width(UiTokens.SpaceSmall))
                            Text(
                                text = appSortModeLabel(sortMode),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(Modifier.width(UiTokens.SpaceXSmall))
                            Icon(IconParkIcons.ArrowDown, contentDescription = null, modifier = Modifier.size(UiTokens.IconSmall))
                        }
                        QadbMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            width = 176.dp
                        ) {
                            AppSortMode.entries.forEach { mode ->
                                QadbMenuItem(
                                    text = appSortModeLabel(mode),
                                    selected = sortMode == mode,
                                    onClick = {
                                        sortMode = mode
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(UiTokens.RadiusMedium),
                        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border),
                        color = AppVisualTokens.Surface
                    ) {
                        Row(modifier = Modifier.padding(UiTokens.SpaceXSmall)) {
                            ViewToggleButton(
                                icon = Icons.Default.GridView,
                                selected = isGridView,
                                onClick = { viewModel.setGridView(true) }
                            )
                            ViewToggleButton(
                                icon = Icons.AutoMirrored.Filled.ViewList,
                                selected = !isGridView,
                                onClick = { viewModel.setGridView(false) }
                            )
                        }
                    }
                }
            }

            if (selectedPackages.isNotEmpty()) {
                AppSelectionBar(
                    selectedCount = selectedPackages.size,
                    allVisibleSelected = allDisplayedSelected,
                    onToggleAllVisible = {
                        viewModel.setPackagesSelected(
                            displayedList.map { it.packageName },
                            !allDisplayedSelected
                        )
                    },
                    onSelectUserApps = { viewModel.selectUserPackages(appList) },
                    onClear = { viewModel.clearSelectedPackages() },
                    onExport = { viewModel.exportSelectedPackages() },
                    isExporting = isBatchExporting
                )
            }

            if (isBatchExporting) {
                batchExport?.let { state ->
                    AppBatchExportPanel(
                        state = state,
                        onCancel = { viewModel.cancelBatchExport() }
                    )
                }
            }

            Surface(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                shape = RoundedCornerShape(UiTokens.RadiusLarge),
                color = AppVisualTokens.Surface,
                border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border)
            ) {
                if (isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = l10n("应用加载中...", "Loading apps..."),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (appListEmptyReason(hasSelectedDevice, displayedList.isEmpty(), isLoading) != null) {
                    val emptyReason = appListEmptyReason(hasSelectedDevice, displayedList.isEmpty(), isLoading)
                    EmptyStatePanel(
                        title = when (emptyReason) {
                            AppListEmptyReason.NO_DEVICE -> l10n("未连接设备", "No device connected")
                            AppListEmptyReason.NO_RESULTS -> l10n("暂无匹配应用", "No matching apps")
                            null -> ""
                        },
                        description = when (emptyReason) {
                            AppListEmptyReason.NO_DEVICE -> l10n("连接并选择设备后可查看、搜索和管理应用。", "Connect and select a device to view, search, and manage apps.")
                            AppListEmptyReason.NO_RESULTS -> l10n("调整搜索词、筛选条件或刷新应用列表后再试。", "Adjust search, filters, or refresh the app list.")
                            null -> ""
                        },
                        icon = IconParkIcons.Application,
                        modifier = Modifier.fillMaxSize(),
                        actionLabel = when (emptyReason) {
                            AppListEmptyReason.NO_DEVICE -> null
                            AppListEmptyReason.NO_RESULTS -> l10n("刷新", "Refresh")
                            null -> null
                        },
                        onAction = when (emptyReason) {
                            AppListEmptyReason.NO_DEVICE -> null
                            AppListEmptyReason.NO_RESULTS -> ({ viewModel.getAppList(selectedDevice, forceRefresh = true) })
                            null -> null
                        }
                    )
                } else if (isGridView) {
                    val gridState = rememberLazyGridState()
                    LaunchedEffect(gridState, displayedList) {
                        snapshotFlow {
                            gridState.layoutInfo.visibleItemsInfo
                                .mapNotNull { item -> displayedList.getOrNull(item.index)?.packageName }
                        }.distinctUntilChanged().collect { visiblePackages ->
                            viewModel.ensureAppAssetsVisible(visiblePackages)
                            viewModel.ensureAppMetaVisible(visiblePackages)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize().padding(UiTokens.SpaceMedium)) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(152.dp),
                            state = gridState,
                            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium),
                            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(displayedList, key = { it.packageName }) { app ->
                                AppGridCard(
                                    app = app,
                                    icon = appIcons[app.packageName],
                                    selected = selectedPackages.contains(app.packageName),
                                    isSplit = splitPackages.contains(app.packageName),
                                    onToggleSelected = { viewModel.toggleSelectedPackage(app.packageName) },
                                    onAction = { type -> viewModel.executeAdbAction(type, app.packageName) },
                                    onCopyPackageName = { viewModel.copyToClipboard(app.packageName) },
                                    onRequestDangerAction = { type, label, message ->
                                        pendingDangerAction = type to app
                                        confirmActionLabel = label
                                        confirmActionMessage = message
                                    }
                                )
                            }
                        }
                        AppListFooter(displayedList.size)
                    }
                } else {
                    val listState = rememberLazyListState()
                    LaunchedEffect(listState, displayedList) {
                        snapshotFlow {
                            listState.layoutInfo.visibleItemsInfo
                                .mapNotNull { item -> displayedList.getOrNull(item.index)?.packageName }
                        }.distinctUntilChanged().collect { visiblePackages ->
                            viewModel.ensureAppAssetsVisible(visiblePackages)
                            viewModel.ensureAppMetaVisible(visiblePackages)
                        }
                    }
                    Column(modifier = Modifier.fillMaxSize().padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall)) {
                        AppListColumnHeader(
                            allSelected = allDisplayedSelected,
                            onToggleAll = {
                                viewModel.setPackagesSelected(
                                    displayedList.map { it.packageName },
                                    !allDisplayedSelected
                                )
                            }
                        )
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                                items(displayedList, key = { it.packageName }) { app ->
                                    AppListRow(
                                        app = app,
                                        icon = appIcons[app.packageName],
                                        selected = selectedPackages.contains(app.packageName),
                                        isSplit = splitPackages.contains(app.packageName),
                                        onToggleSelected = { viewModel.toggleSelectedPackage(app.packageName) },
                                        onAction = { type -> viewModel.executeAdbAction(type, app.packageName) },
                                        onCopyPackageName = { viewModel.copyToClipboard(app.packageName) },
                                        onRequestDangerAction = { type, label, message ->
                                            pendingDangerAction = type to app
                                            confirmActionLabel = label
                                            confirmActionMessage = message
                                        }
                                    )
                                    Spacer(modifier = Modifier.height(UiTokens.SpaceXSmall))
                                }
                            }
                            VerticalScrollbar(
                                adapter = rememberScrollbarAdapter(listState),
                                modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight()
                            )
                        }
                        AppListFooter(displayedList.size)
                    }
                }
            }
        }
    }

    pendingDangerAction?.let { (type, app) ->
        AlertDialog(
            onDismissRequest = { pendingDangerAction = null },
            title = { Text(confirmActionLabel) },
            text = { Text(confirmActionMessage) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.executeAdbAction(type, app.packageName)
                        pendingDangerAction = null
                    }
                ) { Text(l10n("确认", "Confirm")) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDangerAction = null }) {
                    Text(l10n("取消", "Cancel"))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface
        )
    }

    if (showDialog) {
        dialogMessage?.let {
            TipDialog(
                dialogText = when (it) {
                    is MsgContent.Resource -> stringResource(it.stringResource, *it.args.toTypedArray())
                    is MsgContent.Text -> it.text
                }
            ) { viewModel.dismissTipDialog() }
        }
    }
}

private fun appSortModeLabel(mode: AppSortMode): String {
    return when (mode) {
        AppSortMode.Name -> l10n("按名称", "By name")
        AppSortMode.Size -> l10n("按大小", "By size")
        AppSortMode.Version -> l10n("按版本", "By version")
        AppSortMode.InstallTime -> l10n("按安装时间", "By install time")
        AppSortMode.Recent -> l10n("按最近使用", "By recent")
    }
}

private fun appTabLabel(filter: AppFilter): String {
    return when (filter) {
        AppFilter.ALL -> l10n("全部应用", "All apps")
        AppFilter.USER -> l10n("用户应用", "User apps")
        AppFilter.SYSTEM -> l10n("系统应用", "System apps")
        AppFilter.DEBUGGABLE -> l10n("可调试应用", "Debuggable")
        AppFilter.RECENT -> l10n("最近使用", "Recent")
        AppFilter.RUNNING -> l10n("运行中", "Running")
    }
}

@Composable
private fun AppStatBadge(
    label: String,
    value: String,
    emphasize: Boolean = false
) {
    val borderColor = if (emphasize) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
    }
    val bgColor = if (emphasize) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
    val valueColor = if (emphasize) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        color = bgColor,
        border = BorderStroke(UiTokens.HairlineWidth, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall),
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun AppTypeTag(
    text: String,
    accent: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Surface(
        shape = RoundedCornerShape(UiTokens.RadiusSmall),
        color = accent.copy(alpha = 0.1f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall)
        )
    }
}

@Composable
private fun ViewToggleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(UiTokens.RadiusMedium))
            .background(if (selected) AppVisualTokens.Selected else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) AppVisualTokens.Primary else AppVisualTokens.Muted,
            modifier = Modifier.size(UiTokens.IconSmall)
        )
    }
}

@Composable
private fun AppListColumnHeader(
    allSelected: Boolean,
    onToggleAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .padding(horizontal = UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
            Checkbox(
                checked = allSelected,
                onCheckedChange = { onToggleAll() },
                modifier = Modifier.size(18.dp)
            )
        }
        AppColumnHeaderText(l10n("应用", "App"), Modifier.weight(2.25f))
        AppColumnHeaderText(l10n("类型", "Type"), Modifier.weight(1.25f))
        AppColumnHeaderText(l10n("版本", "Version"), Modifier.weight(0.85f))
        AppColumnHeaderText(l10n("大小", "Size"), Modifier.weight(0.75f))
        AppColumnHeaderText(l10n("状态", "Status"), Modifier.weight(0.9f))
        AppColumnHeaderText(l10n("操作", "Actions"), Modifier.weight(0.52f))
    }
}

@Composable
private fun AppColumnHeaderText(
    text: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.labelSmall,
        color = AppVisualTokens.Muted,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun AppTableHeader(
    sortBySizeEnabled: Boolean,
    sortAscending: Boolean,
    onSizeSortToggle: () -> Unit,
    showPackageName: Boolean,
    onToggleNameDisplay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(2.6f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)
        ) {
            Text(
                text = if (showPackageName) l10n("包名", "Package") else l10n("应用名称", "App name"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = l10n("切换显示", "Toggle display"),
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(14.dp)
                    .clip(RoundedCornerShape(UiTokens.SpaceXSmall))
                    .clickable(onClick = onToggleNameDisplay)
                    .padding(UiTokens.SpaceXSmall)
            )
        }
        Text(
            text = l10n("版本", "Version"),
            modifier = Modifier.weight(1.0f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SortableHeaderLabel(
            text = l10n("大小", "Size"),
            modifier = Modifier.weight(1.0f),
            active = sortBySizeEnabled,
            ascending = sortAscending,
            onClick = onSizeSortToggle
        )
        Text(
            text = l10n("状态", "Status"),
            modifier = Modifier.weight(0.95f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = l10n("操作", "Actions"),
            modifier = Modifier.weight(1.7f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SortableHeaderLabel(
    text: String,
    modifier: Modifier = Modifier,
    active: Boolean,
    ascending: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(UiTokens.RadiusSmall))
            .hoverable(interactionSource)
            .clickable(onClick = onClick)
            .padding(horizontal = UiTokens.SpaceXSmall, vertical = UiTokens.SpaceXSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(UiTokens.SpaceXSmall))
        Icon(
            imageVector = if (ascending) Icons.Default.KeyboardArrowUp else IconParkIcons.ArrowDown,
            contentDescription = null,
            tint = if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isHovered) 0.9f else 0.5f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppListRow(
    app: AppInfo,
    icon: ImageBitmap?,
    selected: Boolean,
    isSplit: Boolean,
    onToggleSelected: () -> Unit,
    onAction: (AdbFunctionType) -> Unit,
    onCopyPackageName: () -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit
) {
    val rowInteraction = remember { MutableInteractionSource() }
    val isRowHovered by rowInteraction.collectIsHoveredAsState()
    var contextMenuExpanded by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }
    val density = LocalDensity.current
    val appName = app.appName.takeIf { it.isNotBlank() && it != app.packageName } ?: app.packageName

    Box(
        modifier = Modifier
            .hoverable(rowInteraction)
            .clip(RoundedCornerShape(UiTokens.RadiusMedium))
            .hoverOutline(rowInteraction, RoundedCornerShape(UiTokens.RadiusMedium))
            .background(
                when {
                    selected -> AppVisualTokens.Selected
                    isRowHovered -> AppVisualTokens.Soft
                    else -> Color.Transparent
                }
            )
            .pointerInput(app.packageName) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.button == PointerButton.Secondary && event.type == PointerEventType.Press) {
                            val point = event.changes.firstOrNull()?.position
                            if (point != null) {
                                contextMenuOffset = with(density) { DpOffset(point.x.toDp(), point.y.toDp()) }
                            }
                            contextMenuExpanded = true
                        }
                    }
                }
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.width(32.dp), contentAlignment = Alignment.CenterStart) {
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleSelected() },
                    modifier = Modifier.size(18.dp)
                )
            }
            Row(
                modifier = Modifier.weight(2.25f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppAvatar(app = app, icon = icon, size = 32)
                Spacer(Modifier.width(UiTokens.SpaceSmall))
                Column(verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)) {
                    Text(
                        text = appName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = AppVisualTokens.Text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = app.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppVisualTokens.Muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1.25f),
                horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTypeTag(text = if (app.isSystemApp) l10n("系统应用", "System") else l10n("用户应用", "User"))
                if (isSplit) {
                    AppTypeTag(
                        text = l10n("Split·单独导出", "Split·single"),
                        accent = AppVisualTokens.Warning
                    )
                } else if (app.isDebuggable) {
                    AppTypeTag(text = l10n("可调试", "Debuggable"), accent = MaterialTheme.colorScheme.primary)
                }
            }

            Text(
                text = app.versionName.takeUnless { it.isBlank() || it == "-" } ?: l10n("待读取", "On demand"),
                modifier = Modifier
                    .weight(0.85f)
                    .padding(end = UiTokens.SpaceSmall),
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = app.size.takeUnless { it.isBlank() || it == "-" } ?: l10n("待读取", "On demand"),
                modifier = Modifier.weight(0.75f),
                style = MaterialTheme.typography.bodySmall,
                color = AppVisualTokens.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Box(modifier = Modifier.weight(0.9f)) {
                val statusText = when {
                    app.isDisabled -> l10n("已禁用", "Disabled")
                    app.isRunning -> l10n("运行中", "Running")
                    else -> l10n("未运行", "Stopped")
                }
                val statusColor = when {
                    app.isDisabled -> QadbColors.textDisabled
                    app.isRunning -> AppVisualTokens.Success
                    else -> AppVisualTokens.Muted
                }
                Surface(
                    color = statusColor.copy(alpha = if (app.isRunning) 0.14f else 0.1f),
                    shape = RoundedCornerShape(UiTokens.BadgeRadius)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall)
                    )
                }
            }

            Box(
                modifier = Modifier.weight(0.52f),
                contentAlignment = Alignment.CenterStart
            ) {
                AppActionMenu(
                    app = app,
                    alpha = if (isRowHovered) 1f else 0.72f,
                    onAction = onAction,
                    onCopyPackageName = onCopyPackageName,
                    onRequestDangerAction = onRequestDangerAction
                )
            }
        }

        Box(modifier = Modifier.offset(x = contextMenuOffset.x, y = contextMenuOffset.y)) {
            QadbMenu(
                expanded = contextMenuExpanded,
                onDismissRequest = { contextMenuExpanded = false }
            ) {
                AppMenuItems(
                    app = app,
                    appName = appName,
                    onAction = onAction,
                    onCopyPackageName = onCopyPackageName,
                    onRequestDangerAction = onRequestDangerAction,
                    onDismiss = { contextMenuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun RowActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.primary,
    alpha: Float = 1f,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.size(28.dp).graphicsLayer { this.alpha = alpha },
        border = BorderStroke(UiTokens.HairlineWidth, tint.copy(alpha = if (enabled) 0.3f else 0.1f))
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(13.dp), tint = tint)
    }
}

@Composable
private fun AppActionMenu(
    app: AppInfo,
    onAction: (AdbFunctionType) -> Unit,
    onCopyPackageName: () -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit,
    alpha: Float = 1f
) {
    var expanded by remember { mutableStateOf(false) }
    val appName = app.appName.takeIf { it.isNotBlank() && it != app.packageName } ?: app.packageName

    Box {
        Surface(
            shape = RoundedCornerShape(UiTokens.RadiusMedium),
            border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Border),
            color = AppVisualTokens.Surface,
            modifier = Modifier
                .size(28.dp)
                .graphicsLayer { this.alpha = alpha }
                .clickable { expanded = true }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = IconParkIcons.More,
                    contentDescription = l10n("更多操作", "More actions"),
                    tint = AppVisualTokens.Muted,
                    modifier = Modifier.size(UiTokens.IconSmall)
                )
            }
        }

        QadbMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            AppMenuItems(
                app = app,
                appName = appName,
                onAction = onAction,
                onCopyPackageName = onCopyPackageName,
                onRequestDangerAction = onRequestDangerAction,
                onDismiss = { expanded = false }
            )
        }
    }
}

/**
 * One canonical app menu shared by the row right-click menu, the row "⋮" menu and the
 * grid card right-click menu, so every entry order, icon and grouping stays identical.
 */
@Composable
private fun AppMenuItems(
    app: AppInfo,
    appName: String,
    onAction: (AdbFunctionType) -> Unit,
    onCopyPackageName: () -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    QadbMenuItem(
        text = l10n("复制包名", "Copy package"),
        icon = Icons.Default.ContentCopy,
        onClick = {
            onDismiss()
            onCopyPackageName()
        }
    )
    QadbMenuItem(
        text = l10n("打开详情", "App details"),
        icon = IconParkIcons.Info,
        onClick = {
            onDismiss()
            onAction(AdbFunctionType.APP_INFO)
        }
    )
    QadbMenuItem(
        text = if (app.isRunning) l10n("强行停止", "Force stop") else l10n("启动应用", "Launch app"),
        icon = if (app.isRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
        tint = if (app.isRunning) QadbColors.warning else QadbColors.success,
        onClick = {
            onDismiss()
            if (app.isRunning) {
                onRequestDangerAction(
                    AdbFunctionType.FORCE_STOP,
                    l10n("确认强行停止应用", "Confirm force stop"),
                    l10n("将强行停止 $appName。", "App $appName will be force stopped.")
                )
            } else {
                onAction(AdbFunctionType.LAUNCH)
            }
        }
    )
    QadbMenuItem(
        text = l10n("清除数据", "Clear data"),
        icon = Icons.Default.DeleteSweep,
        onClick = {
            onDismiss()
            onRequestDangerAction(
                AdbFunctionType.CLEAR_DATA,
                l10n("确认清除应用数据", "Confirm clear app data"),
                l10n("将清除 $appName 的本地数据，该操作不可撤销。", "This will clear local data of $appName. This action cannot be undone.")
            )
        }
    )
    QadbMenuItem(
        text = l10n("导出 APK", "Export APK"),
        icon = IconParkIcons.Download,
        tint = QadbColors.success,
        onClick = {
            onDismiss()
            onAction(AdbFunctionType.EXPORT_APK)
        }
    )
    QadbMenuItem(
        text = l10n("查看权限", "View permissions"),
        icon = Icons.Default.PrivacyTip,
        onClick = {
            onDismiss()
            onAction(AdbFunctionType.APP_INFO)
        }
    )
    QadbMenuItem(
        text = if (app.isDisabled) l10n("启用应用", "Enable app") else l10n("禁用应用", "Disable app"),
        icon = if (app.isDisabled) Icons.Default.CheckCircle else Icons.Default.VisibilityOff,
        tint = if (app.isDisabled) QadbColors.success else QadbColors.warning,
        dividerAbove = true,
        onClick = {
            onDismiss()
            onAction(if (app.isDisabled) AdbFunctionType.ENABLE_APP else AdbFunctionType.DISABLE_APP)
        }
    )
    QadbMenuItem(
        text = l10n("卸载应用", "Uninstall app"),
        icon = Icons.Default.Delete,
        tint = QadbColors.danger,
        textColor = QadbColors.danger,
        onClick = {
            onDismiss()
            onRequestDangerAction(
                AdbFunctionType.UNINSTALL,
                l10n("确认卸载应用", "Confirm uninstall"),
                l10n("将从设备卸载 $appName，请确认继续。", "App $appName will be uninstalled from device. Continue?")
            )
        }
    )
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun AppGridCard(
    app: AppInfo,
    icon: ImageBitmap?,
    selected: Boolean,
    isSplit: Boolean,
    onToggleSelected: () -> Unit,
    onAction: (AdbFunctionType) -> Unit,
    onCopyPackageName: () -> Unit,
    onRequestDangerAction: (AdbFunctionType, String, String) -> Unit
) {
    var contextMenuExpanded by remember { mutableStateOf(false) }
    var contextMenuOffset by remember { mutableStateOf(DpOffset.Zero) }
    val density = LocalDensity.current

    Box(
        modifier = Modifier.pointerInput(app.packageName) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent()
                    if (event.button == PointerButton.Secondary && event.type == androidx.compose.ui.input.pointer.PointerEventType.Press) {
                        val point = event.changes.firstOrNull()?.position
                        if (point != null) {
                            contextMenuOffset = with(density) { DpOffset(point.x.toDp(), point.y.toDp()) }
                        }
                        contextMenuExpanded = true
                    }
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(UiTokens.RadiusMedium),
            color = if (selected) AppVisualTokens.Selected else AppVisualTokens.Surface,
            border = BorderStroke(
                1.dp,
                if (selected) AppVisualTokens.Primary else AppVisualTokens.Border
            )
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 128.dp)
                .padding(UiTokens.SpaceMedium),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppAvatar(app = app, icon = icon, size = 34)
                Spacer(Modifier.weight(1f))
                AppActionMenu(
                    app = app,
                    alpha = 0.86f,
                    onAction = onAction,
                    onCopyPackageName = onCopyPackageName,
                    onRequestDangerAction = onRequestDangerAction
                )
            }

            Text(
                text = app.appName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = AppVisualTokens.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = AppVisualTokens.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(UiTokens.SpaceXSmall))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppTypeTag(text = if (app.isSystemApp) l10n("系统", "System") else l10n("用户", "User"))
                if (isSplit) {
                    Spacer(Modifier.width(UiTokens.SpaceXSmall))
                    AppTypeTag(text = l10n("Split", "Split"), accent = AppVisualTokens.Warning)
                }
                Spacer(modifier = Modifier.weight(1f))
                if (app.isRunning) {
                    AppTypeTag(text = l10n("运行中", "Running"), accent = AppVisualTokens.Success)
                    Spacer(Modifier.width(UiTokens.SpaceSmall))
                }
                Checkbox(
                    checked = selected,
                    onCheckedChange = { onToggleSelected() },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        }

        Box(modifier = Modifier.offset(x = contextMenuOffset.x, y = contextMenuOffset.y)) {
            QadbMenu(
                expanded = contextMenuExpanded,
                onDismissRequest = { contextMenuExpanded = false }
            ) {
                AppMenuItems(
                    app = app,
                    appName = app.appName.takeIf { it.isNotBlank() && it != app.packageName } ?: app.packageName,
                    onAction = onAction,
                    onCopyPackageName = onCopyPackageName,
                    onRequestDangerAction = onRequestDangerAction,
                    onDismiss = { contextMenuExpanded = false }
                )
            }
        }
    }
}

@Composable
private fun AppSelectionBar(
    selectedCount: Int,
    allVisibleSelected: Boolean,
    onToggleAllVisible: () -> Unit,
    onSelectUserApps: () -> Unit,
    onClear: () -> Unit,
    onExport: () -> Unit,
    isExporting: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        color = AppVisualTokens.Selected,
        border = BorderStroke(UiTokens.HairlineWidth, QadbColors.selectedBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
        ) {
            Icon(
                IconParkIcons.Download,
                contentDescription = null,
                tint = AppVisualTokens.Primary,
                modifier = Modifier.size(UiTokens.IconSmall)
            )
            Text(
                text = l10n("已选 $selectedCount 个应用", "$selectedCount selected"),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = AppVisualTokens.Primary
            )
            Spacer(modifier = Modifier.weight(1f))
            TextButton(onClick = onToggleAllVisible) {
                Text(
                    text = if (allVisibleSelected) l10n("取消全选", "Unselect all") else l10n("全选当前", "Select all"),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            TextButton(onClick = onSelectUserApps) {
                Text(text = l10n("仅选用户应用", "User apps only"), style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onClear) {
                Text(text = l10n("清除", "Clear"), style = MaterialTheme.typography.bodySmall)
            }
            OutlinedButton(
                onClick = onExport,
                enabled = !isExporting,
                shape = RoundedCornerShape(UiTokens.RadiusMedium),
                border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.Primary),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = AppVisualTokens.Primary,
                    contentColor = QadbColors.onPrimary,
                    disabledContentColor = QadbColors.onPrimary.copy(alpha = 0.5f)
                ),
                contentPadding = PaddingValues(horizontal = UiTokens.SpaceMedium, vertical = 0.dp),
                modifier = Modifier.height(30.dp)
            ) {
                Icon(
                    IconParkIcons.Download,
                    contentDescription = null,
                    modifier = Modifier.size(UiTokens.IconSmall)
                )
                Spacer(Modifier.width(UiTokens.SpaceXSmall))
                Text(
                    text = l10n("导出选中 APK", "Export selected"),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun AppBatchExportPanel(
    state: ApkBatchExportState,
    onCancel: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(UiTokens.RadiusMedium),
        color = AppVisualTokens.Surface,
        border = BorderStroke(UiTokens.HairlineWidth, AppVisualTokens.BorderStrong)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = UiTokens.SpaceMedium, vertical = UiTokens.SpaceSmall),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = l10n("正在导出 APK", "Exporting APKs"),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = AppVisualTokens.Text
                )
                Spacer(Modifier.width(UiTokens.SpaceSmall))
                Text(
                    text = "${state.done}/${state.total}",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppVisualTokens.Muted
                )
                Spacer(modifier = Modifier.weight(1f))
                TextButton(onClick = onCancel) {
                    Text(text = l10n("取消", "Cancel"), style = MaterialTheme.typography.bodySmall)
                }
            }
            Text(
                text = state.currentApp.ifBlank { l10n("准备中…", "Preparing…") },
                style = MaterialTheme.typography.labelSmall,
                color = AppVisualTokens.Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppProgressBar(progress = state.progress, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun AppProgressBar(progress: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(AppVisualTokens.Border)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(4.dp))
                .background(AppVisualTokens.Primary)
        )
    }
}

@Composable
private fun AppListFooter(count: Int) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = UiTokens.SpaceSmall, start = UiTokens.SpaceXSmall, end = UiTokens.SpaceSmall),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = l10n("共 $count 个应用", "$count apps"),
            style = MaterialTheme.typography.bodySmall,
            color = AppVisualTokens.Muted
        )
        Text(
            text = l10n("右键点击可快速操作", "Right click for quick actions"),
            style = MaterialTheme.typography.bodySmall,
            color = AppVisualTokens.Muted.copy(alpha = 0.62f)
        )
    }
}

