package com.ludoven.adbtool.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.UiTokens

/**
 * 统一的悬浮描边：卡片和列表行悬浮时显示 1dp 主色蓝边，与返回按钮的蓝边一致。
 * 非悬浮时用 [restBorder]（默认透明），不破坏各组件原有的选中态/背景逻辑。
 */
@Composable
fun Modifier.hoverOutline(
    interactionSource: MutableInteractionSource,
    shape: Shape,
    restBorder: Color = Color.Transparent
): Modifier {
    val hovered by interactionSource.collectIsHoveredAsState()
    return this.border(
        border = BorderStroke(
            width = UiTokens.BorderWidth,
            color = if (hovered) QadbColors.primary else restBorder
        ),
        shape = shape
    )
}
