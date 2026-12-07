package com.example.data

import com.example.model.AdsrEnvelope
import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.FilterConfig
import com.example.model.FilterType
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.MasterBusConfig
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.SpacePreset
import com.example.model.TimbreType
import com.example.model.TimelineSection
import com.example.model.ToneStyle
import com.example.model.TrackPalette
import com.example.model.TrackRole

/**
 * Pure-Kotlin JSON serializer/deserializer for SonifyProject.
 * Compatible with v1, v2, and v3 project files and runnable in pure JVM unit tests.
 */
object ProjectSerialization {

    fun toJson(project: SonifyProject): String {
        val sb = StringBuilder(2048)
        sb.append("{\n")
        sb.append("  \"version\": ").append(project.version).append(",\n")
        sb.append("  \"name\": ").append(quote(project.name)).append(",\n")
        sb.append("  \"bpm\": ").append(project.bpm).append(",\n")
        sb.append("  \"durationSec\": ").append(project.durationSec).append(",\n")
        sb.append("  \"globalScale\": ").append(quote(project.globalScale.name)).append(",\n")
        sb.append("  \"loopSectionOnly\": ").append(project.loopSectionOnly).append(",\n")
        sb.append("  \"activeTrackIndex\": ").append(project.activeTrackIndex).append(",\n")
        sb.append("  \"activeSectionIndex\": ").append(project.activeSectionIndex).append(",\n")

        sb.append("  \"masterBus\": ")
        appendMasterBus(sb, project.masterBus)
        sb.append(",\n")

        sb.append("  \"sections\": [")
        project.sections.forEachIndexed { i, sec ->
            if (i > 0) sb.append(",")
            sb.append("{\"id\":").append(quote(sec.id))
                .append(",\"name\":").append(quote(sec.name))
                .append(",\"startSec\":").append(sec.startSec)
                .append(",\"endSec\":").append(sec.endSec)
            if (sec.tracks.isNotEmpty()) {
                sb.append(",\"tracks\":[")
                sec.tracks.take(MAX_TRACKS_PER_SECTION).forEachIndexed { tIdx, t ->
                    if (tIdx > 0) sb.append(",")
                    appendTrack(sb, t)
                }
                sb.append("]")
            }
            sb.append("}")
        }
        sb.append("],\n")

        sb.append("  \"tracks\": [\n")
        project.tracks.forEachIndexed { idx, track ->
            if (idx > 0) sb.append(",\n")
            sb.append("    ")
            appendTrack(sb, track)
        }
        sb.append("\n  ]\n}")
        return sb.toString()
    }

    private fun appendMasterBus(sb: StringBuilder, m: MasterBusConfig) {
        sb.append("{")
            .append("\"spacePreset\":").append(quote(m.spacePreset.name)).append(",")
            .append("\"toneStyle\":").append(quote(m.toneStyle.name)).append(",")
            .append("\"reverbMix\":").append(m.reverbMix).append(",")
            .append("\"reverbDecay\":").append(m.reverbDecay).append(",")
            .append("\"delayMix\":").append(m.delayMix).append(",")
            .append("\"delayTimeMs\":").append(m.delayTimeMs).append(",")
            .append("\"eqLowDb\":").append(m.eqLowDb).append(",")
            .append("\"eqMidDb\":").append(m.eqMidDb).append(",")
            .append("\"eqHighDb\":").append(m.eqHighDb).append(",")
            .append("\"limiterEnabled\":").append(m.limiterEnabled).append(",")
            .append("\"xyX\":").append(m.xyX).append(",")
            .append("\"xyY\":").append(m.xyY)
            .append("}")
    }

