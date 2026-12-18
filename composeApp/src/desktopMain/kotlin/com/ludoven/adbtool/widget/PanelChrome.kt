package com.ludoven.adbtool.widget

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.ui.mac.MaterialTheme
import com.ludoven.adbtool.ui.mac.Text
import com.ludoven.adbtool.util.LanguageManager
import com.ludoven.adbtool.util.ThemeManager
import com.ludoven.adbtool.util.l10n

private data class PageTitle(val title: String, val subtitle: String)

private fun pageTitleForRoute(route: String): PageTitle = when (route) {
    "home" -> PageTitle(l10n("首页", "Home"), l10n("设备概览与快速操作", "Device overview and quick actions"))
    "common" -> PageTitle(l10n("命令中心", "Command center"), l10n("常用 ADB 命令集合", "Common ADB commands"))
    "device-control" -> PageTitle(l10n("设备控制", "Device control"), l10n("镜像、按键与系统控制", "Mirror, keys and system control"))
    "app" -> PageTitle(l10n("应用管理", "Apps"), l10n("安装、卸载与应用信息", "Install, uninstall and app info"))
    "filebrowser" -> PageTitle(l10n("文件管理", "Files"), l10n("浏览与传输设备文件", "Browse and transfer device files"))
    "diagnostics" -> PageTitle(l10n("诊断", "Diagnostics"), l10n("日志与进程", "Logs and processes"))
    "terminal" -> PageTitle(l10n("终端", "Terminal"), l10n("交互式 Shell", "Interactive shell"))
    "setting" -> PageTitle(l10n("设置", "Settings"), l10n("主题、语言与 ADB 配置", "Theme, language and ADB settings"))
    else -> PageTitle(l10n("首页", "Home"), l10n("设备概览与快速操作", "Device overview and quick actions"))
}

@Composable
fun AppTopBar(
    route: String,
    themeMode: ThemeManager.ThemeMode,
    onToggleTheme: () -> Unit
) {
    val page = pageTitleForRoute(route)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiTokens.PageHeaderHeight)
            .padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = page.title,
            style = MaterialTheme.typography.subtitle1,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(UiTokens.SpaceMedium))
        Text(
            text = page.subtitle,
            style = MaterialTheme.typography.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        SegmentedThemeControl(themeMode = themeMode, onToggleTheme = onToggleTheme)

        Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
        LanguageToggleButton()
    }
}

@Composable
private fun SegmentedThemeControl(
    themeMode: ThemeManager.ThemeMode,
    onToggleTheme: () -> Unit
) {
    val shape = RoundedCornerShape(UiTokens.RadiusSmall)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .border(UiTokens.HairlineWidth, QadbColors.border, shape)
            .padding(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ThemeSegment(
            label = l10n("浅色", "Light"),
            selected = themeMode == ThemeManager.ThemeMode.LIGHT,
            onClick = onToggleTheme
        )
        ThemeSegment(
            label = l10n("深色", "Dark"),
            selected = themeMode == ThemeManager.ThemeMode.DARK,
            onClick = onToggleTheme
        )
    }
}

@Composable
private fun ThemeSegment(label: String, selected: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(UiTokens.RowRadius)
    val background by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            hovered -> QadbColors.surfaceHover
            else -> Color.Transparent
        },
        animationSpec = tween(UiTokens.HoverDurationMillis)
    )
    val foreground = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .semantics { role = Role.Button }
            .padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = foreground,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun LanguageToggleButton() {
    val current by LanguageManager.currentLanguage.collectAsState()
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(UiTokens.RadiusSmall)
    val background by animateColorAsState(
        targetValue = if (hovered) QadbColors.surfaceHover else Color.Transparent,
        animationSpec = tween(UiTokens.HoverDurationMillis)
    )
    val label = when (current) {
        LanguageManager.Language.CHINESE -> "中文"
        LanguageManager.Language.ENGLISH -> "EN"
    }
    Box(
        modifier = Modifier
            .clip(shape)
            .background(background)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button) {
                val next = if (current == LanguageManager.Language.CHINESE) {
                    LanguageManager.Language.ENGLISH
                } else {
                    LanguageManager.Language.CHINESE
                }
                LanguageManager.setLanguage(next)
            }
            .semantics { role = Role.Button }
            .padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun AppStatusBar() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.dp)
            .padding(horizontal = UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)
    ) {
        Text(
            text = "QADB",
            style = MaterialTheme.typography.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = l10n("内置 ADB", "Built-in ADB"),
            style = MaterialTheme.typography.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        Text(
            text = "Ctrl K  ${l10n("命令", "Commands")}   Ctrl T  ${l10n("终端", "Terminal")}   Ctrl R  ${l10n("刷新", "Refresh")}",
            style = MaterialTheme.typography.overline,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
