package com.ludoven.adbtool.widget

import com.ludoven.adbtool.ui.mac.*

import adbtool_desktop.composeapp.generated.resources.Res
import adbtool_desktop.composeapp.generated.resources.ic_logo_vector
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.ludoven.adbtool.ui.icons.IconParkIcons
import com.ludoven.adbtool.ui.mac.DropdownMenu
import com.ludoven.adbtool.ui.mac.DropdownMenuItem
import com.ludoven.adbtool.ui.mac.Icon
import com.ludoven.adbtool.ui.mac.MaterialTheme
import com.ludoven.adbtool.ui.mac.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.TabItem
import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.QadbColors
import org.jetbrains.compose.resources.painterResource

@Composable
fun Sidebar(
    groups: List<SidebarGroup>,
    selectedRoute: String,
    connectedDeviceCount: Int,
    devices: List<String>,
    selectedDevice: String?,
    deviceDisplayNames: Map<String, String>,
    onItemClick: (String) -> Unit,
    onDeviceSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(UiTokens.SidebarWidth),
        shape = RoundedCornerShape(UiTokens.RadiusSmall),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(
                    start = UiTokens.SpaceSmall,
                    top = UiTokens.SpaceSmall,
                    end = UiTokens.SpaceSmall,
                    bottom = UiTokens.SpaceSmall
                ),
            verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(
                    start = UiTokens.SpaceSmall,
                    top = UiTokens.SpaceXSmall,
                    bottom = UiTokens.SpaceSmall
                )
            ) {
                Image(
                    painter = painterResource(Res.drawable.ic_logo_vector),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
                Text(
                    text = "ADB",
                    style = MaterialTheme.typography.subtitle1,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                )
            }

            SidebarSearchEntry(onClick = { onItemClick("common") })

            groups.forEachIndexed { groupIndex, group ->
                if (groupIndex > 0) {
                    Spacer(modifier = Modifier.height(UiTokens.SpaceSmall))
                }
                Text(
                    text = group.label,
                    style = MaterialTheme.typography.overline,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    modifier = Modifier.padding(
                        start = UiTokens.SpaceSmall + 4.dp,
                        top = UiTokens.SpaceXSmall,
                        bottom = UiTokens.SpaceXSmall
                    )
                )
                group.items.forEach { item ->
                    SidebarItem(
                        item = item,
                        isSelected = selectedRoute == item.route,
                        onClick = { onItemClick(item.route) }
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            ConnectedStatusCard(
                connectedDeviceCount = connectedDeviceCount,
                devices = devices,
                selectedDevice = selectedDevice,
                deviceDisplayNames = deviceDisplayNames,
                onDeviceSelected = onDeviceSelected
            )
        }
    }
}

@Composable
private fun SidebarSearchEntry(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val shape = RoundedCornerShape(UiTokens.RadiusSmall)
    val fill by animateColorAsState(
        targetValue = if (isHovered) QadbColors.surfaceHover else MaterialTheme.colorScheme.surface.copy(alpha = 0.6f),
        animationSpec = tween(UiTokens.HoverDurationMillis)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiTokens.ToolbarHeight)
            .clip(shape)
            .background(fill)
            .border(UiTokens.HairlineWidth, QadbColors.border, shape)
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = IconParkIcons.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(UiTokens.IconSmall)
        )
        Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
        Text(
            text = com.ludoven.adbtool.util.l10n("搜索命令", "Search commands"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(UiTokens.RadiusSmall))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "Ctrl K",
                style = MaterialTheme.typography.overline,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SidebarItem(
    item: TabItem,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    // 与右侧内容卡片圆角（RadiusLarge）保持一致
    val shape = RoundedCornerShape(UiTokens.RadiusLarge)

    // Use deterministic colors with no interpolation: animating from Color.Transparent
    // (RGB 0,0,0) to a light tint passes through dark grey/blue intermediate frames,
    // which shows up as a brief grey/blue flash on hover and selection.
    val backgroundColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isHovered -> QadbColors.surfaceHover
        else -> Color.Transparent
    }
    val contentColor = when {
        isSelected -> MaterialTheme.colorScheme.primary
        isHovered -> MaterialTheme.colorScheme.onSurface
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(UiTokens.ToolbarHeight)
            .clip(shape)
            .background(backgroundColor)
            .semantics {
                role = Role.Button
                selected = isSelected
            }
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(start = UiTokens.SpaceXSmall, end = UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isSelected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(UiTokens.BadgeRadius))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
        } else {
            Spacer(modifier = Modifier.width(3.dp))
            Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
        }

        Icon(
            imageVector = item.icon,
            contentDescription = item.title,
            tint = contentColor,
            modifier = Modifier.size(UiTokens.IconMedium)
        )

        Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))

        Text(
            text = item.title,
            color = contentColor,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ConnectedStatusCard(
    connectedDeviceCount: Int,
    devices: List<String>,
    selectedDevice: String?,
    deviceDisplayNames: Map<String, String>,
    onDeviceSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var isFocused by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var pointerFocused by remember { mutableStateOf(false) }
    LaunchedEffect(isPressed) { if (isPressed) pointerFocused = true }
    val shape = RoundedCornerShape(UiTokens.RowRadius)
    val isConnected = !selectedDevice.isNullOrBlank() && connectedDeviceCount > 0
    val statusColor = if (isConnected) QadbColors.success else MaterialTheme.colorScheme.onSurfaceVariant
    val noDeviceText = com.ludoven.adbtool.util.l10n("无设备", "No Device")
    val selectedModel = selectedDevice
        ?.let { deviceDisplayNames[it]?.trim().orEmpty() }
        .orEmpty()
    val selectedTitle = selectedModel
        .takeIf { it.isNotBlank() }
        ?: selectedDevice
        ?: noDeviceText
    val selectedAddress = selectedDevice
        ?.let { formatSidebarDeviceAddress(it) }
        .orEmpty()
    val statusText = if (isConnected) com.ludoven.adbtool.util.l10n("已连接", "Connected") else com.ludoven.adbtool.util.l10n("未连接", "Disconnected")
    val countText = com.ludoven.adbtool.util.l10n("$connectedDeviceCount 个设备在线", "$connectedDeviceCount devices online")

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                .border(
                    width = if (isFocused && !pointerFocused) 2.dp else UiTokens.HairlineWidth,
                    color = if (isFocused && !pointerFocused) MaterialTheme.colorScheme.primary else QadbColors.border,
                    shape = shape
                )
                .semantics {
                    role = Role.Button
                    stateDescription = if (expanded) "Expanded" else "Collapsed"
                }
                .onFocusChanged {
                    isFocused = it.isFocused
                    if (!it.isFocused) pointerFocused = false
                }
                .clickable(
                    enabled = devices.isNotEmpty(),
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button
                ) { expanded = !expanded }
                .focusable(enabled = devices.isNotEmpty(), interactionSource = interactionSource)
                .padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceSmall),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(UiTokens.BadgeRadius))
                    .background(statusColor)
            )

            Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)) {
                Text(
                    text = "$statusText · $countText",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = selectedTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isConnected && selectedAddress.isNotBlank()) {
                    Text(
                        text = selectedAddress,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Icon(
                imageVector = IconParkIcons.Right,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(UiTokens.IconSmall)
            )
        }

        QadbMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            width = 208.dp
        ) {
            devices.forEach { deviceId ->
                QadbMenuItem(
                    text = formatSidebarDeviceDisplay(deviceId, deviceDisplayNames[deviceId]),
                    onClick = {
                        onDeviceSelected(deviceId)
                        expanded = false
                    }
                )
            }
        }
    }
}

private fun formatSidebarDeviceDisplay(deviceId: String, model: String?): String {
    val cleanModel = model?.trim().orEmpty()
    return if (cleanModel.isNotBlank()) "$cleanModel ($deviceId)" else deviceId
}

private fun formatSidebarDeviceAddress(deviceId: String): String =
    deviceId.substringBefore(":").takeIf { it.isNotBlank() } ?: deviceId
