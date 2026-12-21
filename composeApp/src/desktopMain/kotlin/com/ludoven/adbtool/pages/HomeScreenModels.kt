package com.ludoven.adbtool.pages

import com.ludoven.adbtool.widget.QadbMenu
import com.ludoven.adbtool.widget.QadbMenuItem
import com.ludoven.adbtool.ui.mac.*
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.QadbPalette
import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.entity.MsgContent
import adbtool_desktop.composeapp.generated.resources.Res
import adbtool_desktop.composeapp.generated.resources.*
import adbtool_desktop.composeapp.generated.resources.battery_level
import adbtool_desktop.composeapp.generated.resources.connected
import adbtool_desktop.composeapp.generated.resources.connected_for
import adbtool_desktop.composeapp.generated.resources.connection_info
import adbtool_desktop.composeapp.generated.resources.connection_type
import adbtool_desktop.composeapp.generated.resources.cpu_usage
import adbtool_desktop.composeapp.generated.resources.device_info
import adbtool_desktop.composeapp.generated.resources.android_version
import adbtool_desktop.composeapp.generated.resources.build_fingerprint
import adbtool_desktop.composeapp.generated.resources.device_overview
import adbtool_desktop.composeapp.generated.resources.device_model
import adbtool_desktop.composeapp.generated.resources.device_mirror
import adbtool_desktop.composeapp.generated.resources.device_status
import adbtool_desktop.composeapp.generated.resources.disconnected
import adbtool_desktop.composeapp.generated.resources.disconnect
import adbtool_desktop.composeapp.generated.resources.font_scale
import adbtool_desktop.composeapp.generated.resources.ip_address
import adbtool_desktop.composeapp.generated.resources.install_apk_short
import adbtool_desktop.composeapp.generated.resources.key_screenshot_short
import adbtool_desktop.composeapp.generated.resources.kernel_version
import adbtool_desktop.composeapp.generated.resources.last_refresh
import adbtool_desktop.composeapp.generated.resources.mac_address
import adbtool_desktop.composeapp.generated.resources.manufacturer
import adbtool_desktop.composeapp.generated.resources.memory_usage
import adbtool_desktop.composeapp.generated.resources.no_device
import adbtool_desktop.composeapp.generated.resources.no_device_available
import adbtool_desktop.composeapp.generated.resources.no_device_info
import adbtool_desktop.composeapp.generated.resources.offline
import adbtool_desktop.composeapp.generated.resources.online
import adbtool_desktop.composeapp.generated.resources.open_shell
import adbtool_desktop.composeapp.generated.resources.quick_actions
import adbtool_desktop.composeapp.generated.resources.refresh
import adbtool_desktop.composeapp.generated.resources.port
import adbtool_desktop.composeapp.generated.resources.rom_version
import adbtool_desktop.composeapp.generated.resources.screen_resolution
import adbtool_desktop.composeapp.generated.resources.select_device
import adbtool_desktop.composeapp.generated.resources.select_device_hint
import adbtool_desktop.composeapp.generated.resources.storage_usage
import adbtool_desktop.composeapp.generated.resources.transfer_speed
import adbtool_desktop.composeapp.generated.resources.updated_ago
import adbtool_desktop.composeapp.generated.resources.latency
import adbtool_desktop.composeapp.generated.resources.usb_connection
import adbtool_desktop.composeapp.generated.resources.wireless_connection
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import com.ludoven.adbtool.ui.mac.DropdownMenu
import com.ludoven.adbtool.ui.mac.DropdownMenuItem
import com.ludoven.adbtool.ui.mac.ExperimentalMaterial3Api
import com.ludoven.adbtool.ui.mac.Icon
import com.ludoven.adbtool.ui.mac.MaterialTheme
import com.ludoven.adbtool.ui.mac.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.entity.DeviceInfoData
import com.ludoven.adbtool.ui.icons.IconParkIcons
import com.ludoven.adbtool.util.AdbTool
import com.ludoven.adbtool.util.AdbPathManager
import com.ludoven.adbtool.util.isWirelessAdbConnection
import com.ludoven.adbtool.util.l10n
import com.ludoven.adbtool.viewmodel.DevicesViewModel
import com.ludoven.adbtool.widget.DashboardMetricCard
import com.ludoven.adbtool.widget.DashboardPanel
import com.ludoven.adbtool.widget.DeviceInfoCell
import com.ludoven.adbtool.widget.DeviceMetaChip
import com.ludoven.adbtool.widget.DiagnosticAlertRow
import com.ludoven.adbtool.widget.GlassCard
import com.ludoven.adbtool.widget.HomeToolbarActionButton
import com.ludoven.adbtool.widget.LabeledValueRow
import com.ludoven.adbtool.widget.OutlineActionButton
import com.ludoven.adbtool.widget.QuickActionTile
import com.ludoven.adbtool.widget.QuickActionCard
import com.ludoven.adbtool.widget.ConnectionStatusBadge
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
internal data class HomeToolbarAction(
    val title: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
    val description: String = ""
)

