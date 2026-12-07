package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.PlaybackTelemetry
import com.example.model.AppMode
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.TimelineSection
import com.example.model.TrackPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale
import kotlin.math.abs

@Composable
fun TimelineStrip(
    appMode: AppMode,
    telemetryFlow: StateFlow<PlaybackTelemetry>,
    durationSec: Float,
    sections: List<TimelineSection>,
    fallbackTrackCount: Int,
    activeSectionIndex: Int,
    accentColor: Color,
    onSeekNormalized: (Float) -> Unit,
    onSelectSection: (Int) -> Unit,
    onDurationChange: (Float) -> Unit,
    onOpenSectionEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val telemetry by telemetryFlow.collectAsStateWithLifecycle()
    val progress = telemetry.progress.coerceIn(0f, 1f)
    val currentTimeSec = telemetry.currentTimeSec
    val playingSectionIdx = if (telemetry.isPlaying) telemetry.playingSectionIndex else -1

    LuminousCard(
        modifier = modifier,
        accentColor = accentColor,
        cornerRadius = 18.dp,
        contentPadding = 12.dp,
        verticalSpacing = 8.dp
    ) {
        // Header row: Time readout + Custom Sections button (+ quick durations in PRO)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (appMode == AppMode.SIMPLE) "时间段编排" else "多时段编曲轴",
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${formatSec(currentTimeSec)} / ${formatSec(durationSec)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = accentColor
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (appMode == AppMode.PRO) {
                    listOf(16f, 60f, 180f).forEach { sec ->
                        val isSel = abs(durationSec - sec) < 1f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isSel) accentColor.copy(alpha = 0.22f) else ext.subtleSurface)
                                .border(1.dp, if (isSel) accentColor else ext.border, RoundedCornerShape(8.dp))
                                .tactileClickable { onDurationChange(sec) }
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${sec.toInt()}s",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.16f))
                        .border(1.dp, accentColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        .tactileClickable(onClick = onOpenSectionEditor)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("open_custom_sections_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = stringResource(R.string.custom_sections_button),
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.custom_sections_button),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Interactive multi-segment chips showing custom start-end seconds and per-section function count (x/10)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            sections.forEachIndexed { idx, section ->
                val isSelected = idx == activeSectionIndex
                val isCurrentlyPlaying = idx == playingSectionIdx
                val secColor = Color(TrackPalette.colorForIndex(idx))
                val fnCount = section.tracks.size.takeIf { it > 0 } ?: fallbackTrackCount

                Column(
                    modifier = Modifier
                        .widthIn(min = 82.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isSelected -> accentColor.copy(alpha = 0.20f)
                                isCurrentlyPlaying -> secColor.copy(alpha = 0.14f)
                                else -> ext.subtleSurface.copy(alpha = 0.8f)
                            }
                        )
                        .border(
                            width = if (isSelected || isCurrentlyPlaying) 1.2.dp else 1.dp,
                            color = when {
                                isSelected -> accentColor
                                isCurrentlyPlaying -> secColor
                                else -> ext.border
                            },
                            shape = RoundedCornerShape(12.dp)
                        )
                        .tactileClickable {
                            onSelectSection(idx)
                            if (durationSec > 0f) {
                                onSeekNormalized((section.startSec / durationSec).coerceIn(0f, 1f))
                            }
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                        .testTag("section_dot_$idx"),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected || isCurrentlyPlaying) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) accentColor else secColor)
                        )
                        Text(
                            text = section.name,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "${formatCompactSec(section.startSec)}-${formatCompactSec(section.endSec)}s",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "$fnCount/$MAX_TRACKS_PER_SECTION",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSelected) accentColor else secColor
                        )
                    }
                }
            }
        }

        FluidSynthSlider(
            value = progress,
            onValueChange = onSeekNormalized,
            valueRange = 0f..1f,
            accentColor = accentColor,
            testTagName = if (appMode == AppMode.SIMPLE) "simple_timeline_slider" else "pro_timeline_slider"
        )
    }
}

private fun formatSec(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}

private fun formatCompactSec(sec: Float): String {
    val rounded = kotlin.math.round(sec * 10f) / 10f
    return if (abs(rounded - rounded.toInt()) < 0.05f) {
        "${rounded.toInt()}"
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}
