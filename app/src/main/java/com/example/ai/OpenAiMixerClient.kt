package com.example.ai

import com.example.data.MiniJson
import com.example.math.MathParser
import com.example.model.DomainRangeWindow
import com.example.model.DomainScanMode
import com.example.model.MAX_TRACKS_PER_SECTION
import com.example.model.MasterBusConfig
import com.example.model.MathAnchorConfig
import com.example.model.MusicalScale
import com.example.model.RangeOverflowMode
import com.example.model.SonifyProject
import com.example.model.SonifyTrack
import com.example.model.SpacePreset
import com.example.model.TimbreType
import com.example.model.ToneStyle
import com.example.model.TrackPalette
import com.example.model.TrackRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URI
import java.util.concurrent.TimeUnit

data class AiArrangementProposal(
    val prompt: String,
    val summary: String,
    val changeHighlights: List<String>,
    val proposedProject: SonifyProject,
    val modelUsed: String = ""
)

interface AiMixerRepository {
    suspend fun fetchModels(config: AiEndpointConfig): Result<List<String>>
    suspend fun generateProposal(
        currentProject: SonifyProject,
        instruction: String,
        config: AiEndpointConfig
    ): Result<AiArrangementProposal>
}

object AiQuickDirectives {
    val standardDirectives: List<String> = listOf(
        "生成柔和的衰减旋律",
        "增加宽广的空间混响效果",
        "生成对称的往返旋律曲线",
        "添加阶梯波形的低音伴奏"
    )
}

/**
 * Universal OpenAI-compatible & Anthropic REST client with online model listing,
 * strict URL safety validation, and V3.1 local parameter clamping.
 */
class OpenAiMixerClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()
) : AiMixerRepository {

    override suspend fun fetchModels(config: AiEndpointConfig): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apiKey = config.apiKey.trim()
                require(apiKey.isNotEmpty()) { "请先填写 API Key" }
                val baseUrl = normalizeAndValidateBaseUrl(config.baseUrl)
                val endpoint = "$baseUrl/models"

                val reqBuilder = Request.Builder()
                    .url(endpoint)
                    .get()
                    .header("Accept", "application/json")

                when (config.protocol) {
                    AiProtocol.OPENAI_COMPATIBLE -> {
                        reqBuilder.header("Authorization", "Bearer $apiKey")
                    }
                    AiProtocol.ANTHROPIC -> {
                        reqBuilder.header("x-api-key", apiKey)
                        reqBuilder.header("anthropic-version", ANTHROPIC_VERSION)
                    }
                }

                httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        error(formatHttpError(resp.code, body))
                    }
                    val models = parseModelListJson(body)
                    if (models.isEmpty()) {
                        error("接口返回成功，但未发现可用模型列表")
                    }
                    models
                }
            }
        }

    override suspend fun generateProposal(
        currentProject: SonifyProject,
        instruction: String,
        config: AiEndpointConfig
    ): Result<AiArrangementProposal> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrompt = instruction.trim()
            require(cleanPrompt.isNotEmpty()) { "请输入编曲指令" }
            val apiKey = config.apiKey.trim()
            require(apiKey.isNotEmpty()) { "请先在上方填写 API Key" }
            val modelId = config.modelId.trim()
            require(modelId.isNotEmpty()) { "请先拉取并选择模型，或手动填写模型名称" }
            val baseUrl = normalizeAndValidateBaseUrl(config.baseUrl)

            val systemPrompt = buildSystemPrompt()
            val userPrompt = buildUserPrompt(currentProject, cleanPrompt)

            val (endpoint, payloadJson) = when (config.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    val body = buildOpenAiChatPayload(modelId, systemPrompt, userPrompt)
                    "$baseUrl/chat/completions" to body
                }
                AiProtocol.ANTHROPIC -> {
                    val body = buildAnthropicMessagesPayload(modelId, systemPrompt, userPrompt)
                    "$baseUrl/messages" to body
                }
            }

            val reqBuilder = Request.Builder()
                .url(endpoint)
                .post(payloadJson.toRequestBody(JSON_MEDIA_TYPE))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")

            when (config.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    reqBuilder.header("Authorization", "Bearer $apiKey")
                }
                AiProtocol.ANTHROPIC -> {
                    reqBuilder.header("x-api-key", apiKey)
                    reqBuilder.header("anthropic-version", ANTHROPIC_VERSION)
                }
            }

            val assistantText = httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    error(formatHttpError(resp.code, body))
                }
                extractAssistantContent(config.protocol, body)
            }

            val parsed = parseArrangementResponseJson(
                baseline = currentProject,
                instruction = cleanPrompt,
                rawContent = assistantText,
                modelUsed = modelId
            )
            sanitizeAndValidateProposal(currentProject, parsed)
        }
    }

    private fun buildSystemPrompt(): String = buildString {
        appendLine("你是「函数声学」V3.1 数学音频合成编曲引擎的专业参数规划师。")
        appendLine(CapabilityRegistry.buildSystemCapabilitySummary())
        appendLine("支持的数学函数：sin, cos, tan, tanh, abs, sqrt, exp, ln, floor, ceil, saw, tri, sqr, step, noise，自变量为 x（定义域 0..1），常数 pi, e。")
        appendLine("你必须仅返回一个严格合法的 JSON 对象，不要包含任何 Markdown 说明文字，结构如下：")
        appendLine("""
            {
              "summary": "简明客观的中文修改说明（严禁使用 Emoji）",
              "changeHighlights": ["改动要点 1", "改动要点 2"],
              "bpm": 108,
              "globalScale": "PENTATONIC",
              "spacePreset": "ROOM",
              "toneStyle": "CRISP",
              "tracks": [
                {
                  "name": "主旋律轨",
                  "formula": "0.75 * sin(2 * pi * x)",
                  "timbre": "GLASS_FM",
                  "volume": 0.8,
                  "octaveShift": 0,
                  "reverbSend": 0.25,
                  "role": "MELODY",
                  "domainRange": {
                    "domainStart": 0.0,
                    "domainEnd": 1.0,
                    "rangeMin": -1.0,
                    "rangeMax": 1.0,
                    "scanMode": "FORWARD",
                    "overflowMode": "CLAMP"
                  },
                  "mathAnchor": {
                    "yToPitch": 1.0,
                    "yToVolume": 0.0,
                    "yToBrightness": 0.4,
                    "yToPan": 0.0,
                    "yToReverb": 0.0,
                    "slopeToBrightness": 0.3,
                    "xToPan": 0.0
                  }
                }
              ]
            }
        """.trimIndent())
    }

    private fun buildUserPrompt(project: SonifyProject, instruction: String): String = buildString {
        appendLine("当前工程状态：")
        appendLine("- 名称: ${project.name}, BPM: ${project.bpm}, 全局调式: ${project.globalScale.name}")
        appendLine("- 空间预设: ${project.masterBus.spacePreset.name}, 听感风格: ${project.masterBus.toneStyle.name}")
        appendLine("- 当前选中轨道索引: ${project.activeTrackIndex}")
        appendLine("- 轨道列表:")
        project.tracks.forEachIndexed { idx, t ->
            appendLine(
                "  [$idx] name=${t.name}, formula=${t.formula}, timbre=${t.timbre.name}, " +
                    "vol=${t.volume}, oct=${t.octaveShift}, scan=${t.domainRange.scanMode.name}, " +
                    "overflow=${t.domainRange.overflowMode.name}, domain=[${t.domainRange.domainStart},${t.domainRange.domainEnd}], " +
                    "range=[${t.domainRange.rangeMin},${t.domainRange.rangeMax}]"
            )
        }
        appendLine()
        appendLine("用户编曲指令：$instruction")
        appendLine("请保留或适度优化当前时段原有轨道，根据指令修改或新增轨道（当前时段总轨道数 1~$MAX_TRACKS_PER_SECTION），输出严格 JSON。")
    }

    private fun buildOpenAiChatPayload(modelId: String, systemPrompt: String, userPrompt: String): String {
        return buildString {
            append("{")
            append("\"model\":").append(MiniJson.quote(modelId)).append(",")
            append("\"temperature\":0.4,")
            append("\"messages\":[")
            append("{\"role\":\"system\",\"content\":").append(MiniJson.quote(systemPrompt)).append("},")
            append("{\"role\":\"user\",\"content\":").append(MiniJson.quote(userPrompt)).append("}")
            append("]}")
        }
    }

    private fun buildAnthropicMessagesPayload(modelId: String, systemPrompt: String, userPrompt: String): String {
        return buildString {
            append("{")
            append("\"model\":").append(MiniJson.quote(modelId)).append(",")
            append("\"max_tokens\":2048,")
            append("\"temperature\":0.4,")
            append("\"system\":").append(MiniJson.quote(systemPrompt)).append(",")
            append("\"messages\":[")
            append("{\"role\":\"user\",\"content\":").append(MiniJson.quote(userPrompt)).append("}")
            append("]}")
        }
    }

    companion object {
        private const val ANTHROPIC_VERSION = "2023-06-01"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val EMOJI_REGEX = Regex("[\\p{So}\\p{Cn}\\u2600-\\u27BF\\uFE0F]")
        private val LOCAL_DEV_HOSTS = setOf("localhost", "127.0.0.1", "10.0.2.2")

        fun stripEmojis(text: String): String =
            text.replace(EMOJI_REGEX, "").replace(Regex("\\s{2,}"), " ").trim()

        /**
         * Validates base URL scheme and strips trailing slashes.
         * Enforces HTTPS for remote providers and only allows HTTP for local dev hosts.
         */
        fun normalizeAndValidateBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            require(trimmed.isNotEmpty()) { "请填写 API 地址" }
            val uri = try {
                URI(trimmed)
            } catch (_: Exception) {
                throw IllegalArgumentException("API 地址格式无效")
            }
            val scheme = uri.scheme?.lowercase().orEmpty()
            val host = uri.host?.lowercase().orEmpty()
            require(host.isNotEmpty()) { "API 地址缺少有效主机名" }
            when (scheme) {
                "https" -> Unit
                "http" -> require(host in LOCAL_DEV_HOSTS) {
                    "远程接口必须使用 HTTPS 协议以保护 API Key 安全"
                }
                else -> throw IllegalArgumentException("API 地址必须以 https:// 开头")
            }
            return trimmed
        }

        private fun formatHttpError(code: Int, rawBody: String): String {
            val detail = extractProviderErrorMessage(rawBody)
            val prefix = when (code) {
                401 -> "认证失败 (401)，请检查 API Key 是否正确"
                403 -> "无访问权限 (403)，请检查账户配额或模型权限"
                404 -> "接口路径不存在 (404)，请检查 Base URL 与协议格式"
                429 -> "请求过于频繁或额度不足 (429)"
                in 500..599 -> "服务端暂时不可用 ($code)"
                else -> "接口请求失败 ($code)"
            }
            return if (detail.isNotBlank()) "$prefix：$detail" else prefix
        }

        @Suppress("UNCHECKED_CAST")
        private fun extractProviderErrorMessage(rawBody: String): String {
            if (rawBody.isBlank()) return ""
            return try {
                val root = MiniJson.parse(rawBody) as? Map<String, Any?> ?: return ""
                val errObj = root["error"] as? Map<String, Any?>
                val msg = (errObj?.get("message") as? String)
                    ?: (root["message"] as? String)
                    ?: ""
                stripEmojis(msg).take(140)
            } catch (_: Exception) {
                ""
            }
        }

        /**
         * Parses model IDs from OpenAI (`data[].id`), Anthropic (`data[].id`),
         * or compatible proxy (`models[].id` / `models[].name`) JSON responses.
         */
        @Suppress("UNCHECKED_CAST")
        fun parseModelListJson(rawJson: String): List<String> {
            val root = MiniJson.parse(rawJson) as? Map<String, Any?> ?: return emptyList()
            val list = (root["data"] as? List<Any?>) ?: (root["models"] as? List<Any?>) ?: return emptyList()
            return list.mapNotNull { item ->
                when (item) {
                    is Map<*, *> -> {
                        val id = (item["id"] as? String) ?: (item["name"] as? String)
                        id?.trim()?.removePrefix("models/")?.takeIf { it.isNotEmpty() }
                    }
                    is String -> item.trim().takeIf { it.isNotEmpty() }
                    else -> null
                }
            }.distinct().sorted()
        }

        @Suppress("UNCHECKED_CAST")
        fun extractAssistantContent(protocol: AiProtocol, rawResponseJson: String): String {
            val root = MiniJson.parse(rawResponseJson) as? Map<String, Any?>
                ?: error("无法解析模型响应")
            return when (protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    val choices = root["choices"] as? List<Any?> ?: error("响应缺少 choices 字段")
                    val first = choices.firstOrNull() as? Map<String, Any?> ?: error("响应 choices 为空")
                    val msg = first["message"] as? Map<String, Any?> ?: error("响应缺少 message 字段")
                    val content = msg["content"]
                    when (content) {
                        is String -> content
                        is List<*> -> content.mapNotNull { part ->
                            (part as? Map<*, *>)?.get("text") as? String
                        }.joinToString("\n")
                        else -> error("模型返回内容为空")
                    }
                }
                AiProtocol.ANTHROPIC -> {
                    val blocks = root["content"] as? List<Any?> ?: error("响应缺少 content 字段")
                    val text = blocks.mapNotNull { block ->
                        val map = block as? Map<String, Any?> ?: return@mapNotNull null
                        if (map["type"] == "text" || map["text"] is String) {
                            map["text"] as? String
                        } else null
                    }.joinToString("\n")
                    if (text.isBlank()) error("Anthropic 返回内容为空") else text
                }
            }
        }

        @Suppress("UNCHECKED_CAST")
        fun parseArrangementResponseJson(
            baseline: SonifyProject,
            instruction: String,
            rawContent: String,
            modelUsed: String = ""
        ): AiArrangementProposal {
            val jsonObjStr = MiniJson.extractJsonObject(rawContent)
            val root = MiniJson.parse(jsonObjStr) as? Map<String, Any?>
                ?: error("编曲 JSON 结构无效")

            val summary = (root["summary"] as? String)?.takeIf { it.isNotBlank() }
                ?: "已根据指令「$instruction」更新函数曲线与参数配置。"

            val highlights = (root["changeHighlights"] as? List<Any?>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?: emptyList()

            val nextBpm = (root["bpm"] as? Number)?.toInt() ?: baseline.bpm
            val nextScale = enumOrDefault(root["globalScale"] as? String, baseline.globalScale)
            val nextSpace = enumOrDefault(root["spacePreset"] as? String, baseline.masterBus.spacePreset)
            val nextTone = enumOrDefault(root["toneStyle"] as? String, baseline.masterBus.toneStyle)

            val masterBus = if (nextSpace != baseline.masterBus.spacePreset || nextTone != baseline.masterBus.toneStyle) {
                baseline.masterBus.copy(
                    spacePreset = nextSpace,
                    toneStyle = nextTone,
                    reverbMix = nextSpace.reverbMix,
                    reverbDecay = nextSpace.reverbDecay,
                    delayMix = nextSpace.delayMix,
                    delayTimeMs = nextSpace.delayTimeMs,
                    eqLowDb = nextTone.eqLowDb,
                    eqMidDb = nextTone.eqMidDb,
                    eqHighDb = nextTone.eqHighDb
                )
            } else {
                baseline.masterBus
            }

            val rawTracks = root["tracks"] as? List<Any?>
            val parsedTracks = if (!rawTracks.isNullOrEmpty()) {
                rawTracks.take(MAX_TRACKS_PER_SECTION).mapIndexedNotNull { idx, item ->
                    val m = item as? Map<String, Any?> ?: return@mapIndexedNotNull null
                    val base = baseline.tracks.getOrNull(idx)
                    val drMap = m["domainRange"] as? Map<String, Any?>
                    val maMap = m["mathAnchor"] as? Map<String, Any?>

                    val baseDr = base?.domainRange ?: DomainRangeWindow()
                    val domainRange = if (drMap != null) {
                        DomainRangeWindow(
                            domainStart = (drMap["domainStart"] as? Number)?.toFloat() ?: baseDr.domainStart,
                            domainEnd = (drMap["domainEnd"] as? Number)?.toFloat() ?: baseDr.domainEnd,
                            rangeMin = (drMap["rangeMin"] as? Number)?.toFloat() ?: baseDr.rangeMin,
                            rangeMax = (drMap["rangeMax"] as? Number)?.toFloat() ?: baseDr.rangeMax,
                            scanMode = enumOrDefault(drMap["scanMode"] as? String, baseDr.scanMode),
                            overflowMode = enumOrDefault(drMap["overflowMode"] as? String, baseDr.overflowMode)
                        )
                    } else baseDr

                    val baseMa = base?.mathAnchor ?: MathAnchorConfig()
                    val mathAnchor = if (maMap != null) {
                        MathAnchorConfig(
                            yToPitch = (maMap["yToPitch"] as? Number)?.toFloat() ?: baseMa.yToPitch,
                            yToVolume = (maMap["yToVolume"] as? Number)?.toFloat() ?: baseMa.yToVolume,
                            yToBrightness = (maMap["yToBrightness"] as? Number)?.toFloat() ?: baseMa.yToBrightness,
                            yToPan = (maMap["yToPan"] as? Number)?.toFloat() ?: baseMa.yToPan,
                            yToReverb = (maMap["yToReverb"] as? Number)?.toFloat() ?: baseMa.yToReverb,
                            slopeToBrightness = (maMap["slopeToBrightness"] as? Number)?.toFloat() ?: baseMa.slopeToBrightness,
                            xToPan = (maMap["xToPan"] as? Number)?.toFloat() ?: baseMa.xToPan
                        )
                    } else baseMa

                    val fallbackTrack = base ?: SonifyTrack(
                        id = "track_ai_${idx + 1}_${System.currentTimeMillis() % 10000}",
                        name = "轨道 ${idx + 1}",
                        formula = "sin(2 * pi * x)",
                        colorArgb = TrackPalette.colorForIndex(idx),
                        scale = nextScale
                    )

                    fallbackTrack.copy(
                        name = (m["name"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackTrack.name,
                        formula = (m["formula"] as? String)?.takeIf { it.isNotBlank() } ?: fallbackTrack.formula,
                        timbre = enumOrDefault(m["timbre"] as? String, fallbackTrack.timbre),
                        volume = (m["volume"] as? Number)?.toFloat() ?: fallbackTrack.volume,
                        octaveShift = (m["octaveShift"] as? Number)?.toInt() ?: fallbackTrack.octaveShift,
                        reverbSend = (m["reverbSend"] as? Number)?.toFloat() ?: fallbackTrack.reverbSend,
                        role = enumOrDefault(m["role"] as? String, fallbackTrack.role),
                        scale = nextScale,
                        domainRange = domainRange,
                        mathAnchor = mathAnchor
                    )
                }.ifEmpty { baseline.tracks }
            } else {
                baseline.tracks.map { it.copy(scale = nextScale) }
            }

            val updatedSections = if (baseline.hasPerSectionTracks && baseline.sections.isNotEmpty()) {
                val secIdx = baseline.activeSectionIndex.coerceIn(0, baseline.sections.lastIndex)
                baseline.sections.mapIndexed { sIdx, sec ->
                    if (sIdx == secIdx) sec.copy(tracks = parsedTracks) else sec
                }
            } else {
                baseline.sections
            }

            val nextProject = baseline.copy(
                bpm = nextBpm,
                globalScale = nextScale,
                tracks = parsedTracks,
                sections = updatedSections,
                masterBus = masterBus,
                activeTrackIndex = baseline.activeTrackIndex.coerceIn(0, parsedTracks.lastIndex)
            )

            return AiArrangementProposal(
                prompt = instruction,
                summary = summary,
                changeHighlights = highlights,
                proposedProject = nextProject,
                modelUsed = modelUsed
            )
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, default: T): T {
            if (name.isNullOrBlank()) return default
            return enumValues<T>().firstOrNull { it.name.equals(name.trim(), ignoreCase = true) } ?: default
        }

        /**
         * Strictly validates and clamps all V3.1 fields before any proposal reaches the UI or audio engine.
         */
        fun sanitizeAndValidateProposal(
            baseline: SonifyProject,
            proposal: AiArrangementProposal
        ): AiArrangementProposal {
            val safeTracks = proposal.proposedProject.tracks.mapIndexed { idx, track ->
                val validFormula = if (MathParser.compile(track.formula).isValid) {
                    track.formula
                } else {
                    baseline.tracks.getOrNull(idx)?.formula ?: "sin(2 * pi * x)"
                }
                track.copy(
                    name = stripEmojis(track.name).ifBlank { "轨道 ${idx + 1}" },
                    formula = validFormula,
                    volume = track.volume.coerceIn(0f, 1f),
                    pan = track.pan.coerceIn(-1f, 1f),
                    octaveShift = track.octaveShift.coerceIn(-2, 2),
                    reverbSend = track.reverbSend.coerceIn(0f, 1f),
                    domainRange = track.domainRange.clamped(),
                    mathAnchor = track.mathAnchor.clamped()
                )
            }.ifEmpty { baseline.tracks }

            val m = proposal.proposedProject.masterBus
            val safeMaster = MasterBusConfig(
                spacePreset = m.spacePreset,
                toneStyle = m.toneStyle,
                reverbMix = m.reverbMix.coerceIn(0f, 1f),
                reverbDecay = m.reverbDecay.coerceIn(0.1f, 0.95f),
                delayMix = m.delayMix.coerceIn(0f, 1f),
                delayTimeMs = m.delayTimeMs.coerceIn(60f, 800f),
                eqLowDb = m.eqLowDb.coerceIn(-12f, 12f),
                eqMidDb = m.eqMidDb.coerceIn(-12f, 12f),
                eqHighDb = m.eqHighDb.coerceIn(-12f, 12f),
                limiterEnabled = m.limiterEnabled,
                xyX = m.xyX.coerceIn(0f, 1f),
                xyY = m.xyY.coerceIn(0f, 1f)
            )

            val safeSections = if (proposal.proposedProject.hasPerSectionTracks && proposal.proposedProject.sections.isNotEmpty()) {
                val secIdx = proposal.proposedProject.activeSectionIndex.coerceIn(0, proposal.proposedProject.sections.lastIndex)
                proposal.proposedProject.sections.mapIndexed { sIdx, sec ->
                    if (sIdx == secIdx) sec.copy(tracks = safeTracks) else sec
                }
            } else {
                proposal.proposedProject.sections
            }

            val safeProject = proposal.proposedProject.copy(
                bpm = proposal.proposedProject.bpm.coerceIn(50, 200),
                durationSec = proposal.proposedProject.durationSec.coerceIn(4f, 180f),
                tracks = safeTracks,
                sections = safeSections,
                masterBus = safeMaster,
                activeTrackIndex = proposal.proposedProject.activeTrackIndex.coerceIn(0, safeTracks.lastIndex)
            )

            return proposal.copy(
                summary = stripEmojis(proposal.summary),
                changeHighlights = proposal.changeHighlights.map { stripEmojis(it) }.filter { it.isNotEmpty() },
                proposedProject = safeProject
            )
        }
    }
}