    private fun appendTrack(sb: StringBuilder, t: SonifyTrack) {
        sb.append("{")
            .append("\"id\":").append(quote(t.id)).append(",")
            .append("\"name\":").append(quote(t.name)).append(",")
            .append("\"formula\":").append(quote(t.formula)).append(",")
            .append("\"colorArgb\":").append(t.colorArgb).append(",")
            .append("\"timbre\":").append(quote(t.timbre.name)).append(",")
            .append("\"volume\":").append(t.volume).append(",")
            .append("\"pan\":").append(t.pan).append(",")
            .append("\"octaveShift\":").append(t.octaveShift).append(",")
            .append("\"scale\":").append(quote(t.scale.name)).append(",")
            .append("\"role\":").append(quote(t.role.name)).append(",")
            .append("\"muted\":").append(t.muted).append(",")
            .append("\"solo\":").append(t.solo).append(",")
            .append("\"reverbSend\":").append(t.reverbSend).append(",")
            .append("\"gateEnabled\":").append(t.gateEnabled).append(",")
            .append("\"gatePattern\":[").append(t.gatePattern.joinToString(",")).append("],")
            .append("\"adsr\":{")
            .append("\"attackSec\":").append(t.adsr.attackSec).append(",")
            .append("\"decaySec\":").append(t.adsr.decaySec).append(",")
            .append("\"sustainLevel\":").append(t.adsr.sustainLevel).append(",")
            .append("\"releaseSec\":").append(t.adsr.releaseSec)
            .append("},")
            .append("\"filter\":{")
            .append("\"type\":").append(quote(t.filter.type.name)).append(",")
            .append("\"cutoffHz\":").append(t.filter.cutoffHz).append(",")
            .append("\"resonance\":").append(t.filter.resonance)
            .append("},")
            .append("\"domainRange\":{")
            .append("\"domainStart\":").append(t.domainRange.domainStart).append(",")
            .append("\"domainEnd\":").append(t.domainRange.domainEnd).append(",")
            .append("\"rangeMin\":").append(t.domainRange.rangeMin).append(",")
            .append("\"rangeMax\":").append(t.domainRange.rangeMax).append(",")
            .append("\"scanMode\":").append(quote(t.domainRange.scanMode.name)).append(",")
            .append("\"overflowMode\":").append(quote(t.domainRange.overflowMode.name))
            .append("},")
            .append("\"mathAnchor\":{")
            .append("\"yToPitch\":").append(t.mathAnchor.yToPitch).append(",")
            .append("\"yToVolume\":").append(t.mathAnchor.yToVolume).append(",")
            .append("\"yToBrightness\":").append(t.mathAnchor.yToBrightness).append(",")
            .append("\"yToPan\":").append(t.mathAnchor.yToPan).append(",")
            .append("\"yToReverb\":").append(t.mathAnchor.yToReverb).append(",")
            .append("\"slopeToBrightness\":").append(t.mathAnchor.slopeToBrightness).append(",")
            .append("\"xToPan\":").append(t.mathAnchor.xToPan)
            .append("},")
            .append("\"sculptOffsets\":[").append(t.sculptOffsets.joinToString(",")).append("]")
            .append("}")
    }

