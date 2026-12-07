package com.example.audio

import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.FilterType
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.tanh

data class ModulatedVoiceParams(
    val uEffective: Float,
    val xCentered: Float,
    val yNormalized: Float,
    val yCentered: Float,
    val slopeCompressed: Float,
    val pitchNorm: Float,
    val volumeMultiplier: Float,
    val effectiveFilterType: FilterType,
    val effectiveCutoffHz: Float,
    val effectivePan: Float,
    val effectiveReverbSend: Float
)

/**
 * First-order one-pole low-pass parameter smoother preventing zipper noise.
 */
class OnePoleSmoother(initial: Float = 0f, private val coeff: Float = 0.015f) {
    var current: Float = initial
        private set

    fun next(target: Float): Float {
        if (!target.isFinite()) return current
        current += (target - current) * coeff
        return current
    }

    fun reset(value: Float) {
        current = if (value.isFinite()) value else 0f
    }
}

/**
 * Pure Kotlin DSP math kernel strictly matching the V3.1 specification (Section 3.2).
 */
object SonifyDspMath {

    fun mapDomainScan(u: Float, scanMode: DomainScanMode): Float {
        val clampedU = if (u.isFinite()) u.coerceIn(0f, 1f) else 0f
        return when (scanMode) {
            DomainScanMode.FORWARD -> clampedU
            DomainScanMode.REVERSE -> 1f - clampedU
            DomainScanMode.PING_PONG -> if (clampedU < 0.5f) 2f * clampedU else 2f * (1f - clampedU)
        }
    }

    fun mapEffectiveDomain(u: Float, window: DomainRangeWindow): Pair<Float, Float> {
        val safeWindow = window.clamped()
        val uScan = mapDomainScan(u, safeWindow.scanMode)
        val uEff = safeWindow.domainStart + uScan * (safeWindow.domainEnd - safeWindow.domainStart)
        val xCentered = (2f * uScan - 1f).coerceIn(-1f, 1f)
        return uEff to xCentered
    }

    fun normalizeRange(y: Float, window: DomainRangeWindow): Float {
        val safeWindow = window.clamped()
        if (!y.isFinite()) return 0.5f
        val span = max(0.1f, safeWindow.rangeMax - safeWindow.rangeMin)
        val v = (y - safeWindow.rangeMin) / span
        if (!v.isFinite()) return 0.5f
        return when (safeWindow.overflowMode) {
            RangeOverflowMode.CLAMP -> v.coerceIn(0f, 1f)
            RangeOverflowMode.WRAP -> ((v % 1f) + 1f) % 1f
            RangeOverflowMode.FOLD -> {
                val m = ((v % 2f) + 2f) % 2f
                if (m <= 1f) m else 2f - m
            }
        }
    }

    fun compressSlope(absSlope: Float): Float {
        if (!absSlope.isFinite()) return 0f
        return tanh((abs(absSlope) * 0.35f).toDouble()).toFloat().coerceIn(0f, 1f)
    }

    fun computeModulatedParams(
        u: Float,
        y: Float,
        absSlope: Float,
        window: DomainRangeWindow,
        anchor: MathAnchorConfig,
        baseFilterType: FilterType,
        baseCutoffHz: Float,
        basePan: Float,
        baseReverbSend: Float
    ): ModulatedVoiceParams {
        val safeAnchor = anchor.clamped()
        val (uEff, xC) = mapEffectiveDomain(u, window)
        val yN = normalizeRange(y, window)
        val yC = 2f * yN - 1f
        val sN = compressSlope(absSlope)

        // 1. Pitch normalization
        val pitchNorm = (0.5f + (yN - 0.5f) * safeAnchor.yToPitch).coerceIn(0f, 1f)

        // 2. Volume multiplier (anti-clipping)
        val wVol = safeAnchor.yToVolume
        val volumeMultiplier = if (wVol >= 0f) {
            1f - wVol * 0.85f * (1f - yN)
        } else {
            1f - (-wVol) * 0.85f * yN
        }.coerceIn(0.05f, 1f)

        // 3. Brightness (logarithmic octave filter shift)
        val brightnessActive = abs(safeAnchor.yToBrightness) > 0.001f || abs(safeAnchor.slopeToBrightness) > 0.001f
        val effectiveFilterType = if (brightnessActive && baseFilterType == FilterType.BYPASS) {
            FilterType.LPF
        } else {
            baseFilterType
        }
        val centerCutoff = if (brightnessActive && baseFilterType == FilterType.BYPASS) {
            2500f
        } else {
            baseCutoffHz.coerceIn(80f, 18000f)
        }
        val octShift = safeAnchor.yToBrightness * (yN - 0.5f) * 4.0f + safeAnchor.slopeToBrightness * sN * 3.0f
        val effectiveCutoff = (centerCutoff * 2f.pow(octShift)).coerceIn(80f, 18000f)

        // 4. Stereo Pan
        val effectivePan = (basePan + safeAnchor.yToPan * yC + safeAnchor.xToPan * xC).coerceIn(-1f, 1f)

        // 5. Reverb Send
        val wRev = safeAnchor.yToReverb
        val safeBaseRev = baseReverbSend.coerceIn(0f, 1f)
        val effectiveReverb = if (wRev >= 0f) {
            safeBaseRev + wRev * yN * (1f - safeBaseRev)
        } else {
            safeBaseRev + (-wRev) * (1f - yN) * (1f - safeBaseRev)
        }.coerceIn(0f, 1f)

        return ModulatedVoiceParams(
            uEffective = uEff,
            xCentered = xC,
            yNormalized = yN,
            yCentered = yC,
            slopeCompressed = sN,
            pitchNorm = pitchNorm,
            volumeMultiplier = volumeMultiplier,
            effectiveFilterType = effectiveFilterType,
            effectiveCutoffHz = effectiveCutoff,
            effectivePan = effectivePan,
            effectiveReverbSend = effectiveReverb
        )
    }

    /**
     * Maps pitchNorm in [0, 1] + octaveShift (-2..+2) to a quantized frequency in Hz.
     * Base span covers 2 octaves starting around C3 (MIDI 48) + octaveShift * 12.
     */
    fun pitchNormToFrequencyHz(
        pitchNorm: Float,
        octaveShift: Int,
        scale: MusicalScale
    ): Float {
        val degrees = scale.semitones
        val totalNotes = degrees.size * 2 + 1 // 2 full octaves
        val scaledIndex = (pitchNorm.coerceIn(0f, 1f) * (totalNotes - 1)).toInt()
            .coerceIn(0, totalNotes - 1)
        val octaveOffset = scaledIndex / degrees.size
        val degreeInOctave = degrees[scaledIndex % degrees.size]
        val baseMidi = 48 + octaveShift.coerceIn(-2, 2) * 12
        val midiNote = (baseMidi + octaveOffset * 12 + degreeInOctave).coerceIn(24, 108)
        return (440.0 * 2.0.pow((midiNote - 69) / 12.0)).toFloat()
    }

    /**
     * Continuous unquantized frequency helper for smooth glissando or touch audition.
     */
    fun continuousPitchToHz(pitchNorm: Float, octaveShift: Int): Float {
        val baseMidi = 48f + octaveShift.coerceIn(-2, 2) * 12f
        val midi = (baseMidi + pitchNorm.coerceIn(0f, 1f) * 24f).coerceIn(24f, 108f)
        return (440.0 * 2.0.pow((midi - 69.0) / 12.0)).toFloat()
    }
}
