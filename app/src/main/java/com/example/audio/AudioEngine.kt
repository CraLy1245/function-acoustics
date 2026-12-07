package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.math.CompiledFormula
import com.example.math.MathParser
import com.example.model.FilterType
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.MasterBusConfig
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.TimbreType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

data class PlaybackTelemetry(
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val currentTimeSec: Float = 0f,
    val playingSectionIndex: Int = 0,
    val activeTrackUEff: Float = 0f,
    val activeTrackY: Float = 0f,
    val cursorRadiusFactor: Float = 1f,
    val cursorGlowFactor: Float = 0.5f,
    val waveformBuffer: FloatArray = FloatArray(128),
    val phaseLeftBuffer: FloatArray = FloatArray(128),
    val phaseRightBuffer: FloatArray = FloatArray(128)
)

/**
 * Multi-track real-time stereo DSP synthesizer & master bus engine.
 * Can also render offline buffers deterministically for AudioExporter.
 */
class AudioEngine {
    companion object {
        const val SAMPLE_RATE = 44100
        private const val BLOCK_FRAMES = 512
        private const val TAG = "SonifyAudioEngine"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var renderJob: Job? = null

    private val projectRef = AtomicReference<SonifyProject?>(null)
    private val compiledMap = AtomicReference<Map<String, CompiledFormula>>(emptyMap())

    @Volatile
    private var isPlayingFlag = false

    @Volatile
    private var playheadSec = 0f

    @Volatile
    private var previewState: PreviewNoteState? = null

    private val _telemetry = MutableStateFlow(PlaybackTelemetry())
    val telemetry: StateFlow<PlaybackTelemetry> = _telemetry.asStateFlow()

    private data class PreviewNoteState(
        val timbre: TimbreType,
        val freqHz: Float,
        val cutoffHz: Float,
        val pan: Float,
        val remainingSamples: Int,
        val totalSamples: Int
    )

    private class VoiceDspState {
        var phase: Double = 0.0
        var phase2: Double = 0.0
        var subPhase: Double = 0.0
        var noiseSeed: Int = 1337
        var svfLow: Float = 0f
        var svfBand: Float = 0f
        var envLevel: Float = 0f
        val freqSmoother = OnePoleSmoother(220f, 0.025f)
        val volSmoother = OnePoleSmoother(0.5f, 0.018f)
        val cutoffSmoother = OnePoleSmoother(2500f, 0.02f)
        val panSmoother = OnePoleSmoother(0f, 0.02f)
        val revSmoother = OnePoleSmoother(0.2f, 0.02f)
    }

    private class MasterDspState {
        val delayLen = (SAMPLE_RATE * 0.85).toInt()
        val delayL = FloatArray(delayLen)
        val delayR = FloatArray(delayLen)
        var delayIdx = 0

        // Lightweight Schroeder 4-comb stereo reverb
        val combLengths = intArrayOf(1557, 1617, 1491, 1422)
        val combBufL = Array(4) { FloatArray(combLengths[it]) }
        val combBufR = Array(4) { FloatArray(combLengths[it] + 23) }
        val combIdxL = IntArray(4)
        val combIdxR = IntArray(4)

        // Simple 3-band shelving states
        var lowStateL = 0f
        var lowStateR = 0f
        var highStateL = 0f
        var highStateR = 0f

        fun reset() {
            delayL.fill(0f)
            delayR.fill(0f)
            delayIdx = 0
            for (i in 0 until 4) {
                combBufL[i].fill(0f)
                combBufR[i].fill(0f)
                combIdxL[i] = 0
                combIdxR[i] = 0
            }
            lowStateL = 0f
            lowStateR = 0f
            highStateL = 0f
            highStateR = 0f
        }
    }

    fun updateProject(project: SonifyProject) {
        projectRef.set(project)
        val compiled = buildMap<String, CompiledFormula> {
            project.tracks.forEach { track ->
                put(track.id, MathParser.compile(track.formula))
            }
            project.sections.forEach { sec ->
                sec.tracks.forEach { track ->
                    val cf = MathParser.compile(track.formula)
                    put("${sec.id}::${track.id}", cf)
                    putIfAbsent(track.id, cf)
                }
            }
        }
        compiledMap.set(compiled)
    }

    fun seekToNormalized(progress: Float) {
        val proj = projectRef.get() ?: return
        val clamped = progress.coerceIn(0f, 1f)
        playheadSec = clamped * proj.durationSec
        _telemetry.value = _telemetry.value.copy(
            progress = clamped,
            currentTimeSec = playheadSec
        )
    }

    fun seekToSeconds(sec: Float) {
        val proj = projectRef.get() ?: return
        val clamped = sec.coerceIn(0f, proj.durationSec)
        playheadSec = clamped
        val norm = if (proj.durationSec > 0f) clamped / proj.durationSec else 0f
        _telemetry.value = _telemetry.value.copy(
            progress = norm.coerceIn(0f, 1f),
            currentTimeSec = clamped
        )
    }

    fun triggerPreviewNote(
        track: SonifyTrack,
        normY: Float,
        normX: Float = 0.5f,
        durationMs: Int = 340
    ) {
        val freq = SonifyDspMath.pitchNormToFrequencyHz(normY.coerceIn(0f, 1f), track.octaveShift, track.scale)
        val samples = ((durationMs / 1000f) * SAMPLE_RATE).toInt().coerceAtLeast(1024)
        previewState = PreviewNoteState(
            timbre = track.timbre,
            freqHz = freq,
            cutoffHz = (400f + normY.coerceIn(0f, 1f) * 5200f),
            pan = (normX * 2f - 1f).coerceIn(-0.8f, 0.8f),
            remainingSamples = samples,
            totalSamples = samples
        )
        ensureAudioLoopRunning()
    }

    fun startPlayback() {
        isPlayingFlag = true
        _telemetry.value = _telemetry.value.copy(isPlaying = true)
        ensureAudioLoopRunning()
    }

    fun pausePlayback() {
        isPlayingFlag = false
        _telemetry.value = _telemetry.value.copy(isPlaying = false)
    }

    fun stopPlayback() {
        isPlayingFlag = false
        playheadSec = 0f
        _telemetry.value = _telemetry.value.copy(
            isPlaying = false,
            progress = 0f,
            currentTimeSec = 0f
        )
    }

    fun release() {
        isPlayingFlag = false
        previewState = null
        renderJob?.cancel()
        renderJob = null
    }

    private fun ensureAudioLoopRunning() {
        if (renderJob?.isActive == true) return
        renderJob = scope.launch {
            runAudioLoop()
        }
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BLOCK_FRAMES * 4)

        val audioTrack = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack init failed", e)
            null
        }

