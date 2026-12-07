package com.example.ai

enum class AiProtocol(val label: String) {
    OPENAI_COMPATIBLE("OpenAI 兼容"),
    ANTHROPIC("Anthropic")
}

data class AiProviderPreset(
    val id: String,
    val displayName: String,
    val protocol: AiProtocol,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val suggestedModels: List<String>
)

data class AiEndpointConfig(
    val presetId: String = AiProviderPresets.all.first().id,
    val protocol: AiProtocol = AiProviderPresets.all.first().protocol,
    val baseUrl: String = AiProviderPresets.all.first().defaultBaseUrl,
    val apiKey: String = "",
    val modelId: String = AiProviderPresets.all.first().defaultModel
) {
    val isReady: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank() && modelId.isNotBlank()
}

/**
 * Curated provider presets covering standard OpenAI-compatible and Anthropic API formats.
 */
object AiProviderPresets {
    val all: List<AiProviderPreset> = listOf(
        AiProviderPreset(
            id = "openai",
            displayName = "OpenAI",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4o-mini",
            suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1")
        ),
        AiProviderPreset(
            id = "anthropic",
            displayName = "Anthropic",
            protocol = AiProtocol.ANTHROPIC,
            defaultBaseUrl = "https://api.anthropic.com/v1",
            defaultModel = "claude-sonnet-4-20250514",
            suggestedModels = listOf("claude-sonnet-4-20250514", "claude-3-5-sonnet-latest", "claude-3-5-haiku-latest")
        ),
        AiProviderPreset(
            id = "deepseek",
            displayName = "DeepSeek",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://api.deepseek.com/v1",
            defaultModel = "deepseek-chat",
            suggestedModels = listOf("deepseek-chat", "deepseek-reasoner")
        ),
        AiProviderPreset(
            id = "openrouter",
            displayName = "OpenRouter",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://openrouter.ai/api/v1",
            defaultModel = "openai/gpt-4o-mini",
            suggestedModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet", "deepseek/deepseek-chat")
        ),
        AiProviderPreset(
            id = "moonshot",
            displayName = "Moonshot",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://api.moonshot.cn/v1",
            defaultModel = "moonshot-v1-8k",
            suggestedModels = listOf("moonshot-v1-8k", "moonshot-v1-32k", "kimi-k2-0711-preview")
        ),
        AiProviderPreset(
            id = "zhipu",
            displayName = "智谱 GLM",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://open.bigmodel.cn/api/paas/v4",
            defaultModel = "glm-4-flash",
            suggestedModels = listOf("glm-4-flash", "glm-4-plus", "glm-4-air")
        ),
        AiProviderPreset(
            id = "dashscope",
            displayName = "通义千问",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
            defaultModel = "qwen-plus",
            suggestedModels = listOf("qwen-plus", "qwen-turbo", "qwen-max")
        ),
        AiProviderPreset(
            id = "siliconflow",
            displayName = "硅基流动",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://api.siliconflow.cn/v1",
            defaultModel = "Qwen/Qwen2.5-7B-Instruct",
            suggestedModels = listOf("Qwen/Qwen2.5-7B-Instruct", "deepseek-ai/DeepSeek-V3")
        ),
        AiProviderPreset(
            id = "custom_openai",
            displayName = "自定义 OpenAI",
            protocol = AiProtocol.OPENAI_COMPATIBLE,
            defaultBaseUrl = "https://api.openai.com/v1",
            defaultModel = "gpt-4o-mini",
            suggestedModels = emptyList()
        ),
        AiProviderPreset(
            id = "custom_anthropic",
            displayName = "自定义 Anthropic",
            protocol = AiProtocol.ANTHROPIC,
            defaultBaseUrl = "https://api.anthropic.com/v1",
            defaultModel = "claude-3-5-sonnet-latest",
            suggestedModels = emptyList()
        )
    )

    fun findById(id: String): AiProviderPreset =
        all.firstOrNull { it.id == id } ?: all.first()
}
