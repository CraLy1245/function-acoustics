package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.audio.PlaybackTelemetry
import com.example.model.AppMode
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun PlaybackControlBar(
    appMode: AppMode,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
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
    val isPlayingFlow = remember(telemetryFlow) {
        telemetryFlow.map { it.isPlaying }.distinctUntilChanged()
    }
    val isPlaying by isPlayingFlow.collectAsStateWithLifecycle(initialValue = telemetryFlow.value.isPlaying)

    var showBpmSlider by remember { mutableStateOf(false) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    LuminousCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 20.dp,
        contentPadding = 10.dp,
        verticalSpacing = 8.dp
    ) {
        if (appMode == AppMode.SIMPLE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportActionButton(
                    label = if (isPlaying) "暂停" else "播放",
                    icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    primaryGlow = isPlaying,
                    highlighted = isPlaying,
                    accentColor = accentColor,
                    tag = "transport_play_pause",
                    modifier = Modifier.weight(1.28f),
                    onClick = onTogglePlay
                )

                TransportActionButton(
                    label = "速度 $bpm",
                    icon = Icons.Outlined.Speed,
                    primaryGlow = false,
                    highlighted = showBpmSlider,
                    accentColor = accentColor,
                    tag = "transport_tempo",
                    modifier = Modifier.weight(1.1f),
                    onClick = { showBpmSlider = !showBpmSlider }
                )

                TransportActionButton(
                    label = "导出",
                    icon = Icons.Outlined.Download,
                    primaryGlow = false,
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
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportActionButton(
                    label = if (isPlaying) "暂停" else "播放",
                    icon = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    primaryGlow = isPlaying,
                    highlighted = isPlaying,
                    accentColor = accentColor,
                    tag = "transport_play_pause",
                    modifier = Modifier.weight(1.18f),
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
                    primaryGlow = false,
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

        AnimatedVisibility(
            visible = showBpmSlider,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(ext.subtleSurface.copy(alpha = 0.85f))
                    .border(1.dp, ext.border.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "速度",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FluidSynthSlider(
                    value = bpm.toFloat(),
                    onValueChange = { onBpmChange(it.toInt()) },
                    valueRange = 50f..200f,
                    accentColor = accentColor,
                    testTagName = "bpm_slider",
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "$bpm BPM",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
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
    primaryGlow: Boolean,
    highlighted: Boolean,
    accentColor: Color,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    val shape = RoundedCornerShape(14.dp)
    val bgBrush = when {
        primaryGlow -> Brush.horizontalGradient(listOf(accentColor, ext.accentGlow))
        highlighted -> Brush.horizontalGradient(listOf(accentColor.copy(alpha = 0.25f), ext.signalCobalt.copy(alpha = 0.22f)))
        else -> Brush.verticalGradient(listOf(ext.subtleSurface, ext.subtleSurface.copy(alpha = 0.78f)))
    }
    Row(
        modifier = modifier
            .height(46.dp)
            .clip(shape)
            .background(bgBrush)
            .border(
                width = 1.dp,
                color = if (primaryGlow || highlighted) accentColor.copy(alpha = 0.85f) else ext.border.copy(alpha = 0.85f),
                shape = shape
            )
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (primaryGlow) Color(0xFF041A18) else if (highlighted) accentColor else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (primaryGlow) Color(0xFF041A18) else MaterialTheme.colorScheme.onSurface,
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
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(shape)
            .background(if (active) accentColor.copy(alpha = 0.24f) else ext.subtleSurface.copy(alpha = 0.88f))
            .border(1.dp, if (active) accentColor else ext.border.copy(alpha = 0.85f), shape)
            .tactileClickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(18.dp)
        )
    }
}
