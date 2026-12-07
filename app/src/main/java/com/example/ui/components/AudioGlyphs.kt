package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.RangeOverflowMode
import com.example.model.TimbreType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * Uniform 1.6dp monochrome vector glyphs for math functions, oscilloscope views,
 * range overflow strategies, acoustic parameters, and timbre previews.
 */
@Composable
fun FunctionBlockGlyph(
    blockId: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        val steps = 28

        when (blockId) {
            "sine" -> {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = pad + t * (w - 2 * pad)
                    val y = h * 0.5f - sin(t * 2f * PI.toFloat()) * (h * 0.34f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
            "parabola" -> {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = pad + t * (w - 2 * pad)
                    val u = 2f * t - 1f
                    val y = h * 0.8f - (1f - u * u) * (h * 0.62f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
            "decay" -> {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = pad + t * (w - 2 * pad)
                    val env = exp((-2.6 * t)).toFloat()
                    val y = h * 0.5f - env * cos(t * 5f * PI.toFloat()) * (h * 0.36f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
            "step" -> {
                val levels = listOf(0.75f, 0.52f, 0.25f, 0.52f)
                val segW = (w - 2 * pad) / levels.size
                levels.forEachIndexed { idx, lv ->
                    val x0 = pad + idx * segW
                    val x1 = x0 + segW
                    val y = h * lv
                    if (idx == 0) path.moveTo(x0, y) else path.lineTo(x0, y)
                    path.lineTo(x1, y)
                }
            }
            "superpose" -> {
                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val x = pad + t * (w - 2 * pad)
                    val v = 0.6f * sin(t * 2f * PI.toFloat()) + 0.4f * sin(t * 6f * PI.toFloat())
                    val y = h * 0.5f - v * (h * 0.34f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
            else -> { // random
                val pts = listOf(0.55f, 0.22f, 0.72f, 0.34f, 0.80f, 0.28f, 0.50f)
                pts.forEachIndexed { idx, lv ->
                    val x = pad + (idx.toFloat() / (pts.size - 1)) * (w - 2 * pad)
                    val y = h * lv
                    if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
            }
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun WaveformViewGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.12f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawLine(
            color = tint.copy(alpha = 0.35f),
            start = Offset(pad, h * 0.5f),
            end = Offset(w - pad, h * 0.5f),
            strokeWidth = 1.dp.toPx()
        )
        val path = Path()
        for (i in 0..24) {
            val t = i / 24f
            val x = pad + t * (w - 2 * pad)
            val y = h * 0.5f - sin(t * 2f * PI.toFloat()) * (h * 0.34f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun PhaseViewGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.36f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        val steps = 40
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * 2f * PI.toFloat()
            val x = cx + sin(t) * r
            val y = cy + sin(2f * t) * r * 0.78f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = tint, style = stroke)
    }
}

@Composable
fun OverflowModeGlyph(
    mode: RangeOverflowMode,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.14f
        val stroke = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Top/bottom bounds
        drawLine(tint.copy(alpha = 0.35f), Offset(pad, h * 0.22f), Offset(w - pad, h * 0.22f), 1.dp.toPx())
        drawLine(tint.copy(alpha = 0.35f), Offset(pad, h * 0.78f), Offset(w - pad, h * 0.78f), 1.dp.toPx())

        val path = Path()
        when (mode) {
            RangeOverflowMode.CLAMP -> {
                path.moveTo(pad, h * 0.72f)
                path.lineTo(w * 0.36f, h * 0.22f)
                path.lineTo(w * 0.68f, h * 0.22f)
                path.lineTo(w - pad, h * 0.65f)
            }
            RangeOverflowMode.FOLD -> {
                path.moveTo(pad, h * 0.72f)
                path.lineTo(w * 0.36f, h * 0.22f)
                path.lineTo(w * 0.52f, h * 0.48f)
                path.lineTo(w * 0.68f, h * 0.22f)
                path.lineTo(w - pad, h * 0.72f)
            }
            RangeOverflowMode.WRAP -> {
                path.moveTo(pad, h * 0.72f)
                path.lineTo(w * 0.48f, h * 0.22f)
                path.moveTo(w * 0.50f, h * 0.78f)
                path.lineTo(w - pad, h * 0.28f)
            }
        }
        drawPath(path, tint, style = stroke)
    }
}

@Composable
fun SlopeGlyph(
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val pad = w * 0.14f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(pad, h * 0.78f)
            quadraticTo(w * 0.45f, h * 0.75f, w - pad, h * 0.18f)
        }
        drawPath(path, tint, style = stroke)
        // Tangent indicator
        drawLine(
            color = tint.copy(alpha = 0.55f),
            start = Offset(w * 0.42f, h * 0.78f),
            end = Offset(w * 0.84f, h * 0.22f),
            strokeWidth = 1.2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun TimbreWavePreview(
    timbre: TimbreType,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = w * 0.08f
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path()
        val steps = 36
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = padX + t * (w - 2 * padX)
            val v = when (timbre) {
                TimbreType.PURE_SINE -> sin(t * 2f * PI.toFloat())
                TimbreType.WARM_SAW -> {
                    val p = (t * 2f) % 1f
                    2f * p - 1f
                }
                TimbreType.GLASS_FM -> sin(t * 2f * PI.toFloat() + sin(t * 4f * PI.toFloat()) * 1.4f)
                TimbreType.PLUCK_STRING -> exp((-2.0 * t)).toFloat() * sin(t * 6f * PI.toFloat())
                TimbreType.HOLLOW_SQUARE -> if (sin(t * 2f * PI.toFloat()) >= 0f) 0.78f else -0.78f
                TimbreType.ANALOG_PAD -> 0.65f * sin(t * 2f * PI.toFloat()) + 0.35f * sin(t * 3f * PI.toFloat())
                TimbreType.BELL_ADDITIVE -> 0.6f * sin(t * 2f * PI.toFloat()) + 0.4f * sin(t * 5.5f * PI.toFloat())
                TimbreType.SUB_BASS -> 0.7f * sin(t * PI.toFloat()) + 0.3f * sin(t * 2f * PI.toFloat())
                TimbreType.CRYSTAL_TRI -> 1f - 4f * abs(((t * 2f) % 1f) - 0.5f)
                TimbreType.BREATH_NOISE -> {
                    val pseudo = sin(t * 23f) * cos(t * 11f)
                    0.5f * sin(t * 2f * PI.toFloat()) + 0.5f * pseudo
                }
            }
            val y = h * 0.5f - v.coerceIn(-1f, 1f) * (h * 0.38f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, tint, style = stroke)
    }
}
