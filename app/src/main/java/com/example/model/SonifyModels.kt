package com.example.model

/**
 * UI mode hierarchy:
 * SIMPLE focuses on interactive coordinates, touchable formula capsules,
 * math-to-music anchors, 10 timbres, and ensemble mixing.
 * PRO unlocks full synthesizer controls, bidirectional anchor matrix, and 180s timeline.
 */
enum class AppMode {
    SIMPLE,
    PRO
}

enum class ThemeMode(val label: String) {
    SYSTEM("自适应"),
    LIGHT("白天"),
    DARK("夜晚")
}

enum class BottomTab {
    FUNCTION_MAP,
    ENSEMBLE,
    AI_ARRANGE
}

enum class CanvasInteractionMode {
    CROP,
    SCULPT,
    TOUCH_PLAY
}

enum class ScopeViewMode {
    WAVEFORM,
    PHASE
}

/** 定义域（横轴 x）扫描方向 */
enum class DomainScanMode {
    FORWARD,    // 正向：x1 -> x2（默认）
    PING_PONG,  // 往返：x1 -> x2 -> x1
    REVERSE     // 倒放：x2 -> x1
}

/** 值域（纵轴 y）越界处理方式 */
enum class RangeOverflowMode {
    CLAMP,      // 截断（默认）
    FOLD,       // 折返（触碰上下界后镜像弹回）
    WRAP        // 循环（超出上界后从下界续接）
}

/**
 * 数学特征 -> 音乐参数 锚定配置
 * 权重范围：-1f..+1f（0f 为关闭；正值为正相关；负值为反向映射，专业模式开放）
 */
data class MathAnchorConfig(
    val yToPitch: Float = 1.0f,
    val yToVolume: Float = 0.0f,
    val yToBrightness: Float = 0.0f,
    val yToPan: Float = 0.0f,
    val yToReverb: Float = 0.0f,
    val slopeToBrightness: Float = 0.0f,
    val xToPan: Float = 0.0f
) {
    fun clamped(): MathAnchorConfig = copy(
        yToPitch = yToPitch.coerceIn(-1f, 1f),
        yToVolume = yToVolume.coerceIn(-1f, 1f),
        yToBrightness = yToBrightness.coerceIn(-1f, 1f),
        yToPan = yToPan.coerceIn(-1f, 1f),
        yToReverb = yToReverb.coerceIn(-1f, 1f),
        slopeToBrightness = slopeToBrightness.coerceIn(-1f, 1f),
        xToPan = xToPan.coerceIn(-1f, 1f)
    )

    fun summaryLabels(): List<String> = buildList {
        val yTargets = buildList {
            if (kotlin.math.abs(yToPitch) > 0.01f) add("音高")
            if (kotlin.math.abs(yToVolume) > 0.01f) add("音量")
            if (kotlin.math.abs(yToBrightness) > 0.01f) add("明暗")
            if (kotlin.math.abs(yToReverb) > 0.01f) add("混响")
            if (kotlin.math.abs(yToPan) > 0.01f) add("声道")
        }
        if (yTargets.isNotEmpty()) add("y -> ${yTargets.joinToString("、")}")
        if (kotlin.math.abs(slopeToBrightness) > 0.01f) add("|y'| -> 明暗")
        if (kotlin.math.abs(xToPan) > 0.01f) add("x -> 声道")
    }
}

/** 定义域与值域截取区间 */
data class DomainRangeWindow(
    val domainStart: Float = 0.0f,
    val domainEnd: Float = 1.0f,
    val rangeMin: Float = -1.0f,
    val rangeMax: Float = 1.0f,
    val scanMode: DomainScanMode = DomainScanMode.FORWARD,
    val overflowMode: RangeOverflowMode = RangeOverflowMode.CLAMP
) {
    fun clamped(): DomainRangeWindow {
        val safeStart = if (domainStart.isFinite()) domainStart.coerceIn(0f, 0.95f) else 0f
        val safeEnd = if (domainEnd.isFinite()) domainEnd.coerceIn((safeStart + 0.05f).coerceAtMost(1f), 1f) else 1f
        val safeMin = if (rangeMin.isFinite()) rangeMin.coerceIn(-10f, 9.9f) else -1f
        val safeMax = if (rangeMax.isFinite()) rangeMax.coerceIn(safeMin + 0.1f, 10f) else 1f
        return copy(
            domainStart = safeStart,
            domainEnd = safeEnd,
            rangeMin = safeMin,
            rangeMax = safeMax
        )
    }
}

