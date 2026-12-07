package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import com.example.model.AppMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

/**
 * Dual-mode transport control bar:
 * SIMPLE: Play/Pause, Tempo (click to expand slider, no Tap BPM), Export (hides Stop & Loop).
 * PRO: Play/Pause, Stop, Tap BPM (测速), Loop Section (循环), Export.
 */
@Composable
fun PlaybackControlBar(
    appMode: AppMode,
    isPlaying: Boolean,
    bpm: Int,
    loopSectionOnly: Boolean,
    accentColor: Color,
    onTogglePlay: () -> Unit,
    onStop: () -> Unit,
    onBpmChange: (Int) -> Unit,
    onToggleLoopSection: () -> Unit,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    var showBpmSlider by remember { mutableStateOf(false) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (appMode == AppMode.SIMPLE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 播放 / 暂停
                TransportActionButton(
                    label = if (isPlaying) "暂停" else "播放",
                    icon = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    highlighted = isPlaying,
                    accentColor = accentColor,
                    tag = "transport_play_pause",
                    modifier = Modifier.weight(1.25f),
                    onClick = onTogglePlay
                )

                // 2. 速度 (popover BPM slider)
                TransportActionButton(
                    label = "速度 $bpm",
                    icon = Icons.Outlined.Speed,
                    highlighted = showBpmSlider,
                    accentColor = accentColor,
                    tag = "transport_tempo",
                    modifier = Modifier.weight(1.1f),
                    onClick = { showBpmSlider = !showBpmSlider }
                )

                // 3. 导出
                TransportActionButton(
                    label = "导出",
                    icon = Icons.Outlined.Download,
                    highlighted = false,
                    accentColor = accentColor,
                    tag = "transport_export",
                    modifier = Modifier.weight(0.95f),
                    onClick = onOpenExport
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportActionButton(
                    label = if (isPlaying) "暂停" else "播放",
                    icon = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                    highlighted = isPlaying,
                    accentColor = accentColor,
                    tag = "transport_play_pause",
                    modifier = Modifier.weight(1.15f),
                    onClick = onTogglePlay
                )
                TransportCompactIconBtn(
                    label = "停止",
                    icon = Icons.Outlined.Stop,
                    active = false,
                    accentColor = accentColor,
                    tag = "transport_stop",
                    onClick = onStop
                )
                TransportActionButton(
                    label = "测速 $bpm",
                    icon = Icons.Outlined.Speed,
                    highlighted = showBpmSlider,
                    accentColor = accentColor,
                    tag = "transport_tap_bpm",
                    modifier = Modifier.weight(1.1f),
                    onClick = {
                        val now = System.currentTimeMillis()
                        val delta = now - lastTapMs
                        lastTapMs = now
                        if (delta in 260L..1600L) {
                            val measured = (60_000L / delta).toInt().coerceIn(50, 200)
                            onBpmChange(measured)
                        } else {
                            showBpmSlider = !showBpmSlider
                        }
                    }
                )
                TransportCompactIconBtn(
                    label = "循环",
                    icon = Icons.Outlined.Repeat,
                    active = loopSectionOnly,
                    accentColor = accentColor,
                    tag = "transport_loop",
                    onClick = onToggleLoopSection
                )
                TransportCompactIconBtn(
                    label = "导出",
                    icon = Icons.Outlined.Download,
                    active = false,
                    accentColor = accentColor,
                    tag = "transport_export",
                    onClick = onOpenExport
                )
            }
        }

        AnimatedVisibility(visible = showBpmSlider) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(ext.subtleSurface)
                    .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "速度",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = bpm.toFloat(),
                    onValueChange = { onBpmChange(it.toInt()) },
                    valueRange = 50f..200f,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = ext.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .testTag("bpm_slider")
                )
                Text(
                    text = "$bpm BPM",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun TransportActionButton(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    accentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (highlighted) accentColor else ext.subtleSurface)
            .border(1.dp, if (highlighted) accentColor else ext.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) Color(0xFF061613) else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlighted) Color(0xFF061613) else MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun TransportCompactIconBtn(
    label: String,
    icon: ImageVector,
    active: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (active) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
            .border(1.dp, if (active) accentColor else ext.border, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp)
        )
    }
}
