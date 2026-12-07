package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppMode
import com.example.model.BottomTab
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.ui.components.AiMixerPanel
import com.example.ui.components.CanvasStage
import com.example.ui.components.ExportAudioDialog
import com.example.ui.components.GlobalSettingsDialog
import com.example.ui.components.MathFormulaWorkbench
import com.example.ui.components.MoreMenuDialog
import com.example.ui.components.PerformanceDeck
import com.example.ui.components.PlaybackControlBar
import com.example.ui.components.PresetLibraryDialog
import com.example.ui.components.SectionEditorDialog
import com.example.ui.components.SonifyBottomNavBar
import com.example.ui.components.SonifyTopBar
import com.example.ui.components.StudioAuroraBackdrop
import com.example.ui.components.TimelineStrip
import com.example.ui.components.TrackInspector
import com.example.ui.components.tactileClickable
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalSonifyColors
import com.example.viewmodel.SonifyViewModel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

@Composable
fun SonifyScreen(
    viewModel: SonifyViewModel,
    modifier: Modifier = Modifier
) {
    // Only uiState is observed at screen level; high-frequency playback telemetry
    // is observed directly inside leaf Canvas/Timeline composables for 120Hz zero-jank rendering!
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetryFlow = viewModel.telemetry

    val displayProject = if (uiState.pendingAiProposal != null && uiState.previewingAiAfter) {
        uiState.pendingAiProposal!!.proposedProject
    } else {
        uiState.project
    }
    val activeTrack = displayProject.activeTrack
    val accentColor = Color(activeTrack.colorArgb)
    val hazeState = remember { HazeState() }

    val density = LocalDensity.current
    val statusTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
    val navBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val contentTopPad = statusTopDp + 68.dp
    val contentBottomPad = navBottomDp + 94.dp

    BackHandler(enabled = uiState.selectedTab != BottomTab.FUNCTION_MAP) {
        viewModel.selectTab(BottomTab.FUNCTION_MAP)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed Haze source layer: ambient aurora backdrop + scrollable workbench
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        ) {
            StudioAuroraBackdrop(accentColor = accentColor)

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout)
            ) {
                val isExpanded = maxWidth >= 820.dp

                if (isExpanded) {
                    // Adaptive Two-Pane Layout for Tablets / Foldables
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(modifier = Modifier.height(contentTopPad))
                            TrackQuickSelectorRow(
                                sectionName = displayProject.activeSection.name,
                                tracks = displayProject.tracks,
                                activeIndex = displayProject.activeTrackIndex,
                                accentColor = accentColor,
                                onSelect = viewModel::selectTrack,
                                onAddTrack = viewModel::addTrack,
                                onOpenSectionEditor = { viewModel.setShowSectionEditorDialog(true) }
                            )
                            CanvasStage(
                                tracks = displayProject.tracks,
                                activeTrackIndex = displayProject.activeTrackIndex,
                                telemetryFlow = telemetryFlow,
                                interactionMode = uiState.interactionMode,
                                scopeViewMode = uiState.scopeViewMode,
                                onInteractionModeChange = viewModel::setInteractionMode,
                                onScopeViewModeChange = viewModel::setScopeViewMode,
                                onDomainRangeChange = viewModel::updateActiveDomainRange,
                                onSculptPoint = viewModel::sculptActiveTrack,
                                onResetSculpt = viewModel::resetActiveSculpt,
                                onTouchAudition = viewModel::auditionTouchCanvas
                            )
                            TimelineStrip(
                                appMode = uiState.appMode,
                                telemetryFlow = telemetryFlow,
                                durationSec = displayProject.durationSec,
                                sections = displayProject.sections,
                                fallbackTrackCount = displayProject.tracks.size,
                                activeSectionIndex = displayProject.activeSectionIndex,
                                accentColor = accentColor,
                                onSeekNormalized = viewModel::seekNormalized,
                                onSelectSection = viewModel::selectSection,
                                onDurationChange = viewModel::setDurationSec,
                                onOpenSectionEditor = { viewModel.setShowSectionEditorDialog(true) }
                            )
                            PlaybackControlBar(
                                appMode = uiState.appMode,
                                telemetryFlow = telemetryFlow,
                                bpm = displayProject.bpm,
                                loopSectionOnly = displayProject.loopSectionOnly,
                                accentColor = accentColor,
                                onTogglePlay = viewModel::togglePlayback,
                                onStop = viewModel::stopPlayback,
                                onBpmChange = viewModel::setBpm,
                                onToggleLoopSection = viewModel::toggleLoopSectionOnly,
                                onOpenExport = { viewModel.setShowExportDialog(true) }
                            )
                            Spacer(modifier = Modifier.height(contentBottomPad))
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(modifier = Modifier.height(contentTopPad))
                            AnimatedTabContent(
                                selectedTab = uiState.selectedTab,
                                uiState = uiState,
                                displayProject = displayProject,
                                accentColor = accentColor,
                                viewModel = viewModel
                            )
                            Spacer(modifier = Modifier.height(contentBottomPad))
                        }
                    }
                } else {
                    // Full-Screen Handheld Mobile Layout passing fluidly behind floating glass chrome
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 600.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Spacer(modifier = Modifier.height(contentTopPad))

                            if (uiState.selectedTab == BottomTab.FUNCTION_MAP) {
                                TrackQuickSelectorRow(
                                    sectionName = displayProject.activeSection.name,
                                    tracks = displayProject.tracks,
                                    activeIndex = displayProject.activeTrackIndex,
                                    accentColor = accentColor,
                                    onSelect = viewModel::selectTrack,
                                    onAddTrack = viewModel::addTrack,
                                    onOpenSectionEditor = { viewModel.setShowSectionEditorDialog(true) }
                                )
                                CanvasStage(
                                    tracks = displayProject.tracks,
                                    activeTrackIndex = displayProject.activeTrackIndex,
                                    telemetryFlow = telemetryFlow,
                                    interactionMode = uiState.interactionMode,
                                    scopeViewMode = uiState.scopeViewMode,
                                    onInteractionModeChange = viewModel::setInteractionMode,
                                    onScopeViewModeChange = viewModel::setScopeViewMode,
                                    onDomainRangeChange = viewModel::updateActiveDomainRange,
                                    onSculptPoint = viewModel::sculptActiveTrack,
                                    onResetSculpt = viewModel::resetActiveSculpt,
                                    onTouchAudition = viewModel::auditionTouchCanvas
                                )
                                TimelineStrip(
                                    appMode = uiState.appMode,
                                    telemetryFlow = telemetryFlow,
                                    durationSec = displayProject.durationSec,
                                    sections = displayProject.sections,
                                    fallbackTrackCount = displayProject.tracks.size,
                                    activeSectionIndex = displayProject.activeSectionIndex,
                                    accentColor = accentColor,
                                    onSeekNormalized = viewModel::seekNormalized,
                                    onSelectSection = viewModel::selectSection,
                                    onDurationChange = viewModel::setDurationSec,
                                    onOpenSectionEditor = { viewModel.setShowSectionEditorDialog(true) }
                                )
                            }

                            PlaybackControlBar(
                                appMode = uiState.appMode,
                                telemetryFlow = telemetryFlow,
                                bpm = displayProject.bpm,
                                loopSectionOnly = displayProject.loopSectionOnly,
                                accentColor = accentColor,
                                onTogglePlay = viewModel::togglePlayback,
                                onStop = viewModel::stopPlayback,
                                onBpmChange = viewModel::setBpm,
                                onToggleLoopSection = viewModel::toggleLoopSectionOnly,
                                onOpenExport = { viewModel.setShowExportDialog(true) }
                            )

                            AnimatedTabContent(
                                selectedTab = uiState.selectedTab,
                                uiState = uiState,
                                displayProject = displayProject,
                                accentColor = accentColor,
                                viewModel = viewModel
                            )

                            Spacer(modifier = Modifier.height(contentBottomPad))
                        }
                    }
                }
            }
        }

        // Floating Haze Frosted-Glass Top Bar
        SonifyTopBar(
            presetName = displayProject.name,
            appMode = uiState.appMode,
            themeMode = uiState.themeMode,
            accentColor = accentColor,
            hazeState = hazeState,
            onOpenPresets = { viewModel.setShowPresetsDialog(true) },
            onModeChange = viewModel::setAppMode,
            onCycleThemeMode = viewModel::cycleThemeMode,
            onOpenMore = { viewModel.setShowMoreMenuDialog(true) },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Floating Haze Frosted-Glass Pill Navigation Dock
        SonifyBottomNavBar(
            selectedTab = uiState.selectedTab,
            appMode = uiState.appMode,
            accentColor = accentColor,
            hazeState = hazeState,
            onSelectTab = viewModel::selectTab,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    // Modal Sheets & Dialogs
    if (uiState.showPresetsDialog) {
        PresetLibraryDialog(
            currentName = uiState.project.name,
            accentColor = accentColor,
            onSelectPreset = viewModel::loadPreset,
            onDismiss = { viewModel.setShowPresetsDialog(false) }
        )
    }

    if (uiState.showGlobalSettingsDialog) {
        GlobalSettingsDialog(
            appMode = uiState.appMode,
            globalScale = uiState.project.globalScale,
            masterBus = uiState.project.masterBus,
            accentColor = accentColor,
            onSelectGlobalScale = viewModel::setGlobalScale,
            onSelectSpacePreset = viewModel::setSpacePreset,
            onSelectToneStyle = viewModel::setToneStyle,
            onUpdateMasterBus = viewModel::updateMasterBus,
            onDismiss = { viewModel.setShowGlobalSettingsDialog(false) }
        )
    }

    if (uiState.showExportDialog) {
        ExportAudioDialog(
            appMode = uiState.appMode,
            isExporting = uiState.isExporting,
            exportProgress = uiState.exportProgress,
            lastResult = uiState.lastExportResult,
            accentColor = accentColor,
            onExport = viewModel::exportAudio,
            onDismiss = { viewModel.setShowExportDialog(false) }
        )
    }

    if (uiState.showMoreMenuDialog) {
        MoreMenuDialog(
            themeMode = uiState.themeMode,
            accentColor = accentColor,
            onSelectThemeMode = viewModel::setThemeMode,
            onOpenGlobalSettings = { viewModel.setShowGlobalSettingsDialog(true) },
            onResetToDefaultPreset = viewModel::resetToDefaultPreset,
            onDismiss = { viewModel.setShowMoreMenuDialog(false) }
        )
    }

    if (uiState.showSectionEditorDialog) {
        SectionEditorDialog(
            durationSec = uiState.project.durationSec,
            sections = uiState.project.sections,
            fallbackTrackCount = uiState.project.tracks.size,
            activeSectionIndex = uiState.project.activeSectionIndex,
            accentColor = accentColor,
            onDurationChange = viewModel::setDurationSec,
            onSelectSection = viewModel::selectSection,
            onAddSection = viewModel::addCustomSection,
            onDuplicateSection = viewModel::duplicateSection,
            onUpdateSection = viewModel::updateCustomSection,
            onDeleteSection = viewModel::deleteCustomSection,
            onDistributeEvenly = viewModel::distributeSectionsEvenly,
            onSnapContiguous = viewModel::snapSectionsContiguous,
            onDismiss = { viewModel.setShowSectionEditorDialog(false) }
        )
    }
}

@Composable
private fun AnimatedTabContent(
    selectedTab: BottomTab,
    uiState: com.example.viewmodel.SonifyUiState,
    displayProject: com.example.model.SonifyProject,
    accentColor: Color,
    viewModel: SonifyViewModel
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            (fadeIn(animationSpec = tween(220)) + slideInVertically(animationSpec = tween(220)) { it / 16 })
                .togetherWith(fadeOut(animationSpec = tween(160)))
        },
        label = "tabWorkbenchTransition"
    ) { tab ->
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val activeTrack = displayProject.activeTrack
            when (tab) {
                BottomTab.FUNCTION_MAP -> {
                    MathFormulaWorkbench(
                        formula = activeTrack.formula,
                        appMode = uiState.appMode,
                        accentColor = accentColor,
                        onFormulaChange = viewModel::updateActiveFormula
                    )
                    TrackInspector(
                        track = activeTrack,
                        appMode = uiState.appMode,
                        onUpdateTrack = viewModel::updateActiveTrack,
                        onAuditionTimbre = viewModel::auditionTimbre,
                        onSwitchToPro = { viewModel.setAppMode(AppMode.PRO) }
                    )
                }
                BottomTab.ENSEMBLE -> {
                    PerformanceDeck(
                        sectionName = displayProject.activeSection.name,
                        tracks = displayProject.tracks,
                        activeTrackIndex = displayProject.activeTrackIndex,
                        appMode = uiState.appMode,
                        globalScale = displayProject.globalScale,
                        masterBus = displayProject.masterBus,
                        canUndoVariation = uiState.canUndoVariation,
                        accentColor = accentColor,
                        onSelectTrack = viewModel::selectTrack,
                        onToggleMute = viewModel::toggleTrackMute,
                        onToggleSolo = viewModel::toggleTrackSolo,
                        onAddTrack = viewModel::addTrack,
                        onDeleteTrack = viewModel::deleteTrack,
                        onXyChange = viewModel::setXyPad,
                        onRandomVariation = viewModel::applyRandomVariation,
                        onUndoVariation = viewModel::undoRandomVariation,
                        onOpenGlobalSettings = { viewModel.setShowGlobalSettingsDialog(true) }
                    )
                }
                BottomTab.AI_ARRANGE -> {
                    AiMixerPanel(
                        aiConfig = uiState.aiConfig,
                        fetchedModels = uiState.fetchedModels,
                        isFetchingModels = uiState.isFetchingModels,
                        modelFetchError = uiState.modelFetchError,
                        isLoading = uiState.aiLoading,
                        errorMessage = uiState.aiError,
                        pendingProposal = uiState.pendingAiProposal,
                        previewingAfter = uiState.previewingAiAfter,
                        accentColor = accentColor,
                        onSelectPreset = viewModel::selectAiProviderPreset,
                        onUpdateConfig = viewModel::updateAiConfig,
                        onFetchModels = viewModel::fetchAiModels,
                        onSubmitPrompt = viewModel::submitAiPrompt,
                        onSwitchPreviewBefore = { viewModel.setAiPreviewAfter(false) },
                        onSwitchPreviewAfter = { viewModel.setAiPreviewAfter(true) },
                        onApplyProposal = viewModel::applyAiProposal,
                        onDiscardProposal = viewModel::discardAiProposal
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackQuickSelectorRow(
    sectionName: String,
    tracks: List<com.example.model.SonifyTrack>,
    activeIndex: Int,
    accentColor: Color,
    onSelect: (Int) -> Unit,
    onAddTrack: () -> Unit,
    onOpenSectionEditor: () -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Active time segment indicator pill (tap to customize segments)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(ext.subtleSurface.copy(alpha = 0.9f))
                .border(1.dp, ext.border, RoundedCornerShape(14.dp))
                .tactileClickable(onClick = onOpenSectionEditor)
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("quick_section_badge"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = sectionName,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${tracks.size}/$MAX_TRACKS_PER_SECTION",
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor
            )
        }

        tracks.forEachIndexed { idx, track ->
            val isSel = idx == activeIndex
            val color = Color(track.colorArgb)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSel) color.copy(alpha = 0.22f) else ext.glassSurface)
                    .border(
                        width = if (isSel) 1.3.dp else 1.dp,
                        color = if (isSel) color else ext.border.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .tactileClickable { onSelect(idx) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("quick_track_tab_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (track.muted) color.copy(alpha = 0.3f) else color)
                )
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (track.muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (tracks.size < MAX_TRACKS_PER_SECTION) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.14f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .tactileClickable(onClick = onAddTrack)
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("quick_add_track_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = "新增函数",
                    tint = accentColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "新增函数",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
