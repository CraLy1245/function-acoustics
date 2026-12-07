package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppMode
import com.example.model.MasterBusConfig
import com.example.model.MusicalScale
import com.example.model.SonifyTrack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

@Composable
fun PerformanceDeck(
    sectionName: String,
    tracks: List<SonifyTrack>,
    activeTrackIndex: Int,
    appMode: AppMode,
    globalScale: MusicalScale,
    masterBus: MasterBusConfig,
    canUndoVariation: Boolean,
    accentColor: Color,
    onSelectTrack: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onAddTrack: () -> Unit,
    onDeleteTrack: (Int) -> Unit,
    onXyChange: (x: Float, y: Float) -> Unit,
    onRandomVariation: () -> Unit,
    onUndoVariation: () -> Unit,
    onOpenGlobalSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current

    var draggingXy by remember { mutableStateOf(false) }
    var localX by remember { mutableFloatStateOf(masterBus.xyX) }
    var localY by remember { mutableFloatStateOf(masterBus.xyY) }
    val displayX = if (draggingXy) localX else masterBus.xyX
    val displayY = if (draggingXy) localY else masterBus.xyY
    val latestOnXyChange by rememberUpdatedState(onXyChange)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Expressive Global Settings Summary Card
        LuminousCard(
            accentColor = accentColor,
            contentPadding = 13.dp,
            modifier = Modifier
                .tactileClickable(onClick = onOpenGlobalSettings)
                .testTag("open_global_settings_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(accentColor.copy(alpha = 0.28f), ext.signalCobalt.copy(alpha = 0.22f))
                                )
                            )
                            .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "全曲设置",
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "全曲调性与声场设置",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${globalScale.simpleMoodLabel ?: globalScale.label} · ${masterBus.spacePreset.label} · ${masterBus.toneStyle.label}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "调整",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accentColor
                    )
                }
            }
        }

        // Luminous XY Performance Pad + Variation Controls
        LuminousCard(
            accentColor = accentColor,
            highlighted = draggingXy
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "实时声场触控垫",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "X ${(displayX * 100).toInt()}% · Y ${(displayY * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = accentColor
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(listOf(ext.scopeBg, ext.scopeBgBottom))
                    )
                    .border(
                        1.2.dp,
                        if (draggingXy) accentColor.copy(alpha = 0.85f) else ext.border.copy(alpha = 0.9f),
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("xy_performance_pad")
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val w = size.width.coerceAtLeast(1).toFloat()
                                val h = size.height.coerceAtLeast(1).toFloat()

                                fun emit(pos: Offset) {
                                    val nx = (pos.x / w).coerceIn(0f, 1f)
                                    val ny = (1f - pos.y / h).coerceIn(0f, 1f)
                                    localX = nx
                                    localY = ny
                                    latestOnXyChange(nx, ny)
                                }

                                draggingXy = true
                                emit(down.position)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                down.consume()

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    if (change.position != change.previousPosition) {
                                        change.consume()
                                        emit(change.position)
                                    }
                                }
                                draggingXy = false
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    val cx = displayX.coerceIn(0f, 1f) * w
                    val cy = (1f - displayY.coerceIn(0f, 1f)) * h

                    // Ambient energy field following touch position
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (draggingXy) 0.36f else 0.22f),
                                ext.signalViolet.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = maxOf(w, h) * 0.62f
                        ),
                        radius = maxOf(w, h) * 0.62f,
                        center = Offset(cx, cy)
                    )

                    // Subtle coordinate grid
                    for (i in 1..3) {
                        val gx = w * (i / 4f)
                        val gy = h * (i / 4f)
                        drawLine(ext.scopeGrid, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                        drawLine(ext.scopeGrid, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                    }

                    // Gradient crosshairs
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, accentColor.copy(alpha = 0.65f), Color.Transparent)
                        ),
                        start = Offset(cx, 0f),
                        end = Offset(cx, h),
                        strokeWidth = 1.4.dp.toPx()
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, accentColor.copy(alpha = 0.65f), Color.Transparent)
                        ),
                        start = Offset(0f, cy),
                        end = Offset(w, cy),
                        strokeWidth = 1.4.dp.toPx()
                    )

                    // Concentric sonar rings around active puck
                    drawCircle(
                        color = accentColor.copy(alpha = if (draggingXy) 0.35f else 0.20f),
                        radius = if (draggingXy) 36.dp.toPx() else 24.dp.toPx(),
                        center = Offset(cx, cy),
                        style = Stroke(1.2.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.65f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 28.dp.toPx()
                        ),
                        radius = 28.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(Color.White, if (draggingXy) 7.dp.toPx() else 5.5.dp.toPx(), Offset(cx, cy))
                    drawCircle(
                        accentColor,
                        if (draggingXy) 14.dp.toPx() else 11.dp.toPx(),
                        Offset(cx, cy),
                        style = Stroke(2.2.dp.toPx())
                    )
                }

                // 4 Edge labels: 明亮 / 柔和 / 近景 / 空间
                PadEdgeLabel("明亮", Modifier.align(Alignment.TopCenter).padding(top = 7.dp))
                PadEdgeLabel("柔和", Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp))
                PadEdgeLabel("近景", Modifier.align(Alignment.CenterStart).padding(start = 8.dp))
                PadEdgeLabel("空间", Modifier.align(Alignment.CenterEnd).padding(end = 8.dp))
            }

            // Variation Controls: 随机变奏 & 撤销
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.25f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentColor.copy(alpha = 0.28f), ext.signalCobalt.copy(alpha = 0.24f))
                            )
                        )
                        .border(1.dp, accentColor.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
                        .tactileClickable(onClick = onRandomVariation)
                        .testTag("random_variation_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shuffle,
                        contentDescription = "随机变奏",
                        tint = accentColor,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "随机变奏",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ext.subtleSurface.copy(alpha = 0.75f))
                        .border(1.dp, ext.border, RoundedCornerShape(14.dp))
                        .tactileClickable(enabled = canUndoVariation, onClick = onUndoVariation)
                        .testTag("undo_variation_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "撤销",
                        tint = if (canUndoVariation) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "撤销",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canUndoVariation) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // Multi-Track Ensemble List (up to 10 functions per time segment)
        TrackListPanel(
            sectionName = sectionName,
            tracks = tracks,
            activeTrackIndex = activeTrackIndex,
            appMode = appMode,
            onSelectTrack = onSelectTrack,
            onToggleMute = onToggleMute,
            onToggleSolo = onToggleSolo,
            onAddTrack = onAddTrack,
            onDeleteTrack = onDeleteTrack
        )
    }
}

@Composable
private fun PadEdgeLabel(text: String, modifier: Modifier = Modifier) {
    val ext = LocalSonifyColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0x88080D1A))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = ext.scopeText
        )
    }
}