enum class TimbreType(val displayName: String, val shortCode: String) {
    PURE_SINE("纯净正弦", "SIN"),
    WARM_SAW("温暖锯齿", "SAW"),
    GLASS_FM("玻璃调频", "FM"),
    PLUCK_STRING("拨弦共鸣", "PLK"),
    HOLLOW_SQUARE("空灵方波", "SQR"),
    ANALOG_PAD("模拟铺底", "PAD"),
    BELL_ADDITIVE("泛音钟鸣", "BEL"),
    SUB_BASS("深潜低音", "SUB"),
    CRYSTAL_TRI("晶体三角", "TRI"),
    BREATH_NOISE("气流织体", "AIR")
}

enum class FilterType(val label: String) {
    BYPASS("直通"),
    LPF("低通"),
    HPF("高通"),
    BPF("带通")
}

enum class TrackRole(val label: String) {
    MELODY("旋律"),
    HARMONY("和声"),
    BASS("低音"),
    TEXTURE("织体")
}

enum class MusicalScale(
    val label: String,
    val simpleMoodLabel: String?,
    val semitones: IntArray
) {
    MAJOR("大调音阶", "明朗", intArrayOf(0, 2, 4, 5, 7, 9, 11)),
    PENTATONIC("五声音阶", "舒缓", intArrayOf(0, 2, 4, 7, 9)),
    DORIAN("多利亚调式", "沉静", intArrayOf(0, 2, 3, 5, 7, 9, 10)),
    LYDIAN("利底亚调式", "现代", intArrayOf(0, 2, 4, 6, 7, 9, 11)),
    NATURAL_MINOR("自然小调", "典雅", intArrayOf(0, 2, 3, 5, 7, 8, 10)),
    CHROMATIC("十二平均律", null, intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11)),
    WHOLE_TONE("全音阶", null, intArrayOf(0, 2, 4, 6, 8, 10));

    companion object {
        val simpleMoods: List<MusicalScale> = listOf(MAJOR, PENTATONIC, DORIAN, LYDIAN, NATURAL_MINOR)
    }
}

enum class SpacePreset(
    val label: String,
    val reverbMix: Float,
    val reverbDecay: Float,
    val delayMix: Float,
    val delayTimeMs: Float
) {
    DRY("原声", 0.06f, 0.25f, 0.0f, 180f),
    ROOM("室内", 0.22f, 0.45f, 0.12f, 240f),
    HALL("音乐厅", 0.44f, 0.72f, 0.20f, 360f),
    EXPANSIVE("空旷", 0.68f, 0.88f, 0.34f, 480f)
}

enum class ToneStyle(
    val label: String,
    val eqLowDb: Float,
    val eqMidDb: Float,
    val eqHighDb: Float
) {
    CRISP("清澈", -1.5f, 0.5f, 3.0f),
    WARM("温暖", 2.5f, 1.0f, -2.0f),
    WIDE("宽广", 0.5f, -1.5f, 2.0f),
    FULL("饱满", 3.5f, 1.5f, 1.0f)
}

enum class ExportFormat(val simpleLabel: String, val proLabel: String, val extension: String) {
    MP3("标准音质 (MP3)", "MP3 320kbps", "mp3"),
    FLAC("无损音质 (FLAC)", "FLAC 无损", "flac")
}

data class AdsrEnvelope(
    val attackSec: Float = 0.02f,
    val decaySec: Float = 0.18f,
    val sustainLevel: Float = 0.72f,
    val releaseSec: Float = 0.28f
)

data class FilterConfig(
    val type: FilterType = FilterType.BYPASS,
    val cutoffHz: Float = 2500f,
    val resonance: Float = 0.25f
)

