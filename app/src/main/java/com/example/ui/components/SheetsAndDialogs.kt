package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Tune
import com.example.R
import com.example.audio.ExportResult
import com.example.model.AppMode
import com.example.model.ExportFormat
import com.example.model.MasterBusConfig
import com.example.model.MusicalScale
import com.example.model.SonifyPresets
import com.example.model.SonifyProject
import com.example.model.SpacePreset
import com.example.model.ThemeMode
import com.example.model.ToneStyle
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

@Composable
fun PresetLibraryDialog(
    currentName: String,
    accentColor: Color,
    onSelectPreset: (SonifyProject) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Dialog(onDismissRequest = onDismiss) {
        LuminousCard(
            accentColor = accentColor,
            cornerRadius = 24.dp,
            contentPadding = 16.dp,
            verticalSpacing = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "内置函数预设 (${SonifyPresets.all.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            HorizontalDivider(color = ext.border, thickness = 1.dp)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(SonifyPresets.all) { idx, preset ->
                    val isSelected = preset.name == currentName
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) accentColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.background)
                            .border(1.dp, if (isSelected) accentColor else ext.border, RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectPreset(preset)
                                onDismiss()
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                            .testTag("preset_item_$idx"),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${preset.tracks.size} 轨 · ${preset.bpm} BPM",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "y = ${preset.tracks.first().formula}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSettingsDialog(
    appMode: AppMode,
    globalScale: MusicalScale,
    masterBus: MasterBusConfig,
    accentColor: Color,
    onSelectGlobalScale: (MusicalScale) -> Unit,
    onSelectSpacePreset: (SpacePreset) -> Unit,
    onSelectToneStyle: (ToneStyle) -> Unit,
    onUpdateMasterBus: (MasterBusConfig) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Dialog(onDismissRequest = onDismiss) {
        LuminousCard(
            accentColor = accentColor,
            cornerRadius = 24.dp,
            contentPadding = 16.dp,
            verticalSpacing = 12.dp,
            modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "全曲设置",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            HorizontalDivider(color = ext.border, thickness = 1.dp)

            // Global Tonality (一键同步全曲旋律轨音阶)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "全局调性（同步全曲旋律轨道音阶）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HardwareSegmentedControl(
                    items = MusicalScale.simpleMoods,
                    selected = if (globalScale in MusicalScale.simpleMoods) globalScale else MusicalScale.PENTATONIC,
                    labelOf = { it.simpleMoodLabel ?: it.label },
                    onSelect = onSelectGlobalScale,
                    accentColor = accentColor,
                    tagPrefix = "global_mood"
                )
            }

            // 4 Space Presets: 原声 / 室内 / 音乐厅 / 空旷
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "空间声场",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HardwareSegmentedControl(
                    items = SpacePreset.entries,
                    selected = masterBus.spacePreset,
                    labelOf = { it.label },
                    onSelect = onSelectSpacePreset,
                    accentColor = accentColor,
                    tagPrefix = "space_preset"
                )
            }

            // 4 Tone Styles: 清澈 / 温暖 / 宽广 / 饱满
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "听感风格",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HardwareSegmentedControl(
                    items = ToneStyle.entries,
                    selected = masterBus.toneStyle,
                    labelOf = { it.label },
                    onSelect = onSelectToneStyle,
                    accentColor = accentColor,
                    tagPrefix = "tone_style"
                )
            }

            if (appMode == AppMode.PRO) {
                HorizontalDivider(color = ext.border, thickness = 1.dp)
                Text(
                    text = "母带总线与 3 段均衡",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                CompactParamSlider("混响湿声", masterBus.reverbMix, 0f..0.9f, "${(masterBus.reverbMix * 100).toInt()}%", accentColor) {
                    onUpdateMasterBus(masterBus.copy(reverbMix = it))
                }
                CompactParamSlider("混响衰减", masterBus.reverbDecay, 0.1f..0.92f, "${(masterBus.reverbDecay * 100).toInt()}%", accentColor) {
                    onUpdateMasterBus(masterBus.copy(reverbDecay = it))
                }
                CompactParamSlider("延迟混合", masterBus.delayMix, 0f..0.6f, "${(masterBus.delayMix * 100).toInt()}%", accentColor) {
                    onUpdateMasterBus(masterBus.copy(delayMix = it))
                }
                CompactParamSlider("低频均衡", masterBus.eqLowDb, -10f..10f, "${masterBus.eqLowDb.toInt()} dB", accentColor) {
                    onUpdateMasterBus(masterBus.copy(eqLowDb = it))
                }
                CompactParamSlider("中频均衡", masterBus.eqMidDb, -10f..10f, "${masterBus.eqMidDb.toInt()} dB", accentColor) {
                    onUpdateMasterBus(masterBus.copy(eqMidDb = it))
                }
                CompactParamSlider("高频均衡", masterBus.eqHighDb, -10f..10f, "${masterBus.eqHighDb.toInt()} dB", accentColor) {
                    onUpdateMasterBus(masterBus.copy(eqHighDb = it))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "母带动态限制器",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Switch(
                        checked = masterBus.limiterEnabled,
                        onCheckedChange = { onUpdateMasterBus(masterBus.copy(limiterEnabled = it)) }
                    )
                }
            }
        }
    }
}

