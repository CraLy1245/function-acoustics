package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AppMode
import com.example.model.BottomTab
import com.example.model.ThemeMode
import com.example.ui.theme.LocalSonifyColors
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@Composable
fun SonifyTopBar(
    presetName: String,
    appMode: AppMode,
    themeMode: ThemeMode,
    accentColor: Color,
    hazeState: HazeState,
    onOpenPresets: () -> Unit,
    onModeChange: (AppMode) -> Unit,
    onCycleThemeMode: () -> Unit,
    onOpenMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current
    val glassBg = if (ext.isDark) Color(0xAA0C1222) else Color(0xBDF4F8FF)
    val hazeStyle = HazeStyle(
        backgroundColor = if (ext.isDark) Color(0xFF0A0F1D) else Color(0xFFEEF4FF),
        tints = listOf(HazeTint(glassBg)),
        blurRadius = 24.dp,
        noiseFactor = 0.04f
    )

    val modeIdx = if (appMode == AppMode.SIMPLE) 0 else 1
    val animatedModePos by animateFloatAsState(
        targetValue = modeIdx.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "topModeSlide"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hazeEffect(state = hazeState, style = hazeStyle)
            .background(
                Brush.verticalGradient(
                    listOf(
                        if (ext.isDark) Color(0x88080D1A) else Color(0x99FFFFFF),
                        Color.Transparent
                    )
                )
            )
            .statusBarsPadding()
            .windowInsetsPadding(WindowInsets.displayCutout)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Left: Expressive Luminous Preset Switcher Pill
                Row(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .height(40.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accentColor.copy(alpha = if (ext.isDark) 0.18f else 0.14f),
                                    ext.subtleSurface.copy(alpha = 0.75f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            Brush.horizontalGradient(
                                listOf(accentColor.copy(alpha = 0.55f), ext.border.copy(alpha = 0.7f))
                            ),
                            RoundedCornerShape(16.dp)
                        )
                        .tactileClickable(onClick = onOpenPresets)
                        .padding(horizontal = 12.dp)
                        .testTag("preset_switcher_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accentColor)
                    )
                    Text(
                        text = presetName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = "切换预设",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Right: Spring-sliding [ 标准 | 专业 ] capsule + Theme cycle + More circle button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .width(106.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (ext.isDark) Color(0xCC0E1526) else Color(0xDCE2EBF9))
                            .border(1.dp, ext.border.copy(alpha = 0.85f), RoundedCornerShape(14.dp))
                            .padding(3.dp)
                            .drawBehind {
                                val segW = size.width * 0.5f
                                val leftX = animatedModePos * segW
                                val r = 11.dp.toPx()
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        listOf(accentColor.copy(alpha = 0.30f), ext.signalCobalt.copy(alpha = 0.24f)),
                                        startX = leftX,
                                        endX = leftX + segW
                                    ),
                                    topLeft = Offset(leftX, 0f),
                                    size = Size(segW, size.height),
                                    cornerRadius = CornerRadius(r, r)
                                )
                                drawRoundRect(
                                    color = accentColor.copy(alpha = 0.75f),
                                    topLeft = Offset(leftX + 0.5.dp.toPx(), 0.5.dp.toPx()),
                                    size = Size((segW - 1.dp.toPx()).coerceAtLeast(1f), (size.height - 1.dp.toPx()).coerceAtLeast(1f)),
                                    cornerRadius = CornerRadius(r, r),
                                    style = Stroke(1.dp.toPx())
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    if (appMode != AppMode.SIMPLE) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onModeChange(AppMode.SIMPLE)
                                    }
                                }
                                .testTag("mode_simple_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.mode_simple),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (appMode == AppMode.SIMPLE) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (appMode == AppMode.SIMPLE) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    if (appMode != AppMode.PRO) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onModeChange(AppMode.PRO)
                                    }
                                }
                                .testTag("mode_pro_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.mode_pro),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (appMode == AppMode.PRO) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (appMode == AppMode.PRO) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val themeIcon = when (themeMode) {
                        ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        ThemeMode.LIGHT -> Icons.Outlined.LightMode
                        ThemeMode.DARK -> Icons.Outlined.DarkMode
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ext.subtleSurface.copy(alpha = 0.85f))
                            .border(
                                width = 1.dp,
                                color = if (themeMode == ThemeMode.SYSTEM) accentColor.copy(alpha = 0.6f) else ext.border.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                            .tactileClickable(onClick = onCycleThemeMode)
                            .testTag("top_theme_cycle_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = stringResource(R.string.theme_switch_cd),
                            tint = if (themeMode == ThemeMode.SYSTEM) accentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(ext.subtleSurface.copy(alpha = 0.85f))
                            .border(1.dp, ext.border.copy(alpha = 0.85f), CircleShape)
                            .tactileClickable(onClick = onOpenMore)
                            .testTag("more_menu_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "更多设置",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                ext.border.copy(alpha = 0.65f),
                                accentColor.copy(alpha = 0.35f),
                                ext.border.copy(alpha = 0.65f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

/**
 * Floating Haze Frosted-Glass Bottom Navigation Dock with 120Hz spring sliding indicator pill
 * and true full-screen gesture bar inset handling.
 */
@Composable
fun SonifyBottomNavBar(
    selectedTab: BottomTab,
    appMode: AppMode,
    accentColor: Color,
    hazeState: HazeState,
    onSelectTab: (BottomTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalSonifyColors.current
    val haptic = LocalHapticFeedback.current
    val dockShape = RoundedCornerShape(26.dp)
    val glassBg = if (ext.isDark) Color(0xB80F172B) else Color(0xCCF7FAFF)
    val hazeStyle = HazeStyle(
        backgroundColor = if (ext.isDark) Color(0xFF0C1222) else Color(0xFFEFF5FF),
        tints = listOf(HazeTint(glassBg)),
        blurRadius = 26.dp,
        noiseFactor = 0.04f
    )

    val tabs = listOf(
        Triple(
            BottomTab.FUNCTION_MAP,
            stringResource(R.string.tab_function_map),
            Icons.AutoMirrored.Filled.ShowChart to Icons.AutoMirrored.Outlined.ShowChart
        ),
        Triple(
            BottomTab.ENSEMBLE,
            stringResource(if (appMode == AppMode.SIMPLE) R.string.tab_ensemble_simple else R.string.tab_ensemble_pro),
            Icons.Filled.Layers to Icons.Outlined.Layers
        ),
        Triple(
            BottomTab.AI_ARRANGE,
            stringResource(R.string.tab_ai_arrange),
            Icons.Filled.AutoAwesome to Icons.Outlined.AutoAwesome
        )
    )
    val selectedIdx = tabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
    val animatedIdx by animateFloatAsState(
        targetValue = selectedIdx.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "dockIndicatorSlide"
    )
    val smoothAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = spring(stiffness = 380f),
        label = "dockAccent"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clip(dockShape)
                .hazeEffect(state = hazeState, style = hazeStyle)
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(
                            ext.rimHighlight,
                            ext.border.copy(alpha = 0.85f)
                        )
                    ),
                    shape = dockShape
                )
                .padding(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .drawBehind {
                        val segW = size.width / tabs.size
                        val leftX = animatedIdx * segW
                        val corner = 20.dp.toPx()
                        drawRoundRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    smoothAccent.copy(alpha = if (ext.isDark) 0.28f else 0.22f),
                                    ext.signalCobalt.copy(alpha = if (ext.isDark) 0.22f else 0.16f)
                                ),
                                start = Offset(leftX, 0f),
                                end = Offset(leftX + segW, size.height)
                            ),
                            topLeft = Offset(leftX, 0f),
                            size = Size(segW, size.height),
                            cornerRadius = CornerRadius(corner, corner)
                        )
                        drawRoundRect(
                            color = smoothAccent.copy(alpha = 0.72f),
                            topLeft = Offset(leftX + 0.5.dp.toPx(), 0.5.dp.toPx()),
                            size = Size((segW - 1.dp.toPx()).coerceAtLeast(1f), (size.height - 1.dp.toPx()).coerceAtLeast(1f)),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(1.dp.toPx())
                        )
                    },
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { idx, (tab, label, iconPair) ->
                    val isSelected = idx == selectedIdx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            }
                            .testTag("bottom_tab_${tab.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isSelected) iconPair.first else iconPair.second,
                            contentDescription = label,
                            tint = if (isSelected) smoothAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
