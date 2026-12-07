package com.example.ai

import com.example.model.DomainScanMode
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import com.example.model.SpacePreset
import com.example.model.TimbreType
import com.example.model.ToneStyle

data class CapabilityFieldSpec(
    val key: String,
    val type: String,
    val rangeOrValues: String,
    val description: String
)

/**
 * Registers all V3.1 synthesizer, DomainRangeWindow, and MathAnchorConfig capabilities
 * for LLM arrangement prompt construction and local schema validation.
 */
object CapabilityRegistry {
    val domainRangeFields: List<CapabilityFieldSpec> = listOf(
        CapabilityFieldSpec("domainStart", "Float", "0.0..0.95", "定义域起点比例，与终点间隔至少 0.05"),
        CapabilityFieldSpec("domainEnd", "Float", "0.05..1.0", "定义域终点比例"),
        CapabilityFieldSpec("rangeMin", "Float", "-10.0..9.9", "值域映射下限，与上限跨度至少 0.1"),
        CapabilityFieldSpec("rangeMax", "Float", "-9.9..10.0", "值域映射上限"),
        CapabilityFieldSpec("scanMode", "Enum", DomainScanMode.entries.joinToString("|") { it.name }, "定义域扫描方向"),
        CapabilityFieldSpec("overflowMode", "Enum", RangeOverflowMode.entries.joinToString("|") { it.name }, "值域越界处理策略")
    )

    val mathAnchorFields: List<CapabilityFieldSpec> = listOf(
        CapabilityFieldSpec("yToPitch", "Float", "-1.0..1.0", "值域高度 y 映射至音高深度"),
        CapabilityFieldSpec("yToVolume", "Float", "-1.0..1.0", "值域高度 y 映射至音量深度"),
        CapabilityFieldSpec("yToBrightness", "Float", "-1.0..1.0", "值域高度 y 映射至滤波明暗深度"),
        CapabilityFieldSpec("yToPan", "Float", "-1.0..1.0", "值域高度 y 映射至左右声道深度"),
        CapabilityFieldSpec("yToReverb", "Float", "-1.0..1.0", "值域高度 y 映射至混响发送深度"),
        CapabilityFieldSpec("slopeToBrightness", "Float", "-1.0..1.0", "曲线斜率 |y'| 映射至音色明暗深度"),
        CapabilityFieldSpec("xToPan", "Float", "-1.0..1.0", "定义域进程 x 映射至声道移动深度")
    )

    val supportedTimbres: List<String> = TimbreType.entries.map { it.name }
    val supportedScales: List<String> = MusicalScale.entries.map { it.name }
    val supportedSpacePresets: List<String> = SpacePreset.entries.map { it.name }
    val supportedToneStyles: List<String> = ToneStyle.entries.map { it.name }

    fun buildSystemCapabilitySummary(): String = buildString {
        appendLine("可用能力清单（函数声学 V3.1）：")
        appendLine("1. 定义域与值域截取 (DomainRangeWindow):")
        domainRangeFields.forEach { appendLine("   - ${it.key} (${it.type}, ${it.rangeOrValues}): ${it.description}") }
        appendLine("2. 数学参数锚定 (MathAnchorConfig):")
        mathAnchorFields.forEach { appendLine("   - ${it.key} (${it.type}, ${it.rangeOrValues}): ${it.description}") }
        appendLine("3. 音色枚举: ${supportedTimbres.joinToString(", ")}")
        appendLine("4. 调式枚举: ${supportedScales.joinToString(", ")}")
        appendLine("5. 空间预设: ${supportedSpacePresets.joinToString(", ")}")
        appendLine("6. 听感风格: ${supportedToneStyles.joinToString(", ")}")
        appendLine("输出约束：仅返回客观、简洁、不含 Emoji 的中文修改说明。")
    }
}
