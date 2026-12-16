package com.ludoven.adbtool.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenu as M2DropdownMenu
import androidx.compose.material.DropdownMenuItem as M2DropdownMenuItem
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.ui.mac.*

/** Every context menu in the app shares this width. */
val QadbMenuWidth = 220.dp

/**
 * Shared context-menu container: white surface, 8dp rounded corners, hairline border.
 *
 * Used by the app list, the file browser and any other right-click menu so that all of
 * them look identical (same width, padding, radius and border).
 */
@Composable
fun QadbMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    width: Dp = QadbMenuWidth,
    content: @Composable ColumnScope.() -> Unit
) {
    M2DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        modifier = modifier
            .width(width)
            .background(QadbColors.surface, RoundedCornerShape(UiTokens.RadiusLarge))
            .border(
                width = 1.dp,
                color = QadbColors.border,
                shape = RoundedCornerShape(UiTokens.RadiusLarge)
            )
            .padding(vertical = UiTokens.SpaceXSmall),
        content = content
    )
}

/**
 * Shared menu row: 16dp icon (optional), 13sp medium label, 36dp high, rounded hover.
 * Pass [dividerAbove] to open a new group; [selected] marks the active choice with a check.
 * Keeping every dropdown on this row keeps action menus and choice menus identical.
 */
@Composable
fun QadbMenuItem(
    text: String,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    tint: Color = QadbColors.primary,
    textColor: Color = QadbColors.textPrimary,
    enabled: Boolean = true,
    selected: Boolean = false,
    dividerAbove: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    if (dividerAbove) {
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = UiTokens.SpaceSmall, vertical = UiTokens.SpaceXSmall),
            color = QadbColors.border.copy(alpha = 0.7f)
        )
    }
    M2DropdownMenuItem(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .padding(horizontal = UiTokens.SpaceXSmall)
            .height(36.dp)
            .clip(RoundedCornerShape(UiTokens.RadiusSmall)),
        contentPadding = PaddingValues(horizontal = UiTokens.SpaceSmall, vertical = 0.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.45f),
                modifier = Modifier.size(UiTokens.IconSmall)
            )
            Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = when {
                !enabled -> QadbColors.textSecondary
                selected -> QadbColors.primary
                else -> textColor
            },
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = QadbColors.primary,
                modifier = Modifier.size(UiTokens.IconSmall)
            )
        }
        trailing?.invoke()
    }
}
