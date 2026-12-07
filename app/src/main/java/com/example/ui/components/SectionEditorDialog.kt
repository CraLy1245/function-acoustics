package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ViewColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.model.MAX_CUSTOM_SECTIONS
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.TimelineSection
import com.example.model.TrackPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

@Composable
fun SectionEditorDialog(
    durationSec: Float,
    sections: List<TimelineSection>,
    fallbackTrackCount: Int,
    activeSectionIndex: Int,
    accentColor: Color,
    onDurationChange: (Float) -> Unit,
    onSelectSection: (Int) -> Unit,
    onAddSection: () -> Unit,
    onDuplicateSection: (Int) -> Unit,
    onUpdateSection: (index: Int, name: String, startSec: Float, endSec: Float) -> Unit,
    onDeleteSection: (Int) -> Unit,
    onDistributeEvenly: () -> Unit,
    onSnapContiguous: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalSonifyColors.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        LuminousCard(
            accentColor = accentColor,
            cornerRadius = 24.dp,
            contentPadding = 16.dp,
            verticalSpacing = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = stringResource(R.string.custom_sections_title),
                        tint = accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.custom_sections_title)} (${sections.size}/$MAX_CUSTOM_SECTIONS)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "关闭",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onDismiss)
                )
            }

            Text(
                text = "每个时段支持独立配置最多 $MAX_TRACKS_PER_SECTION 个函数同时发声，可自由设定起止秒数。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Total duration selector
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f))
                    .border(1.dp, ext.border, RoundedCornerShape(14.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "工程总时长",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatOneDecimal(durationSec)}s",
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = accentColor
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(8f, 16f, 32f, 60f, 120f, 180f).forEach { sec ->
                        val sel = abs(durationSec - sec) < 0.6f
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) accentColor.copy(alpha = 0.22f) else ext.subtleSurface)
                                .border(1.dp, if (sel) accentColor else ext.border, RoundedCornerShape(8.dp))
                                .tactileClickable { onDurationChange(sec) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${sec.toInt()}s",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (sel) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                FluidSynthSlider(
                    value = durationSec,
                    onValueChange = { onDurationChange(round(it * 2f) / 2f) },
                    valueRange = 4f..180f,
                    accentColor = accentColor,
                    testTagName = "section_dialog_duration_slider"
                )
            }

            // Proportional visual coverage map across total duration
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(ext.scopeBg)
                    .border(1.dp, ext.border, RoundedCornerShape(8.dp))
            ) {
                val total = durationSec.coerceAtLeast(1f)
                sections.forEachIndexed { idx, sec ->
                    val x1 = (sec.startSec / total).coerceIn(0f, 1f) * size.width
                    val x2 = (sec.endSec / total).coerceIn(0f, 1f) * size.width
                    val w = (x2 - x1).coerceAtLeast(4f)
                    val secColor = Color(TrackPalette.colorForIndex(idx))
                    val alpha = if (idx == activeSectionIndex) 0.78f else 0.42f
                    drawRoundRect(
                        color = secColor.copy(alpha = alpha),
                        topLeft = Offset(x1 + 1f, 3.dp.toPx()),
                        size = Size((w - 2f).coerceAtLeast(2f), size.height - 6.dp.toPx()),
                        cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                    )
                }
            }

            // Toolbar: Add / Evenly Distribute / Snap Contiguous
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (sections.size < MAX_CUSTOM_SECTIONS) {
                    SectionToolbarChip(
                        label = stringResource(R.string.add_section_button),
                        icon = Icons.Outlined.Add,
                        accent = accentColor,
                        highlighted = true,
                        tag = "dialog_add_section_button",
                        onClick = onAddSection,
                        modifier = Modifier.weight(1.1f)
                    )
                }
                SectionToolbarChip(
                    label = stringResource(R.string.section_even_split),
                    icon = Icons.Outlined.ViewColumn,
                    accent = accentColor,
                    highlighted = false,
                    tag = "dialog_even_split_button",
                    onClick = onDistributeEvenly,
                    modifier = Modifier.weight(1f)
                )
                SectionToolbarChip(
                    label = stringResource(R.string.section_snap_contiguous),
                    icon = Icons.Outlined.Link,
                    accent = accentColor,
                    highlighted = false,
                    tag = "dialog_snap_contiguous_button",
                    onClick = onSnapContiguous,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = ext.border, thickness = 1.dp)

            // Editable list of custom time segments
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(sections, key = { _, s -> s.id }) { idx, sec ->
                    val isActive = idx == activeSectionIndex
                    val secColor = Color(TrackPalette.colorForIndex(idx))
                    val fnCount = sec.tracks.size.takeIf { it > 0 } ?: fallbackTrackCount
                    var draftName by remember(sec.id, sec.name) { mutableStateOf(sec.name) }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isActive) secColor.copy(alpha = 0.12f) else ext.subtleSurface.copy(alpha = 0.72f))
                            .border(
                                width = if (isActive) 1.3.dp else 1.dp,
                                color = if (isActive) secColor else ext.border,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(10.dp)
                            .testTag("section_editor_item_$idx"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = draftName,
                                onValueChange = {
                                    draftName = it
                                    onUpdateSection(idx, it, sec.startSec, sec.endSec)
                                },
                                singleLine = true,
                                label = { Text("时段名称", fontSize = 10.sp) },
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = secColor,
                                    unfocusedBorderColor = ext.border
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) secColor.copy(alpha = 0.24f) else ext.glassSurface)
                                        .border(1.dp, secColor.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                                        .tactileClickable {
                                            onSelectSection(idx)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                        .testTag("section_edit_functions_$idx")
                                ) {
                                    Text(
                                        text = "$fnCount/$MAX_TRACKS_PER_SECTION 函数",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = secColor
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (sections.size < MAX_CUSTOM_SECTIONS) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ext.glassSurface)
                                                .border(1.dp, ext.border, RoundedCornerShape(6.dp))
                                                .tactileClickable { onDuplicateSection(idx) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("section_dup_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.ContentCopy,
                                                contentDescription = "复制时段",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    if (sections.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(ext.glassSurface)
                                                .border(1.dp, ext.border, RoundedCornerShape(6.dp))
                                                .tactileClickable { onDeleteSection(idx) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                                .testTag("section_del_$idx")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.DeleteOutline,
                                                contentDescription = "删除时段",
                                                tint = ext.signalCoral,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Start & End time sliders with 0.5s precision steppers
                        TimeBoundaryRow(
                            label = "开始时间",
                            valueSec = sec.startSec,
                            maxSec = durationSec,
                            accent = secColor,
                            onChange = { newStart ->
                                val clampedStart = newStart.coerceIn(0f, (durationSec - 0.5f).coerceAtLeast(0f))
                                val safeEnd = maxOf(sec.endSec, clampedStart + 0.5f).coerceAtMost(durationSec)
                                onUpdateSection(idx, draftName, clampedStart, safeEnd)
                            }
                        )
                        TimeBoundaryRow(
                            label = "结束时间",
                            valueSec = sec.endSec,
                            maxSec = durationSec,
                            accent = secColor,
                            onChange = { newEnd ->
                                val clampedEnd = newEnd.coerceIn(0.5f, durationSec)
                                val safeStart = minOf(sec.startSec, clampedEnd - 0.5f).coerceAtLeast(0f)
                                onUpdateSection(idx, draftName, safeStart, clampedEnd)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeBoundaryRow(
    label: String,
    valueSec: Float,
    maxSec: Float,
    accent: Color,
    onChange: (Float) -> Unit
) {
    val ext = LocalSonifyColors.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StepChip("-0.5s", ext.border) {
                    onChange(round((valueSec - 0.5f).coerceAtLeast(0f) * 2f) / 2f)
                }
                Text(
                    text = "${formatOneDecimal(valueSec)}s",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = accent
                )
                StepChip("+0.5s", ext.border) {
                    onChange(round((valueSec + 0.5f).coerceAtMost(maxSec) * 2f) / 2f)
                }
            }
        }
        FluidSynthSlider(
            value = valueSec.coerceIn(0f, maxSec),
            onValueChange = { onChange(round(it * 2f) / 2f) },
            valueRange = 0f..maxSec.coerceAtLeast(1f),
            accentColor = accent
        )
    }
}

@Composable
private fun StepChip(label: String, border: Color, onClick: () -> Unit) {
    val ext = LocalSonifyColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ext.glassSurface)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontFamily = JetBrainsMonoFamily,
            fontSize = 9.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SectionToolbarChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    highlighted: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (highlighted) accent.copy(alpha = 0.2f) else ext.subtleSurface)
            .border(1.dp, if (highlighted) accent else ext.border, RoundedCornerShape(10.dp))
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) accent else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = " $label",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

private fun formatOneDecimal(v: Float): String {
    val rounded = round(v * 10f) / 10f
    return if (abs(rounded - rounded.toInt()) < 0.05f) {
        "${rounded.toInt()}"
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}