data class MasterBusConfig(
    val spacePreset: SpacePreset = SpacePreset.ROOM,
    val toneStyle: ToneStyle = ToneStyle.CRISP,
    val reverbMix: Float = 0.22f,
    val reverbDecay: Float = 0.45f,
    val delayMix: Float = 0.12f,
    val delayTimeMs: Float = 240f,
    val eqLowDb: Float = 0.0f,
    val eqMidDb: Float = 0.0f,
    val eqHighDb: Float = 1.5f,
    val limiterEnabled: Boolean = true,
    val xyX: Float = 0.5f, // 0=近景 .. 1=空间
    val xyY: Float = 0.65f // 0=柔和 .. 1=明亮
)

const val MAX_TRACKS_PER_SECTION = 10
const val MAX_CUSTOM_SECTIONS = 12

data class TimelineSection(
    val id: String,
    val name: String,
    val startSec: Float,
    val endSec: Float,
    val tracks: List<SonifyTrack> = emptyList()
) {
    fun clamped(maxDurationSec: Float): TimelineSection {
        val safeMax = maxDurationSec.coerceIn(4f, 180f)
        val safeStart = if (startSec.isFinite()) startSec.coerceIn(0f, (safeMax - 0.5f).coerceAtLeast(0f)) else 0f
        val safeEnd = if (endSec.isFinite()) endSec.coerceIn((safeStart + 0.5f).coerceAtMost(safeMax), safeMax) else safeMax
        return copy(
            name = name.ifBlank { "时段" },
            startSec = safeStart,
            endSec = safeEnd,
            tracks = tracks.take(MAX_TRACKS_PER_SECTION)
        )
    }
}

data class SonifyTrack(
    val id: String,
    val name: String,
    val formula: String,
    val colorArgb: Long,
    val timbre: TimbreType = TimbreType.PURE_SINE,
    val volume: Float = 0.8f,
    val pan: Float = 0.0f,
    val octaveShift: Int = 0, // -2..+2
    val scale: MusicalScale = MusicalScale.PENTATONIC,
    val role: TrackRole = TrackRole.MELODY,
    val muted: Boolean = false,
    val solo: Boolean = false,
    val reverbSend: Float = 0.2f,
    val gateEnabled: Boolean = false,
    val gatePattern: List<Boolean> = List(16) { it % 2 == 0 },
    val adsr: AdsrEnvelope = AdsrEnvelope(),
    val filter: FilterConfig = FilterConfig(),
    val domainRange: DomainRangeWindow = DomainRangeWindow(),
    val mathAnchor: MathAnchorConfig = MathAnchorConfig(),
    val sculptOffsets: List<Float> = List(16) { 0f }
)

