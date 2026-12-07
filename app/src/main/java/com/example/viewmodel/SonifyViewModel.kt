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
import com.example.model.MAX_CUSTOM_SECTIONS
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.MasterBusConfig
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.ScopeViewMode
import com.example.model.SonifyPresets
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.SpacePreset
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TimelineSection
import com.example.model.ToneStyle
import com.example.model.TrackPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val showPresetsDialog: Boolean = false,
    val showGlobalSettingsDialog: Boolean = false,
    val showExportDialog: Boolean = false,
    val showMoreMenuDialog: Boolean = false,
    val showSectionEditorDialog: Boolean = false,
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
    private var persistProjectJob: Job? = null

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
        val savedThemeName = prefs.getString("theme_mode", null)
        val themeMode = ThemeMode.entries.firstOrNull { it.name == savedThemeName }
            ?: ThemeMode.SYSTEM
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
            themeMode = themeMode,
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
            persistProjectJob?.cancel()
            persistProjectJob = viewModelScope.launch(Dispatchers.IO) {
                delay(320L)
                prefs.edit()
                    .putString("last_project_json", ProjectSerialization.toJson(newProject))
                    .apply()
            }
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

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.SYSTEM -> ThemeMode.LIGHT
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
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

    fun setShowSectionEditorDialog(show: Boolean) {
        _uiState.update { it.copy(showSectionEditorDialog = show) }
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
        if (p.sections.isEmpty()) return
        val safeIdx = index.coerceIn(0, p.sections.lastIndex)
        val sectionTracks = p.tracksForSection(safeIdx)
        val nextTrackIdx = p.activeTrackIndex.coerceIn(0, (sectionTracks.size - 1).coerceAtLeast(0))
        commitProject(
            p.copy(
                activeSectionIndex = safeIdx,
                tracks = sectionTracks,
                activeTrackIndex = nextTrackIdx
            )
        )
    }

    fun setDurationSec(sec: Float) {
        val clamped = sec.coerceIn(4f, 180f)
        val p = _uiState.value.project
        val oldDur = p.durationSec.coerceAtLeast(1f)
        val scaledSections = if (p.sections.isNotEmpty()) {
            val scale = clamped / oldDur
            p.sections.map { s ->
                s.copy(
                    startSec = (s.startSec * scale).coerceIn(0f, clamped - 0.5f),
                    endSec = (s.endSec * scale).coerceIn(0.5f, clamped)
                ).clamped(clamped)
            }
        } else {
            SonifyProject.defaultSections(clamped)
        }
        val safeSecIdx = p.activeSectionIndex.coerceIn(0, scaledSections.lastIndex)
        commitProject(
            p.copy(
                durationSec = clamped,
                sections = scaledSections,
                activeSectionIndex = safeSecIdx
            )
        )
    }

    fun addCustomSection() {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        if (mat.sections.size >= MAX_CUSTOM_SECTIONS) return
        val maxEnd = mat.sections.maxOfOrNull { it.endSec } ?: 0f
        var newDuration = mat.durationSec
        val startSec: Float
        val endSec: Float
        if (maxEnd <= mat.durationSec - 1.0f) {
            startSec = maxEnd
            endSec = mat.durationSec
        } else if (mat.durationSec + 4f <= 180f) {
            startSec = mat.durationSec
            endSec = (mat.durationSec + 4f).coerceAtMost(180f)
            newDuration = endSec
        } else {
            val last = mat.sections.last()
            val mid = (last.startSec + last.endSec) * 0.5f
            startSec = mid
            endSec = last.endSec
        }
        val newId = "sec_${System.currentTimeMillis() % 100000}"
        val seedTrack = mat.activeTrack.copy(
            id = "${newId}_t1",
            name = "函数 1",
            colorArgb = TrackPalette.colorForIndex(0)
        )
        val newSection = TimelineSection(
            id = newId,
            name = "时段 ${mat.sections.size + 1}",
            startSec = startSec,
            endSec = endSec,
            tracks = listOf(seedTrack)
        ).clamped(newDuration)
        val nextSections = mat.sections + newSection
        val nextActiveSec = nextSections.lastIndex
        commitProject(
            mat.copy(
                durationSec = newDuration,
                sections = nextSections,
                tracks = newSection.tracks,
                activeSectionIndex = nextActiveSec,
                activeTrackIndex = 0
            )
        )
    }

    fun duplicateSection(index: Int) {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        if (mat.sections.size >= MAX_CUSTOM_SECTIONS || index !in mat.sections.indices) return
        val src = mat.sections[index]
        val span = (src.endSec - src.startSec).coerceAtLeast(1f)
        val maxEnd = mat.sections.maxOfOrNull { it.endSec } ?: 0f
        var newDuration = mat.durationSec
        val startSec = if (maxEnd + 0.5f <= 180f) maxEnd else (mat.durationSec - span).coerceAtLeast(0f)
        val endSec = (startSec + span).coerceAtMost(180f)
        if (endSec > newDuration) newDuration = endSec
        val newId = "sec_${System.currentTimeMillis() % 100000}"
        val clonedTracks = src.tracks.take(MAX_TRACKS_PER_SECTION).mapIndexed { tIdx, t ->
            t.copy(id = "${newId}_t${tIdx + 1}")
        }
        val dup = TimelineSection(
            id = newId,
            name = "${src.name} 副本",
            startSec = startSec,
            endSec = endSec,
            tracks = clonedTracks
        ).clamped(newDuration)
        val nextSections = mat.sections + dup
        commitProject(
            mat.copy(
                durationSec = newDuration,
                sections = nextSections,
                tracks = dup.tracks,
                activeSectionIndex = nextSections.lastIndex,
                activeTrackIndex = 0
            )
        )
    }

    fun updateCustomSection(index: Int, name: String, startSec: Float, endSec: Float) {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        if (index !in mat.sections.indices) return
        val safeEndCandidate = if (endSec.isFinite()) endSec.coerceIn(0.5f, 180f) else mat.durationSec
        val nextDuration = maxOf(mat.durationSec, safeEndCandidate).coerceIn(4f, 180f)
        val updatedSec = mat.sections[index].copy(
            name = name.trim().ifBlank { "时段 ${index + 1}" },
            startSec = startSec,
            endSec = endSec
        ).clamped(nextDuration)
        val nextSections = mat.sections.toMutableList().apply { set(index, updatedSec) }
        commitProject(
            mat.copy(
                durationSec = nextDuration,
                sections = nextSections
            )
        )
    }

    fun deleteCustomSection(index: Int) {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        if (mat.sections.size <= 1 || index !in mat.sections.indices) return
        val nextSections = mat.sections.toMutableList().apply { removeAt(index) }
        val nextActiveSec = mat.activeSectionIndex.coerceIn(0, nextSections.lastIndex)
        val activeTracks = nextSections[nextActiveSec].tracks
        commitProject(
            mat.copy(
                sections = nextSections,
                activeSectionIndex = nextActiveSec,
                tracks = activeTracks,
                activeTrackIndex = mat.activeTrackIndex.coerceIn(0, (activeTracks.size - 1).coerceAtLeast(0))
            )
        )
    }

    fun distributeSectionsEvenly() {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        val count = mat.sections.size.coerceAtLeast(1)
        val step = mat.durationSec / count
        val nextSections = mat.sections.mapIndexed { idx, sec ->
            sec.copy(
                startSec = idx * step,
                endSec = if (idx == count - 1) mat.durationSec else (idx + 1) * step
            ).clamped(mat.durationSec)
        }
        commitProject(mat.copy(sections = nextSections))
    }

    fun snapSectionsContiguous() {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        val spans = mat.sections.map { (it.endSec - it.startSec).coerceAtLeast(0.5f) }
        val totalSpan = spans.sum().coerceAtLeast(0.5f)
        var cursor = 0f
        val nextSections = mat.sections.mapIndexed { idx, sec ->
            val start = cursor
            val end = if (idx == mat.sections.lastIndex) {
                mat.durationSec
            } else {
                (cursor + (spans[idx] / totalSpan) * mat.durationSec).coerceAtMost(mat.durationSec)
            }
            cursor = end
            sec.copy(startSec = start, endSec = end).clamped(mat.durationSec)
        }
        commitProject(mat.copy(sections = nextSections))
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

    private fun commitActiveSectionTracks(
        transform: (List<SonifyTrack>) -> List<SonifyTrack>,
        nextActiveTrackIndex: ((currentIdx: Int, newSize: Int) -> Int)? = null
    ) {
        val mat = _uiState.value.project.withMaterializedSectionTracks()
        val secIdx = mat.activeSectionIndex.coerceIn(0, mat.sections.lastIndex)
        val curTracks = mat.sections[secIdx].tracks
        val nextTracks = transform(curTracks).take(MAX_TRACKS_PER_SECTION)
        if (nextTracks.isEmpty()) return
        val nextSections = mat.sections.toMutableList()
        nextSections[secIdx] = nextSections[secIdx].copy(tracks = nextTracks)
        val resolvedTrackIdx = nextActiveTrackIndex?.invoke(mat.activeTrackIndex, nextTracks.size)
            ?: mat.activeTrackIndex.coerceIn(0, nextTracks.lastIndex)
        commitProject(
            mat.copy(
                sections = nextSections,
                tracks = nextTracks,
                activeTrackIndex = resolvedTrackIdx.coerceIn(0, nextTracks.lastIndex)
            )
        )
    }

    fun updateActiveTrack(updated: SonifyTrack) {
        val idx = _uiState.value.project.activeTrackIndex
        commitActiveSectionTracks(
            transform = { list ->
                val safe = idx.coerceIn(0, list.lastIndex)
                list.toMutableList().apply {
                    this[safe] = updated.copy(
                        domainRange = updated.domainRange.clamped(),
                        mathAnchor = updated.mathAnchor.clamped()
                    )
                }
            }
        )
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
        commitActiveSectionTracks(
            transform = { list ->
                if (index !in list.indices) list
                else list.toMutableList().apply { this[index] = this[index].copy(muted = !this[index].muted) }
            }
        )
    }

    fun toggleTrackSolo(index: Int) {
        commitActiveSectionTracks(
            transform = { list ->
                if (index !in list.indices) list
                else list.toMutableList().apply { this[index] = this[index].copy(solo = !this[index].solo) }
            }
        )
    }

    fun addTrack() {
        val p = _uiState.value.project
        val currentCount = p.tracksForSection(p.activeSectionIndex).size
        if (currentCount >= MAX_TRACKS_PER_SECTION) return
        val secId = p.activeSection.id
        commitActiveSectionTracks(
            transform = { list ->
                if (list.size >= MAX_TRACKS_PER_SECTION) list
                else {
                    val idx = list.size
                    val templateBlock = FunctionBlocks.basicBlocks[idx % FunctionBlocks.basicBlocks.size]
                    val newTrack = SonifyTrack(
                        id = "${secId}_t_${System.currentTimeMillis() % 100000}_$idx",
                        name = "函数 ${idx + 1}",
                        formula = templateBlock.formula,
                        colorArgb = TrackPalette.colorForIndex(idx),
                        timbre = TimbreType.entries[idx % TimbreType.entries.size],
                        scale = p.globalScale,
                        octaveShift = when (idx % 3) {
                            1 -> -1
                            2 -> 1
                            else -> 0
                        }
                    )
                    list + newTrack
                }
            },
            nextActiveTrackIndex = { _, newSize -> newSize - 1 }
        )
    }

    fun deleteTrack(index: Int) {
        commitActiveSectionTracks(
            transform = { list ->
                if (list.size <= 1 || index !in list.indices) list
                else list.toMutableList().apply { removeAt(index) }
            }
        )
    }

    // --- Global Settings & Performance Deck ---

    fun setGlobalScale(scale: MusicalScale) {
        val p = _uiState.value.project
        val syncedTracks = p.tracks.map { it.copy(scale = scale) }
        val syncedSections = p.sections.map { sec ->
            if (sec.tracks.isEmpty()) sec else sec.copy(tracks = sec.tracks.map { it.copy(scale = scale) })
        }
        commitProject(p.copy(globalScale = scale, tracks = syncedTracks, sections = syncedSections))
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
        _uiState.update { it.copy(canUndoVariation = variationUndoStack.isNotEmpty()) }
        commitActiveSectionTracks(
            transform = { list ->
                list.mapIndexed { idx, track ->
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
            }
        )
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
