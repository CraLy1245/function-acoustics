package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import kotlin.math.abs

/**
 * Full-bleed ambient aurora mesh background that subtly shifts hue with the active track.
 * Drawn directly in the GPU draw pass for zero-overhead 120Hz+ scrolling underneath Haze glass chrome.
 */
@Composable
fun StudioAuroraBackdrop(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val smoothAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "auroraAccent"
    )
    val secondaryOrb = ext.signalViolet
    val tertiaryOrb = ext.signalCobalt

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(bgColor)
                val w = size.width
                val h = size.height
                val primaryAlpha = if (ext.isDark) 0.22f else 0.17f
                val secondaryAlpha = if (ext.isDark) 0.18f else 0.14f
                val tertiaryAlpha = if (ext.isDark) 0.16f else 0.12f

                // Top-left active track aurora glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(smoothAccent.copy(alpha = primaryAlpha), Color.Transparent),
                        center = Offset(w * 0.14f, h * 0.10f),
                        radius = maxOf(w, h) * 0.58f
                    ),
                    radius = maxOf(w, h) * 0.58f,
                    center = Offset(w * 0.14f, h * 0.10f)
                )
                // Mid-right violet harmonic orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(secondaryOrb.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = Offset(w * 0.92f, h * 0.42f),
                        radius = maxOf(w, h) * 0.52f
                    ),
                    radius = maxOf(w, h) * 0.52f,
                    center = Offset(w * 0.92f, h * 0.42f)
                )
                // Bottom-left cobalt depth glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(tertiaryOrb.copy(alpha = tertiaryAlpha), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.88f),
                        radius = maxOf(w, h) * 0.50f
                    ),
                    radius = maxOf(w, h) * 0.50f,
                    center = Offset(w * 0.22f, h * 0.88f)
                )
            }
    )
}

/**
 * Expressive layered translucent glass card with top specular rim light and subtle depth gradient.
 */
@Composable
fun LuminousCard(
    modifier: Modifier = Modifier,
    accentColor: Color = LocalSonifyColors.current.accentGlow,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 14.dp,
    verticalSpacing: Dp = 10.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val ext = LocalSonifyColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceBrush = Brush.verticalGradient(
        colors = if (ext.isDark) {
            listOf(
                ext.glassElevated,
                ext.glassSurface
            )
        } else {
            listOf(
                ext.glassElevated,
                ext.glassSurface
            )
        }
    )
    val borderBrush = if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.90f),
                ext.signalCobalt.copy(alpha = 0.55f),
                accentColor.copy(alpha = 0.45f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                ext.rimHighlight,
                ext.border.copy(alpha = if (ext.isDark) 0.72f else 0.85f)
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(surfaceBrush)
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            )
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalSpacing),
        content = content
    )
}

/**
 * High-refresh-rate spring press animation + haptic tap feedback for tactile hardware-like buttons.
 */
fun Modifier.tactileClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    hapticEnabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 620f
        ),
        label = "tactileScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.material3.ripple(),
            enabled = enabled,
            onClick = {
                if (hapticEnabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onClick()
            }
        )
}

/**
 * Fluid 120Hz direct-touch slider with zero scroll-slop drag latency, glowing gradient track,
 * expanded thumb aura on touch, and smooth haptic feedback.
 */