    @Suppress("UNCHECKED_CAST")
    fun fromJson(rawJson: String): Result<SonifyProject> = runCatching {
        val root = MiniJsonParser(rawJson).parse() as? Map<String, Any?>
            ?: error("根对象不是合法 JSON 对象")

        val version = root.int("version", 1)
        val name = root.str("name", "未命名工程")
        val bpm = root.int("bpm", 108).coerceIn(40, 220)
        val durationSec = root.float("durationSec", 16f).coerceIn(4f, 180f)
        val globalScale = enumOrDefault(root.str("globalScale", "PENTATONIC"), MusicalScale.PENTATONIC)
        val loopSectionOnly = root.bool("loopSectionOnly", false)

        val masterMap = root["masterBus"] as? Map<String, Any?>
        val masterBus = if (masterMap != null) {
            MasterBusConfig(
                spacePreset = enumOrDefault(masterMap.str("spacePreset", "ROOM"), SpacePreset.ROOM),
                toneStyle = enumOrDefault(masterMap.str("toneStyle", "CRISP"), ToneStyle.CRISP),
                reverbMix = masterMap.float("reverbMix", 0.22f).coerceIn(0f, 1f),
                reverbDecay = masterMap.float("reverbDecay", 0.45f).coerceIn(0.1f, 0.95f),
                delayMix = masterMap.float("delayMix", 0.12f).coerceIn(0f, 1f),
                delayTimeMs = masterMap.float("delayTimeMs", 240f).coerceIn(60f, 800f),
                eqLowDb = masterMap.float("eqLowDb", 0f).coerceIn(-12f, 12f),
                eqMidDb = masterMap.float("eqMidDb", 0f).coerceIn(-12f, 12f),
                eqHighDb = masterMap.float("eqHighDb", 1.5f).coerceIn(-12f, 12f),
                limiterEnabled = masterMap.bool("limiterEnabled", true),
                xyX = masterMap.float("xyX", 0.5f).coerceIn(0f, 1f),
                xyY = masterMap.float("xyY", 0.65f).coerceIn(0f, 1f)
            )
        } else {
            MasterBusConfig()
        }

        fun parseTrackList(rawList: List<Any?>?, fallbackPrefix: String): List<SonifyTrack> {
            return rawList?.take(MAX_TRACKS_PER_SECTION)?.mapIndexedNotNull { idx, item ->
                val m = item as? Map<String, Any?> ?: return@mapIndexedNotNull null
                val adsrMap = m["adsr"] as? Map<String, Any?>
                val filterMap = m["filter"] as? Map<String, Any?>
                val drMap = m["domainRange"] as? Map<String, Any?>
                val maMap = m["mathAnchor"] as? Map<String, Any?>

                val gateList = (m["gatePattern"] as? List<Any?>)?.map { it == true }
                    ?.takeIf { it.size == 16 } ?: List(16) { it % 2 == 0 }
                val sculptList = (m["sculptOffsets"] as? List<Any?>)?.map { (it as? Number)?.toFloat() ?: 0f }
                    ?.takeIf { it.size == 16 } ?: List(16) { 0f }

                SonifyTrack(
                    id = m.str("id", "${fallbackPrefix}_${idx + 1}"),
                    name = m.str("name", "轨道 ${idx + 1}"),
                    formula = m.str("formula", "sin(2 * pi * x)"),
                    colorArgb = m.long("colorArgb", TrackPalette.colorForIndex(idx)),
                    timbre = enumOrDefault(m.str("timbre", "PURE_SINE"), TimbreType.PURE_SINE),
                    volume = m.float("volume", 0.8f).coerceIn(0f, 1f),
                    pan = m.float("pan", 0f).coerceIn(-1f, 1f),
                    octaveShift = m.int("octaveShift", 0).coerceIn(-2, 2),
                    scale = enumOrDefault(m.str("scale", globalScale.name), globalScale),
                    role = enumOrDefault(m.str("role", "MELODY"), TrackRole.MELODY),
                    muted = m.bool("muted", false),
                    solo = m.bool("solo", false),
                    reverbSend = m.float("reverbSend", 0.2f).coerceIn(0f, 1f),
                    gateEnabled = m.bool("gateEnabled", false),
                    gatePattern = gateList,
                    adsr = if (adsrMap != null) AdsrEnvelope(
                        attackSec = adsrMap.float("attackSec", 0.02f).coerceIn(0.005f, 1.5f),
                        decaySec = adsrMap.float("decaySec", 0.18f).coerceIn(0.01f, 2f),
                        sustainLevel = adsrMap.float("sustainLevel", 0.72f).coerceIn(0f, 1f),
                        releaseSec = adsrMap.float("releaseSec", 0.28f).coerceIn(0.01f, 3f)
                    ) else AdsrEnvelope(),
                    filter = if (filterMap != null) FilterConfig(
                        type = enumOrDefault(filterMap.str("type", "BYPASS"), FilterType.BYPASS),
                        cutoffHz = filterMap.float("cutoffHz", 2500f).coerceIn(80f, 18000f),
                        resonance = filterMap.float("resonance", 0.25f).coerceIn(0f, 0.95f)
                    ) else FilterConfig(),
                    // Backward compatibility: v1/v2 projects lack domainRange & mathAnchor -> defaults
                    domainRange = if (drMap != null) DomainRangeWindow(
                        domainStart = drMap.float("domainStart", 0f),
                        domainEnd = drMap.float("domainEnd", 1f),
                        rangeMin = drMap.float("rangeMin", -1f),
                        rangeMax = drMap.float("rangeMax", 1f),
                        scanMode = enumOrDefault(drMap.str("scanMode", "FORWARD"), DomainScanMode.FORWARD),
                        overflowMode = enumOrDefault(drMap.str("overflowMode", "CLAMP"), RangeOverflowMode.CLAMP)
                    ).clamped() else DomainRangeWindow(),
                    mathAnchor = if (maMap != null) MathAnchorConfig(
                        yToPitch = maMap.float("yToPitch", 1.0f),
                        yToVolume = maMap.float("yToVolume", 0f),
                        yToBrightness = maMap.float("yToBrightness", 0f),
                        yToPan = maMap.float("yToPan", 0f),
                        yToReverb = maMap.float("yToReverb", 0f),
                        slopeToBrightness = maMap.float("slopeToBrightness", 0f),
                        xToPan = maMap.float("xToPan", 0f)
                    ).clamped() else MathAnchorConfig(),
                    sculptOffsets = sculptList
                )
            } ?: emptyList()
        }

        val rawSections = root["sections"] as? List<Any?>
        val sections = rawSections?.mapIndexedNotNull { idx, item ->
            val m = item as? Map<String, Any?> ?: return@mapIndexedNotNull null
            val secId = m.str("id", "sec_$idx")
            val secTracks = parseTrackList(m["tracks"] as? List<Any?>, "${secId}_t")
            TimelineSection(
                id = secId,
                name = m.str("name", "段落 ${idx + 1}"),
                startSec = m.float("startSec", 0f),
                endSec = m.float("endSec", durationSec),
                tracks = secTracks
            ).clamped(durationSec)
        }?.takeIf { it.isNotEmpty() } ?: SonifyProject.defaultSections(durationSec)

        val rawTracks = root["tracks"] as? List<Any?> ?: emptyList()
        val parsedRootTracks = parseTrackList(rawTracks, "track").ifEmpty {
            listOf(
                SonifyTrack(
                    id = "track_1",
                    name = "轨道 1",
                    formula = "sin(2 * pi * x)",
                    colorArgb = TrackPalette.colors[0]
                )
            )
        }

        val activeSecIdx = root.int("activeSectionIndex", 0).coerceIn(0, sections.lastIndex)
        val effectiveTracks = sections[activeSecIdx].tracks.ifEmpty { parsedRootTracks }
        val activeTrackIdx = root.int("activeTrackIndex", 0).coerceIn(0, effectiveTracks.lastIndex)

        SonifyProject(
            version = maxOf(version, 3),
            name = name,
            bpm = bpm,
            durationSec = durationSec,
            globalScale = globalScale,
            loopSectionOnly = loopSectionOnly,
            tracks = effectiveTracks,
            sections = sections,
            masterBus = masterBus,
            activeTrackIndex = activeTrackIdx,
            activeSectionIndex = activeSecIdx
        )
    }

