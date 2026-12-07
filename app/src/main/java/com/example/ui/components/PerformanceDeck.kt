package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Tune
import com.example.model.AppMode
import com.example.model.MasterBusConfig
import com.example.model.MusicalScale
import com.example.model.SonifyTrack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

@Composable
fun PerformanceDeck(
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

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Quick Global Settings Summary Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(9.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.border, RoundedCornerShape(9.dp))
                .clickable(onClick = onOpenGlobalSettings)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("open_global_settings_card"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = "全曲设置",
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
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
            Text(
                text = "调整",
                style = MaterialTheme.typography.labelMedium,
                color = accentColor
            )
        }

        // XY Performance Pad + Variation Controls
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
                    text = "实时声场触控垫",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "X ${(masterBus.xyX * 100).toInt()}% · Y ${(masterBus.xyY * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // XY Pad with 4 edge labels: 明亮 / 柔和 / 近景 / 空间
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ext.scopeBg)
                    .border(1.dp, ext.border, RoundedCornerShape(8.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("xy_performance_pad")
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (1f - offset.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onXyChange(nx, ny)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val nx = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                val ny = (1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                onXyChange(nx, ny)
                            }
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    for (i in 1..3) {
                        val gx = w * (i / 4f)
                        val gy = h * (i / 4f)
                        drawLine(ext.scopeGrid, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                        drawLine(ext.scopeGrid, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                    }
                    val cx = masterBus.xyX.coerceIn(0f, 1f) * w
                    val cy = (1f - masterBus.xyY.coerceIn(0f, 1f)) * h
                    drawLine(accentColor.copy(alpha = 0.35f), Offset(cx, 0f), Offset(cx, h), 1.dp.toPx())
                    drawLine(accentColor.copy(alpha = 0.35f), Offset(0f, cy), Offset(w, cy), 1.dp.toPx())

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.45f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = 34.dp.toPx()
                        ),
                        radius = 34.dp.toPx(),
                        center = Offset(cx, cy)
                    )
                    drawCircle(Color.White, 5.dp.toPx(), Offset(cx, cy))
                    drawCircle(accentColor, 10.dp.toPx(), Offset(cx, cy), style = Stroke(1.8.dp.toPx()))
                }

                // 4 Edge labels per V3.1 table: 明亮 / 柔和 / 近景 / 空间
                Text(
                    text = "明亮",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.scopeText,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )
                Text(
                    text = "柔和",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.scopeText,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
                Text(
                    text = "近景",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.scopeText,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                )
                Text(
                    text = "空间",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.scopeText,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 8.dp)
                )
            }

            // Variation Controls: 随机变奏 & 撤销
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor, RoundedCornerShape(7.dp))
                        .clickable(onClick = onRandomVariation)
                        .testTag("random_variation_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shuffle,
                        contentDescription = "随机变奏",
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "随机变奏",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(0.8f)
                        .height(42.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(ext.subtleSurface)
                        .border(1.dp, ext.border, RoundedCornerShape(7.dp))
                        .clickable(enabled = canUndoVariation, onClick = onUndoVariation)
                        .testTag("undo_variation_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Undo,
                        contentDescription = "撤销",
                        tint = if (canUndoVariation) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "撤销",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (canUndoVariation) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }

        // Multi-Track Ensemble List
        TrackListPanel(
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
