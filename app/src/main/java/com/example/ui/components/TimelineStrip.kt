package com.example.ui.components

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppMode
import com.example.model.TimelineSection
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import java.util.Locale

@Composable
fun TimelineStrip(
    appMode: AppMode,
    progress: Float,
    currentTimeSec: Float,
    durationSec: Float,
    sections: List<TimelineSection>,
    activeSectionIndex: Int,
    accentColor: Color,
    onSeekNormalized: (Float) -> Unit,
    onSelectSection: (Int) -> Unit,
    onDurationChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    if (appMode == AppMode.SIMPLE) {
        // SIMPLE mode: slim progress line + clickable section dots right below the canvas
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = formatSec(currentTimeSec),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = progress.coerceIn(0f, 1f),
                    onValueChange = onSeekNormalized,
                    colors = SliderDefaults.colors(
                        thumbColor = accentColor,
                        activeTrackColor = accentColor,
                        inactiveTrackColor = ext.border
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                        .testTag("simple_timeline_slider")
                )
                Text(
                    text = formatSec(durationSec),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                sections.forEachIndexed { idx, section ->
                    val isSelected = idx == activeSectionIndex
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable {
                                onSelectSection(idx)
                                if (durationSec > 0f) {
                                    onSeekNormalized((section.startSec / durationSec).coerceIn(0f, 1f))
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("section_dot_$idx"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 7.dp else 5.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) accentColor else ext.border)
                        )
                        Text(
                            text = section.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    } else {
        // PRO mode: 180s multi-section editable timeline bar
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, ext.border, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "多时段编曲轴 (${formatSec(currentTimeSec)} / ${formatSec(durationSec)})",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(16f, 32f, 60f, 180f).forEach { sec ->
                        val isSel = kotlin.math.abs(durationSec - sec) < 1f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (isSel) accentColor.copy(alpha = 0.16f) else ext.subtleSurface)
                                .border(1.dp, if (isSel) accentColor else ext.border, RoundedCornerShape(4.dp))
                                .clickable { onDurationChange(sec) }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${sec.toInt()}s",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                color = if (isSel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sections.forEachIndexed { idx, section ->
                    val isSel = idx == activeSectionIndex
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) accentColor.copy(alpha = 0.15f) else ext.subtleSurface)
                            .border(1.dp, if (isSel) accentColor else ext.border, RoundedCornerShape(6.dp))
                            .clickable {
                                onSelectSection(idx)
                                if (durationSec > 0f) {
                                    onSeekNormalized((section.startSec / durationSec).coerceIn(0f, 1f))
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = section.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Text(
                            text = "${section.startSec.toInt()}-${section.endSec.toInt()}s",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Slider(
                value = progress.coerceIn(0f, 1f),
                onValueChange = onSeekNormalized,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = ext.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .testTag("pro_timeline_slider")
            )
        }
    }
}

private fun formatSec(sec: Float): String {
    val total = sec.toInt().coerceAtLeast(0)
    val m = total / 60
    val s = total % 60
    return String.format(Locale.US, "%02d:%02d", m, s)
}