    private fun quote(s: String): String {
        val escaped = buildString(s.length + 2) {
            append('"')
            for (c in s) {
                when (c) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(c)
                }
            }
            append('"')
        }
        return escaped
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default

    private fun Map<String, Any?>.str(key: String, default: String): String =
        (this[key] as? String) ?: default

    private fun Map<String, Any?>.int(key: String, default: Int): Int =
        (this[key] as? Number)?.toInt() ?: default

    private fun Map<String, Any?>.long(key: String, default: Long): Long =
        (this[key] as? Number)?.toLong() ?: default

    private fun Map<String, Any?>.float(key: String, default: Float): Float =
        (this[key] as? Number)?.toFloat() ?: default

    private fun Map<String, Any?>.bool(key: String, default: Boolean): Boolean =
        (this[key] as? Boolean) ?: default

    private class MiniJsonParser(private val src: String) {
        private var i = 0

        fun parse(): Any? {
            skipWs()
            return parseValue()
        }

        private fun skipWs() {
            while (i < src.length && src[i].isWhitespace()) i++
        }

        private fun parseValue(): Any? {
            skipWs()
            if (i >= src.length) error("意外结束")
            return when (src[i]) {
                '{' -> parseObject()
                '[' -> parseArray()
                '"' -> parseString()
                't' -> { expect("true"); true }
                'f' -> { expect("false"); false }
                'n' -> { expect("null"); null }
                else -> parseNumber()
            }
        }

        private fun expect(lit: String) {
            if (!src.startsWith(lit, i)) error("JSON 字面量错误")
            i += lit.length
        }

        private fun parseObject(): Map<String, Any?> {
            i++ // '{'
            skipWs()
            val map = linkedMapOf<String, Any?>()
            if (i < src.length && src[i] == '}') {
                i++
                return map
            }
            while (i < src.length) {
                skipWs()
                val key = parseString()
                skipWs()
                if (i >= src.length || src[i] != ':') error("缺少冒号")
                i++
                val value = parseValue()
                map[key] = value
                skipWs()
                if (i < src.length && src[i] == ',') {
                    i++
                } else if (i < src.length && src[i] == '}') {
                    i++
                    return map
                } else {
                    error("对象格式错误")
                }
            }
            error("未闭合的对象")
        }

        private fun parseArray(): List<Any?> {
            i++ // '['
            skipWs()
            val list = mutableListOf<Any?>()
            if (i < src.length && src[i] == ']') {
                i++
                return list
            }
            while (i < src.length) {
                list.add(parseValue())
                skipWs()
                if (i < src.length && src[i] == ',') {
                    i++
                } else if (i < src.length && src[i] == ']') {
                    i++
                    return list
                } else {
                    error("数组格式错误")
                }
            }
            error("未闭合的数组")
        }

        private fun parseString(): String {
            if (src[i] != '"') error("缺少引号")
            i++
            val sb = StringBuilder()
            while (i < src.length) {
                val c = src[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (i >= src.length) error("转义不完整")
                        when (val esc = src[i++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(i, (i + 4).coerceAtMost(src.length))
                                sb.append(hex.toInt(16).toChar())
                                i += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(c)
                }
            }
            error("未闭合的字符串")
        }

        private fun parseNumber(): Number {
            val start = i
            if (i < src.length && src[i] == '-') i++
            while (i < src.length && (src[i].isDigit() || src[i] == '.' || src[i] == 'e' || src[i] == 'E' || src[i] == '+' || src[i] == '-')) {
                if ((src[i] == '+' || src[i] == '-') && i > start && src[i - 1] != 'e' && src[i - 1] != 'E') break
                i++
            }
            val token = src.substring(start, i)
            return if ('.' in token || 'e' in token || 'E' in token) {
                token.toDouble()
            } else {
                token.toLongOrNull() ?: token.toDouble()
            }
        }
    }
}
