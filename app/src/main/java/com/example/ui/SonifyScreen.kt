package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppMode
import com.example.model.BottomTab
import com.example.ui.components.AiMixerPanel
import com.example.ui.components.CanvasStage
import com.example.ui.components.ExportAudioDialog
import com.example.ui.components.GlobalSettingsDialog
import com.example.ui.components.MathFormulaWorkbench
import com.example.ui.components.MoreMenuDialog
import com.example.ui.components.PerformanceDeck
import com.example.ui.components.PlaybackControlBar
import com.example.ui.components.PresetLibraryDialog
import com.example.ui.components.SonifyBottomNavBar
import com.example.ui.components.SonifyTopBar
import com.example.ui.components.TimelineStrip
import com.example.ui.components.TrackInspector
import com.example.ui.theme.LocalSonifyColors
import com.example.viewmodel.SonifyViewModel

@Composable
fun SonifyScreen(
    viewModel: SonifyViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()

    // Display proposed project live on canvas when previewing "修改后" in AI tab
    val displayProject = if (uiState.pendingAiProposal != null && uiState.previewingAiAfter) {
        uiState.pendingAiProposal!!.proposedProject
    } else {
        uiState.project
    }
    val activeTrack = displayProject.activeTrack
    val accentColor = Color(activeTrack.colorArgb)

    // Back gesture from secondary tabs returns to FUNCTION_MAP
    BackHandler(enabled = uiState.selectedTab != BottomTab.FUNCTION_MAP) {
        viewModel.selectTab(BottomTab.FUNCTION_MAP)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SonifyTopBar(
                presetName = displayProject.name,
                appMode = uiState.appMode,
                accentColor = accentColor,
                onOpenPresets = { viewModel.setShowPresetsDialog(true) },
                onModeChange = viewModel::setAppMode,
                onOpenMore = { viewModel.setShowMoreMenuDialog(true) }
            )
        },
        bottomBar = {
            SonifyBottomNavBar(
                selectedTab = uiState.selectedTab,
                appMode = uiState.appMode,
                accentColor = accentColor,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isExpanded = maxWidth >= 820.dp

            if (isExpanded) {
                // Adaptive Two-Pane Layout for Tablets / Foldables
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Left Pane: Always-visible Oscilloscope + Timeline + Transport
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TrackQuickSelectorRow(
                            tracks = displayProject.tracks,
                            activeIndex = displayProject.activeTrackIndex,
                            onSelect = viewModel::selectTrack
                        )
                        CanvasStage(
                            tracks = displayProject.tracks,
                            activeTrackIndex = displayProject.activeTrackIndex,
                            telemetry = telemetry,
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
                            progress = telemetry.progress,
                            currentTimeSec = telemetry.currentTimeSec,
                            durationSec = displayProject.durationSec,
                            sections = displayProject.sections,
                            activeSectionIndex = displayProject.activeSectionIndex,
                            accentColor = accentColor,
                            onSeekNormalized = viewModel::seekNormalized,
                            onSelectSection = viewModel::selectSection,
                            onDurationChange = viewModel::setDurationSec
                        )
                        PlaybackControlBar(
                            appMode = uiState.appMode,
                            isPlaying = telemetry.isPlaying,
                            bpm = displayProject.bpm,
                            loopSectionOnly = displayProject.loopSectionOnly,
                            accentColor = accentColor,
                            onTogglePlay = viewModel::togglePlayback,
                            onStop = viewModel::stopPlayback,
                            onBpmChange = viewModel::setBpm,
                            onToggleLoopSection = viewModel::toggleLoopSectionOnly,
                            onOpenExport = { viewModel.setShowExportDialog(true) }
                        )
                    }

                    // Right Pane: Active Tab Workbench
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TabWorkbenchContent(
                            uiState = uiState,
                            displayProject = displayProject,
                            accentColor = accentColor,
                            viewModel = viewModel
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            } else {
                // Compact Handheld Mobile-First Vertical Layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (displayProject.tracks.size > 1 && uiState.selectedTab == BottomTab.FUNCTION_MAP) {
                            TrackQuickSelectorRow(
                                tracks = displayProject.tracks,
                                activeIndex = displayProject.activeTrackIndex,
                                onSelect = viewModel::selectTrack
                            )
                        }

                        // Always keep the interactive OLED Canvas & Transport directly reachable on Function Map
                        if (uiState.selectedTab == BottomTab.FUNCTION_MAP) {
                            CanvasStage(
                                tracks = displayProject.tracks,
                                activeTrackIndex = displayProject.activeTrackIndex,
                                telemetry = telemetry,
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
                                progress = telemetry.progress,
                                currentTimeSec = telemetry.currentTimeSec,
                                durationSec = displayProject.durationSec,
                                sections = displayProject.sections,
                                activeSectionIndex = displayProject.activeSectionIndex,
                                accentColor = accentColor,
                                onSeekNormalized = viewModel::seekNormalized,
                                onSelectSection = viewModel::selectSection,
                                onDurationChange = viewModel::setDurationSec
                            )
                        }

                        // Transport Strip stays accessible on every tab
                        PlaybackControlBar(
                            appMode = uiState.appMode,
                            isPlaying = telemetry.isPlaying,
                            bpm = displayProject.bpm,
                            loopSectionOnly = displayProject.loopSectionOnly,
                            accentColor = accentColor,
                            onTogglePlay = viewModel::togglePlayback,
                            onStop = viewModel::stopPlayback,
                            onBpmChange = viewModel::setBpm,
                            onToggleLoopSection = viewModel::toggleLoopSectionOnly,
                            onOpenExport = { viewModel.setShowExportDialog(true) }
                        )

                        TabWorkbenchContent(
                            uiState = uiState,
                            displayProject = displayProject,
                            accentColor = accentColor,
                            viewModel = viewModel
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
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
            darkTheme = uiState.darkTheme,
            accentColor = accentColor,
            onToggleTheme = viewModel::toggleDarkTheme,
            onOpenGlobalSettings = { viewModel.setShowGlobalSettingsDialog(true) },
            onResetToDefaultPreset = viewModel::resetToDefaultPreset,
            onDismiss = { viewModel.setShowMoreMenuDialog(false) }
        )
    }
}

@Composable
private fun TabWorkbenchContent(
    uiState: com.example.viewmodel.SonifyUiState,
    displayProject: com.example.model.SonifyProject,
    accentColor: Color,
    viewModel: SonifyViewModel
) {
    val activeTrack = displayProject.activeTrack
    when (uiState.selectedTab) {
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

@Composable
private fun TrackQuickSelectorRow(
    tracks: List<com.example.model.SonifyTrack>,
    activeIndex: Int,
    onSelect: (Int) -> Unit
) {
    val ext = LocalSonifyColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tracks.forEachIndexed { idx, track ->
            val isSel = idx == activeIndex
            val color = Color(track.colorArgb)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isSel) color.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (isSel) color else ext.border, RoundedCornerShape(6.dp))
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 9.dp, vertical = 6.dp)
                    .testTag("quick_track_tab_$idx"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(color)
                )
                Text(
                    text = track.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
