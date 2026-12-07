package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NorthEast
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ai.AiArrangementProposal
import com.example.ai.AiEndpointConfig
import com.example.ai.AiProtocol
import com.example.ai.AiProviderPreset
import com.example.ai.AiProviderPresets
import com.example.ai.AiQuickDirectives
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

@Composable
fun AiMixerPanel(
    aiConfig: AiEndpointConfig,
    fetchedModels: List<String>,
    isFetchingModels: Boolean,
    modelFetchError: String?,
    isLoading: Boolean,
    errorMessage: String?,
    pendingProposal: AiArrangementProposal?,
    previewingAfter: Boolean,
    accentColor: Color,
    onSelectPreset: (AiProviderPreset) -> Unit,
    onUpdateConfig: ((AiEndpointConfig) -> AiEndpointConfig) -> Unit,
    onFetchModels: () -> Unit,
    onSubmitPrompt: (String) -> Unit,
    onSwitchPreviewBefore: () -> Unit,
    onSwitchPreviewAfter: () -> Unit,
    onApplyProposal: () -> Unit,
    onDiscardProposal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val activePreset = remember(aiConfig.presetId) { AiProviderPresets.findById(aiConfig.presetId) }

    var promptText by remember { mutableStateOf("") }
    var configExpanded by remember { mutableStateOf(!aiConfig.isReady) }
    var showApiKey by remember { mutableStateOf(false) }
    var modelFilter by remember { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Collapsible Provider / API Key / Online Model Picker Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    width = 1.dp,
                    color = if (aiConfig.isReady) ext.border else ext.signalAmber.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            // Summary Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { configExpanded = !configExpanded }
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .testTag("ai_config_header"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (aiConfig.isReady) accentColor else ext.signalAmber)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.ai_config_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val summaryLine = if (aiConfig.isReady) {
                            "${activePreset.displayName} · ${aiConfig.protocol.label} · ${aiConfig.modelId}"
                        } else {
                            "${activePreset.displayName} · ${stringResource(R.string.ai_config_missing_key)}"
                        }
                        Text(
                            text = summaryLine,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = if (aiConfig.isReady) JetBrainsMonoFamily else MaterialTheme.typography.labelSmall.fontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    imageVector = if (configExpanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = if (configExpanded) "收起接口配置" else "展开接口配置",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (configExpanded) {
                HorizontalDivider(color = ext.border, thickness = 1.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Vendor Preset Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "厂商预设",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiProviderPresets.all.forEach { preset ->
                                val selected = preset.id == aiConfig.presetId
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                        .border(
                                            1.dp,
                                            if (selected) accentColor else ext.border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            modelFilter = ""
                                            onSelectPreset(preset)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("ai_preset_${preset.id}")
                                ) {
                                    Text(
                                        text = preset.displayName,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 2. Protocol Format Toggle (OpenAI Compatible | Anthropic)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "接口协议格式",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AiProtocol.entries.forEach { proto ->
                                val selected = aiConfig.protocol == proto
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (selected) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                        .border(
                                            1.dp,
                                            if (selected) accentColor else ext.border,
                                            RoundedCornerShape(6.dp)
                                        )
                                        .clickable {
                                            onUpdateConfig { it.copy(protocol = proto) }
                                        }
                                        .testTag("ai_protocol_${proto.name}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = proto.label,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                        ),
                                        color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 3. Base URL Input
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "API 地址 (Base URL)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (aiConfig.baseUrl != activePreset.defaultBaseUrl) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable {
                                            onUpdateConfig { it.copy(baseUrl = activePreset.defaultBaseUrl) }
                                        }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("ai_reset_base_url"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.RestartAlt,
                                        contentDescription = "恢复默认地址",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "恢复默认",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        MonoInputBox(
                            value = aiConfig.baseUrl,
                            placeholder = activePreset.defaultBaseUrl,
                            accentColor = accentColor,
                            testTag = "ai_base_url_input",
                            onValueChange = { url -> onUpdateConfig { it.copy(baseUrl = url) } }
                        )
                    }

                    // 4. API Key Input (masked by default)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "API Key",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(7.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (aiConfig.apiKey.isEmpty()) {
                                    Text(
                                        text = if (aiConfig.protocol == AiProtocol.ANTHROPIC) "sk-ant-..." else "sk-...",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 12.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                    )
                                }
                                BasicTextField(
                                    value = aiConfig.apiKey,
                                    onValueChange = { key -> onUpdateConfig { it.copy(apiKey = key.trim()) } },
                                    singleLine = true,
                                    visualTransformation = if (showApiKey) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(accentColor),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("ai_key_input")
                                )
                            }
                            if (aiConfig.apiKey.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "清除 API Key",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { onUpdateConfig { it.copy(apiKey = "") } }
                                        .testTag("ai_key_clear")
                                )
                            }
                            Icon(
                                imageVector = if (showApiKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showApiKey) "隐藏 API Key" else "显示 API Key",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { showApiKey = !showApiKey }
                                    .testTag("ai_key_visibility_toggle")
                            )
                        }
                        Text(
                            text = "密钥仅保存于本机私有存储，仅用于直连所选模型接口",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 5. Model ID + Online Fetch Models Button
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "模型选择",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MonoInputBox(
                                value = aiConfig.modelId,
                                placeholder = activePreset.defaultModel.ifBlank { "输入或拉取模型 ID" },
                                accentColor = accentColor,
                                testTag = "ai_model_input",
                                modifier = Modifier.weight(1f),
                                onValueChange = { m -> onUpdateConfig { it.copy(modelId = m.trim()) } }
                            )
                            val canFetch = aiConfig.apiKey.isNotBlank() && aiConfig.baseUrl.isNotBlank() && !isFetchingModels
                            Row(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(if (canFetch) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                    .border(
                                        1.dp,
                                        if (canFetch) accentColor else ext.border,
                                        RoundedCornerShape(7.dp)
                                    )
                                    .clickable(enabled = canFetch, onClick = onFetchModels)
                                    .padding(horizontal = 10.dp)
                                    .testTag("ai_fetch_models_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isFetchingModels) {
                                    CircularProgressIndicator(
                                        color = accentColor,
                                        strokeWidth = 1.8.dp,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_fetching_models),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.ai_fetch_models),
                                        tint = if (canFetch) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.ai_fetch_models),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = if (canFetch) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (modelFetchError != null) {
                            Text(
                                text = modelFetchError,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = ext.signalCoral
                            )
                        }

                        val candidateModels = if (fetchedModels.isNotEmpty()) {
                            fetchedModels
                        } else {
                            activePreset.suggestedModels
                        }

                        if (candidateModels.isNotEmpty()) {
                            val listLabel = if (fetchedModels.isNotEmpty()) {
                                "在线模型列表（共 ${fetchedModels.size} 个）"
                            } else {
                                "常用预设模型（可点击上方拉取完整在线列表）"
                            }
                            Text(
                                text = listLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (fetchedModels.size > 8) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.background)
                                        .border(1.dp, ext.border, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = "筛选模型",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (modelFilter.isEmpty()) {
                                            Text(
                                                text = "按关键词筛选在线模型",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        BasicTextField(
                                            value = modelFilter,
                                            onValueChange = { modelFilter = it },
                                            singleLine = true,
                                            textStyle = TextStyle(
                                                fontFamily = JetBrainsMonoFamily,
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            ),
                                            cursorBrush = SolidColor(accentColor),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("ai_model_filter_input")
                                        )
                                    }
                                    if (modelFilter.isNotEmpty()) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "清空筛选",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clickable { modelFilter = "" }
                                        )
                                    }
                                }
                            }

                            val displayedModels = remember(candidateModels, modelFilter) {
                                val q = modelFilter.trim()
                                val filtered = if (q.isEmpty()) {
                                    candidateModels
                                } else {
                                    candidateModels.filter { it.contains(q, ignoreCase = true) }
                                }
                                filtered.take(40)
                            }

                            if (displayedModels.isEmpty()) {
                                Text(
                                    text = "未找到匹配的模型名称",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    displayedModels.forEachIndexed { idx, modelName ->
                                        val isSelected = modelName == aiConfig.modelId
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(if (isSelected) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                                .border(
                                                    1.dp,
                                                    if (isSelected) accentColor else ext.border,
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    onUpdateConfig { it.copy(modelId = modelName) }
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                                .testTag("ai_model_chip_$idx")
                                        ) {
                                            Text(
                                                text = modelName,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                                ),
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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

        // Quick Directives Card (4 formal zero-Emoji Chinese directives)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "常用编曲指令",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            AiQuickDirectives.standardDirectives.forEachIndexed { idx, directive ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(MaterialTheme.colorScheme.background)
                        .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                        .clickable(enabled = !isLoading) {
                            if (!aiConfig.isReady) {
                                configExpanded = true
                            }
                            onSubmitPrompt(directive)
                        }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("ai_quick_directive_$idx"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = directive,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Outlined.NorthEast,
                        contentDescription = directive,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Custom Prompt Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.border, RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (promptText.isEmpty()) {
                    Text(
                        text = "输入函数形态、音色或空间调整要求",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BasicTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    textStyle = TextStyle(
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(accentColor),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (promptText.isNotBlank() && !isLoading) accentColor else ext.subtleSurface)
                    .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                    .clickable(enabled = promptText.isNotBlank() && !isLoading) {
                        if (!aiConfig.isReady) {
                            configExpanded = true
                        }
                        val trimmed = promptText.trim()
                        onSubmitPrompt(trimmed)
                        if (aiConfig.isReady) {
                            promptText = ""
                        }
                    }
                    .testTag("ai_prompt_submit"),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = accentColor,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Send,
                        contentDescription = "发送指令",
                        tint = if (promptText.isNotBlank()) Color(0xFF061613) else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = ext.signalCoral
            )
        }

        // Before / After Comparison Card
        if (pendingProposal != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.5.dp, accentColor, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "编曲对比预览",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (pendingProposal.modelUsed.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(ext.subtleSurface)
                                .border(1.dp, ext.border, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = pendingProposal.modelUsed,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Text(
                    text = pendingProposal.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (pendingProposal.changeHighlights.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        pendingProposal.changeHighlights.forEach { item ->
                            Text(
                                text = "· $item",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = ext.border, thickness = 1.dp)

                // A/B Audition Toggle: 修改前 | 修改后
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompareToggleButton(
                        label = "修改前",
                        selected = !previewingAfter,
                        accentColor = accentColor,
                        tag = "ai_compare_before",
                        modifier = Modifier.weight(1f),
                        onClick = onSwitchPreviewBefore
                    )
                    CompareToggleButton(
                        label = "修改后",
                        selected = previewingAfter,
                        accentColor = accentColor,
                        tag = "ai_compare_after",
                        modifier = Modifier.weight(1f),
                        onClick = onSwitchPreviewAfter
                    )
                }

                // Commit / Discard Row: 应用修改 | 放弃
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(accentColor)
                            .clickable(onClick = onApplyProposal)
                            .testTag("ai_apply_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = "应用修改",
                            tint = Color(0xFF061613),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "应用修改",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFF061613)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(0.8f)
                            .height(42.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(ext.subtleSurface)
                            .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                            .clickable(onClick = onDiscardProposal)
                            .testTag("ai_discard_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "放弃",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "放弃",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonoInputBox(
    value: String,
    placeholder: String,
    accentColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    val ext = LocalSonifyColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, ext.border, RoundedCornerShape(7.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(accentColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun CompareToggleButton(
    label: String,
    selected: Boolean,
    accentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Box(
        modifier = modifier
            .height(38.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
            .border(1.dp, if (selected) accentColor else ext.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