data class SonifyProject(
    val version: Int = 3,
    val name: String = "谐振正弦",
    val bpm: Int = 108,
    val durationSec: Float = 16f,
    val globalScale: MusicalScale = MusicalScale.PENTATONIC,
    val loopSectionOnly: Boolean = false,
    val tracks: List<SonifyTrack>,
    val sections: List<TimelineSection> = defaultSections(16f),
    val masterBus: MasterBusConfig = MasterBusConfig(),
    val activeTrackIndex: Int = 0,
    val activeSectionIndex: Int = 0
) {
    val activeTrack: SonifyTrack
        get() {
            val currentTracks = tracksForSection(activeSectionIndex)
            return currentTracks.getOrElse(activeTrackIndex.coerceIn(0, (currentTracks.size - 1).coerceAtLeast(0))) {
                currentTracks.first()
            }
        }

    val activeSection: TimelineSection
        get() = sections.getOrElse(activeSectionIndex.coerceIn(0, (sections.size - 1).coerceAtLeast(0))) {
            TimelineSection("sec_default", "时段 1", 0f, durationSec, tracks)
        }

    val hasPerSectionTracks: Boolean
        get() = sections.any { it.tracks.isNotEmpty() }

    fun tracksForSection(sectionIndex: Int): List<SonifyTrack> {
        val sec = sections.getOrNull(sectionIndex)
        return when {
            sec != null && sec.tracks.isNotEmpty() -> sec.tracks
            tracks.isNotEmpty() -> tracks
            else -> listOf(
                SonifyTrack(
                    id = "track_fallback",
                    name = "轨道 1",
                    formula = "sin(2 * pi * x)",
                    colorArgb = TrackPalette.colors[0]
                )
            )
        }
    }

    /**
     * Ensures every section owns an independent copy of its tracks so edits to one
     * time segment never unintentionally overwrite another segment's functions.
     */
    fun withMaterializedSectionTracks(): SonifyProject {
        val safeSections = sections.ifEmpty { defaultSections(durationSec) }
        val baseTracks = tracks.ifEmpty {
            listOf(
                SonifyTrack(
                    id = "track_1",
                    name = "轨道 1",
                    formula = "sin(2 * pi * x)",
                    colorArgb = TrackPalette.colors[0]
                )
            )
        }
        val materialized = safeSections.mapIndexed { sIdx, sec ->
            if (sec.tracks.isNotEmpty()) {
                sec.copy(tracks = sec.tracks.take(MAX_TRACKS_PER_SECTION))
            } else {
                sec.copy(
                    tracks = baseTracks.take(MAX_TRACKS_PER_SECTION).mapIndexed { tIdx, t ->
                        t.copy(id = "${sec.id}_t${tIdx + 1}")
                    }
                )
            }
        }
        val safeActiveSec = activeSectionIndex.coerceIn(0, materialized.lastIndex)
        val activeSecTracks = materialized[safeActiveSec].tracks
        return copy(
            sections = materialized,
            tracks = activeSecTracks,
            activeSectionIndex = safeActiveSec,
            activeTrackIndex = activeTrackIndex.coerceIn(0, (activeSecTracks.size - 1).coerceAtLeast(0))
        )
    }

    /**
     * Resolves which sections cover [timeSec] (inclusive of the final boundary).
     */
    fun sectionsCoveringTime(timeSec: Float): List<TimelineSection> {
        if (sections.isEmpty()) return emptyList()
        val matched = sections.filter { sec ->
            val atEnd = sec.endSec >= durationSec - 0.02f && timeSec >= sec.startSec - 0.001f && timeSec <= sec.endSec + 0.02f
            (timeSec >= sec.startSec - 0.001f && timeSec < sec.endSec) || atEnd
        }
        return matched
    }

    companion object {
        fun defaultSections(totalSec: Float): List<TimelineSection> {
            val clamped = totalSec.coerceIn(4f, 180f)
            val s1 = clamped * 0.25f
            val s2 = clamped * 0.50f
            val s3 = clamped * 0.75f
            return listOf(
                TimelineSection("sec_a", "引入段 A", 0f, s1),
                TimelineSection("sec_b", "展开段 B", s1, s2),
                TimelineSection("sec_c", "高潮段 C", s2, s3),
                TimelineSection("sec_d", "尾声段 D", s3, clamped)
            )
        }
    }
}

data class FunctionBuildingBlock(
    val id: String,
    val label: String,
    val formula: String
)

object FunctionBlocks {
    val basicBlocks: List<FunctionBuildingBlock> = listOf(
        FunctionBuildingBlock("sine", "正弦", "sin(2 * pi * x)"),
        FunctionBuildingBlock("parabola", "抛物线", "1 - 2 * (2 * x - 1)^2"),
        FunctionBuildingBlock("decay", "衰减", "exp(-2.4 * x) * cos(6 * pi * x)"),
        FunctionBuildingBlock("step", "阶梯", "floor(sin(2 * pi * x) * 4) / 4"),
        FunctionBuildingBlock("superpose", "叠加", "0.65 * sin(2 * pi * x) + 0.35 * sin(5 * pi * x)"),
        FunctionBuildingBlock("random", "随机", "0.8 * noise(x * 8)")
    )
}