@Composable
fun ExportAudioDialog(
    appMode: AppMode,
    isExporting: Boolean,
    exportProgress: Float,
    lastResult: ExportResult?,
    accentColor: Color,
    onExport: (ExportFormat) -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Dialog(onDismissRequest = { if (!isExporting) onDismiss() }) {
        LuminousCard(
            accentColor = accentColor,
            cornerRadius = 24.dp,
            contentPadding = 16.dp,
            verticalSpacing = 12.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "音频导出",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable(enabled = !isExporting, onClick = onDismiss)
                )
            }

            HorizontalDivider(color = ext.border, thickness = 1.dp)

            ExportOptionCard(
                title = stringResource(if (appMode == AppMode.SIMPLE) R.string.export_mp3_simple else R.string.export_mp3_pro),
                subtitle = "通用音频封装，适合日常试听与分享",
                icon = Icons.Outlined.Download,
                enabled = !isExporting,
                accentColor = accentColor,
                tag = "export_option_mp3",
                onClick = { onExport(ExportFormat.MP3) }
            )

            ExportOptionCard(
                title = stringResource(if (appMode == AppMode.SIMPLE) R.string.export_flac_simple else R.string.export_flac_pro),
                subtitle = "高保真无损母带渲染，保留完整声学细节",
                icon = Icons.Outlined.AudioFile,
                enabled = !isExporting,
                accentColor = accentColor,
                tag = "export_option_flac",
                onClick = { onExport(ExportFormat.FLAC) }
            )

            if (isExporting) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "正在离线渲染音频 ${(exportProgress * 100).toInt()}%",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = accentColor
                    )
                    LinearProgressIndicator(
                        progress = { exportProgress.coerceIn(0f, 1f) },
                        color = accentColor,
                        trackColor = ext.border,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            if (lastResult != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(if (lastResult.success) accentColor.copy(alpha = 0.12f) else ext.signalCoral.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            if (lastResult.success) accentColor else ext.signalCoral,
                            RoundedCornerShape(7.dp)
                        )
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = lastResult.message,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (lastResult.displayPath.isNotEmpty()) {
                            Text(
                                text = lastResult.displayPath,
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportOptionCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, ext.border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MoreMenuDialog(
    themeMode: ThemeMode,
    accentColor: Color,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onOpenGlobalSettings: () -> Unit,
    onResetToDefaultPreset: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSonifyColors.current
    val themeStatusText = when (themeMode) {
        ThemeMode.SYSTEM -> if (ext.isDark) "当前跟随系统 · 夜晚模式" else "当前跟随系统 · 白天模式"
        ThemeMode.LIGHT -> "固定为流光白天模式"
        ThemeMode.DARK -> "固定为深空夜晚模式"
    }
    val themeHeaderIcon = when (themeMode) {
        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
        ThemeMode.LIGHT -> Icons.Outlined.LightMode
        ThemeMode.DARK -> Icons.Outlined.DarkMode
    }
    Dialog(onDismissRequest = onDismiss) {
        LuminousCard(
            accentColor = accentColor,
            cornerRadius = 24.dp,
            contentPadding = 16.dp,
            verticalSpacing = 10.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "控制台选项",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            HorizontalDivider(color = ext.border, thickness = 1.dp)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f))
                    .border(1.dp, ext.border, RoundedCornerShape(14.dp))
                    .padding(11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = themeHeaderIcon,
                            contentDescription = stringResource(R.string.theme_mode_title),
                            tint = accentColor,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = stringResource(R.string.theme_mode_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = themeStatusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ExpressiveSegmentedControl(
                    items = ThemeMode.entries,
                    selected = themeMode,
                    labelOf = { it.label },
                    onSelect = onSelectThemeMode,
                    accentColor = accentColor,
                    tagPrefix = "menu_theme_mode"
                )
            }

            MenuActionRow(
                title = "全曲调性与声场设置",
                subtitle = "同步全局调式、空间声场与听感风格",
                icon = Icons.Outlined.Tune,
                accentColor = accentColor,
                tag = "menu_global_settings",
                onClick = {
                    onDismiss()
                    onOpenGlobalSettings()
                }
            )

            MenuActionRow(
                title = "重置当前工程",
                subtitle = "恢复默认谐振正弦双轨配置",
                icon = Icons.Outlined.Close,
                accentColor = ext.signalCoral,
                tag = "menu_reset_project",
                onClick = {
                    onResetToDefaultPreset()
                    onDismiss()
                }
            )
        }
    }
}

@Composable
private fun MenuActionRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, ext.border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(11.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(17.dp)
        )
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
