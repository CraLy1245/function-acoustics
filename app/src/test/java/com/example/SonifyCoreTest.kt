package com.example

import com.example.ai.AiArrangementProposal
import com.example.ai.AiProtocol
import com.example.ai.AiProviderPresets
import com.example.ai.OpenAiMixerClient
import com.example.audio.AudioEngine
import com.example.audio.SonifyDspMath
import com.example.data.ProjectSerialization
import com.example.math.MathParser
import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.FilterType
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import com.example.model.SonifyPresets
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.TimbreType
import com.example.model.TimelineSection
import com.example.model.TrackPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class SonifyCoreTest {

    @Test
    fun mathParserEvaluatesStandardAndImplicitMultiplication() {
        val compiled = MathParser.compile("2sin(pi * x) + 0.5")
        assertTrue(compiled.isValid)
        assertEquals(2.5f, compiled.evaluate(0.5), 1e-3f)
        assertEquals(0.5f, compiled.evaluate(0.0), 1e-3f)
    }

    @Test
    fun mathParserExtractsAndReplacesNumericSpans() {
        val src = "0.75 * sin(2 * pi * x)"
        val spans = MathParser.extractNumericSpans(src)
        assertEquals(2, spans.size)
        assertEquals(0.75, spans[0].value, 1e-4)
        assertEquals(2.0, spans[1].value, 1e-4)

        val updated = MathParser.replaceNumericSpan(src, spans[1], 4.5)
        assertEquals("0.75 * sin(4.5 * pi * x)", updated)
    }

    @Test
    fun domainScanModesMapProgressAccurately() {
        assertEquals(0.25f, SonifyDspMath.mapDomainScan(0.25f, DomainScanMode.FORWARD), 1e-4f)
        assertEquals(0.75f, SonifyDspMath.mapDomainScan(0.25f, DomainScanMode.REVERSE), 1e-4f)
        assertEquals(0.50f, SonifyDspMath.mapDomainScan(0.25f, DomainScanMode.PING_PONG), 1e-4f)
        assertEquals(0.50f, SonifyDspMath.mapDomainScan(0.75f, DomainScanMode.PING_PONG), 1e-4f)
    }

    @Test
    fun rangeOverflowModesClampFoldWrapAndHandleNaN() {
        val clampWin = DomainRangeWindow(rangeMin = -1f, rangeMax = 1f, overflowMode = RangeOverflowMode.CLAMP)
        assertEquals(1.0f, SonifyDspMath.normalizeRange(2.5f, clampWin), 1e-4f)
        assertEquals(0.5f, SonifyDspMath.normalizeRange(Float.NaN, clampWin), 1e-4f)

        val wrapWin = clampWin.copy(overflowMode = RangeOverflowMode.WRAP)
        // y = 1.5 -> v = (1.5 - (-1)) / 2 = 1.25 -> wrap = 0.25
        assertEquals(0.25f, SonifyDspMath.normalizeRange(1.5f, wrapWin), 1e-4f)

        val foldWin = clampWin.copy(overflowMode = RangeOverflowMode.FOLD)
        // v = 1.25 -> fold reflects back from 1.0 to 0.75
        assertEquals(0.75f, SonifyDspMath.normalizeRange(1.5f, foldWin), 1e-4f)
    }

    @Test
    fun mathAnchorModulationActivatesAutoLpfAndRespectsBounds() {
        val window = DomainRangeWindow(domainStart = 0.2f, domainEnd = 0.8f, rangeMin = -1f, rangeMax = 1f)
        val anchor = MathAnchorConfig(
            yToPitch = 1.0f,
            yToVolume = 0.8f,
            yToBrightness = 0.5f,
            yToPan = 0.5f,
            yToReverb = 0.6f,
            slopeToBrightness = 0.5f,
            xToPan = 0.5f
        )

        val mod = SonifyDspMath.computeModulatedParams(
            u = 1.0f,
            y = 1.0f,
            absSlope = 4.0f,
            window = window,
            anchor = anchor,
            baseFilterType = FilterType.BYPASS,
            baseCutoffHz = 2500f,
            basePan = 0f,
            baseReverbSend = 0.2f
        )

        // When BYPASS + brightness anchor active -> auto activates soft LPF at 2500Hz center
        assertEquals(FilterType.LPF, mod.effectiveFilterType)
        assertTrue(mod.effectiveCutoffHz in 80f..18000f)
        assertTrue(mod.effectiveCutoffHz > 2500f)
        assertEquals(1.0f, mod.volumeMultiplier, 1e-3f)
        assertEquals(1.0f, mod.effectivePan, 1e-3f)
        assertTrue(mod.effectiveReverbSend in 0f..1f)
        assertEquals(0.8f, mod.uEffective, 1e-4f)
    }

    @Test
    fun projectSerializationRoundTripsV3AndSupportsLegacyV1Json() {
        val original = SonifyPresets.all.first()
        val json = ProjectSerialization.toJson(original)
        val decoded = ProjectSerialization.fromJson(json).getOrThrow()
        assertEquals(original.name, decoded.name)
        assertEquals(original.bpm, decoded.bpm)
        assertEquals(original.tracks.size, decoded.tracks.size)
        assertEquals(original.tracks[0].formula, decoded.tracks[0].formula)
        assertEquals(original.tracks[0].mathAnchor, decoded.tracks[0].mathAnchor)

        // Simulate legacy v1 JSON lacking domainRange, mathAnchor, sections, masterBus
        val legacyV1 = """
            {
              "version": 1,
              "name": "旧版工程",
              "bpm": 100,
              "tracks": [
                {
                  "id": "legacy_1",
                  "name": "老轨道",
                  "formula": "sin(2 * pi * x)"
                }
              ]
            }
        """.trimIndent()
        val migrated = ProjectSerialization.fromJson(legacyV1).getOrThrow()
        assertEquals("旧版工程", migrated.name)
        assertEquals(1, migrated.tracks.size)
        assertEquals(DomainScanMode.FORWARD, migrated.tracks[0].domainRange.scanMode)
        assertEquals(RangeOverflowMode.CLAMP, migrated.tracks[0].domainRange.overflowMode)
        assertEquals(1.0f, migrated.tracks[0].mathAnchor.yToPitch, 1e-4f)
    }

    @Test
    fun allTwelveBuiltInPresetsCompileAndEvaluateFinitely() {
        assertEquals(12, SonifyPresets.all.size)
        for (preset in SonifyPresets.all) {
            assertTrue("Preset ${preset.name} must have tracks", preset.tracks.isNotEmpty())
            for (track in preset.tracks) {
                val compiled = MathParser.compile(track.formula)
                assertTrue("Formula failed in ${preset.name}: ${track.formula}", compiled.isValid)
                for (i in 0..20) {
                    val x = i / 20.0
                    val y = compiled.evaluate(x)
                    assertTrue("Non-finite y in ${preset.name} at x=$x", y.isFinite())
                }
            }
        }
    }

    @Test
    fun aiSafetyValidatorClampsOutOfRangeValuesAndStripsEmojis() {
        val base = SonifyPresets.all.first()
        val unsafeTrack = base.tracks.first().copy(
            formula = "invalid(((",
            domainRange = DomainRangeWindow(domainStart = 0.99f, domainEnd = 0.1f, rangeMin = 5f, rangeMax = 2f),
            mathAnchor = MathAnchorConfig(yToPitch = 9.0f, yToBrightness = -5.0f)
        )
        val raw = AiArrangementProposal(
            prompt = "test",
            summary = "已优化音色效果 🎵✨",
            changeHighlights = listOf("增加混响 🔥"),
            proposedProject = base.copy(tracks = listOf(unsafeTrack))
        )
        val clean = OpenAiMixerClient.sanitizeAndValidateProposal(base, raw)
        assertFalse(clean.summary.contains("🎵"))
        assertFalse(clean.summary.contains("✨"))
        val t = clean.proposedProject.tracks.first()
        assertEquals(base.tracks.first().formula, t.formula) // Reverted invalid formula safely
        assertTrue(t.domainRange.domainEnd - t.domainRange.domainStart >= 0.049f)
        assertTrue(t.domainRange.rangeMax - t.domainRange.rangeMin >= 0.099f)
        assertEquals(1.0f, t.mathAnchor.yToPitch, 1e-4f)
        assertEquals(-1.0f, t.mathAnchor.yToBrightness, 1e-4f)
    }

    @Test
    fun pitchQuantizationStaysWithinAudibleBounds() {
        val lowHz = SonifyDspMath.pitchNormToFrequencyHz(0f, -2, MusicalScale.PENTATONIC)
        val highHz = SonifyDspMath.pitchNormToFrequencyHz(1f, 2, MusicalScale.MAJOR)
        assertTrue(lowHz >= 30f && lowHz < highHz)
        assertTrue(highHz < 5000f)
        assertTrue(abs(PI - 3.14159) < 0.001)
    }

    @Test
    fun aiBaseUrlValidationEnforcesHttpsForRemoteAndAllowsLocalDev() {
        assertEquals(
            "https://api.openai.com/v1",
            OpenAiMixerClient.normalizeAndValidateBaseUrl("  https://api.openai.com/v1/// ")
        )
        assertEquals(
            "http://127.0.0.1:11434/v1",
            OpenAiMixerClient.normalizeAndValidateBaseUrl("http://127.0.0.1:11434/v1/")
        )
        var threw = false
        try {
            OpenAiMixerClient.normalizeAndValidateBaseUrl("http://api.example.com/v1")
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Remote HTTP endpoint must be rejected", threw)
    }

    @Test
    fun aiClientParsesModelListsAndAssistantResponsesForOpenAiAndAnthropic() {
        val openAiModelsJson = """{"object":"list","data":[{"id":"gpt-4o"},{"id":"gpt-4o-mini"},{"id":"gpt-4o"}]}"""
        assertEquals(listOf("gpt-4o", "gpt-4o-mini"), OpenAiMixerClient.parseModelListJson(openAiModelsJson))

        val proxyModelsJson = """{"models":[{"name":"models/deepseek-chat"},{"name":"qwen-plus"}]}"""
        assertEquals(listOf("deepseek-chat", "qwen-plus"), OpenAiMixerClient.parseModelListJson(proxyModelsJson))

        val openAiResp = """{"choices":[{"message":{"role":"assistant","content":"{\"summary\":\"OK\"}"}}]}"""
        assertEquals(
            "{\"summary\":\"OK\"}",
            OpenAiMixerClient.extractAssistantContent(AiProtocol.OPENAI_COMPATIBLE, openAiResp)
        )

        val anthropicResp = """{"content":[{"type":"text","text":"{\"summary\":\"Claude OK\"}"}]}"""
        assertEquals(
            "{\"summary\":\"Claude OK\"}",
            OpenAiMixerClient.extractAssistantContent(AiProtocol.ANTHROPIC, anthropicResp)
        )

        assertTrue(AiProviderPresets.all.any { it.protocol == AiProtocol.OPENAI_COMPATIBLE })
        assertTrue(AiProviderPresets.all.any { it.protocol == AiProtocol.ANTHROPIC })
    }

    @Test
    fun aiArrangementJsonMergesV3FieldsAndClampsOutOfRangeParams() {
        val baseline = SonifyPresets.all.first()
        val fencedJson = """
            ```json
            {
              "summary": "生成对称往返旋律",
              "changeHighlights": ["更新曲线为对称余弦", "启用往返扫描模式"],
              "bpm": 124,
              "globalScale": "DORIAN",
              "spacePreset": "CATHEDRAL",
              "tracks": [
                {
                  "name": "对称主轨",
                  "formula": "0.8 * cos(2 * pi * x)",
                  "timbre": "GLASS_FM",
                  "volume": 1.5,
                  "domainRange": {
                    "domainStart": 0.1,
                    "domainEnd": 0.9,
                    "rangeMin": -1.0,
                    "rangeMax": 1.0,
                    "scanMode": "PING_PONG",
                    "overflowMode": "FOLD"
                  },
                  "mathAnchor": {
                    "yToPitch": 1.0,
                    "slopeToBrightness": 0.65,
                    "xToPan": 0.4
                  }
                }
              ]
            }
            ```
        """.trimIndent()

        val parsed = OpenAiMixerClient.parseArrangementResponseJson(
            baseline = baseline,
            instruction = "生成对称往返旋律",
            rawContent = fencedJson,
            modelUsed = "deepseek-chat"
        )
        val clean = OpenAiMixerClient.sanitizeAndValidateProposal(baseline, parsed)
        assertEquals("deepseek-chat", clean.modelUsed)
        assertEquals(124, clean.proposedProject.bpm)
        assertEquals(MusicalScale.DORIAN, clean.proposedProject.globalScale)
        val t = clean.proposedProject.tracks.first()
        assertEquals("0.8 * cos(2 * pi * x)", t.formula)
        assertEquals(1.0f, t.volume, 1e-4f)
        assertEquals(DomainScanMode.PING_PONG, t.domainRange.scanMode)
        assertEquals(RangeOverflowMode.FOLD, t.domainRange.overflowMode)
        assertEquals(0.65f, t.mathAnchor.slopeToBrightness, 1e-4f)
    }

    @Test
    fun customSectionsSupportUpToTenFunctionsEachAndRoundTripJson() {
        assertEquals(10, MAX_TRACKS_PER_SECTION)
        assertTrue(TrackPalette.colors.size >= 10)

        val tenTracks = (0 until 10).map { idx ->
            SonifyTrack(
                id = "s1_t$idx",
                name = "函数 ${idx + 1}",
                formula = "0.7 * sin(${idx + 1} * pi * x)",
                colorArgb = TrackPalette.colorForIndex(idx),
                timbre = TimbreType.entries[idx % TimbreType.entries.size]
            )
        }
        val twoTracks = (0 until 2).map { idx ->
            SonifyTrack(
                id = "s2_t$idx",
                name = "尾声函数 ${idx + 1}",
                formula = "0.5 * cos(${idx + 2} * pi * x)",
                colorArgb = TrackPalette.colorForIndex(idx)
            )
        }
        val sec1 = TimelineSection("custom_1", "密集前奏", 0f, 2.5f, tenTracks)
        val sec2 = TimelineSection("custom_2", "自定义尾声", 2.5f, 4.0f, twoTracks)
        val proj = SonifyProject(
            name = "十函数多时段测试",
            durationSec = 4.0f,
            tracks = tenTracks,
            sections = listOf(sec1, sec2),
            activeSectionIndex = 0
        )

        assertEquals(listOf("custom_1"), proj.sectionsCoveringTime(1.2f).map { it.id })
        assertEquals(listOf("custom_2"), proj.sectionsCoveringTime(3.2f).map { it.id })
        assertEquals(10, proj.tracksForSection(0).size)
        assertEquals(2, proj.tracksForSection(1).size)

        // Clamping caps excessive tracks at 10
        val clamped = sec1.copy(tracks = tenTracks + twoTracks).clamped(4.0f)
        assertEquals(10, clamped.tracks.size)

        // JSON serialization preserves custom segment boundaries & all 10 tracks
        val json = ProjectSerialization.toJson(proj)
        val decoded = ProjectSerialization.fromJson(json).getOrThrow()
        assertEquals(2, decoded.sections.size)
        assertEquals("密集前奏", decoded.sections[0].name)
        assertEquals(2.5f, decoded.sections[0].endSec, 1e-3f)
        assertEquals(10, decoded.sections[0].tracks.size)
        assertEquals(2, decoded.sections[1].tracks.size)

        // Offline renderer handles 10 simultaneous voices across custom sections cleanly
        val pcm = AudioEngine().renderOfflinePcm(decoded)
        assertEquals(4 * AudioEngine.SAMPLE_RATE * 2, pcm.size)
        assertTrue("Rendered PCM should contain audible energy", pcm.any { it != 0.toShort() })
    }
}