internal data class HomeStatusCardModel(
    val title: String,
    val value: String,
    val supporting: String,
    val icon: ImageVector,
    val accentColor: Color,
    val progress: Float? = null
)

internal data class HomeInfoSummaryRow(
    val label: String,
    val value: String
)

internal data class HomeHeaderMeta(
    val text: String,
    val icon: ImageVector
)

internal fun foregroundAppLabelCacheFile(deviceId: String, packageName: String): java.io.File {
    val key = deviceId.trim().ifBlank { "default" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
    return java.io.File(java.io.File(System.getProperty("user.home"), ".qadb/icons"), "$key/$packageName.label.txt")
}

internal fun readForegroundAppLabel(deviceId: String, packageName: String): String? {
    val file = foregroundAppLabelCacheFile(deviceId, packageName)
    if (!file.isFile) return null
    return runCatching { file.readText().trim() }.getOrNull()?.takeIf { it.isNotEmpty() }
}

internal fun foregroundAppIconCacheFile(deviceId: String, packageName: String): java.io.File {
    val key = deviceId.trim().ifBlank { "default" }.replace(Regex("[^A-Za-z0-9._-]"), "_")
    return java.io.File(
        java.io.File(java.io.File(System.getProperty("user.home"), ".qadb/icons"), key),
        com.ludoven.adbtool.domain.adb.AppIconHelperClient.localIconCacheFileName(packageName)
    )
}

internal fun formatForegroundAppSize(bytes: Long): String {
    if (bytes <= 0L) return "--"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.2f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.0f KB", kb)
        else -> "$bytes B"
    }
}

internal fun parseForegroundAppFocus(output: String): HomeForegroundAppModel? {
    val focusLine = output
        .lineSequence()
        .firstOrNull { it.contains("/") }
        ?.trim()
        .orEmpty()
    if (focusLine.isBlank()) return null
    val component = Regex("""([A-Za-z0-9_.$]+)/(?:([A-Za-z0-9_.$]+))""")
        .find(focusLine)
        ?.value
        ?: return null
    val packageName = component.substringBefore("/")
    val activityName = component.substringAfter("/")
    val appName = packageName.substringAfterLast('.').ifBlank { packageName }
    return HomeForegroundAppModel(
        appName = appName,
        packageName = packageName,
        activityName = activityName,
        focusWindow = focusLine,
        status = l10n("已读取", "Loaded")
    )
}

internal data class HomeForegroundAppModel(
    val appName: String = "--",
    val packageName: String = "--",
    val appSize: String = "--",
    val versionName: String = "--",
    val iconPath: String = "",
    val activityName: String = "--",
    val focusWindow: String = "--",
    val status: String = l10n("未采集", "Not collected")
) {
    fun rows(): List<Pair<String, String>> = listOf(
        l10n("应用名称", "App name") to appName,
        l10n("版本号", "Version") to versionName,
        l10n("应用大小", "App size") to appSize,
        l10n("包名", "Package") to packageName,
        "Activity" to activityName,
        l10n("窗口焦点", "Window focus") to focusWindow,
        l10n("状态", "Status") to status
    )
}

internal data class HomeDiagnosticUiModel(
    val title: String,
    val message: String,
    val actionText: String,
    val icon: ImageVector,
    val accentColor: Color,
    val onClick: () -> Unit
)

internal enum class HomeDiagnosticCode {
    NO_DEVICE,
    STORAGE_LOW,
    LATENCY_HIGH,
    BATTERY_LOW,
    HEALTHY
}

internal fun homeDiagnosticCodes(
    isConnected: Boolean,
    storageProgress: Float,
    latencyMs: Int?,
    batteryProgress: Float
): List<HomeDiagnosticCode> {
    if (!isConnected) return listOf(HomeDiagnosticCode.NO_DEVICE)

    val codes = buildList {
        if (storageProgress >= 0.85f) add(HomeDiagnosticCode.STORAGE_LOW)
        if (latencyMs != null && latencyMs >= 250) add(HomeDiagnosticCode.LATENCY_HIGH)
        if (batteryProgress > 0f && batteryProgress <= 0.2f) add(HomeDiagnosticCode.BATTERY_LOW)
    }

    return codes.ifEmpty { listOf(HomeDiagnosticCode.HEALTHY) }
}

internal data class HomeMetricModel(
    val titleKey: org.jetbrains.compose.resources.StringResource,
    val value: String,
    val icon: ImageVector,
    val accentColor: Color,
    val supporting: String = "",
    val progress: Float,
    val sparkline: Boolean = false
)

