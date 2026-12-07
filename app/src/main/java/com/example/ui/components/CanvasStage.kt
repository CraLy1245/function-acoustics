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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import com.example.R
import com.example.audio.PlaybackTelemetry
import com.example.math.MathParser
import com.example.model.CanvasInteractionMode
import com.example.model.DomainRangeWindow
import com.example.model.ScopeViewMode
import com.example.model.SonifyTrack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import java.util.Locale
import kotlin.math.abs

private enum class CropHandle {
    NONE, LEFT, RIGHT, TOP, BOTTOM, MOVE
}

@Composable
fun CanvasStage(
    tracks: List<SonifyTrack>,
    activeTrackIndex: Int,
    telemetry: PlaybackTelemetry,
    interactionMode: CanvasInteractionMode,
    scopeViewMode: ScopeViewMode,
    onInteractionModeChange: (CanvasInteractionMode) -> Unit,
    onScopeViewModeChange: (ScopeViewMode) -> Unit,
    onDomainRangeChange: (DomainRangeWindow) -> Unit,
    onSculptPoint: (Int, Float) -> Unit,
    onResetSculpt: () -> Unit,
    onTouchAudition: (normX: Float, normY: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val activeTrack = tracks.getOrElse(activeTrackIndex) { tracks.first() }
    val activeColor = Color(activeTrack.colorArgb)
    val compiledTracks = remember(tracks) {
        tracks.map { it to MathParser.compile(it.formula) }
    }

    var draggingHandle by remember { mutableStateOf(CropHandle.NONE) }
    var touchReticle by remember { mutableStateOf<Offset?>(null) }

    val yPlotMin = -2.2f
    val yPlotMax = 2.2f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ext.scopeBg)
            .border(1.dp, ext.border, RoundedCornerShape(10.dp))
    ) {
        // Top HUD Strip: Interaction 3-state selector + Pure-icon Waveform/Phase switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF12161E))
                    .border(1.dp, Color(0xFF232A36), RoundedCornerShape(6.dp))
                    .padding(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                CanvasModePill(
                    label = stringResource(R.string.canvas_mode_crop),
                    icon = Icons.Outlined.Crop,
                    selected = interactionMode == CanvasInteractionMode.CROP,
                    accent = activeColor,
                    tag = "canvas_mode_crop",
                    onClick = { onInteractionModeChange(CanvasInteractionMode.CROP) }
                )
                CanvasModePill(
                    label = stringResource(R.string.canvas_mode_sculpt),
                    icon = Icons.Outlined.Tune,
                    selected = interactionMode == CanvasInteractionMode.SCULPT,
                    accent = activeColor,
                    tag = "canvas_mode_sculpt",
                    onClick = { onInteractionModeChange(CanvasInteractionMode.SCULPT) }
                )
                CanvasModePill(
                    label = stringResource(R.string.canvas_mode_touch),
                    icon = Icons.Outlined.TouchApp,
                    selected = interactionMode == CanvasInteractionMode.TOUCH_PLAY,
                    accent = activeColor,
                    tag = "canvas_mode_touch",
                    onClick = { onInteractionModeChange(CanvasInteractionMode.TOUCH_PLAY) }
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (interactionMode == CanvasInteractionMode.SCULPT && activeTrack.sculptOffsets.any { abs(it) > 0.01f }) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF151A24))
                            .border(1.dp, Color(0xFF273040), RoundedCornerShape(6.dp))
                            .clickable(onClick = onResetSculpt)
                            .testTag("reset_sculpt_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "重置波形调整",
                            tint = ext.scopeText,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // Pure-icon Waveform / Phase switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF12161E))
                        .border(1.dp, Color(0xFF232A36), RoundedCornerShape(6.dp))
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (scopeViewMode == ScopeViewMode.WAVEFORM) Color(0xFF232B38) else Color.Transparent)
                            .clickable { onScopeViewModeChange(ScopeViewMode.WAVEFORM) }
                            .testTag("scope_view_waveform"),
                        contentAlignment = Alignment.Center
                    ) {
                        WaveformViewGlyph(
                            tint = if (scopeViewMode == ScopeViewMode.WAVEFORM) activeColor else ext.scopeText,
                            size = 16.dp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (scopeViewMode == ScopeViewMode.PHASE) Color(0xFF232B38) else Color.Transparent)
                            .clickable { onScopeViewModeChange(ScopeViewMode.PHASE) }
                            .testTag("scope_view_phase"),
                        contentAlignment = Alignment.Center
                    ) {
                        PhaseViewGlyph(
                            tint = if (scopeViewMode == ScopeViewMode.PHASE) activeColor else ext.scopeText,
                            size = 16.dp
                        )
                    }
                }
            }
        }

        // Main OLED Oscilloscope Coordinate Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(214.dp)
                .padding(horizontal = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("oscilloscope_canvas")
                    .pointerInput(interactionMode, activeTrack.id, activeTrack.domainRange) {
                        detectTapGestures { offset ->
                            val padL = 24.dp.toPx()
                            val padR = 12.dp.toPx()
                            val padT = 12.dp.toPx()
                            val padB = 22.dp.toPx()
                            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                            val plotH = (size.height - padT - padB).coerceAtLeast(1f)
                            val nx = ((offset.x - padL) / plotW).coerceIn(0f, 1f)
                            val ny = (1f - (offset.y - padT) / plotH).coerceIn(0f, 1f)
                            if (interactionMode == CanvasInteractionMode.TOUCH_PLAY) {
                                touchReticle = offset
                                onTouchAudition(nx, ny)
                            }
                        }
                    }
                    .pointerInput(interactionMode, activeTrack.id, activeTrack.domainRange) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val padL = 24.dp.toPx()
                                val padR = 12.dp.toPx()
                                val padT = 12.dp.toPx()
                                val padB = 22.dp.toPx()
                                val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                                val plotH = (size.height - padT - padB).coerceAtLeast(1f)
                                val dr = activeTrack.domainRange.clamped()

                                if (interactionMode == CanvasInteractionMode.CROP) {
                                    val x1Px = padL + dr.domainStart * plotW
                                    val x2Px = padL + dr.domainEnd * plotW
                                    val yTopPx = padT + (1f - (dr.rangeMax - yPlotMin) / (yPlotMax - yPlotMin)) * plotH
                                    val yBotPx = padT + (1f - (dr.rangeMin - yPlotMin) / (yPlotMax - yPlotMin)) * plotH
                                    val hitTol = 26.dp.toPx()
                                    draggingHandle = when {
                                        abs(offset.x - x1Px) < hitTol && offset.y in (yTopPx - hitTol)..(yBotPx + hitTol) -> CropHandle.LEFT
                                        abs(offset.x - x2Px) < hitTol && offset.y in (yTopPx - hitTol)..(yBotPx + hitTol) -> CropHandle.RIGHT
                                        abs(offset.y - yTopPx) < hitTol && offset.x in (x1Px - hitTol)..(x2Px + hitTol) -> CropHandle.TOP
                                        abs(offset.y - yBotPx) < hitTol && offset.x in (x1Px - hitTol)..(x2Px + hitTol) -> CropHandle.BOTTOM
                                        offset.x in x1Px..x2Px && offset.y in yTopPx..yBotPx -> CropHandle.MOVE
                                        else -> CropHandle.NONE
                                    }
                                } else if (interactionMode == CanvasInteractionMode.TOUCH_PLAY) {
                                    touchReticle = offset
                                    val nx = ((offset.x - padL) / plotW).coerceIn(0f, 1f)
                                    val ny = (1f - (offset.y - padT) / plotH).coerceIn(0f, 1f)
                                    onTouchAudition(nx, ny)
                                }
                            },
                            onDragEnd = {
                                draggingHandle = CropHandle.NONE
                                touchReticle = null
                            },
                            onDragCancel = {
                                draggingHandle = CropHandle.NONE
                                touchReticle = null
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val padL = 24.dp.toPx()
                                val padR = 12.dp.toPx()
                                val padT = 12.dp.toPx()
                                val padB = 22.dp.toPx()
                                val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                                val plotH = (size.height - padT - padB).coerceAtLeast(1f)
                                val pos = change.position

                                when (interactionMode) {
                                    CanvasInteractionMode.CROP -> {
                                        val dr = activeTrack.domainRange.clamped()
                                        val dxNorm = dragAmount.x / plotW
                                        val dyMath = -(dragAmount.y / plotH) * (yPlotMax - yPlotMin)
                                        val updated = when (draggingHandle) {
                                            CropHandle.LEFT -> dr.copy(
                                                domainStart = (dr.domainStart + dxNorm).coerceIn(0f, dr.domainEnd - 0.05f)
                                            )
                                            CropHandle.RIGHT -> dr.copy(
                                                domainEnd = (dr.domainEnd + dxNorm).coerceIn(dr.domainStart + 0.05f, 1f)
                                            )
                                            CropHandle.TOP -> dr.copy(
                                                rangeMax = (dr.rangeMax + dyMath).coerceIn(dr.rangeMin + 0.1f, yPlotMax)
                                            )
                                            CropHandle.BOTTOM -> dr.copy(
                                                rangeMin = (dr.rangeMin + dyMath).coerceIn(yPlotMin, dr.rangeMax - 0.1f)
                                            )
                                            CropHandle.MOVE -> {
                                                val wSpan = dr.domainEnd - dr.domainStart
                                                val newStart = (dr.domainStart + dxNorm).coerceIn(0f, 1f - wSpan)
                                                val hSpan = dr.rangeMax - dr.rangeMin
                                                val newMin = (dr.rangeMin + dyMath).coerceIn(yPlotMin, yPlotMax - hSpan)
                                                dr.copy(
                                                    domainStart = newStart,
                                                    domainEnd = newStart + wSpan,
                                                    rangeMin = newMin,
                                                    rangeMax = newMin + hSpan
                                                )
                                            }
                                            CropHandle.NONE -> dr
                                        }
                                        if (updated != dr) {
                                            onDomainRangeChange(updated.clamped())
                                        }
                                    }
                                    CanvasInteractionMode.SCULPT -> {
                                        val nx = ((pos.x - padL) / plotW).coerceIn(0f, 1f)
                                        val bucket = (nx * 15f).toInt().coerceIn(0, 15)
                                        val dyMath = -(dragAmount.y / plotH) * (yPlotMax - yPlotMin)
                                        onSculptPoint(bucket, dyMath)
                                    }
                                    CanvasInteractionMode.TOUCH_PLAY -> {
                                        touchReticle = pos
                                        val nx = ((pos.x - padL) / plotW).coerceIn(0f, 1f)
                                        val ny = (1f - (pos.y - padT) / plotH).coerceIn(0f, 1f)
                                        onTouchAudition(nx, ny)
                                    }
                                }
                            }
                        )
                    }
            ) {
                val padL = 24.dp.toPx()
                val padR = 12.dp.toPx()
                val padT = 12.dp.toPx()
                val padB = 22.dp.toPx()
                val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                val plotH = (size.height - padT - padB).coerceAtLeast(1f)

                fun xToPx(u: Float): Float = padL + u.coerceIn(0f, 1f) * plotW
                fun yToPx(y: Float): Float {
                    val norm = ((y - yPlotMin) / (yPlotMax - yPlotMin)).coerceIn(-0.08f, 1.08f)
                    return padT + (1f - norm) * plotH
                }

                // 1. Graticule grid
                for (gx in 0..8) {
                    val x = padL + plotW * (gx / 8f)
                    drawLine(ext.scopeGrid, Offset(x, padT), Offset(x, padT + plotH), 1.dp.toPx())
                }
                for (gy in 0..4) {
                    val y = padT + plotH * (gy / 4f)
                    val isCenter = gy == 2
                    drawLine(
                        color = if (isCenter) ext.scopeAxis else ext.scopeGrid,
                        start = Offset(padL, y),
                        end = Offset(padL + plotW, y),
                        strokeWidth = if (isCenter) 1.2.dp.toPx() else 1.dp.toPx()
                    )
                }
                // Y axis border line
                drawLine(ext.scopeAxis, Offset(padL, padT), Offset(padL, padT + plotH), 1.2.dp.toPx())

                if (scopeViewMode == ScopeViewMode.PHASE) {
                    // Phase (Lissajous) view using stereo audio buffers or track 0 vs track 1 curves
                    val cx = padL + plotW * 0.5f
                    val cy = padT + plotH * 0.5f
                    val radius = minOf(plotW, plotH) * 0.42f
                    drawCircle(ext.scopeGrid, radius = radius, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                    drawCircle(ext.scopeGrid, radius = radius * 0.5f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))

                    val path = Path()
                    if (telemetry.isPlaying && telemetry.phaseLeftBuffer.isNotEmpty()) {
                        val lBuf = telemetry.phaseLeftBuffer
                        val rBuf = telemetry.phaseRightBuffer
                        for (i in lBuf.indices) {
                            val px = cx + lBuf[i].coerceIn(-1f, 1f) * radius
                            val py = cy - rBuf[i].coerceIn(-1f, 1f) * radius
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                    } else {
                        val c0 = compiledTracks.firstOrNull()?.second
                        val c1 = compiledTracks.getOrNull(1)?.second ?: c0
                        val steps = 160
                        for (i in 0..steps) {
                            val t = i.toDouble() / steps
                            val vx = (c0?.evaluate(t) ?: 0f).coerceIn(-1.5f, 1.5f) / 1.5f
                            val vy = (c1?.evaluate((t + 0.125) % 1.0) ?: 0f).coerceIn(-1.5f, 1.5f) / 1.5f
                            val px = cx + vx * radius
                            val py = cy - vy * radius
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                    }
                    drawPath(
                        path = path,
                        color = activeColor.copy(alpha = 0.28f),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = activeColor,
                        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                } else {
                    // Waveform function coordinate view
                    val dr = activeTrack.domainRange.clamped()
                    val cropLeftPx = xToPx(dr.domainStart)
                    val cropRightPx = xToPx(dr.domainEnd)
                    val cropTopPx = yToPx(dr.rangeMax)
                    val cropBotPx = yToPx(dr.rangeMin)

                    // Background curves for inactive tracks
                    compiledTracks.forEachIndexed { idx, (track, compiled) ->
                        if (idx == activeTrackIndex || track.muted) return@forEachIndexed
                        val path = Path()
                        val steps = 120
                        for (i in 0..steps) {
                            val u = i.toFloat() / steps
                            val y = compiled.evaluateWithSculpt(u.toDouble(), track.sculptOffsets)
                            val px = xToPx(u)
                            val py = yToPx(y)
                            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                        }
                        drawPath(
                            path = path,
                            color = Color(track.colorArgb).copy(alpha = 0.28f),
                            style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Active track curve: outside crop window dimmed dashed, inside glowing solid
                    val activeCompiled = compiledTracks.getOrNull(activeTrackIndex)?.second
                    if (activeCompiled != null) {
                        val fullPath = Path()
                        val innerPath = Path()
                        var innerStarted = false
                        val steps = 180
                        for (i in 0..steps) {
                            val u = i.toFloat() / steps
                            val y = activeCompiled.evaluateWithSculpt(u.toDouble(), activeTrack.sculptOffsets)
                            val px = xToPx(u)
                            val py = yToPx(y)
                            if (i == 0) fullPath.moveTo(px, py) else fullPath.lineTo(px, py)

                            val inDomain = u in dr.domainStart..dr.domainEnd
                            if (inDomain) {
                                val clampedY = y.coerceIn(dr.rangeMin, dr.rangeMax)
                                val iy = yToPx(clampedY)
                                if (!innerStarted) {
                                    innerPath.moveTo(px, iy)
                                    innerStarted = true
                                } else {
                                    innerPath.lineTo(px, iy)
                                }
                            }
                        }

                        // Dimmed dashed full curve
                        drawPath(
                            path = fullPath,
                            color = activeColor.copy(alpha = 0.32f),
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            )
                        )

                        // Glowing solid cropped curve
                        drawPath(
                            path = innerPath,
                            color = activeColor.copy(alpha = 0.25f),
                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = innerPath,
                            color = activeColor,
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Glowing Crop Box overlay
                    val cropRectSize = Size(
                        width = (cropRightPx - cropLeftPx).coerceAtLeast(2f),
                        height = (cropBotPx - cropTopPx).coerceAtLeast(2f)
                    )
                    drawRect(
                        color = activeColor.copy(alpha = 0.08f),
                        topLeft = Offset(cropLeftPx, cropTopPx),
                        size = cropRectSize
                    )
                    drawRect(
                        color = activeColor.copy(alpha = if (interactionMode == CanvasInteractionMode.CROP) 0.85f else 0.42f),
                        topLeft = Offset(cropLeftPx, cropTopPx),
                        size = cropRectSize,
                        style = Stroke(width = 1.2.dp.toPx())
                    )

                    // 4 Draggable Edge Handles (prominent in CROP mode)
                    if (interactionMode == CanvasInteractionMode.CROP) {
                        val handleLen = 14.dp.toPx()
                        val handleStroke = 3.dp.toPx()
                        val midY = (cropTopPx + cropBotPx) * 0.5f
                        val midX = (cropLeftPx + cropRightPx) * 0.5f
                        drawLine(activeColor, Offset(cropLeftPx, midY - handleLen / 2), Offset(cropLeftPx, midY + handleLen / 2), handleStroke, cap = StrokeCap.Round)
                        drawLine(activeColor, Offset(cropRightPx, midY - handleLen / 2), Offset(cropRightPx, midY + handleLen / 2), handleStroke, cap = StrokeCap.Round)
                        drawLine(activeColor, Offset(midX - handleLen / 2, cropTopPx), Offset(midX + handleLen / 2, cropTopPx), handleStroke, cap = StrokeCap.Round)
                        drawLine(activeColor, Offset(midX - handleLen / 2, cropBotPx), Offset(midX + handleLen / 2, cropBotPx), handleStroke, cap = StrokeCap.Round)
                    }

                    // Playhead line + Anchor-reactive glow orb
                    val playX = xToPx(telemetry.activeTrackUEff)
                    val playY = yToPx(telemetry.activeTrackY.coerceIn(dr.rangeMin, dr.rangeMax))
                    drawLine(
                        color = activeColor.copy(alpha = 0.45f),
                        start = Offset(playX, padT),
                        end = Offset(playX, padT + plotH),
                        strokeWidth = 1.dp.toPx()
                    )
                    val orbRadius = (5.dp.toPx() * telemetry.cursorRadiusFactor).coerceIn(3.5.dp.toPx(), 10.dp.toPx())
                    val haloRadius = orbRadius * (2.2f + telemetry.cursorGlowFactor * 1.4f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.35f + telemetry.cursorGlowFactor * 0.4f),
                                Color.Transparent
                            ),
                            center = Offset(playX, playY),
                            radius = haloRadius
                        ),
                        radius = haloRadius,
                        center = Offset(playX, playY)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = orbRadius * 0.55f,
                        center = Offset(playX, playY)
                    )
                    drawCircle(
                        color = activeColor,
                        radius = orbRadius,
                        center = Offset(playX, playY),
                        style = Stroke(width = 1.8.dp.toPx())
                    )

                    // Touch play reticle
                    touchReticle?.let { pt ->
                        drawCircle(
                            color = activeColor.copy(alpha = 0.25f),
                            radius = 18.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = activeColor,
                            radius = 6.dp.toPx(),
                            center = pt,
                            style = Stroke(1.5.dp.toPx())
                        )
                    }
                }
            }

            // Axis legend overlays (non-obstructive)
            Text(
                text = stringResource(R.string.axis_y_label),
                color = ext.scopeText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 28.dp, top = 4.dp)
            )
            Text(
                text = stringResource(R.string.axis_x_label),
                color = ext.scopeText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = 3.dp)
            )

            // Real-time interval numeric HUD during crop drag or in CROP mode
            val dr = activeTrack.domainRange.clamped()
            if (draggingHandle != CropHandle.NONE || interactionMode == CanvasInteractionMode.CROP) {
                val rangeReadout = String.format(
                    Locale.US,
                    "x[%.2f, %.2f]  y[%.1f, %.1f]",
                    dr.domainStart,
                    dr.domainEnd,
                    dr.rangeMin,
                    dr.rangeMax
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xCC11151E))
                        .border(1.dp, activeColor.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = rangeReadout,
                        color = Color(0xFFE6EDF7),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun CanvasModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else Color(0xFF8B97AB),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = if (selected) Color(0xFFF2F5FA) else Color(0xFF8B97AB)
        )
    }
}