object TrackPalette {
    val colors: List<Long> = listOf(
        0xFF00D4B4L, // 1. Electric Teal
        0xFFF5A623L, // 2. Signal Amber
        0xFF4D8BFFL, // 3. Oscilloscope Cobalt
        0xFFFF5C6CL, // 4. Precision Coral
        0xFFA78BFAL, // 5. Harmonic Violet
        0xFF34D399L, // 6. Phosphor Mint
        0xFF38BDF8L, // 7. Luminous Sky
        0xFFF472B6L, // 8. Neon Magenta
        0xFFFACC15L, // 9. Solar Gold
        0xFFFB923CL  // 10. Radiant Tangerine
    )

    fun colorForIndex(index: Int): Long = colors[index % colors.size]
}

/**
 * 12 curated presets preserving classic sonification signatures and zero Emoji.
 */
object SonifyPresets {
    val all: List<SonifyProject> = listOf(
        SonifyProject(
            name = "谐振正弦",
            bpm = 108,
            durationSec = 16f,
            globalScale = MusicalScale.PENTATONIC,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "主旋律轨",
                    formula = "0.75 * sin(2 * pi * x) + 0.25 * cos(5 * pi * x)",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.GLASS_FM,
                    volume = 0.82f,
                    octaveShift = 0,
                    scale = MusicalScale.PENTATONIC,
                    role = TrackRole.MELODY,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToBrightness = 0.45f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "低音衬托",
                    formula = "0.6 * cos(pi * x)",
                    colorArgb = TrackPalette.colors[1],
                    timbre = TimbreType.SUB_BASS,
                    volume = 0.65f,
                    octaveShift = -1,
                    scale = MusicalScale.PENTATONIC,
                    role = TrackRole.BASS,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToVolume = 0.35f)
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.ROOM, toneStyle = ToneStyle.CRISP)
        ),
        SonifyProject(
            name = "阻尼钟摆",
            bpm = 92,
            durationSec = 16f,
            globalScale = MusicalScale.DORIAN,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "阻尼震荡",
                    formula = "exp(-1.8 * x) * sin(7 * pi * x)",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.BELL_ADDITIVE,
                    volume = 0.85f,
                    octaveShift = 1,
                    scale = MusicalScale.DORIAN,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToReverb = 0.55f, slopeToBrightness = 0.6f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "长音基底",
                    formula = "0.5 * sin(pi * x) - 0.3",
                    colorArgb = TrackPalette.colors[2],
                    timbre = TimbreType.ANALOG_PAD,
                    volume = 0.62f,
                    octaveShift = -1,
                    scale = MusicalScale.DORIAN,
                    role = TrackRole.HARMONY,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, xToPan = 0.5f)
                )
            ),
            masterBus = MasterBusConfig(
                spacePreset = SpacePreset.HALL,
                toneStyle = ToneStyle.WARM,
                reverbMix = SpacePreset.HALL.reverbMix,
                reverbDecay = SpacePreset.HALL.reverbDecay,
                delayMix = SpacePreset.HALL.delayMix
            )
        ),
        SonifyProject(
            name = "抛物拱桥",
            bpm = 116,
            durationSec = 16f,
            globalScale = MusicalScale.MAJOR,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "抛物弧线",
                    formula = "1 - 2 * (2 * x - 1)^2",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.PLUCK_STRING,
                    volume = 0.84f,
                    scale = MusicalScale.MAJOR,
                    domainRange = DomainRangeWindow(scanMode = DomainScanMode.PING_PONG),
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToVolume = 0.45f, xToPan = 0.45f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "对称和声",
                    formula = "0.55 * sin(4 * pi * x)",
                    colorArgb = TrackPalette.colors[3],
                    timbre = TimbreType.CRYSTAL_TRI,
                    volume = 0.60f,
                    octaveShift = 0,
                    scale = MusicalScale.MAJOR,
                    role = TrackRole.HARMONY
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.ROOM, toneStyle = ToneStyle.CRISP)
        ),
        SonifyProject(
            name = "量子阶梯",
            bpm = 124,
            durationSec = 16f,
            globalScale = MusicalScale.LYDIAN,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "量化步进",
                    formula = "floor(sin(3 * pi * x) * 4) / 4",
                    colorArgb = TrackPalette.colors[2],
                    timbre = TimbreType.HOLLOW_SQUARE,
                    volume = 0.78f,
                    scale = MusicalScale.LYDIAN,
                    gateEnabled = true,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToBrightness = 0.55f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "脉动低频",
                    formula = "floor(cos(2 * pi * x) * 2) / 2",
                    colorArgb = TrackPalette.colors[1],
                    timbre = TimbreType.SUB_BASS,
                    volume = 0.72f,
                    octaveShift = -1,
                    scale = MusicalScale.LYDIAN,
                    role = TrackRole.BASS
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.DRY, toneStyle = ToneStyle.FULL)
        ),
        SonifyProject(
            name = "傅里叶叠加",
            bpm = 104,
            durationSec = 16f,
            globalScale = MusicalScale.NATURAL_MINOR,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "奇次谐波",
                    formula = "0.6 * sin(2 * pi * x) + 0.3 * sin(6 * pi * x) + 0.15 * sin(10 * pi * x)",
                    colorArgb = TrackPalette.colors[4],
                    timbre = TimbreType.WARM_SAW,
                    volume = 0.80f,
                    scale = MusicalScale.NATURAL_MINOR,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, slopeToBrightness = 0.7f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "基频共振",
                    formula = "0.7 * sin(2 * pi * x)",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.PURE_SINE,
                    volume = 0.68f,
                    octaveShift = -1,
                    scale = MusicalScale.NATURAL_MINOR,
                    role = TrackRole.BASS
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.HALL, toneStyle = ToneStyle.WIDE)
        ),
        SonifyProject(
            name = "相位漫游",
            bpm = 96,
            durationSec = 24f,
            globalScale = MusicalScale.PENTATONIC,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "正交正弦",
                    formula = "sin(3 * pi * x)",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.PURE_SINE,
                    volume = 0.76f,
                    pan = -0.35f,
                    scale = MusicalScale.PENTATONIC,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToPan = 0.55f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "正交余弦",
                    formula = "cos(4 * pi * x)",
                    colorArgb = TrackPalette.colors[1],
                    timbre = TimbreType.CRYSTAL_TRI,
                    volume = 0.76f,
                    pan = 0.35f,
                    scale = MusicalScale.PENTATONIC,
                    role = TrackRole.HARMONY,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToPan = -0.55f)
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.EXPANSIVE, toneStyle = ToneStyle.WIDE)
        ),
        SonifyProject(
            name = "极光脉冲",
            bpm = 88,
            durationSec = 24f,
            globalScale = MusicalScale.LYDIAN,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "高斯波包",
                    formula = "exp(-12 * (x - 0.5)^2) * cos(10 * pi * x)",
                    colorArgb = TrackPalette.colors[5],
                    timbre = TimbreType.ANALOG_PAD,
                    volume = 0.84f,
                    scale = MusicalScale.LYDIAN,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToReverb = 0.65f, xToPan = 0.6f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "大气噪声",
                    formula = "0.5 * noise(x * 6) * sin(pi * x)",
                    colorArgb = TrackPalette.colors[2],
                    timbre = TimbreType.BREATH_NOISE,
                    volume = 0.48f,
                    scale = MusicalScale.LYDIAN,
                    role = TrackRole.TEXTURE,
                    mathAnchor = MathAnchorConfig(yToPitch = 0.4f, yToBrightness = 0.7f, yToVolume = 0.5f)
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.EXPANSIVE, toneStyle = ToneStyle.WARM)
        ),
        SonifyProject(
            name = "锯齿潮汐",
            bpm = 128,
            durationSec = 16f,
            globalScale = MusicalScale.NATURAL_MINOR,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "锯齿波列",
                    formula = "0.8 * saw(3 * x)",
                    colorArgb = TrackPalette.colors[3],
                    timbre = TimbreType.WARM_SAW,
                    volume = 0.80f,
                    scale = MusicalScale.NATURAL_MINOR,
                    filter = FilterConfig(FilterType.LPF, 1800f, 0.45f),
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToBrightness = 0.65f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "反向低音",
                    formula = "0.6 * tri(2 * x)",
                    colorArgb = TrackPalette.colors[1],
                    timbre = TimbreType.SUB_BASS,
                    volume = 0.76f,
                    octaveShift = -1,
                    scale = MusicalScale.NATURAL_MINOR,
                    domainRange = DomainRangeWindow(scanMode = DomainScanMode.REVERSE),
                    role = TrackRole.BASS
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.ROOM, toneStyle = ToneStyle.FULL)
        ),
        SonifyProject(
            name = "对数螺旋",
            bpm = 102,
            durationSec = 16f,
            globalScale = MusicalScale.DORIAN,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "对数爬升",
                    formula = "ln(1 + 5 * x) * sin(6 * pi * x) / 1.8",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.GLASS_FM,
                    volume = 0.82f,
                    scale = MusicalScale.DORIAN,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToVolume = 0.4f, slopeToBrightness = 0.5f)
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.HALL, toneStyle = ToneStyle.CRISP)
        ),
        SonifyProject(
            name = "双曲共振",
            bpm = 112,
            durationSec = 16f,
            globalScale = MusicalScale.MAJOR,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "双曲正切",
                    formula = "tanh(3 * sin(2 * pi * x))",
                    colorArgb = TrackPalette.colors[1],
                    timbre = TimbreType.PLUCK_STRING,
                    volume = 0.82f,
                    scale = MusicalScale.MAJOR,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, slopeToBrightness = 0.65f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "倍频泛音",
                    formula = "0.45 * cos(4 * pi * x)",
                    colorArgb = TrackPalette.colors[4],
                    timbre = TimbreType.BELL_ADDITIVE,
                    volume = 0.58f,
                    octaveShift = 1,
                    scale = MusicalScale.MAJOR,
                    role = TrackRole.HARMONY
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.ROOM, toneStyle = ToneStyle.WARM)
        ),
        SonifyProject(
            name = "折返镜像",
            bpm = 120,
            durationSec = 16f,
            globalScale = MusicalScale.PENTATONIC,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "折叠正弦",
                    formula = "1.6 * sin(3 * pi * x)",
                    colorArgb = TrackPalette.colors[2],
                    timbre = TimbreType.CRYSTAL_TRI,
                    volume = 0.84f,
                    scale = MusicalScale.PENTATONIC,
                    domainRange = DomainRangeWindow(
                        domainStart = 0.1f,
                        domainEnd = 0.9f,
                        rangeMin = -0.8f,
                        rangeMax = 0.8f,
                        scanMode = DomainScanMode.PING_PONG,
                        overflowMode = RangeOverflowMode.FOLD
                    ),
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToBrightness = 0.5f, xToPan = 0.5f)
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.HALL, toneStyle = ToneStyle.CRISP)
        ),
        SonifyProject(
            name = "随机分形",
            bpm = 100,
            durationSec = 20f,
            globalScale = MusicalScale.DORIAN,
            tracks = listOf(
                SonifyTrack(
                    id = "t1",
                    name = "分形噪声",
                    formula = "0.55 * noise(x * 6) + 0.3 * sin(4 * pi * x)",
                    colorArgb = TrackPalette.colors[5],
                    timbre = TimbreType.GLASS_FM,
                    volume = 0.80f,
                    scale = MusicalScale.DORIAN,
                    mathAnchor = MathAnchorConfig(yToPitch = 1.0f, yToReverb = 0.45f, slopeToBrightness = 0.55f)
                ),
                SonifyTrack(
                    id = "t2",
                    name = "稳定脉动",
                    formula = "0.5 * sin(2 * pi * x)",
                    colorArgb = TrackPalette.colors[0],
                    timbre = TimbreType.SUB_BASS,
                    volume = 0.66f,
                    octaveShift = -1,
                    scale = MusicalScale.DORIAN,
                    role = TrackRole.BASS
                )
            ),
            masterBus = MasterBusConfig(spacePreset = SpacePreset.EXPANSIVE, toneStyle = ToneStyle.WIDE)
        )
    )
}