        try {
            audioTrack?.play()
        } catch (e: Exception) {
            Log.e(TAG, "AudioTrack play failed", e)
        }

        val voiceStates = mutableMapOf<String, VoiceDspState>()
        val previewVoice = VoiceDspState()
        val masterState = MasterDspState()
        val pcmBuffer = ShortArray(BLOCK_FRAMES * 2)
        val waveScope = FloatArray(128)
        val phaseL = FloatArray(128)
        val phaseR = FloatArray(128)
        var idleBlocks = 0

        try {
            while (scope.isActive) {
                val proj = projectRef.get()
                val playing = isPlayingFlag
                val preview = previewState

                if (!playing && preview == null) {
                    idleBlocks++
                    if (idleBlocks > 40) break // Release loop cleanly when idle
                    pcmBuffer.fill(0)
                    audioTrack?.write(pcmBuffer, 0, pcmBuffer.size)
                    continue
                }
                idleBlocks = 0

                if (proj == null) {
                    pcmBuffer.fill(0)
                    audioTrack?.write(pcmBuffer, 0, pcmBuffer.size)
                    continue
                }

                val compiled = compiledMap.get()

                val secRange = if (proj.loopSectionOnly && proj.sections.isNotEmpty()) {
                    val sec = proj.sections[proj.activeSectionIndex.coerceIn(0, proj.sections.lastIndex)]
                    sec.startSec to sec.endSec.coerceAtLeast(sec.startSec + 0.5f)
                } else {
                    0f to proj.durationSec.coerceAtLeast(4f)
                }

                val blockDuration = BLOCK_FRAMES.toFloat() / SAMPLE_RATE
                val loopStart = secRange.first
                val loopEnd = secRange.second
                val loopSpan = max(0.5f, loopEnd - loopStart)

                if (playing) {
                    if (playheadSec < loopStart || playheadSec >= loopEnd) {
                        playheadSec = loopStart
                    }
                }

                val resolved = resolveSoundingVoicesAt(proj, playheadSec)
                val stepIndex = floor((playheadSec * (proj.bpm / 60f) * 4f)).toInt() and 15
                val activeTrackId = proj.activeTrack.id
                val activeSectionId = proj.activeSection.id

                // Evaluate per-voice control rate targets once per block (up to 10 functions per section)
                var telemetryUEff = if (proj.durationSec > 0f) (playheadSec / proj.durationSec).coerceIn(0f, 1f) else 0f
                var telemetryY = 0f
                var telemetryRadius = 1f
                var telemetryGlow = 0.5f

                val trackTargets = resolved.voices.map { spec ->
                    val track = spec.track
                    val formula = compiled[spec.voiceKey]
                        ?: compiled[track.id]
                        ?: MathParser.compile(track.formula)
                    val (uEffPreview, _) = SonifyDspMath.mapEffectiveDomain(spec.u, track.domainRange)
                    val yVal = formula.evaluateWithSculpt(uEffPreview.toDouble(), track.sculptOffsets)
                    val slopeVal = formula.evaluateSlope(uEffPreview.toDouble(), track.sculptOffsets)
                    val mod = SonifyDspMath.computeModulatedParams(
                        u = spec.u,
                        y = yVal,
                        absSlope = slopeVal,
                        window = track.domainRange,
                        anchor = track.mathAnchor,
                        baseFilterType = track.filter.type,
                        baseCutoffHz = track.filter.cutoffHz,
                        basePan = track.pan,
                        baseReverbSend = track.reverbSend
                    )
                    if (track.id == activeTrackId || spec.voiceKey == "$activeSectionId::$activeTrackId") {
                        telemetryUEff = mod.uEffective
                        telemetryY = yVal
                        telemetryRadius = 0.72f + mod.volumeMultiplier * 0.65f
                        telemetryGlow = ((mod.effectiveCutoffHz - 200f) / 8000f).coerceIn(0.2f, 1f)
                    }
                    val freqHz = SonifyDspMath.pitchNormToFrequencyHz(mod.pitchNorm, track.octaveShift, track.scale)
                    val gateOpen = !track.gateEnabled || track.gatePattern.getOrElse(stepIndex) { true }
                    val targetAmp = if (playing && gateOpen) track.volume * mod.volumeMultiplier else 0f
                    TrackBlockTarget(spec.voiceKey, track, mod, freqHz, targetAmp)
                }

                // Dynamic headroom scaling so up to 10 simultaneous functions per section stay clean
                val polyGain = 0.42f / sqrt(trackTargets.size.coerceAtLeast(1).toFloat())
                val activeKeys = trackTargets.mapTo(HashSet(trackTargets.size)) { it.voiceKey }

                val master = proj.masterBus
                val xyBrightnessMult = 0.45f + master.xyY * 1.4f
                val xySpaceAdd = (master.xyX - 0.5f) * 0.45f

                for (i in 0 until BLOCK_FRAMES) {
                    var dryL = 0f
                    var dryR = 0f
                    var wetSendL = 0f
                    var wetSendR = 0f

                    if (playing) {
                        for (t in trackTargets) {
                            val st = voiceStates.getOrPut(t.voiceKey) { VoiceDspState() }
                            val freq = st.freqSmoother.next(t.freqHz)
                            val targetEnv = t.targetAmp
                            val envRate = if (targetEnv > st.envLevel) {
                                1f / (t.track.adsr.attackSec.coerceAtLeast(0.005f) * SAMPLE_RATE)
                            } else {
                                1f / (t.track.adsr.releaseSec.coerceAtLeast(0.015f) * SAMPLE_RATE)
                            }
                            st.envLevel += (targetEnv - st.envLevel) * envRate.coerceIn(0.0005f, 0.08f)

                            val rawOsc = synthesizeSample(st, t.track.timbre, freq)
                            val cutoff = (st.cutoffSmoother.next(t.mod.effectiveCutoffHz) * xyBrightnessMult)
                                .coerceIn(90f, 16500f)
                            val filtered = applySvf(
                                st,
                                rawOsc,
                                t.mod.effectiveFilterType,
                                cutoff,
                                t.track.filter.resonance
                            )
                            val gain = st.volSmoother.next(st.envLevel) * polyGain
                            val sample = filtered * gain
                            val pan = st.panSmoother.next(t.mod.effectivePan)
                            val angle = (pan + 1f) * 0.25f * PI.toFloat()
                            val pL = cos(angle)
                            val pR = sin(angle)
                            val sL = sample * pL
                            val sR = sample * pR
                            dryL += sL
                            dryR += sR
                            val revSend = st.revSmoother.next(t.mod.effectiveReverbSend)
                            wetSendL += sL * revSend
                            wetSendR += sR * revSend
                        }

                        // Gently decay inactive section voices to prevent segment-boundary clicks
                        for ((key, st) in voiceStates) {
                            if (key !in activeKeys && st.envLevel > 0.0005f) {
                                st.envLevel *= 0.992f
                            }
                        }
                    }

                    // Mix interactive touch / long-press preview note
                    val pState = previewState
                    if (pState != null) {
                        val env = computePreviewEnvelope(pState.remainingSamples, pState.totalSamples)
                        val osc = synthesizeSample(previewVoice, pState.timbre, pState.freqHz)
                        val filt = applySvf(previewVoice, osc, FilterType.LPF, pState.cutoffHz, 0.2f)
                        val s = filt * env * 0.38f
                        val angle = (pState.pan + 1f) * 0.25f * PI.toFloat()
                        dryL += s * cos(angle)
                        dryR += s * sin(angle)
                        wetSendL += s * 0.25f
                        wetSendR += s * 0.25f
                        val nextRem = pState.remainingSamples - 1
                        previewState = if (nextRem > 0) pState.copy(remainingSamples = nextRem) else null
                    }

                    val (outL, outR) = processMasterBus(
                        masterState,
                        dryL,
                        dryR,
                        wetSendL,
                        wetSendR,
                        master,
                        xySpaceAdd
                    )

                    pcmBuffer[i * 2] = (outL.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    pcmBuffer[i * 2 + 1] = (outR.coerceIn(-1f, 1f) * 32767f).toInt().toShort()

                    if (i % 4 == 0 && (i / 4) < 128) {
                        val idx = i / 4
                        waveScope[idx] = (outL + outR) * 0.5f
                        phaseL[idx] = outL
                        phaseR[idx] = outR
                    }
                }

                if (playing) {
                    playheadSec += blockDuration
                    if (playheadSec >= loopEnd) {
                        playheadSec = loopStart + ((playheadSec - loopStart) % loopSpan)
                    }
                }

                audioTrack?.write(pcmBuffer, 0, pcmBuffer.size)

                _telemetry.value = PlaybackTelemetry(
                    isPlaying = isPlayingFlag,
                    progress = if (proj.durationSec > 0f) (playheadSec / proj.durationSec).coerceIn(0f, 1f) else 0f,
                    currentTimeSec = playheadSec,
                    playingSectionIndex = resolved.primarySectionIndex,
                    activeTrackUEff = telemetryUEff,
                    activeTrackY = telemetryY,
                    cursorRadiusFactor = telemetryRadius,
                    cursorGlowFactor = telemetryGlow,
                    waveformBuffer = waveScope.copyOf(),
                    phaseLeftBuffer = phaseL.copyOf(),
                    phaseRightBuffer = phaseR.copyOf()
                )
            }
        } finally {
            try {
                audioTrack?.stop()
                audioTrack?.release()
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Offline stereo PCM renderer for AudioExporter supporting custom time segments and up to 10 voices per segment.
     */
    fun renderOfflinePcm(
        project: SonifyProject,
        onProgress: (Float) -> Unit = {}
    ): ShortArray {
        val safeDuration = project.durationSec.coerceIn(4f, 180f)
        val totalFrames = (safeDuration * SAMPLE_RATE).toInt()
        val out = ShortArray(totalFrames * 2)
        val compiled = buildMap<String, CompiledFormula> {
            project.tracks.forEach { put(it.id, MathParser.compile(it.formula)) }
            project.sections.forEach { sec ->
                sec.tracks.forEach { t ->
                    val cf = MathParser.compile(t.formula)
                    put("${sec.id}::${t.id}", cf)
                    putIfAbsent(t.id, cf)
                }
            }
        }
        val voiceStates = mutableMapOf<String, VoiceDspState>()
        val masterState = MasterDspState()
        val master = project.masterBus
        val xyBrightnessMult = 0.45f + master.xyY * 1.4f
        val xySpaceAdd = (master.xyX - 0.5f) * 0.45f

        var frame = 0
        while (frame < totalFrames) {
            val blockEnd = min(totalFrames, frame + BLOCK_FRAMES)
            val timeSec = frame.toFloat() / SAMPLE_RATE
            val stepIndex = floor((timeSec * (project.bpm / 60f) * 4f)).toInt() and 15
            val resolved = resolveSoundingVoicesAt(project.copy(loopSectionOnly = false), timeSec)

            val targets = resolved.voices.map { spec ->
                val track = spec.track
                val formula = compiled[spec.voiceKey] ?: compiled[track.id] ?: MathParser.compile(track.formula)
                val (uEff, _) = SonifyDspMath.mapEffectiveDomain(spec.u, track.domainRange)
                val yVal = formula.evaluateWithSculpt(uEff.toDouble(), track.sculptOffsets)
                val slopeVal = formula.evaluateSlope(uEff.toDouble(), track.sculptOffsets)
                val mod = SonifyDspMath.computeModulatedParams(
                    u = spec.u,
                    y = yVal,
                    absSlope = slopeVal,
                    window = track.domainRange,
                    anchor = track.mathAnchor,
                    baseFilterType = track.filter.type,
                    baseCutoffHz = track.filter.cutoffHz,
                    basePan = track.pan,
                    baseReverbSend = track.reverbSend
                )
                val freqHz = SonifyDspMath.pitchNormToFrequencyHz(mod.pitchNorm, track.octaveShift, track.scale)
                val gateOpen = !track.gateEnabled || track.gatePattern.getOrElse(stepIndex) { true }
                val targetAmp = if (gateOpen) track.volume * mod.volumeMultiplier else 0f
                TrackBlockTarget(spec.voiceKey, track, mod, freqHz, targetAmp)
            }
            val polyGain = 0.42f / sqrt(targets.size.coerceAtLeast(1).toFloat())

            for (f in frame until blockEnd) {
                var dryL = 0f
                var dryR = 0f
                var wetL = 0f
                var wetR = 0f
                for (t in targets) {
                    val st = voiceStates.getOrPut(t.voiceKey) { VoiceDspState() }
                    val freq = st.freqSmoother.next(t.freqHz)
                    st.envLevel += (t.targetAmp - st.envLevel) * 0.015f
                    val osc = synthesizeSample(st, t.track.timbre, freq)
                    val cutoff = (st.cutoffSmoother.next(t.mod.effectiveCutoffHz) * xyBrightnessMult)
                        .coerceIn(90f, 16500f)
                    val filt = applySvf(st, osc, t.mod.effectiveFilterType, cutoff, t.track.filter.resonance)
                    val sample = filt * st.volSmoother.next(st.envLevel) * polyGain
                    val pan = st.panSmoother.next(t.mod.effectivePan)
                    val angle = (pan + 1f) * 0.25f * PI.toFloat()
                    val sL = sample * cos(angle)
                    val sR = sample * sin(angle)
                    dryL += sL
                    dryR += sR
                    val revSend = st.revSmoother.next(t.mod.effectiveReverbSend)
                    wetL += sL * revSend
                    wetR += sR * revSend
                }
                val (oL, oR) = processMasterBus(masterState, dryL, dryR, wetL, wetR, master, xySpaceAdd)
                // Apply subtle 30ms fade out at very end
                val tailFade = if (totalFrames - f < 1323) (totalFrames - f) / 1323f else 1f
                out[f * 2] = (oL.coerceIn(-1f, 1f) * tailFade * 32767f).toInt().toShort()
                out[f * 2 + 1] = (oR.coerceIn(-1f, 1f) * tailFade * 32767f).toInt().toShort()
            }
            frame = blockEnd
            if (frame % (BLOCK_FRAMES * 8) == 0) {
                onProgress(frame.toFloat() / totalFrames)
            }
        }
        onProgress(1f)
        return out
    }

    private data class SoundingVoiceSpec(
        val voiceKey: String,
        val track: SonifyTrack,
        val u: Float
    )

    private data class ResolvedSectionVoices(
        val primarySectionIndex: Int,
        val voices: List<SoundingVoiceSpec>
    )

    private data class TrackBlockTarget(
        val voiceKey: String,
        val track: SonifyTrack,
        val mod: ModulatedVoiceParams,
        val freqHz: Float,
        val targetAmp: Float
    )

    private fun resolveSoundingVoicesAt(proj: SonifyProject, timeSec: Float): ResolvedSectionVoices {
        if (!proj.hasPerSectionTracks) {
            val u = if (proj.durationSec > 0f) (timeSec / proj.durationSec).coerceIn(0f, 1f) else 0f
            val audible = selectAudibleTracks(proj.tracks).take(MAX_TRACKS_PER_SECTION)
            val covering = proj.sectionsCoveringTime(timeSec).firstOrNull()
            val secIdx = if (covering != null) proj.sections.indexOfFirst { it.id == covering.id }.coerceAtLeast(0) else proj.activeSectionIndex
            return ResolvedSectionVoices(
                primarySectionIndex = secIdx.coerceIn(0, (proj.sections.size - 1).coerceAtLeast(0)),
                voices = audible.map { SoundingVoiceSpec(it.id, it, u) }
            )
        }

        val matchingSections = if (proj.loopSectionOnly && proj.sections.isNotEmpty()) {
            listOf(proj.sections[proj.activeSectionIndex.coerceIn(0, proj.sections.lastIndex)])
        } else {
            proj.sectionsCoveringTime(timeSec)
        }

        if (matchingSections.isEmpty()) {
            return ResolvedSectionVoices(
                primarySectionIndex = proj.activeSectionIndex.coerceIn(0, (proj.sections.size - 1).coerceAtLeast(0)),
                voices = emptyList()
            )
        }

        val primaryIdx = proj.sections.indexOfFirst { it.id == matchingSections.first().id }
            .coerceIn(0, (proj.sections.size - 1).coerceAtLeast(0))

        val voices = buildList {
            for (sec in matchingSections) {
                val span = (sec.endSec - sec.startSec).coerceAtLeast(0.1f)
                val uLocal = ((timeSec - sec.startSec) / span).coerceIn(0f, 1f)
                val audible = selectAudibleTracks(sec.tracks.ifEmpty { proj.tracks })
                    .take(MAX_TRACKS_PER_SECTION)
                for (track in audible) {
                    add(SoundingVoiceSpec("${sec.id}::${track.id}", track, uLocal))
                }
            }
        }
        return ResolvedSectionVoices(primarySectionIndex = primaryIdx, voices = voices)
    }

    private fun selectAudibleTracks(tracks: List<SonifyTrack>): List<SonifyTrack> {
        val anySolo = tracks.any { it.solo }
        return tracks.filter { track ->
            if (anySolo) track.solo && !track.muted else !track.muted
        }
    }

    private fun computePreviewEnvelope(remaining: Int, total: Int): Float {
        val elapsed = total - remaining
        val attackSamples = (SAMPLE_RATE * 0.012f).toInt().coerceAtLeast(1)
        val releaseSamples = (SAMPLE_RATE * 0.14f).toInt().coerceAtLeast(1)
        return when {
            elapsed < attackSamples -> elapsed.toFloat() / attackSamples
            remaining < releaseSamples -> remaining.toFloat() / releaseSamples
            else -> 1f
        }.coerceIn(0f, 1f)
    }

    private fun synthesizeSample(st: VoiceDspState, timbre: TimbreType, freqHz: Float): Float {
        val inc = freqHz.toDouble() / SAMPLE_RATE
        st.phase = (st.phase + inc) % 1.0
        val p = st.phase
        val twoPiP = 2.0 * PI * p
        return when (timbre) {
            TimbreType.PURE_SINE -> sin(twoPiP).toFloat()
            TimbreType.WARM_SAW -> {
                st.phase2 = (st.phase2 + inc * 1.004) % 1.0
                val s1 = 2.0 * p - 1.0
                val s2 = 2.0 * st.phase2 - 1.0
                ((s1 + s2) * 0.42).toFloat()
            }
            TimbreType.GLASS_FM -> {
                st.phase2 = (st.phase2 + inc * 2.0) % 1.0
                val mod = sin(2.0 * PI * st.phase2) * 1.65
                sin(twoPiP + mod).toFloat()
            }
            TimbreType.PLUCK_STRING -> {
                val h1 = sin(twoPiP) * 0.6
                val h2 = sin(twoPiP * 2.0) * 0.3
                val h3 = sin(twoPiP * 3.0) * 0.15
                val h4 = sin(twoPiP * 4.0) * 0.08
                (h1 + h2 + h3 + h4).toFloat()
            }
            TimbreType.HOLLOW_SQUARE -> {
                val sq = if (p < 0.38) 0.72 else -0.72
                (sq * 0.65 + sin(twoPiP) * 0.35).toFloat()
            }
            TimbreType.ANALOG_PAD -> {
                st.phase2 = (st.phase2 + inc * 0.996) % 1.0
                st.subPhase = (st.subPhase + inc * 1.005) % 1.0
                val a = sin(twoPiP)
                val b = 1.0 - 4.0 * kotlin.math.abs(st.phase2 - 0.5)
                val c = sin(2.0 * PI * st.subPhase)
                ((a + b + c) * 0.36).toFloat()
            }
            TimbreType.BELL_ADDITIVE -> {
                st.phase2 = (st.phase2 + inc * 2.756) % 1.0
                val carrier = sin(twoPiP) * 0.65
                val metallic = sin(2.0 * PI * st.phase2) * 0.35
                (carrier + metallic).toFloat()
            }
            TimbreType.SUB_BASS -> {
                st.subPhase = (st.subPhase + inc * 0.5) % 1.0
                (sin(2.0 * PI * st.subPhase) * 0.75 + sin(twoPiP) * 0.35).toFloat()
            }
            TimbreType.CRYSTAL_TRI -> {
                val tri = 1.0 - 4.0 * kotlin.math.abs(p - 0.5)
                (tri * 0.75 + sin(twoPiP * 3.0) * 0.25).toFloat()
            }
            TimbreType.BREATH_NOISE -> {
                st.noiseSeed = st.noiseSeed * 1664525 + 1013904223
                val white = ((st.noiseSeed ushr 16) and 0xFFFF) / 32768f - 1f
                (white * 0.55f + sin(twoPiP).toFloat() * 0.45f)
            }
        }
    }

    private fun applySvf(
        st: VoiceDspState,
        input: Float,
        type: FilterType,
        cutoffHz: Float,
        resonance: Float
    ): Float {
        if (type == FilterType.BYPASS) return input
        val f = (2f * sin(PI * cutoffHz.coerceIn(80f, 15000f) / SAMPLE_RATE)).toFloat().coerceIn(0.01f, 0.92f)
        val q = (1f - resonance.coerceIn(0f, 0.88f)).coerceIn(0.12f, 1f)
        val high = input - st.svfLow - q * st.svfBand
        st.svfBand = (st.svfBand + f * high).coerceIn(-4f, 4f)
        st.svfLow = (st.svfLow + f * st.svfBand).coerceIn(-4f, 4f)
        return when (type) {
            FilterType.LPF -> st.svfLow
            FilterType.HPF -> high
            FilterType.BPF -> st.svfBand
            FilterType.BYPASS -> input
        }
    }

    private fun processMasterBus(
        ms: MasterDspState,
        dryL: Float,
        dryR: Float,
        wetSendL: Float,
        wetSendR: Float,
        cfg: MasterBusConfig,
        xySpaceAdd: Float
    ): Pair<Float, Float> {
        val effectiveRevMix = (cfg.reverbMix + xySpaceAdd).coerceIn(0f, 0.85f)
        val effectiveDelayMix = (cfg.delayMix + xySpaceAdd * 0.5f).coerceIn(0f, 0.6f)

        // Stereo delay
        val delaySamples = ((cfg.delayTimeMs / 1000f) * SAMPLE_RATE).toInt().coerceIn(256, ms.delayLen - 1)
        val readIdx = (ms.delayIdx - delaySamples + ms.delayLen) % ms.delayLen
        val dL = ms.delayL[readIdx]
        val dR = ms.delayR[readIdx]
        ms.delayL[ms.delayIdx] = (dryL + wetSendL * 0.5f + dR * 0.35f).coerceIn(-2f, 2f)
        ms.delayR[ms.delayIdx] = (dryR + wetSendR * 0.5f + dL * 0.35f).coerceIn(-2f, 2f)
        ms.delayIdx = (ms.delayIdx + 1) % ms.delayLen

        // 4-comb reverb
        var revL = 0f
        var revR = 0f
        val decay = cfg.reverbDecay.coerceIn(0.15f, 0.88f) * 0.84f
        val revInL = wetSendL + dryL * 0.35f
        val revInR = wetSendR + dryR * 0.35f
        for (c in 0 until 4) {
            val bufL = ms.combBufL[c]
            val idxL = ms.combIdxL[c]
            val outCL = bufL[idxL]
            bufL[idxL] = (revInL + outCL * decay).coerceIn(-2f, 2f)
            ms.combIdxL[c] = (idxL + 1) % bufL.size
            revL += outCL * 0.25f

            val bufR = ms.combBufR[c]
            val idxR = ms.combIdxR[c]
            val outCR = bufR[idxR]
            bufR[idxR] = (revInR + outCR * decay).coerceIn(-2f, 2f)
            ms.combIdxR[c] = (idxR + 1) % bufR.size
            revR += outCR * 0.25f
        }

        var mixL = dryL + dL * effectiveDelayMix + revL * effectiveRevMix
        var mixR = dryR + dR * effectiveDelayMix + revR * effectiveRevMix

        // Lightweight 3-band EQ tilt
        ms.lowStateL += (mixL - ms.lowStateL) * 0.04f
        ms.lowStateR += (mixR - ms.lowStateR) * 0.04f
        val highL = mixL - ms.highStateL
        val highR = mixR - ms.highStateR
        ms.highStateL += (mixL - ms.highStateL) * 0.35f
        ms.highStateR += (mixR - ms.highStateR) * 0.35f
        val midL = mixL - ms.lowStateL - highL
        val midR = mixR - ms.lowStateR - highR

        val lowGain = 1f + cfg.eqLowDb * 0.055f
        val midGain = 1f + cfg.eqMidDb * 0.055f
        val highGain = 1f + cfg.eqHighDb * 0.055f

        mixL = ms.lowStateL * lowGain + midL * midGain + highL * highGain
        mixR = ms.lowStateR * lowGain + midR * midGain + highR * highGain

        return if (cfg.limiterEnabled) {
            tanh(mixL.toDouble()).toFloat() to tanh(mixR.toDouble()).toFloat()
        } else {
            mixL.coerceIn(-1f, 1f) to mixR.coerceIn(-1f, 1f)
        }
    }
}
