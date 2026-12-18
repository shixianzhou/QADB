package com.ludoven.adbtool.widget

import com.ludoven.adbtool.ui.mac.*

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.UiTokens

data class ProductTab<T>(
    val key: T,
    val label: String,
    val icon: ImageVector
)

@Composable
fun <T> ProductTabBar(
    tabs: List<ProductTab<T>>,
    selected: T,
    onSelected: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEach { tab ->
            val isSelected = tab.key == selected
            val interactionSource = remember { MutableInteractionSource() }
            val isHovered by interactionSource.collectIsHoveredAsState()
            // Deterministic colors: animating from Color.Transparent (RGB 0,0,0)
            // produced dark grey/blue intermediate flashes. No interpolation here.
            val containerColor = when {
                isSelected -> MaterialTheme.colorScheme.primaryContainer
                isHovered -> QadbColors.surfaceHover
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.36f)
            }
            val borderColor = when {
                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                isHovered -> QadbColors.primary
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f)
            }
            Surface(
                onClick = { onSelected(tab.key) },
                modifier = Modifier
                    .semantics {
                        role = Role.Tab
                        this.selected = isSelected
                    }
                    .hoverable(interactionSource),
                shape = RoundedCornerShape(UiTokens.ControlHeight / 2),
                color = containerColor,
                contentColor = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isHovered -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                border = BorderStroke(UiTokens.BorderWidth, borderColor)
            ) {
                Row(
                    modifier = Modifier
                        .height(UiTokens.ToolbarHeight)
                        .padding(horizontal = UiTokens.SpaceMedium),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = null,
                        modifier = Modifier.size(UiTokens.IconSmall)
                    )
                    Spacer(modifier = Modifier.width(UiTokens.SpaceSmall))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
