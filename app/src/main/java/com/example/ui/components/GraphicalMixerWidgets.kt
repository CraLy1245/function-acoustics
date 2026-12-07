package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AdsrEnvelope
import com.example.model.FilterConfig
import com.example.model.FilterType
import com.example.model.TimbreType
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln

@Composable
fun <T> HardwareSegmentedControl(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg"
) {
    ExpressiveSegmentedControl(
        items = items,
        selected = selected,
        labelOf = labelOf,
        onSelect = onSelect,
        accentColor = accentColor,
        modifier = modifier,
        tagPrefix = tagPrefix
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimbreCardCarousel(
    selectedTimbre: TimbreType,
    accentColor: Color,
    onSelect: (TimbreType) -> Unit,
    onAudition: (TimbreType) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(TimbreType.entries) { timbre ->
            val isSelected = timbre == selectedTimbre
            val cardShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .width(94.dp)
                    .clip(cardShape)
                    .background(
                        if (isSelected) {
                            Brush.verticalGradient(
                                listOf(accentColor.copy(alpha = 0.26f), ext.signalCobalt.copy(alpha = 0.14f))
                            )
                        } else {
                            Brush.verticalGradient(
                                listOf(ext.subtleSurface.copy(alpha = 0.9f), ext.subtleSurface.copy(alpha = 0.6f))
                            )
                        }
                    )
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) accentColor else ext.border.copy(alpha = 0.85f),
                        shape = cardShape
                    )
                    .combinedClickable(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelect(timbre)
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAudition(timbre)
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .testTag("timbre_card_${timbre.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = timbre.shortCode,
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TimbreWavePreview(
                    timbre = timbre,
                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                )
                Text(
                    text = timbre.displayName,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun AdsrEnvelopeCard(
    adsr: AdsrEnvelope,
    accentColor: Color,
    onChange: (AdsrEnvelope) -> Unit
) {
    val ext = LocalSonifyColors.current
    val strokePath = remember { Path() }
    val fillPath = remember { Path() }

    LuminousCard(accentColor = accentColor) {
        Text(
            text = "ADSR 包络形态",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(ext.scopeBg, ext.scopeBgBottom)))
                .border(1.dp, ext.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        ) {
            val w = size.width
            val h = size.height
            val pad = 10.dp.toPx()
            val innerW = w - 2 * pad
            val innerH = h - 2 * pad
            val aX = pad + (adsr.attackSec / 1.5f).coerceIn(0.04f, 0.28f) * innerW
            val dX = aX + (adsr.decaySec / 2f).coerceIn(0.06f, 0.25f) * innerW
            val sX = dX + innerW * 0.22f
            val rX = (sX + (adsr.releaseSec / 3f).coerceIn(0.06f, 0.25f) * innerW).coerceAtMost(w - pad)
            val sustainY = pad + (1f - adsr.sustainLevel.coerceIn(0f, 1f)) * innerH

            strokePath.rewind()
            strokePath.moveTo(pad, h - pad)
            strokePath.lineTo(aX, pad)
            strokePath.lineTo(dX, sustainY)
            strokePath.lineTo(sX, sustainY)
            strokePath.lineTo(rX, h - pad)

            fillPath.rewind()
            fillPath.addPath(strokePath)
            fillPath.lineTo(pad, h - pad)
            fillPath.close()

            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.28f), Color.Transparent))
            )
            drawPath(strokePath, color = accentColor.copy(alpha = 0.35f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(strokePath, color = accentColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(Color.White, 3.5.dp.toPx(), Offset(aX, pad))
            drawCircle(Color.White, 3.5.dp.toPx(), Offset(dX, sustainY))
            drawCircle(Color.White, 3.5.dp.toPx(), Offset(sX, sustainY))
        }

        CompactParamSlider("起音 A", adsr.attackSec, 0.005f..1.5f, "${String.format(Locale.US, "%.2f", adsr.attackSec)}s", accentColor) {
            onChange(adsr.copy(attackSec = it))
        }
        CompactParamSlider("衰减 D", adsr.decaySec, 0.01f..2.0f, "${String.format(Locale.US, "%.2f", adsr.decaySec)}s", accentColor) {
            onChange(adsr.copy(decaySec = it))
        }
        CompactParamSlider("保持 S", adsr.sustainLevel, 0f..1f, "${(adsr.sustainLevel * 100).toInt()}%", accentColor) {
            onChange(adsr.copy(sustainLevel = it))
        }
        CompactParamSlider("释音 R", adsr.releaseSec, 0.01f..3.0f, "${String.format(Locale.US, "%.2f", adsr.releaseSec)}s", accentColor) {
            onChange(adsr.copy(releaseSec = it))
        }
    }
}

@Composable
fun FilterResponseCard(
    filter: FilterConfig,
    accentColor: Color,
    onChange: (FilterConfig) -> Unit
) {
    val ext = LocalSonifyColors.current
    val curvePath = remember { Path() }
    val fillPath = remember { Path() }

    LuminousCard(accentColor = accentColor) {
        Text(
            text = "滤波器频响曲线",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        HardwareSegmentedControl(
            items = FilterType.entries,
            selected = filter.type,
            labelOf = { it.label },
            onSelect = { onChange(filter.copy(type = it)) },
            accentColor = accentColor,
            tagPrefix = "filter_type"
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(78.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(ext.scopeBg, ext.scopeBgBottom)))
                .border(1.dp, ext.border.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
        ) {
            val w = size.width
            val h = size.height
            val pad = 10.dp.toPx()
            val innerW = w - 2 * pad
            val innerH = h - 2 * pad
            val logMin = ln(80f)
            val logMax = ln(18000f)
            val cutPos = ((ln(filter.cutoffHz.coerceIn(80f, 18000f)) - logMin) / (logMax - logMin)).coerceIn(0f, 1f)

            curvePath.rewind()
            val steps = 64
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val dist = t - cutPos
                val peak = filter.resonance * 0.45f * exp((-dist * dist * 65f).toDouble()).toFloat()
                val mag = when (filter.type) {
                    FilterType.BYPASS -> 0.55f
                    FilterType.LPF -> (1f / (1f + exp((dist * 12f).toDouble()).toFloat()) * 0.65f + peak)
                    FilterType.HPF -> (1f / (1f + exp((-dist * 12f).toDouble()).toFloat()) * 0.65f + peak)
                    FilterType.BPF -> (exp((-dist * dist * 24f).toDouble()).toFloat() * 0.72f + peak * 0.5f)
                }.coerceIn(0.05f, 0.96f)
                val px = pad + t * innerW
                val py = pad + (1f - mag) * innerH
                if (i == 0) curvePath.moveTo(px, py) else curvePath.lineTo(px, py)
            }

            fillPath.rewind()
            fillPath.addPath(curvePath)
            fillPath.lineTo(w - pad, h - pad)
            fillPath.lineTo(pad, h - pad)
            fillPath.close()

            drawPath(
                fillPath,
                brush = Brush.verticalGradient(listOf(accentColor.copy(alpha = 0.26f), Color.Transparent))
            )
            drawPath(curvePath, accentColor.copy(alpha = 0.35f), style = Stroke(6.dp.toPx(), cap = StrokeCap.Round))
            drawPath(curvePath, accentColor, style = Stroke(2.2.dp.toPx(), cap = StrokeCap.Round))
        }

        val logMin = ln(80f)
        val logMax = ln(18000f)
        val cutNorm = ((ln(filter.cutoffHz.coerceIn(80f, 18000f)) - logMin) / (logMax - logMin)).coerceIn(0f, 1f)
        CompactParamSlider(
            label = "截止频率",
            value = cutNorm,
            range = 0f..1f,
            valueLabel = "${filter.cutoffHz.toInt()} Hz",
            accentColor = accentColor
        ) { norm ->
            val hz = exp((logMin + norm * (logMax - logMin)).toDouble()).toFloat()
            onChange(filter.copy(cutoffHz = hz.coerceIn(80f, 18000f)))
        }
        CompactParamSlider(
            label = "谐振度 Q",
            value = filter.resonance,
            range = 0f..0.9f,
            valueLabel = "${(filter.resonance * 100).toInt()}%",
            accentColor = accentColor
        ) { onChange(filter.copy(resonance = it)) }
    }
}

@Composable
fun StepGateCard(
    enabled: Boolean,
    pattern: List<Boolean>,
    accentColor: Color,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleStep: (Int) -> Unit
) {
    val ext = LocalSonifyColors.current
    LuminousCard(accentColor = accentColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "1/16 分拍门控序列",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (enabled) accentColor.copy(alpha = 0.22f) else ext.subtleSurface)
                    .border(1.dp, if (enabled) accentColor else ext.border, RoundedCornerShape(10.dp))
                    .tactileClickable { onToggleEnabled(!enabled) }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (enabled) "已启用" else "直通",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 until 8, 8 until 16).forEach { range ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    range.forEach { step ->
                        val active = pattern.getOrElse(step) { true }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active && enabled) accentColor.copy(alpha = 0.28f)
                                    else if (active) ext.subtleSurface
                                    else MaterialTheme.colorScheme.background.copy(alpha = 0.7f)
                                )
                                .border(
                                    1.dp,
                                    if (active && enabled) accentColor else ext.border,
                                    RoundedCornerShape(9.dp)
                                )
                                .tactileClickable { onToggleStep(step) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${step + 1}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = if (active && enabled) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 10.sp,
                                color = if (active && enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompactParamSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    centerDetent: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    LuminousParamSlider(
        label = label,
        value = value,
        range = range,
        valueLabel = valueLabel,
        accentColor = accentColor,
        modifier = modifier,
        centerDetent = centerDetent,
        onValueChange = onValueChange
    )
}