internal data class DeviceInfoEntry(
    val label: String,
    val value: String
)

internal fun parsePercentProgress(raw: String?): Float {
    val percent = raw?.trim()?.removeSuffix("%")?.toFloatOrNull() ?: return 0f
    return (percent / 100f).coerceIn(0f, 1f)
}

internal fun parseStorageProgress(raw: String?): Float {
    if (raw.isNullOrBlank()) return 0f
    val match = Regex("""([\d.]+)\s*G?(?:B)?\s*/\s*([\d.]+)\s*G?(?:B)?""").find(raw) ?: return 0f
    val used = match.groupValues.getOrNull(1)?.toFloatOrNull() ?: return 0f
    val total = match.groupValues.getOrNull(2)?.toFloatOrNull() ?: return 0f
    if (total <= 0f) return 0f
    return (used / total).coerceIn(0f, 1f)
}

internal fun formatMemorySupporting(raw: String?): String {
    return if (raw.isNullOrBlank() || raw == "--") {
        l10n("容量未采集", "Capacity not collected")
    } else {
        l10n("当前占用率", "Current usage")
    }
}

internal fun formatStorageSupporting(raw: String?): String {
    val values = parseStorageValues(raw) ?: return l10n("可用空间未采集", "Free space not collected")
    val available = (values.second - values.first).coerceAtLeast(0f)
    return l10n("可用 ${formatStorageNumber(available)}G", "${formatStorageNumber(available)}G available")
}

internal fun parseStorageValues(raw: String?): Pair<Float, Float>? {
    if (raw.isNullOrBlank()) return null
    val match = Regex("""([\d.]+)\s*G?(?:B)?\s*/\s*([\d.]+)\s*G?(?:B)?""").find(raw) ?: return null
    val used = match.groupValues.getOrNull(1)?.toFloatOrNull() ?: return null
    val total = match.groupValues.getOrNull(2)?.toFloatOrNull() ?: return null
    return used to total
}

internal fun formatStorageNumber(value: Float): String {
    val rounded = kotlin.math.round(value * 10f) / 10f
    return if (rounded % 1f == 0f) rounded.toInt().toString() else rounded.toString()
}

internal fun parseLatencyMillis(raw: String?): Int? {
    if (raw.isNullOrBlank()) return null
    return Regex("""(\d+)""").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
}

internal fun buildInlineMetricValue(primary: String, suffix: String): String {
    if (suffix.isBlank()) return primary
    if (primary.isBlank() || primary == "--") return suffix
    return "$primary $suffix"
}

internal fun formatAndroidVersionWithApi(androidVersion: String?, sdkVersion: String?): String {
    val version = androidVersion.orDash()
    val sdk = sdkVersion?.takeIf { it.isNotBlank() } ?: return version
    return if (androidVersion.isNullOrBlank()) "API $sdk" else "$version (API $sdk)"
}

internal fun formatDeviceDisplay(deviceId: String, model: String?): String {
    val cleanModel = model?.trim().orEmpty()
    return if (cleanModel.isNotBlank()) "$cleanModel （$deviceId）" else deviceId
}

internal fun formatPrimaryDeviceName(
    modelFromInfo: String?,
    modelFromMap: String?,
    deviceId: String
): String {
    val model = modelFromInfo?.takeIf { it.isNotBlank() }
        ?: modelFromMap?.takeIf { it.isNotBlank() }
    return model ?: deviceId
}

internal fun formatConnectedDuration(connectedSince: LocalDateTime?): String {
    if (connectedSince == null) return "--"
    val duration = Duration.between(connectedSince, LocalDateTime.now()).coerceAtLeast(Duration.ZERO)
    val hours = duration.toHours()
    val minutes = duration.toMinutes() % 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}

internal fun formatRelativeRefresh(rawTime: String): String {
    val parsed = runCatching {
        LocalDateTime.parse(rawTime, REFRESH_TIME_FORMATTER)
    }.getOrNull() ?: return "--"
    val duration = Duration.between(parsed, LocalDateTime.now()).coerceAtLeast(Duration.ZERO)
    val seconds = duration.seconds
    return when {
        seconds < 10 -> "0s"
        seconds < 60 -> "${seconds}s"
        seconds < 3600 -> "${seconds / 60}m"
        else -> "${seconds / 3600}h"
    }
}

internal fun extractPort(deviceId: String?, ipAddress: String?): String {
    val port = deviceId
        ?.substringAfterLast(':', "")
        ?.takeIf { it.all(Char::isDigit) && it.isNotBlank() }
    if (!port.isNullOrBlank()) return port
    return if (!ipAddress.isNullOrBlank()) "5555" else "--"
}

internal fun String?.orDash(fallback: String = "--"): String {
    return if (this.isNullOrBlank()) fallback else this
}

private val REFRESH_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
