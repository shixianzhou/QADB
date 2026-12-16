package com.ludoven.adbtool.pages

import com.ludoven.adbtool.UiTokens
import com.ludoven.adbtool.QadbColors
import com.ludoven.adbtool.QadbPalette
import com.ludoven.adbtool.ui.icons.IconParkIcons
import com.ludoven.adbtool.ui.mac.*
import com.ludoven.adbtool.widget.QadbMenu
import com.ludoven.adbtool.widget.QadbMenuItem
import adbtool_desktop.composeapp.generated.resources.Res
import adbtool_desktop.composeapp.generated.resources.apk_not_selected
import adbtool_desktop.composeapp.generated.resources.confirm
import adbtool_desktop.composeapp.generated.resources.tip_title
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenSearchDesktop
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wifi
import com.ludoven.adbtool.ui.mac.AlertDialog
import com.ludoven.adbtool.ui.mac.Card
import com.ludoven.adbtool.ui.mac.CardDefaults
import com.ludoven.adbtool.ui.mac.Icon
import com.ludoven.adbtool.ui.mac.MaterialTheme
import com.ludoven.adbtool.ui.mac.OutlinedTextField
import com.ludoven.adbtool.ui.mac.OutlinedTextFieldDefaults
import com.ludoven.adbtool.ui.mac.Scaffold
import com.ludoven.adbtool.ui.mac.Text
import com.ludoven.adbtool.ui.mac.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ludoven.adbtool.entity.AdbFunctionType
import com.ludoven.adbtool.entity.MsgContent
import com.ludoven.adbtool.util.AdbTool
import com.ludoven.adbtool.util.CommandFavoritesManager
import com.ludoven.adbtool.util.CustomCommand
import com.ludoven.adbtool.util.CustomCommandManager
import com.ludoven.adbtool.util.copyPlainTextToClipboard
import com.ludoven.adbtool.util.l10n
import com.ludoven.adbtool.viewmodel.CommonModel
import com.ludoven.adbtool.widget.InlineStatusBanner
import com.ludoven.adbtool.widget.InlineStatusTone
import java.io.InputStreamReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun TipDialog(dialogText: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.tip_title)) },
        text = { Text(dialogText) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.confirm))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
internal fun CustomCommandDialog(
    initialCommand: CustomCommand?,
    onDismiss: () -> Unit,
    onConfirm: (CustomCommand) -> Unit
) {
    val isEditing = initialCommand != null
    var title by remember { mutableStateOf(initialCommand?.title.orEmpty()) }
    var commandPreview by remember { mutableStateOf(initialCommand?.commandPreview.orEmpty()) }
    var shellCommand by remember { mutableStateOf(initialCommand?.shellCommand.orEmpty()) }
    var description by remember { mutableStateOf(initialCommand?.description.orEmpty()) }
    var categoryKey by remember { mutableStateOf(initialCommand?.categoryKey ?: "device") }
    var categoryExpanded by remember { mutableStateOf(false) }

    val categoryOptions = listOf(
        "device" to l10n("设备", "Device"),
        "app" to l10n("应用管理", "Apps"),
        "file" to l10n("文件操作", "Files"),
        "input" to l10n("输入控制", "Input"),
        "screen" to l10n("截图录屏", "Screen"),
        "network" to l10n("网络调试", "Network"),
        "log" to l10n("日志", "Logs"),
        "tv" to l10n("TV盒子", "TV")
    )
    val selectedCategoryLabel = categoryOptions.firstOrNull { it.first == categoryKey }?.second ?: categoryOptions[0].second

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)) {
                Row(
                    modifier = Modifier.widthIn(min = 520.dp, max = 560.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), RoundedCornerShape(UiTokens.RadiusMedium)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(UiTokens.IconMedium)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)) {
                        Text(
                            text = if (isEditing) l10n("编辑自定义命令", "Edit Custom Command")
                            else l10n("添加自定义命令", "Add Custom Command"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = l10n("配置命令标题、执行内容和分类", "Configure title, command body and category"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .widthIn(min = 520.dp, max = 560.dp)
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .widthIn(min = 520.dp, max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)
            ) {
                CustomCommandDialogField(
                    label = l10n("命令标题", "Command title"),
                    value = title,
                    onValueChange = { title = it },
                    placeholder = l10n("例：查看设备信息", "e.g.: Show device info"),
                    required = true
                )

                CustomCommandDialogField(
                    label = l10n("ADB 命令", "ADB command"),
                    value = commandPreview,
                    onValueChange = { commandPreview = it },
                    placeholder = l10n("例：adb shell getprop ro.build.display.id", "e.g.: adb shell getprop ro.build.display.id"),
                    required = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceMedium)
                ) {
                    CustomCommandDialogField(
                        label = l10n("Shell 命令", "Shell command"),
                        value = shellCommand,
                        onValueChange = { shellCommand = it },
                        placeholder = l10n("可选，留空则直接执行 ADB 命令", "Optional, leave empty to run ADB command"),
                        modifier = Modifier.weight(1f)
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
                    ) {
                        Text(
                            text = l10n("分类", "Category"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box {
                            OutlinedTextField(
                                value = selectedCategoryLabel,
                                onValueChange = {},
                                readOnly = true,
                                singleLine = true,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded)
                                },
                                shape = RoundedCornerShape(UiTokens.RadiusMedium),
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 42.dp)
                                    .clickable { categoryExpanded = !categoryExpanded }
                            )
                            QadbMenu(
                                expanded = categoryExpanded,
                                onDismissRequest = { categoryExpanded = false },
                                width = 184.dp
                            ) {
                                categoryOptions.forEach { (key, label) ->
                                    QadbMenuItem(
                                        text = label,
                                        selected = categoryKey == key,
                                        onClick = {
                                            categoryKey = key
                                            categoryExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                CustomCommandDialogField(
                    label = l10n("描述", "Description"),
                    value = description,
                    onValueChange = { description = it },
                    placeholder = l10n("可选，命令的简要说明", "Optional, brief description of the command")
                )

                Text(
                    text = l10n("可使用 {package} 和 {text} 作为占位符。", "You can use {package} and {text} as placeholders."),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            CommandActionButton(
                text = if (isEditing) l10n("保存", "Save") else l10n("添加", "Add"),
                icon = Icons.Default.Add,
                onClick = {
                    val finalTitle = title.trim()
                    val finalCommand = commandPreview.trim()
                    if (finalTitle.isNotBlank() && finalCommand.isNotBlank()) {
                        val cmd = CustomCommand(
                            id = initialCommand?.id ?: "custom_${java.util.UUID.randomUUID()}",
                            title = finalTitle,
                            description = description.trim(),
                            commandPreview = finalCommand,
                            categoryKey = categoryKey,
                            shellCommand = shellCommand.trim()
                        )
                        onConfirm(cmd)
                    }
                },
                enabled = title.trim().isNotBlank() && commandPreview.trim().isNotBlank(),
                primary = true,
                modifier = Modifier.height(32.dp)
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.height(32.dp),
                contentPadding = PaddingValues(horizontal = UiTokens.SpaceMedium, vertical = 0.dp)
            ) {
                Text(l10n("取消", "Cancel"))
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
internal fun CustomCommandDialogField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    required: Boolean = false
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(UiTokens.SpaceSmall)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(UiTokens.SpaceXSmall)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            if (required) {
                Text(
                    text = "*",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            placeholder = {
                Text(
                    text = placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            textStyle = MaterialTheme.typography.bodySmall.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(UiTokens.RadiusMedium),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 42.dp)
        )
    }
}
