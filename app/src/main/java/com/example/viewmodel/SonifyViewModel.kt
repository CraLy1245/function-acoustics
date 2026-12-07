package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiArrangementProposal
import com.example.ai.AiEndpointConfig
import com.example.ai.AiMixerRepository
import com.example.ai.AiProtocol
import com.example.ai.AiProviderPreset
import com.example.ai.AiProviderPresets
import com.example.ai.OpenAiMixerClient
import com.example.audio.AudioEngine
import com.example.audio.AudioExporter
import com.example.audio.ExportResult
import com.example.audio.PlaybackTelemetry
import com.example.data.ProjectSerialization
import com.example.model.AppMode
import com.example.model.BottomTab
import com.example.model.CanvasInteractionMode
import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.ExportFormat
import com.example.model.FunctionBlocks
import com.example.model.MasterBusConfig
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.ScopeViewMode
import com.example.model.SonifyPresets
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.SpacePreset
import com.example.model.TimbreType
import com.example.model.ToneStyle
import com.example.model.TrackPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

data class SonifyUiState(
    val project: SonifyProject = SonifyPresets.all.first(),
    val appMode: AppMode = AppMode.SIMPLE,
    val selectedTab: BottomTab = BottomTab.FUNCTION_MAP,
    val interactionMode: CanvasInteractionMode = CanvasInteractionMode.CROP,
    val scopeViewMode: ScopeViewMode = ScopeViewMode.WAVEFORM,
    val darkTheme: Boolean = false,
    val showPresetsDialog: Boolean = false,
    val showGlobalSettingsDialog: Boolean = false,
    val showExportDialog: Boolean = false,
    val showMoreMenuDialog: Boolean = false,
    val isExporting: Boolean = false,
    val exportProgress: Float = 0f,
    val lastExportResult: ExportResult? = null,
    val canUndoVariation: Boolean = false,
    val aiConfig: AiEndpointConfig = AiEndpointConfig(),
    val fetchedModels: List<String> = emptyList(),
    val isFetchingModels: Boolean = false,
    val modelFetchError: String? = null,
    val aiLoading: Boolean = false,
    val aiError: String? = null,
    val pendingAiProposal: AiArrangementProposal? = null,
    val previewingAiAfter: Boolean = true
)

class SonifyViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("sonify_studio_prefs", Context.MODE_PRIVATE)
    private val audioEngine = AudioEngine()
    private val aiRepository: AiMixerRepository = OpenAiMixerClient()

    private val variationUndoStack = ArrayDeque<SonifyProject>()

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<SonifyUiState> = _uiState.asStateFlow()

    val telemetry: StateFlow<PlaybackTelemetry> = audioEngine.telemetry

    init {
        audioEngine.updateProject(_uiState.value.project)
    }

    private fun loadInitialState(): SonifyUiState {
        val savedJson = prefs.getString("last_project_json", null)
        val restored = savedJson?.let { ProjectSerialization.fromJson(it).getOrNull() }
            ?: SonifyPresets.all.first()
        val dark = prefs.getBoolean("dark_theme", false)
        val savedPresetId = prefs.getString("ai_preset_id", null) ?: AiProviderPresets.all.first().id
        val preset = AiProviderPresets.findById(savedPresetId)
        val savedProtoName = prefs.getString("ai_protocol", null)
        val protocol = AiProtocol.entries.firstOrNull { it.name == savedProtoName } ?: preset.protocol
        val baseUrl = prefs.getString("ai_url_${preset.id}", null)?.takeIf { it.isNotBlank() }
            ?: prefs.getString("ai_base_url", null)?.takeIf { it.isNotBlank() }
            ?: preset.defaultBaseUrl
        val apiKey = prefs.getString("ai_key_${preset.id}", null).orEmpty()
        val modelId = prefs.getString("ai_model_${preset.id}", null)?.takeIf { it.isNotBlank() }
            ?: preset.defaultModel
        val aiConfig = AiEndpointConfig(
            presetId = preset.id,
            protocol = protocol,
            baseUrl = baseUrl,
            apiKey = apiKey,
            modelId = modelId
        )
        return SonifyUiState(
            project = restored,
            darkTheme = dark,
            aiConfig = aiConfig
        )
    }

    private fun persistAiConfig(config: AiEndpointConfig) {
        prefs.edit()
            .putString("ai_preset_id", config.presetId)
            .putString("ai_protocol", config.protocol.name)
            .putString("ai_base_url", config.baseUrl)
            .putString("ai_url_${config.presetId}", config.baseUrl)
            .putString("ai_key_${config.presetId}", config.apiKey)
            .putString("ai_model_${config.presetId}", config.modelId)
            .apply()
    }

    private fun commitProject(
        newProject: SonifyProject,
        persist: Boolean = true
    ) {
        _uiState.update { it.copy(project = newProject) }
        syncAudioProject()
        if (persist) {
            prefs.edit().putString("last_project_json", ProjectSerialization.toJson(newProject)).apply()
        }
    }

    private fun syncAudioProject() {
        val st = _uiState.value
        val activeForAudio = if (st.pendingAiProposal != null && st.previewingAiAfter) {
            st.pendingAiProposal.proposedProject
        } else {
            st.project
        }
        audioEngine.updateProject(activeForAudio)
    }

    // --- Navigation & Chrome ---

    fun setAppMode(mode: AppMode) {
        _uiState.update { it.copy(appMode = mode) }
    }

    fun selectTab(tab: BottomTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setInteractionMode(mode: CanvasInteractionMode) {
        _uiState.update { it.copy(interactionMode = mode) }
    }

    fun setScopeViewMode(mode: ScopeViewMode) {
        _uiState.update { it.copy(scopeViewMode = mode) }
    }

    fun toggleDarkTheme() {
        val next = !_uiState.value.darkTheme
        prefs.edit().putBoolean("dark_theme", next).apply()
        _uiState.update { it.copy(darkTheme = next) }
    }

    fun setShowPresetsDialog(show: Boolean) {
        _uiState.update { it.copy(showPresetsDialog = show) }
    }

    fun setShowGlobalSettingsDialog(show: Boolean) {
        _uiState.update { it.copy(showGlobalSettingsDialog = show) }
    }

    fun setShowExportDialog(show: Boolean) {
        _uiState.update { it.copy(showExportDialog = show, lastExportResult = if (!show) null else it.lastExportResult) }
    }

    fun setShowMoreMenuDialog(show: Boolean) {
        _uiState.update { it.copy(showMoreMenuDialog = show) }
    }

    // --- Transport & Timeline ---

    fun togglePlayback() {
        if (audioEngine.telemetry.value.isPlaying) {
            audioEngine.pausePlayback()
        } else {
            audioEngine.startPlayback()
        }
    }

    fun stopPlayback() {
        audioEngine.stopPlayback()
    }

    fun seekNormalized(progress: Float) {
        audioEngine.seekToNormalized(progress)
    }

    fun setBpm(bpm: Int) {
        val clamped = bpm.coerceIn(50, 200)
        commitProject(_uiState.value.project.copy(bpm = clamped))
    }

    fun toggleLoopSectionOnly() {
        val p = _uiState.value.project
        commitProject(p.copy(loopSectionOnly = !p.loopSectionOnly))
    }

    fun selectSection(index: Int) {
        val p = _uiState.value.project
        val safeIdx = index.coerceIn(0, p.sections.lastIndex)
        commitProject(p.copy(activeSectionIndex = safeIdx))
    }

    fun setDurationSec(sec: Float) {
        val clamped = sec.coerceIn(8f, 180f)
        val p = _uiState.value.project
        commitProject(
            p.copy(
                durationSec = clamped,
                sections = SonifyProject.defaultSections(clamped),
                activeSectionIndex = 0
            )
        )
    }

    // --- Preset & Track Editing ---

    fun loadPreset(preset: SonifyProject) {
        variationUndoStack.clear()
        _uiState.update {
            it.copy(
                canUndoVariation = false,
                pendingAiProposal = null,
                aiError = null
            )
        }
        commitProject(preset)
        audioEngine.seekToNormalized(0f)
    }

    fun resetToDefaultPreset() {
        loadPreset(SonifyPresets.all.first())
    }

    fun selectTrack(index: Int) {
        val p = _uiState.value.project
        val safe = index.coerceIn(0, p.tracks.lastIndex)
        commitProject(p.copy(activeTrackIndex = safe))
    }

    fun updateActiveTrack(updated: SonifyTrack) {
        val p = _uiState.value.project
        val idx = p.activeTrackIndex.coerceIn(0, p.tracks.lastIndex)
        val nextTracks = p.tracks.toMutableList()
        nextTracks[idx] = updated.copy(
            domainRange = updated.domainRange.clamped(),
            mathAnchor = updated.mathAnchor.clamped()
        )
        commitProject(p.copy(tracks = nextTracks))
    }

    fun updateActiveFormula(formula: String) {
        val active = _uiState.value.project.activeTrack
        updateActiveTrack(active.copy(formula = formula))
    }

    fun updateActiveDomainRange(window: DomainRangeWindow) {
        val active = _uiState.value.project.activeTrack
        updateActiveTrack(active.copy(domainRange = window.clamped()))
    }

    fun sculptActiveTrack(bucketIndex: Int, deltaY: Float) {
        val active = _uiState.value.project.activeTrack
        val list = active.sculptOffsets.toMutableList()
        if (bucketIndex in list.indices) {
            list[bucketIndex] = (list[bucketIndex] + deltaY).coerceIn(-1.5f, 1.5f)
            if (bucketIndex - 1 >= 0) {
                list[bucketIndex - 1] = (list[bucketIndex - 1] + deltaY * 0.45f).coerceIn(-1.5f, 1.5f)
            }
            if (bucketIndex + 1 < list.size) {
                list[bucketIndex + 1] = (list[bucketIndex + 1] + deltaY * 0.45f).coerceIn(-1.5f, 1.5f)
            }
            updateActiveTrack(active.copy(sculptOffsets = list))
        }
    }

    fun resetActiveSculpt() {
        val active = _uiState.value.project.activeTrack
        updateActiveTrack(active.copy(sculptOffsets = List(16) { 0f }))
    }

    fun auditionTimbre(timbre: TimbreType) {
        val active = _uiState.value.project.activeTrack
        audioEngine.triggerPreviewNote(active.copy(timbre = timbre), normY = 0.55f, normX = 0.5f, durationMs = 420)
    }

    fun auditionTouchCanvas(normX: Float, normY: Float) {
        val active = _uiState.value.project.activeTrack
        audioEngine.triggerPreviewNote(active, normY = normY, normX = normX, durationMs = 240)
    }

    fun toggleTrackMute(index: Int) {
        val p = _uiState.value.project
        if (index !in p.tracks.indices) return
        val next = p.tracks.toMutableList()
        next[index] = next[index].copy(muted = !next[index].muted)
        commitProject(p.copy(tracks = next))
    }

    fun toggleTrackSolo(index: Int) {
        val p = _uiState.value.project
        if (index !in p.tracks.indices) return
        val next = p.tracks.toMutableList()
        next[index] = next[index].copy(solo = !next[index].solo)
        commitProject(p.copy(tracks = next))
    }

    fun addTrack() {
        val p = _uiState.value.project
        if (p.tracks.size >= 6) return
        val idx = p.tracks.size
        val templateBlock = FunctionBlocks.basicBlocks[idx % FunctionBlocks.basicBlocks.size]
        val newTrack = SonifyTrack(
            id = "track_${System.currentTimeMillis() % 100000}",
            name = "轨道 ${idx + 1}",
            formula = templateBlock.formula,
            colorArgb = TrackPalette.colorForIndex(idx),
            timbre = TimbreType.entries[(idx * 2) % TimbreType.entries.size],
            scale = p.globalScale,
            octaveShift = if (idx % 2 == 1) -1 else 0
        )
        val nextTracks = p.tracks + newTrack
        commitProject(p.copy(tracks = nextTracks, activeTrackIndex = nextTracks.lastIndex))
    }

    fun deleteTrack(index: Int) {
        val p = _uiState.value.project
        if (p.tracks.size <= 1 || index !in p.tracks.indices) return
        val nextTracks = p.tracks.toMutableList().apply { removeAt(index) }
        val nextActive = p.activeTrackIndex.coerceIn(0, nextTracks.lastIndex)
        commitProject(p.copy(tracks = nextTracks, activeTrackIndex = nextActive))
    }

    // --- Global Settings & Performance Deck ---

    fun setGlobalScale(scale: MusicalScale) {
        val p = _uiState.value.project
        // Sync all melodic/ensemble tracks to prevent dissonance
        val syncedTracks = p.tracks.map { it.copy(scale = scale) }
        commitProject(p.copy(globalScale = scale, tracks = syncedTracks))
    }

    fun setSpacePreset(preset: SpacePreset) {
        val p = _uiState.value.project
        val mb = p.masterBus.copy(
            spacePreset = preset,
            reverbMix = preset.reverbMix,
            reverbDecay = preset.reverbDecay,
            delayMix = preset.delayMix,
            delayTimeMs = preset.delayTimeMs
        )
        commitProject(p.copy(masterBus = mb))
    }

    fun setToneStyle(style: ToneStyle) {
        val p = _uiState.value.project
        val mb = p.masterBus.copy(
            toneStyle = style,
            eqLowDb = style.eqLowDb,
            eqMidDb = style.eqMidDb,
            eqHighDb = style.eqHighDb
        )
        commitProject(p.copy(masterBus = mb))
    }

    fun updateMasterBus(masterBus: MasterBusConfig) {
        commitProject(_uiState.value.project.copy(masterBus = masterBus))
    }

    fun setXyPad(x: Float, y: Float) {
        val p = _uiState.value.project
        commitProject(
            p.copy(masterBus = p.masterBus.copy(xyX = x.coerceIn(0f, 1f), xyY = y.coerceIn(0f, 1f))),
            persist = false
        )
    }

    fun applyRandomVariation() {
        val p = _uiState.value.project
        variationUndoStack.addLast(p)
        if (variationUndoStack.size > 12) variationUndoStack.removeFirst()

        val rng = Random(System.currentTimeMillis())
        val formulas = listOf(
            "0.7 * sin(${rng.nextInt(2, 6)} * pi * x) + 0.25 * cos(${rng.nextInt(3, 9)} * pi * x)",
            "exp(-${String.format(java.util.Locale.US, "%.1f", rng.nextDouble(1.2, 3.0))} * x) * sin(${rng.nextInt(4, 9)} * pi * x)",
            "floor(sin(${rng.nextInt(2, 5)} * pi * x) * ${rng.nextInt(3, 6)}) / ${rng.nextInt(3, 6)}",
            "1 - 2 * (2 * x - 1)^2 + 0.2 * sin(${rng.nextInt(4, 8)} * pi * x)",
            "0.6 * tri(${rng.nextInt(2, 5)} * x) + 0.3 * sin(${rng.nextInt(2, 6)} * pi * x)"
        )
        val mutatedTracks = p.tracks.mapIndexed { idx, track ->
            if (idx == p.activeTrackIndex) {
                track.copy(
                    formula = formulas[rng.nextInt(formulas.size)],
                    domainRange = track.domainRange.copy(
                        scanMode = DomainScanMode.entries[rng.nextInt(DomainScanMode.entries.size)]
                    ),
                    mathAnchor = MathAnchorConfig(
                        yToPitch = 1.0f,
                        yToVolume = if (rng.nextBoolean()) 0.45f else 0f,
                        yToBrightness = if (rng.nextBoolean()) 0.55f else 0f,
                        yToReverb = if (rng.nextBoolean()) 0.4f else 0f,
                        slopeToBrightness = if (rng.nextBoolean()) 0.5f else 0f,
                        xToPan = if (rng.nextBoolean()) 0.55f else 0f
                    )
                )
            } else {
                track
            }
        }
        _uiState.update { it.copy(canUndoVariation = variationUndoStack.isNotEmpty()) }
        commitProject(p.copy(tracks = mutatedTracks))
    }

    fun undoRandomVariation() {
        val prev = variationUndoStack.removeLastOrNull() ?: return
        _uiState.update { it.copy(canUndoVariation = variationUndoStack.isNotEmpty()) }
        commitProject(prev)
    }

    // --- AI Arrangement & Provider Config ---

    fun selectAiProviderPreset(preset: AiProviderPreset) {
        val savedKey = prefs.getString("ai_key_${preset.id}", null).orEmpty()
        val savedModel = prefs.getString("ai_model_${preset.id}", null)?.takeIf { it.isNotBlank() }
            ?: preset.defaultModel
        val savedUrl = prefs.getString("ai_url_${preset.id}", null)?.takeIf { it.isNotBlank() }
            ?: preset.defaultBaseUrl
        val nextConfig = AiEndpointConfig(
            presetId = preset.id,
            protocol = preset.protocol,
            baseUrl = savedUrl,
            apiKey = savedKey,
            modelId = savedModel
        )
        persistAiConfig(nextConfig)
        _uiState.update {
            it.copy(
                aiConfig = nextConfig,
                fetchedModels = emptyList(),
                modelFetchError = null,
                aiError = null
            )
        }
    }

    fun updateAiConfig(transform: (AiEndpointConfig) -> AiEndpointConfig) {
        val next = transform(_uiState.value.aiConfig)
        persistAiConfig(next)
        _uiState.update {
            it.copy(
                aiConfig = next,
                modelFetchError = null,
                aiError = null
            )
        }
    }

    fun fetchAiModels() {
        if (_uiState.value.isFetchingModels) return
        val currentConfig = _uiState.value.aiConfig
        viewModelScope.launch {
            _uiState.update { it.copy(isFetchingModels = true, modelFetchError = null) }
            val result = aiRepository.fetchModels(currentConfig)
            result.fold(
                onSuccess = { models ->
                    val currentModel = _uiState.value.aiConfig.modelId
                    val nextConfig = if (currentModel.isBlank() && models.isNotEmpty()) {
                        _uiState.value.aiConfig.copy(modelId = models.first()).also { persistAiConfig(it) }
                    } else {
                        _uiState.value.aiConfig
                    }
                    _uiState.update {
                        it.copy(
                            aiConfig = nextConfig,
                            fetchedModels = models,
                            isFetchingModels = false,
                            modelFetchError = null
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isFetchingModels = false,
                            modelFetchError = err.localizedMessage ?: "拉取在线模型列表失败"
                        )
                    }
                }
            )
        }
    }

    fun submitAiPrompt(instruction: String) {
        val config = _uiState.value.aiConfig
        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true, aiError = null) }
            val result = aiRepository.generateProposal(_uiState.value.project, instruction, config)
            result.fold(
                onSuccess = { proposal ->
                    _uiState.update {
                        it.copy(
                            aiLoading = false,
                            pendingAiProposal = proposal,
                            previewingAiAfter = true
                        )
                    }
                    syncAudioProject()
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            aiLoading = false,
                            aiError = err.localizedMessage ?: "编曲方案生成失败"
                        )
                    }
                }
            )
        }
    }

    fun setAiPreviewAfter(after: Boolean) {
        _uiState.update { it.copy(previewingAiAfter = after) }
        syncAudioProject()
    }

    fun applyAiProposal() {
        val proposal = _uiState.value.pendingAiProposal ?: return
        variationUndoStack.addLast(_uiState.value.project)
        _uiState.update {
            it.copy(
                pendingAiProposal = null,
                previewingAiAfter = true,
                canUndoVariation = true
            )
        }
        commitProject(proposal.proposedProject)
    }

    fun discardAiProposal() {
        _uiState.update { it.copy(pendingAiProposal = null, previewingAiAfter = true) }
        syncAudioProject()
    }

    // --- Audio Export ---

    fun exportAudio(format: ExportFormat) {
        if (_uiState.value.isExporting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, exportProgress = 0f, lastExportResult = null) }
            val result = AudioExporter.exportProject(
                context = getApplication(),
                audioEngine = audioEngine,
                project = _uiState.value.project,
                format = format,
                onProgress = { progress ->
                    _uiState.update { it.copy(exportProgress = progress) }
                }
            )
            _uiState.update {
                it.copy(
                    isExporting = false,
                    exportProgress = 1f,
                    lastExportResult = result
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
