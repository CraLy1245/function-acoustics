package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WbSunny
import com.example.R
import com.example.model.AppMode
import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import com.example.model.SonifyTrack
import com.example.model.TimbreType
import com.example.model.TrackRole
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import java.util.Locale
import kotlin.math.abs

/**
 * Math -> Music Anchor Workbench & Track Inspector.
 * Strictly separates SIMPLE (2 cards + Pro CTA) and PRO (Advanced Math Anchor Matrix + Full Synth).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackInspector(
    track: SonifyTrack,
    appMode: AppMode,
    onUpdateTrack: (SonifyTrack) -> Unit,
    onAuditionTimbre: (TimbreType) -> Unit,
    onSwitchToPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val accentColor = Color(track.colorArgb)
    val anchor = track.mathAnchor
    val dr = track.domainRange.clamped()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (appMode == AppMode.SIMPLE) {
            // CARD 1: 参数锚定
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.card_anchor_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // 1. 定义域（横轴 x）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.anchor_domain_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ScanModeChip(
                            label = stringResource(R.string.scan_forward),
                            icon = Icons.AutoMirrored.Outlined.ArrowForward,
                            selected = dr.scanMode == DomainScanMode.FORWARD,
                            accentColor = accentColor,
                            tag = "scan_forward",
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateTrack(track.copy(domainRange = dr.copy(scanMode = DomainScanMode.FORWARD)))
                        }
                        ScanModeChip(
                            label = stringResource(R.string.scan_ping_pong),
                            icon = Icons.Outlined.SwapHoriz,
                            selected = dr.scanMode == DomainScanMode.PING_PONG,
                            accentColor = accentColor,
                            tag = "scan_ping_pong",
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateTrack(track.copy(domainRange = dr.copy(scanMode = DomainScanMode.PING_PONG)))
                        }
                        ScanModeChip(
                            label = stringResource(R.string.scan_reverse),
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            selected = dr.scanMode == DomainScanMode.REVERSE,
                            accentColor = accentColor,
                            tag = "scan_reverse",
                            modifier = Modifier.weight(1f)
                        ) {
                            onUpdateTrack(track.copy(domainRange = dr.copy(scanMode = DomainScanMode.REVERSE)))
                        }
                    }

                    AnchorSwitchRow(
                        title = stringResource(R.string.anchor_x_pan),
                        subtitle = stringResource(R.string.anchor_x_pan_desc),
                        icon = Icons.Outlined.SwapHoriz,
                        active = abs(anchor.xToPan) > 0.01f,
                        accentColor = accentColor,
                        tag = "anchor_x_pan_toggle",
                        onToggle = {
                            val nextVal = if (abs(anchor.xToPan) > 0.01f) 0f else 0.7f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(xToPan = nextVal)))
                        }
                    )
                }

                HorizontalDivider(color = ext.border, thickness = 1.dp)

                // 2. 值域（纵轴 y）— 5 multi-select buttons
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.anchor_range_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnchorMultiButton(
                            label = stringResource(R.string.anchor_pitch),
                            icon = Icons.Outlined.MusicNote,
                            active = abs(anchor.yToPitch) > 0.01f,
                            accentColor = accentColor,
                            tag = "anchor_y_pitch"
                        ) {
                            val next = if (abs(anchor.yToPitch) > 0.01f) 0f else 1.0f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToPitch = next)))
                        }
                        AnchorMultiButton(
                            label = stringResource(R.string.anchor_volume),
                            icon = Icons.AutoMirrored.Outlined.VolumeUp,
                            active = abs(anchor.yToVolume) > 0.01f,
                            accentColor = accentColor,
                            tag = "anchor_y_volume"
                        ) {
                            val next = if (abs(anchor.yToVolume) > 0.01f) 0f else 0.65f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToVolume = next)))
                        }
                        AnchorMultiButton(
                            label = stringResource(R.string.anchor_brightness),
                            icon = Icons.Outlined.WbSunny,
                            active = abs(anchor.yToBrightness) > 0.01f,
                            accentColor = accentColor,
                            tag = "anchor_y_brightness"
                        ) {
                            val next = if (abs(anchor.yToBrightness) > 0.01f) 0f else 0.65f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToBrightness = next)))
                        }
                        AnchorMultiButton(
                            label = stringResource(R.string.anchor_reverb),
                            icon = Icons.Outlined.GraphicEq,
                            active = abs(anchor.yToReverb) > 0.01f,
                            accentColor = accentColor,
                            tag = "anchor_y_reverb"
                        ) {
                            val next = if (abs(anchor.yToReverb) > 0.01f) 0f else 0.6f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToReverb = next)))
                        }
                        AnchorMultiButton(
                            label = stringResource(R.string.anchor_pan),
                            icon = Icons.Outlined.SwapHoriz,
                            active = abs(anchor.yToPan) > 0.01f,
                            accentColor = accentColor,
                            tag = "anchor_y_pan"
                        ) {
                            val next = if (abs(anchor.yToPan) > 0.01f) 0f else 0.7f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToPan = next)))
                        }
                    }
                }

                HorizontalDivider(color = ext.border, thickness = 1.dp)

                // 3. 变化率（斜率 |y'|）
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.anchor_slope_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SlopeAnchorRow(
                        title = stringResource(R.string.anchor_slope_brightness),
                        subtitle = stringResource(R.string.anchor_slope_brightness_desc),
                        active = abs(anchor.slopeToBrightness) > 0.01f,
                        accentColor = accentColor,
                        tag = "anchor_slope_brightness_toggle",
                        onToggle = {
                            val next = if (abs(anchor.slopeToBrightness) > 0.01f) 0f else 0.7f
                            onUpdateTrack(track.copy(mathAnchor = anchor.copy(slopeToBrightness = next)))
                        }
                    )
                }
            }

            // CARD 2: 音色与音域
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.card_timbre_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "长按卡片试听",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TimbreCardCarousel(
                    selectedTimbre = track.timbre,
                    accentColor = accentColor,
                    onSelect = { onUpdateTrack(track.copy(timbre = it)) },
                    onAudition = onAuditionTimbre
                )

                CompactParamSlider(
                    label = "音量",
                    value = track.volume,
                    range = 0f..1f,
                    valueLabel = "${(track.volume * 100).toInt()}%",
                    accentColor = accentColor
                ) { onUpdateTrack(track.copy(volume = it)) }

                val registerOptions = listOf(-1, 0, 1)
                val currentRegister = when {
                    track.octaveShift <= -1 -> -1
                    track.octaveShift >= 1 -> 1
                    else -> 0
                }
                HardwareSegmentedControl(
                    items = registerOptions,
                    selected = currentRegister,
                    labelOf = {
                        when (it) {
                            -1 -> "低音域"
                            1 -> "高音域"
                            else -> "中音域"
                        }
                    },
                    onSelect = { onUpdateTrack(track.copy(octaveShift = it)) },
                    accentColor = accentColor,
                    tagPrefix = "simple_register"
                )
            }

            // Bottom Pro Mode CTA
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(ext.subtleSurface)
                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onSwitchToPro)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .testTag("switch_to_pro_cta"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.pro_upgrade_cta),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = "切换至专业模式",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            // PRO MODE: Advanced Math Anchor Matrix + Full Synthesizer Controls
            ProAdvancedAnchorMatrixCard(
                track = track,
                accentColor = accentColor,
                onUpdateTrack = onUpdateTrack
            )

            // Timbre, Role, Octave (-2..+2), Scale, Volume, Pan
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, ext.border, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "音色、声部与音阶参数",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TimbreCardCarousel(
                    selectedTimbre = track.timbre,
                    accentColor = accentColor,
                    onSelect = { onUpdateTrack(track.copy(timbre = it)) },
                    onAudition = onAuditionTimbre
                )

                Text("声部角色", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HardwareSegmentedControl(
                    items = TrackRole.entries,
                    selected = track.role,
                    labelOf = { it.label },
                    onSelect = { onUpdateTrack(track.copy(role = it)) },
                    accentColor = accentColor,
                    tagPrefix = "pro_role"
                )

                Text("八度偏移 (-2 ~ +2)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HardwareSegmentedControl(
                    items = listOf(-2, -1, 0, 1, 2),
                    selected = track.octaveShift.coerceIn(-2, 2),
                    labelOf = { if (it > 0) "+$it" else "$it" },
                    onSelect = { onUpdateTrack(track.copy(octaveShift = it)) },
                    accentColor = accentColor,
                    tagPrefix = "pro_octave"
                )

                Text("轨道调式音阶", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MusicalScale.entries.forEach { sc ->
                        val isSel = sc == track.scale
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                .border(1.dp, if (isSel) accentColor else ext.border, RoundedCornerShape(6.dp))
                                .clickable { onUpdateTrack(track.copy(scale = sc)) }
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = sc.label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                CompactParamSlider("音量", track.volume, 0f..1f, "${(track.volume * 100).toInt()}%", accentColor) {
                    onUpdateTrack(track.copy(volume = it))
                }
                CompactParamSlider("基础声像", track.pan, -1f..1f, String.format(Locale.US, "%+.2f", track.pan), accentColor) {
                    onUpdateTrack(track.copy(pan = it))
                }
                CompactParamSlider("混响发送", track.reverbSend, 0f..1f, "${(track.reverbSend * 100).toInt()}%", accentColor) {
                    onUpdateTrack(track.copy(reverbSend = it))
                }
            }

            AdsrEnvelopeCard(
                adsr = track.adsr,
                accentColor = accentColor,
                onChange = { onUpdateTrack(track.copy(adsr = it)) }
            )

            FilterResponseCard(
                filter = track.filter,
                accentColor = accentColor,
                onChange = { onUpdateTrack(track.copy(filter = it)) }
            )

            StepGateCard(
                enabled = track.gateEnabled,
                pattern = track.gatePattern,
                accentColor = accentColor,
                onToggleEnabled = { onUpdateTrack(track.copy(gateEnabled = it)) },
                onToggleStep = { idx ->
                    val next = track.gatePattern.toMutableList()
                    if (idx in next.indices) {
                        next[idx] = !next[idx]
                        onUpdateTrack(track.copy(gatePattern = next))
                    }
                }
            )
        }
    }
}

@Composable
private fun ProAdvancedAnchorMatrixCard(
    track: SonifyTrack,
    accentColor: Color,
    onUpdateTrack: (SonifyTrack) -> Unit
) {
    val ext = LocalSonifyColors.current
    var expanded by remember { mutableStateOf(true) }
    val dr = track.domainRange.clamped()
    val anchor = track.mathAnchor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .testTag("pro_anchor_matrix_header"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "高级数学锚定",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Icon(
                imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                contentDescription = "展开或收起高级数学锚定",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Scan Mode
                Text("定义域扫描方向", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HardwareSegmentedControl(
                    items = DomainScanMode.entries,
                    selected = dr.scanMode,
                    labelOf = {
                        when (it) {
                            DomainScanMode.FORWARD -> "正向"
                            DomainScanMode.PING_PONG -> "往返"
                            DomainScanMode.REVERSE -> "倒放"
                        }
                    },
                    onSelect = { onUpdateTrack(track.copy(domainRange = dr.copy(scanMode = it))) },
                    accentColor = accentColor,
                    tagPrefix = "pro_scan"
                )

                // Range Overflow Mode
                Text("值域越界策略", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RangeOverflowMode.entries.forEach { mode ->
                        val isSel = dr.overflowMode == mode
                        val label = when (mode) {
                            RangeOverflowMode.CLAMP -> "截断"
                            RangeOverflowMode.FOLD -> "折返"
                            RangeOverflowMode.WRAP -> "循环"
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSel) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                .border(1.dp, if (isSel) accentColor else ext.border, RoundedCornerShape(6.dp))
                                .clickable { onUpdateTrack(track.copy(domainRange = dr.copy(overflowMode = mode))) }
                                .padding(vertical = 7.dp, horizontal = 6.dp)
                                .testTag("overflow_${mode.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OverflowModeGlyph(
                                mode = mode,
                                tint = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 15.dp
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Exact numeric bounds input
                Text("定义域与值域精确数值区间", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NumericBoundField("x1", dr.domainStart, accentColor, Modifier.weight(1f)) { v ->
                        onUpdateTrack(track.copy(domainRange = dr.copy(domainStart = v).clamped()))
                    }
                    NumericBoundField("x2", dr.domainEnd, accentColor, Modifier.weight(1f)) { v ->
                        onUpdateTrack(track.copy(domainRange = dr.copy(domainEnd = v).clamped()))
                    }
                    NumericBoundField("y1", dr.rangeMin, accentColor, Modifier.weight(1f)) { v ->
                        onUpdateTrack(track.copy(domainRange = dr.copy(rangeMin = v).clamped()))
                    }
                    NumericBoundField("y2", dr.rangeMax, accentColor, Modifier.weight(1f)) { v ->
                        onUpdateTrack(track.copy(domainRange = dr.copy(rangeMax = v).clamped()))
                    }
                }

                HorizontalDivider(color = ext.border, thickness = 1.dp)

                // 7 Bidirectional depth sliders (-100% ~ +100%)
                Text("双向锚定深度 (-100% ~ +100%)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                BidirectionalDepthSlider("y -> 音高", anchor.yToPitch, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToPitch = it)))
                }
                BidirectionalDepthSlider("y -> 音量", anchor.yToVolume, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToVolume = it)))
                }
                BidirectionalDepthSlider("y -> 明暗", anchor.yToBrightness, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToBrightness = it)))
                }
                BidirectionalDepthSlider("y -> 混响", anchor.yToReverb, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToReverb = it)))
                }
                BidirectionalDepthSlider("y -> 声道", anchor.yToPan, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(yToPan = it)))
                }
                BidirectionalDepthSlider("|y'| -> 斜率明暗", anchor.slopeToBrightness, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(slopeToBrightness = it)))
                }
                BidirectionalDepthSlider("x -> 声道移动", anchor.xToPan, accentColor) {
                    onUpdateTrack(track.copy(mathAnchor = anchor.copy(xToPan = it)))
                }
            }
        }
    }
}

@Composable
private fun NumericBoundField(
    label: String,
    value: Float,
    accentColor: Color,
    modifier: Modifier = Modifier,
    onCommit: (Float) -> Unit
) {
    val ext = LocalSonifyColors.current
    var text by remember(value) { mutableStateOf(String.format(Locale.US, "%.2f", value)) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, ext.border, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        BasicTextField(
            value = text,
            onValueChange = { raw ->
                text = raw
                raw.toFloatOrNull()?.let { if (it.isFinite()) onCommit(it) }
            },
            textStyle = TextStyle(
                fontFamily = JetBrainsMonoFamily,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface
            ),
            cursorBrush = SolidColor(accentColor),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
    }
}

@Composable
private fun BidirectionalDepthSlider(
    label: String,
    value: Float,
    accentColor: Color,
    onValueChange: (Float) -> Unit
) {
    val pct = (value * 100).toInt()
    val signStr = if (pct > 0) "+$pct%" else "$pct%"
    CompactParamSlider(
        label = label,
        value = value,
        range = -1f..1f,
        valueLabel = signStr,
        accentColor = accentColor,
        onValueChange = {
            // Snap gently to 0 near center
            onValueChange(if (abs(it) < 0.04f) 0f else it)
        }
    )
}

@Composable
private fun ScanModeChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
            .border(1.dp, if (selected) accentColor else ext.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnchorMultiButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
            .border(1.dp, if (active) accentColor else ext.border, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AnchorSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onToggle: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background)
            .border(1.dp, if (active) accentColor else ext.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = if (active) "开启" else "关闭",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SlopeAnchorRow(
    title: String,
    subtitle: String,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onToggle: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background)
            .border(1.dp, if (active) accentColor else ext.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            SlopeGlyph(
                tint = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 16.dp
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(
            text = if (active) "开启" else "关闭",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 11.sp,
            color = if (active) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
