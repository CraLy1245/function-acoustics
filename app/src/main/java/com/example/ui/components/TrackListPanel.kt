package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Headphones
import com.example.model.AppMode
import com.example.model.DomainScanMode
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.SonifyTrack
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrackListPanel(
    sectionName: String,
    tracks: List<SonifyTrack>,
    activeTrackIndex: Int,
    appMode: AppMode,
    onSelectTrack: (Int) -> Unit,
    onToggleMute: (Int) -> Unit,
    onToggleSolo: (Int) -> Unit,
    onAddTrack: () -> Unit,
    onDeleteTrack: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "$sectionName · 函数轨道 (${tracks.size}/$MAX_TRACKS_PER_SECTION)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (tracks.size < MAX_TRACKS_PER_SECTION) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(ext.glassElevated)
                        .border(1.dp, ext.border, RoundedCornerShape(12.dp))
                        .tactileClickable(onClick = onAddTrack)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                        .testTag("add_track_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "新增函数",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "新增函数",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        tracks.forEachIndexed { idx, track ->
            val isSelected = idx == activeTrackIndex
            val trackColor = Color(track.colorArgb)
            val scanTag = when (track.domainRange.scanMode) {
                DomainScanMode.FORWARD -> null
                DomainScanMode.PING_PONG -> "往返"
                DomainScanMode.REVERSE -> "倒放"
            }
            val anchorTags = track.mathAnchor.summaryLabels() + listOfNotNull(scanTag)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isSelected) ext.glassElevated else ext.glassSurface)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) trackColor else ext.border.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(18.dp)
                    )
                    .tactileClickable { onSelectTrack(idx) }
                    .padding(12.dp)
                    .testTag("track_card_$idx"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Color identifier bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(54.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (track.muted) trackColor.copy(alpha = 0.25f) else trackColor)
                )
                Spacer(modifier = Modifier.width(10.dp))

                // Track info: Name + Timbre + Compact Formula + Active Anchor Tags
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = track.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (track.muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = track.timbre.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Text(
                        text = "y = ${track.formula}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = if (track.muted) MaterialTheme.colorScheme.onSurfaceVariant else trackColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (anchorTags.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            anchorTags.forEach { tagText ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(ext.subtleSurface)
                                        .border(1.dp, ext.border, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = tagText,
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 9.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Mute / Solo controls (+ Delete when >1 track)
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        TrackTogglePill(
                            label = if (appMode == AppMode.SIMPLE) "静音" else "M",
                            icon = Icons.AutoMirrored.Outlined.VolumeOff,
                            active = track.muted,
                            activeColor = ext.signalCoral,
                            tag = "track_mute_$idx",
                            onClick = { onToggleMute(idx) }
                        )
                        TrackTogglePill(
                            label = if (appMode == AppMode.SIMPLE) "独奏" else "S",
                            icon = Icons.Outlined.Headphones,
                            active = track.solo,
                            activeColor = ext.signalAmber,
                            tag = "track_solo_$idx",
                            onClick = { onToggleSolo(idx) }
                        )
                    }
                    if (tracks.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onDeleteTrack(idx) }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("track_delete_$idx")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "删除轨道",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeColor: Color,
    tag: String,
    onClick: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) activeColor.copy(alpha = 0.22f) else ext.subtleSurface)
            .border(1.dp, if (active) activeColor else ext.border, RoundedCornerShape(10.dp))
            .tactileClickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontSize = 10.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal
            ),
            color = if (active) activeColor else MaterialTheme.colorScheme.onSurface
        )
    }
}