@Composable
fun FluidSynthSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    accentColor: Color,
    modifier: Modifier = Modifier,
    centerDetent: Boolean = false,
    testTagName: String? = null
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(1e-5f)
    val externalNorm = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    var isDragging by remember { mutableStateOf(false) }
    var localNorm by remember { mutableFloatStateOf(externalNorm) }
    val displayNorm = if (isDragging) localNorm else externalNorm

    val latestOnChange by rememberUpdatedState(onValueChange)
    val latestRange by rememberUpdatedState(valueRange)

    val thumbRadius by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 8.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 520f),
        label = "sliderThumbRadius"
    )
    val haloRadius by animateDpAsState(
        targetValue = if (isDragging) 21.dp else 12.dp,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "sliderHaloRadius"
    )

    val trackBg = if (ext.isDark) Color(0xFF1F2B44) else Color(0xFFD5E1F5)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
            .let { if (testTagName != null) it.testTag(testTagName) else it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val padPx = 12.dp.toPx()
                    val usableW = (size.width - padPx * 2f).coerceAtLeast(1f)

                    fun emitFromX(xPx: Float, prevNorm: Float): Float {
                        var n = ((xPx - padPx) / usableW).coerceIn(0f, 1f)
                        if (centerDetent && abs(n - 0.5f) < 0.025f) {
                            if (abs(prevNorm - 0.5f) >= 0.025f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            n = 0.5f
                        }
                        localNorm = n
                        val r = latestRange
                        latestOnChange(r.start + n * (r.endInclusive - r.start))
                        return n
                    }

                    isDragging = true
                    var lastN = emitFromX(down.position.x, localNorm)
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
                            lastN = emitFromX(change.position.x, lastN)
                        }
                    }
                    isDragging = false
                }
            }
    ) {
        val padPx = 12.dp.toPx()
        val cy = size.height * 0.5f
        val startX = padPx
        val endX = (size.width - padPx).coerceAtLeast(startX + 1f)
        val trackH = 6.dp.toPx()
        val thumbX = startX + displayNorm * (endX - startX)

        // Inactive capsule track
        drawRoundRect(
            color = trackBg,
            topLeft = Offset(startX, cy - trackH * 0.5f),
            size = Size(endX - startX, trackH),
            cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
        )

        // Active glowing fill (bidirectional from center when centerDetent is true)
        val fillStart = if (centerDetent) minOf((startX + endX) * 0.5f, thumbX) else startX
        val fillEnd = if (centerDetent) maxOf((startX + endX) * 0.5f, thumbX) else thumbX
        val fillW = (fillEnd - fillStart).coerceAtLeast(2f)
        drawRoundRect(
            brush = Brush.horizontalGradient(
                colors = listOf(accentColor.copy(alpha = 0.72f), accentColor, ext.accentGlow),
                startX = startX,
                endX = endX
            ),
            topLeft = Offset(fillStart, cy - trackH * 0.5f),
            size = Size(fillW, trackH),
            cornerRadius = CornerRadius(trackH * 0.5f, trackH * 0.5f)
        )

        // Center notch tick for bidirectional sliders
        if (centerDetent) {
            val midX = (startX + endX) * 0.5f
            drawLine(
                color = ext.rimHighlight.copy(alpha = 0.55f),
                start = Offset(midX, cy - 7.dp.toPx()),
                end = Offset(midX, cy + 7.dp.toPx()),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Ambient thumb aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = if (isDragging) 0.45f else 0.25f),
                    Color.Transparent
                ),
                center = Offset(thumbX, cy),
                radius = haloRadius.toPx()
            ),
            radius = haloRadius.toPx(),
            center = Offset(thumbX, cy)
        )

        // Crisp luminous thumb core + outer ring for high contrast in both Day and Night modes
        drawCircle(
            color = Color.White,
            radius = thumbRadius.toPx(),
            center = Offset(thumbX, cy)
        )
        if (!ext.isDark) {
            drawCircle(
                color = accentColor.copy(alpha = 0.42f),
                radius = thumbRadius.toPx(),
                center = Offset(thumbX, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
            )
        }
        drawCircle(
            color = accentColor,
            radius = thumbRadius.toPx() * 0.52f,
            center = Offset(thumbX, cy)
        )
    }
}

/**
 * Spring-animated sliding pill segmented control with 120Hz fluid indicator motion and haptic click.
 */
@Composable
fun <T> ExpressiveSegmentedControl(
    items: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier,
    tagPrefix: String = "seg"
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current
    val selectedIndex = items.indexOf(selected).coerceAtLeast(0)
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 460f),
        label = "segPillSlide"
    )
    val count = items.size.coerceAtLeast(1)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (ext.isDark) Color(0xFF0E1525) else Color(0xFFE1E9F7))
            .border(1.dp, ext.border.copy(alpha = 0.8f), RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val segW = size.width / count
                    val leftX = animatedIndex * segW
                    val corner = 11.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (ext.isDark) 0.28f else 0.24f),
                                ext.signalCobalt.copy(alpha = if (ext.isDark) 0.20f else 0.16f)
                            ),
                            start = Offset(leftX, 0f),
                            end = Offset(leftX + segW, size.height)
                        ),
                        topLeft = Offset(leftX, 0f),
                        size = Size(segW, size.height),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                    drawRoundRect(
                        color = accentColor.copy(alpha = 0.78f),
                        topLeft = Offset(leftX + 0.5.dp.toPx(), 0.5.dp.toPx()),
                        size = Size((segW - 1.dp.toPx()).coerceAtLeast(1f), (size.height - 1.dp.toPx()).coerceAtLeast(1f)),
                        cornerRadius = CornerRadius(corner, corner),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { idx, item ->
                val isSel = idx == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .clickable {
                            if (!isSel) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(item)
                            }
                        }
                        .testTag("${tagPrefix}_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = labelOf(item),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isSel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Compact header + FluidSynthSlider pair used throughout TrackInspector, GlobalSettings, and Pro Synth.
 */
@Composable
fun LuminousParamSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    centerDetent: Boolean = false,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueLabel,
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = accentColor
            )
        }
        FluidSynthSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            accentColor = accentColor,
            centerDetent = centerDetent
        )
    }
}
