package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.PlaybackTelemetry
import com.example.math.MathParser
import com.example.model.CanvasInteractionMode
import com.example.model.DomainRangeWindow
import com.example.model.ScopeViewMode
import com.example.model.SonifyTrack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.abs

private enum class CropHandle {
    NONE, LEFT, RIGHT, TOP, BOTTOM, MOVE
}

/**
 * High-refresh-rate (90/120/144Hz+) interactive luminous oscilloscope stage.
 * - Defers telemetry reads into DrawScope to eliminate recompositions during playback.
 * - Uses pre-allocated Path buffers for zero-GC-pause frame pacing.
 * - Uses unified zero-slop awaitEachGesture with local drag preview so touch manipulation feels instant.
 */
@Composable
fun CanvasStage(
    tracks: List<SonifyTrack>,
    activeTrackIndex: Int,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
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
    val haptic = LocalHapticFeedback.current
    val activeTrack = tracks.getOrElse(activeTrackIndex) { tracks.first() }
    val activeColor by animateColorAsState(
        targetValue = Color(activeTrack.colorArgb),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "scopeAccent"
    )
    val compiledTracks = remember(tracks) {
        tracks.map { it to MathParser.compile(it.formula) }
    }

    // Read telemetry inside DrawScope only -> 0 recompositions per frame during playback!
    val telemetryState = telemetryFlow.collectAsStateWithLifecycle()

    // Pre-allocated Path objects to prevent per-frame heap allocations at 120Hz
    val phasePath = remember { Path() }
    val bgPath = remember { Path() }
    val fullPath = remember { Path() }
    val innerPath = remember { Path() }
    val areaFillPath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) }

    var draggingHandle by remember { mutableStateOf(CropHandle.NONE) }
    var localCropPreview by remember { mutableStateOf<DomainRangeWindow?>(null) }
    var touchReticle by remember { mutableStateOf<Offset?>(null) }

    val latestTrack by rememberUpdatedState(activeTrack)
    val latestOnDomainChange by rememberUpdatedState(onDomainRangeChange)
    val latestOnSculpt by rememberUpdatedState(onSculptPoint)
    val latestOnAudition by rememberUpdatedState(onTouchAudition)

    val yPlotMin = -2.2f
    val yPlotMax = 2.2f
    val effectiveDr = (localCropPreview ?: activeTrack.domainRange).clamped()
    val outerShape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(ext.scopeBg, ext.scopeBgBottom)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.55f),
                        Color(0x33FFFFFF),
                        ext.signalCobalt.copy(alpha = 0.35f)
                    )
                ),
                shape = outerShape
            )
    ) {
        // Top HUD Strip: Expressive Mode Pills + Waveform/Phase Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x9910182B))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                    .padding(3.dp),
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (interactionMode == CanvasInteractionMode.SCULPT && activeTrack.sculptOffsets.any { abs(it) > 0.01f }) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x9910182B))
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                            .tactileClickable(onClick = onResetSculpt)
                            .testTag("reset_sculpt_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "重置波形调整",
                            tint = ext.scopeText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Pure-icon Waveform / Phase switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x9910182B))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (scopeViewMode == ScopeViewMode.WAVEFORM) activeColor.copy(alpha = 0.24f)
                                else Color.Transparent
                            )
                            .tactileClickable { onScopeViewModeChange(ScopeViewMode.WAVEFORM) }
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
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (scopeViewMode == ScopeViewMode.PHASE) activeColor.copy(alpha = 0.24f)
                                else Color.Transparent
                            )
                            .tactileClickable { onScopeViewModeChange(ScopeViewMode.PHASE) }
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

        // Main Luminous Oscilloscope Coordinate Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
                .padding(horizontal = 8.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("oscilloscope_canvas")
                    .pointerInput(interactionMode, activeTrack.id) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val padL = 24.dp.toPx()
                            val padR = 12.dp.toPx()
                            val padT = 12.dp.toPx()
                            val padB = 22.dp.toPx()
                            val plotW = (size.width - padL - padR).coerceAtLeast(1f)
                            val plotH = (size.height - padT - padB).coerceAtLeast(1f)

                            var workingDr = latestTrack.domainRange.clamped()
                            var activeHandle = CropHandle.NONE
                            var lastAuditionMs = 0L

                            when (interactionMode) {
                                CanvasInteractionMode.CROP -> {
                                    val x1Px = padL + workingDr.domainStart * plotW
                                    val x2Px = padL + workingDr.domainEnd * plotW
                                    val yTopPx = padT + (1f - (workingDr.rangeMax - yPlotMin) / (yPlotMax - yPlotMin)) * plotH
                                    val yBotPx = padT + (1f - (workingDr.rangeMin - yPlotMin) / (yPlotMax - yPlotMin)) * plotH
                                    val hitTol = 32.dp.toPx()
                                    val p = down.position
                                    activeHandle = when {
                                        abs(p.x - x1Px) < hitTol && p.y in (yTopPx - hitTol)..(yBotPx + hitTol) -> CropHandle.LEFT
                                        abs(p.x - x2Px) < hitTol && p.y in (yTopPx - hitTol)..(yBotPx + hitTol) -> CropHandle.RIGHT
                                        abs(p.y - yTopPx) < hitTol && p.x in (x1Px - hitTol)..(x2Px + hitTol) -> CropHandle.TOP
                                        abs(p.y - yBotPx) < hitTol && p.x in (x1Px - hitTol)..(x2Px + hitTol) -> CropHandle.BOTTOM
                                        p.x in x1Px..x2Px && p.y in yTopPx..yBotPx -> CropHandle.MOVE
                                        else -> CropHandle.NONE
                                    }
                                    draggingHandle = activeHandle
                                    if (activeHandle != CropHandle.NONE) {
                                        localCropPreview = workingDr
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        down.consume()
                                    }
                                }
                                CanvasInteractionMode.SCULPT -> {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    down.consume()
                                }
                                CanvasInteractionMode.TOUCH_PLAY -> {
                                    touchReticle = down.position
                                    val nx = ((down.position.x - padL) / plotW).coerceIn(0f, 1f)
                                    val ny = (1f - (down.position.y - padT) / plotH).coerceIn(0f, 1f)
                                    latestOnAudition(nx, ny)
                                    lastAuditionMs = System.currentTimeMillis()
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    down.consume()
                                }
                            }

                            var prevPos = down.position
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    if (activeHandle != CropHandle.NONE || interactionMode != CanvasInteractionMode.CROP) {
                                        change.consume()
                                    }
                                    break
                                }
                                val curPos = change.position
                                val delta = curPos - prevPos
                                prevPos = curPos

                                if (delta != Offset.Zero) {
                                    when (interactionMode) {
                                        CanvasInteractionMode.CROP -> {
                                            if (activeHandle != CropHandle.NONE) {
                                                change.consume()
                                                val dxNorm = delta.x / plotW
                                                val dyMath = -(delta.y / plotH) * (yPlotMax - yPlotMin)
                                                val updated = when (activeHandle) {
                                                    CropHandle.LEFT -> workingDr.copy(
                                                        domainStart = (workingDr.domainStart + dxNorm).coerceIn(0f, workingDr.domainEnd - 0.05f)
                                                    )
                                                    CropHandle.RIGHT -> workingDr.copy(
                                                        domainEnd = (workingDr.domainEnd + dxNorm).coerceIn(workingDr.domainStart + 0.05f, 1f)
                                                    )
                                                    CropHandle.TOP -> workingDr.copy(
                                                        rangeMax = (workingDr.rangeMax + dyMath).coerceIn(workingDr.rangeMin + 0.1f, yPlotMax)
                                                    )
                                                    CropHandle.BOTTOM -> workingDr.copy(
                                                        rangeMin = (workingDr.rangeMin + dyMath).coerceIn(yPlotMin, workingDr.rangeMax - 0.1f)
                                                    )
                                                    CropHandle.MOVE -> {
                                                        val wSpan = workingDr.domainEnd - workingDr.domainStart
                                                        val newStart = (workingDr.domainStart + dxNorm).coerceIn(0f, 1f - wSpan)
                                                        val hSpan = workingDr.rangeMax - workingDr.rangeMin
                                                        val newMin = (workingDr.rangeMin + dyMath).coerceIn(yPlotMin, yPlotMax - hSpan)
                                                        workingDr.copy(
                                                            domainStart = newStart,
                                                            domainEnd = newStart + wSpan,
                                                            rangeMin = newMin,
                                                            rangeMax = newMin + hSpan
                                                        )
                                                    }
                                                    CropHandle.NONE -> workingDr
                                                }.clamped()
                                                if (updated != workingDr) {
                                                    workingDr = updated
                                                    localCropPreview = updated
                                                    latestOnDomainChange(updated)
                                                }
                                            }
                                        }
                                        CanvasInteractionMode.SCULPT -> {
                                            change.consume()
                                            val nx = ((curPos.x - padL) / plotW).coerceIn(0f, 1f)
                                            val bucket = (nx * 15f).toInt().coerceIn(0, 15)
                                            val dyMath = -(delta.y / plotH) * (yPlotMax - yPlotMin)
                                            latestOnSculpt(bucket, dyMath)
                                        }
                                        CanvasInteractionMode.TOUCH_PLAY -> {
                                            change.consume()
                                            touchReticle = curPos
                                            val now = System.currentTimeMillis()
                                            if (now - lastAuditionMs >= 42L) {
                                                lastAuditionMs = now
                                                val nx = ((curPos.x - padL) / plotW).coerceIn(0f, 1f)
                                                val ny = (1f - (curPos.y - padT) / plotH).coerceIn(0f, 1f)
                                                latestOnAudition(nx, ny)
                                            }
                                        }
                                    }
                                }
                            }

                            draggingHandle = CropHandle.NONE
                            localCropPreview = null
                            touchReticle = null
                        }
                    }
            ) {
                val telemetry = telemetryState.value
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

                // Subtle ambient glow inside scope behind curves
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(activeColor.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(padL + plotW * 0.5f, padT + plotH * 0.5f),
                        radius = plotW * 0.55f
                    ),
                    radius = plotW * 0.55f,
                    center = Offset(padL + plotW * 0.5f, padT + plotH * 0.5f)
                )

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
                drawLine(ext.scopeAxis, Offset(padL, padT), Offset(padL, padT + plotH), 1.2.dp.toPx())

                if (scopeViewMode == ScopeViewMode.PHASE) {
                    val cx = padL + plotW * 0.5f
                    val cy = padT + plotH * 0.5f
                    val radius = minOf(plotW, plotH) * 0.43f
                    drawCircle(ext.scopeGrid, radius = radius, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
                    drawCircle(ext.scopeGrid, radius = radius * 0.5f, center = Offset(cx, cy), style = Stroke(1.dp.toPx()))

                    phasePath.rewind()
                    if (telemetry.isPlaying && telemetry.phaseLeftBuffer.isNotEmpty()) {
                        val lBuf = telemetry.phaseLeftBuffer
                        val rBuf = telemetry.phaseRightBuffer
                        for (i in lBuf.indices) {
                            val px = cx + lBuf[i].coerceIn(-1f, 1f) * radius
                            val py = cy - rBuf[i].coerceIn(-1f, 1f) * radius
                            if (i == 0) phasePath.moveTo(px, py) else phasePath.lineTo(px, py)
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
                            if (i == 0) phasePath.moveTo(px, py) else phasePath.lineTo(px, py)
                        }
                    }
                    // Multi-pass bloom
                    drawPath(
                        path = phasePath,
                        color = activeColor.copy(alpha = 0.18f),
                        style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = phasePath,
                        color = activeColor.copy(alpha = 0.42f),
                        style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = phasePath,
                        color = Color.White.copy(alpha = 0.92f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                } else {
                    val dr = effectiveDr
                    val cropLeftPx = xToPx(dr.domainStart)
                    val cropRightPx = xToPx(dr.domainEnd)
                    val cropTopPx = yToPx(dr.rangeMax)
                    val cropBotPx = yToPx(dr.rangeMin)
                    val zeroY = yToPx(0f).coerceIn(cropTopPx, cropBotPx)

                    // Background curves for inactive tracks
                    compiledTracks.forEachIndexed { idx, (track, compiled) ->
                        if (idx == activeTrackIndex || track.muted) return@forEachIndexed
                        bgPath.rewind()
                        val steps = 110
                        for (i in 0..steps) {
                            val u = i.toFloat() / steps
                            val y = compiled.evaluateWithSculpt(u.toDouble(), track.sculptOffsets)
                            val px = xToPx(u)
                            val py = yToPx(y)
                            if (i == 0) bgPath.moveTo(px, py) else bgPath.lineTo(px, py)
                        }
                        drawPath(
                            path = bgPath,
                            color = Color(track.colorArgb).copy(alpha = 0.30f),
                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Active track curve: full dimmed dashed + glowing luminous area + neon multi-pass stroke
                    val activeCompiled = compiledTracks.getOrNull(activeTrackIndex)?.second
                    if (activeCompiled != null) {
                        fullPath.rewind()
                        innerPath.rewind()
                        areaFillPath.rewind()
                        var innerStarted = false
                        var firstInnerX = cropLeftPx
                        var lastInnerX = cropRightPx
                        val steps = 180
                        for (i in 0..steps) {
                            val u = i.toFloat() / steps
                            val y = activeCompiled.evaluateWithSculpt(u.toDouble(), activeTrack.sculptOffsets)
                            val px = xToPx(u)
                            val py = yToPx(y)
                            if (i == 0) fullPath.moveTo(px, py) else fullPath.lineTo(px, py)

                            if (u in dr.domainStart..dr.domainEnd) {
                                val clampedY = y.coerceIn(dr.rangeMin, dr.rangeMax)
                                val iy = yToPx(clampedY)
                                if (!innerStarted) {
                                    innerPath.moveTo(px, iy)
                                    areaFillPath.moveTo(px, zeroY)
                                    areaFillPath.lineTo(px, iy)
                                    firstInnerX = px
                                    innerStarted = true
                                } else {
                                    innerPath.lineTo(px, iy)
                                    areaFillPath.lineTo(px, iy)
                                }
                                lastInnerX = px
                            }
                        }

                        if (innerStarted) {
                            areaFillPath.lineTo(lastInnerX, zeroY)
                            areaFillPath.lineTo(firstInnerX, zeroY)
                            areaFillPath.close()
                            drawPath(
                                path = areaFillPath,
                                brush = Brush.verticalGradient(
                                    colors = listOf(
                                        activeColor.copy(alpha = 0.24f),
                                        activeColor.copy(alpha = 0.03f)
                                    ),
                                    startY = cropTopPx,
                                    endY = cropBotPx
                                )
                            )
                        }

                        drawPath(
                            path = fullPath,
                            color = activeColor.copy(alpha = 0.30f),
                            style = Stroke(
                                width = 1.4.dp.toPx(),
                                pathEffect = dashEffect
                            )
                        )

                        // Luminous multi-pass bloom stroke
                        drawPath(
                            path = innerPath,
                            color = activeColor.copy(alpha = 0.16f),
                            style = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = innerPath,
                            color = activeColor.copy(alpha = 0.42f),
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                        drawPath(
                            path = innerPath,
                            color = activeColor,
                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }

                    // Glowing Crop Box overlay
                    val cropRectSize = Size(
                        width = (cropRightPx - cropLeftPx).coerceAtLeast(2f),
                        height = (cropBotPx - cropTopPx).coerceAtLeast(2f)
                    )
                    drawRoundRect(
                        color = activeColor.copy(alpha = if (draggingHandle != CropHandle.NONE) 0.13f else 0.07f),
                        topLeft = Offset(cropLeftPx, cropTopPx),
                        size = cropRectSize,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = activeColor.copy(alpha = if (interactionMode == CanvasInteractionMode.CROP) 0.85f else 0.38f),
                        topLeft = Offset(cropLeftPx, cropTopPx),
                        size = cropRectSize,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.3.dp.toPx())
                    )

                    // 4 Draggable Luminous Edge Pill Handles in CROP mode
                    if (interactionMode == CanvasInteractionMode.CROP) {
                        val handleLen = 18.dp.toPx()
                        val handleStroke = 3.5.dp.toPx()
                        val midY = (cropTopPx + cropBotPx) * 0.5f
                        val midX = (cropLeftPx + cropRightPx) * 0.5f
                        val leftCol = if (draggingHandle == CropHandle.LEFT) Color.White else activeColor
                        val rightCol = if (draggingHandle == CropHandle.RIGHT) Color.White else activeColor
                        val topCol = if (draggingHandle == CropHandle.TOP) Color.White else activeColor
                        val botCol = if (draggingHandle == CropHandle.BOTTOM) Color.White else activeColor
                        drawLine(leftCol, Offset(cropLeftPx, midY - handleLen / 2), Offset(cropLeftPx, midY + handleLen / 2), handleStroke, cap = StrokeCap.Round)
                        drawLine(rightCol, Offset(cropRightPx, midY - handleLen / 2), Offset(cropRightPx, midY + handleLen / 2), handleStroke, cap = StrokeCap.Round)
                        drawLine(topCol, Offset(midX - handleLen / 2, cropTopPx), Offset(midX + handleLen / 2, cropTopPx), handleStroke, cap = StrokeCap.Round)
                        drawLine(botCol, Offset(midX - handleLen / 2, cropBotPx), Offset(midX + handleLen / 2, cropBotPx), handleStroke, cap = StrokeCap.Round)
                    }

                    // Playhead line + Anchor-reactive luminous orb
                    val playX = xToPx(telemetry.activeTrackUEff)
                    val playY = yToPx(telemetry.activeTrackY.coerceIn(dr.rangeMin, dr.rangeMax))
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, activeColor.copy(alpha = 0.72f), Color.Transparent),
                            startY = padT,
                            endY = padT + plotH
                        ),
                        start = Offset(playX, padT),
                        end = Offset(playX, padT + plotH),
                        strokeWidth = 1.5.dp.toPx()
                    )
                    val orbRadius = (5.5.dp.toPx() * telemetry.cursorRadiusFactor).coerceIn(4.dp.toPx(), 11.dp.toPx())
                    val haloRadius = orbRadius * (2.6f + telemetry.cursorGlowFactor * 1.6f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                activeColor.copy(alpha = 0.45f + telemetry.cursorGlowFactor * 0.35f),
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
                        radius = orbRadius * 0.58f,
                        center = Offset(playX, playY)
                    )
                    drawCircle(
                        color = activeColor,
                        radius = orbRadius,
                        center = Offset(playX, playY),
                        style = Stroke(width = 2.dp.toPx())
                    )

                    // Touch play luminous ripple reticle
                    touchReticle?.let { pt ->
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(activeColor.copy(alpha = 0.42f), Color.Transparent),
                                center = pt,
                                radius = 32.dp.toPx()
                            ),
                            radius = 32.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = activeColor,
                            radius = 9.dp.toPx(),
                            center = pt,
                            style = Stroke(1.8.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.5.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }

            // Axis legend overlays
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

            // Real-time interval numeric HUD pill
            if (draggingHandle != CropHandle.NONE || interactionMode == CanvasInteractionMode.CROP) {
                val rangeReadout = String.format(
                    Locale.US,
                    "x[%.2f, %.2f]  y[%.1f, %.1f]",
                    effectiveDr.domainStart,
                    effectiveDr.domainEnd,
                    effectiveDr.rangeMin,
                    effectiveDr.rangeMax
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 12.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xD60C1324))
                        .border(1.dp, activeColor.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = rangeReadout,
                        color = Color(0xFFF0F5FF),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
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
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) Brush.horizontalGradient(
                    listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.16f))
                ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .border(
                width = if (selected) 1.dp else 0.dp,
                color = if (selected) accent.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) accent else Color(0xFF90A4C8),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) Color(0xFFF5F8FF) else Color(0xFF90A4C8)
        )
    }
}
