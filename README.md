# 函数声学 / Sonify

[中文说明](#中文说明) | [English](#english)

---

## 中文说明

**函数声学（Sonify）** 是一款基于 Kotlin 与 Jetpack Compose 构建的交互式 Android 数学函数声学合成器与多轨编曲工作站。应用将抽象的数学曲线转化为可听、可触控的立体声音乐，围绕以下核心创作闭环设计：

> **构建函数 `y = f(x)` -> 截取定义域 `[x1, x2]` 与值域 `[y1, y2]` -> 将数学特征（横轴进程 `x`、纵轴高度 `y`、曲线斜率 `|y'|`）锚定至音乐参数 -> 多轨合奏、实时演奏与 AI 辅助编曲**

### 核心特性

- **交互式示波画布与多模式触控**
  - 支持 **区间截取**（双指/拖动实时调整定义域与值域窗口）、**波形调整**（直接在画布上塑形曲线偏移）与 **触控试奏**（按住画布即时发声试听）。
  - 内置 **波形示波** 与 **相位图（李萨如）** 双视图，播放指针与采样渲染与音频引擎解耦，适配 90Hz / 120Hz / 144Hz+ 高刷新率屏幕。
- **可交互数学公式工作台**
  - 内置安全数学表达式解析引擎，支持 `sin`、`cos`、`tan`、`asin`、`acos`、`atan`、`sinh`、`cosh`、`tanh`、`exp`、`ln`、`log`、`sqrt`、`abs`、`floor`、`ceil`、`round`、`sign`、`mod`、`min`、`max`、`step`、`saw`、`tri`、`noise` 及常量 `pi`、`e`。
  - 提供公式积木一键插入、语法高亮、可滑动数字胶囊（支持常规与 0.1x 精调）及可展开数学键盘。
- **数学特征 -> 音乐参数锚定**
  - 可将曲线高度 `y`、时间进程 `x` 与变化率 `|y'|` 分别锚定至音高、音量、音色明暗、混响深度与立体声声道。
  - 支持定义域扫描方向（正向 / 往返 / 倒放）以及专业模式下的双向反向映射（`-100% ~ +100%`）与值域越界策略（截断 / 折返 / 循环）。
- **标准 / 专业双模式与 44.1kHz 实时音频引擎**
  - **标准模式**：聚焦函数映射、参数锚定、10 种音色试听、全局调性与空间声场预设，降低探索门槛。
  - **专业模式**：开放 ADSR 包络、LPF/HPF/BPF 滤波器、16 步门控、声部角色、180 秒多时段编曲、母带 3 段 EQ、延迟混响与动态限制器。
  - 内置 **12 套精选数学声学预设**，支持最多 **6 轨合奏**（静音 M / 独奏 S）、实时 **XY 性能触控板**、随机变奏撤销以及离线音频导出（MP3 / FLAC）。
- **通用 AI 编曲助手（OpenAI 兼容 & Anthropic）**
  - 支持 **OpenAI 兼容** 与 **Anthropic** 两种通用协议，预置 OpenAI、Anthropic、DeepSeek、OpenRouter、Moonshot、智谱 GLM、通义千问、硅基流动以及自定义 OpenAI / Anthropic 端点。
  - 仅需在应用内填写 API Key（本地私有存储，不上传至任何第三方中转），支持一键在线拉取模型列表、生成结构化多轨编曲方案、应用前后 A/B 实时试听对比与撤销回退。
- **流光毛玻璃界面与日夜自适应**
  - 基于开源实时模糊引擎 **Haze** 打造的悬浮毛玻璃顶栏、底部导航坞、动态极光背景与高光玻璃卡片。
  - 全面适配全面屏与挖孔屏（透明状态栏与导航栏），支持 **自适应（跟随系统）/ 白天 / 夜晚** 三态外观模式及平滑过渡动画，全套滑块与控件均支持零延迟直接触控与触觉反馈。

### 技术栈

| 类别 | 技术选型 |
| --- | --- |
| 开发语言 | Kotlin |
| UI 框架 | Jetpack Compose + Material Design 3 |
| 毛玻璃与视觉效果 | [Haze](https://github.com/chrisbanes/haze) (`1.5.2`) + 自定义 GPU Canvas 渲染 |
| 架构模式 | MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) |
| 异步与并发 | Kotlin Coroutines & Flow |
| 音频合成与导出 | Android `AudioTrack` 实时 44.1kHz 立体声合成引擎 + 离线渲染导出 |
| 网络请求 | OkHttp (`4.10.0`) |
| 构建与测试 | Gradle Kotlin DSL (`AGP 9.1.1`)、JUnit 4、Robolectric |

### 项目结构

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # 全面屏、高刷配置与日夜自适应主题入口
├── model/
│   └── SonifyModels.kt              # 工程、轨道、数学锚定、主题模式与 12 套内置预设
├── math/
│   └── MathParser.kt                # 数学表达式词法分析、语法树解析与求值引擎
├── audio/
│   ├── AudioEngine.kt               # 44.1kHz 实时多轨立体声合成引擎
│   ├── SonifyDspMath.kt             # DSP 振荡器、滤波器、音阶量化与声场算法
│   └── AudioExporter.kt             # 离线音频渲染与导出（MP3 / FLAC）
├── ai/
│   ├── AiProviderModels.kt          # OpenAI 兼容与 Anthropic 厂商预设与配置模型
│   ├── OpenAiMixerClient.kt         # 通用 REST 客户端、在线模型拉取与编曲方案解析
│   └── CapabilityRegistry.kt        # 结构化编曲指令能力约束与校验
├── data/
│   └── ProjectSerialization.kt      # 工程 JSON 序列化与历史版本兼容
├── viewmodel/
│   └── SonifyViewModel.kt           # 状态管理、防抖持久化与音频/AI 调度
└── ui/
    ├── SonifyScreen.kt              # 自适应单栏/双栏主界面与悬浮毛玻璃容器
    ├── theme/                       # 流光浅色 / 深空暗色双主题、字体与平滑过渡
    └── components/                  # 示波画布、公式工作台、参数锚定、合奏台、AI 面板与弹窗
```

### 环境要求与构建运行

- **Android Studio**：支持 AGP 9.x 的最新版本
- **JDK**：17（Gradle 编译目标兼容 Java 11）
- **Android SDK**：`minSdk = 24`（Android 7.0），`targetSdk = 36`，`compileSdk = 36`

#### 本地编译 Debug APK

```bash
./gradlew assembleDebug
```

> 说明：项目构建脚本已配置 `ensureDebugKeystore` 任务，在缺失本地 `debug.keystore` 的环境（如首次克隆或云端 CI）中会自动解码或通过 `keytool` 生成测试签名密钥，无需手动配置密钥文件。

生成的安装包位于：

```text
app/build/outputs/apk/debug/app-debug.apk
```

#### 运行核心单元测试

```bash
./gradlew :app:testDebugUnitTest --tests com.example.SonifyCoreTest
```

#### GitHub Actions CI

仓库已内置 `.github/workflows/main.yml`，在推送至 `main` 分支或手动触发 `workflow_dispatch` 时，会自动配置 Java 17、准备调试签名、执行 `./gradlew assembleDebug` 并将生成的 `app-debug-apk` 作为构建产物上传。

### AI 编曲配置说明

1. 切换至底部 **AI 编曲** 标签页，展开 **接口与模型配置**。
2. 选择预置服务商（或选择自定义 OpenAI / Anthropic 端点），填写对应的 API Key。
3. 点击 **拉取模型** 获取当前接口可用模型，或直接选择/输入模型 ID。
4. 输入自然语言编曲需求或点击快捷指令，即可生成多轨方案并进行应用前/后实时对比试听。

---

## English

**Sonify (函数声学)** is an interactive Android mathematical function synthesizer and multi-track music workstation built with Kotlin and Jetpack Compose. It transforms mathematical curves into expressive stereo sound around a clear creative workflow:

> **Compose `y = f(x)` -> Crop Domain `[x1, x2]` & Range `[y1, y2]` -> Anchor Math Features (`x`, `y`, slope `|y'|`) to Musical Parameters -> Multi-Track Ensemble, Live Performance & AI Arrangement**

### Key Features

- **Interactive Oscilloscope Canvas & Fluid Touch Physics**
  - Three direct canvas interaction modes: **Domain/Range Crop** (live window cropping), **Waveform Sculpt** (direct curve shaping), and **Touch Play** (instant auditioning on touch).
  - Dual **Waveform** and **Phase (Lissajous)** visualizations decoupled from root recomposition for smooth rendering on 90Hz / 120Hz / 144Hz+ displays.
- **Interactive Math Formula Workbench**
  - Safe math expression parser supporting `sin`, `cos`, `tan`, `asin`, `acos`, `atan`, `sinh`, `cosh`, `tanh`, `exp`, `ln`, `log`, `sqrt`, `abs`, `floor`, `ceil`, `round`, `sign`, `mod`, `min`, `max`, `step`, `saw`, `tri`, `noise`, plus `pi` and `e`.
  - Features syntax highlighting, quick formula blocks, draggable numeric parameter capsules (with 0.1x fine precision mode), and an expandable math keyboard.
- **Math-to-Music Parameter Anchoring**
  - Map vertical value `y`, horizontal progress `x`, and curve steepness `|y'|` to pitch, volume, brightness, reverb depth, and stereo panning.
  - Supports domain scan modes (Forward / Ping-Pong / Reverse) and, in Pro mode, bidirectional mapping (`-100%` to `+100%`) and range overflow behaviors (Clamp / Fold / Wrap).
- **Simple / Pro Dual Modes & 44.1kHz Real-Time Synth Engine**
  - **Simple Mode**: Streamlined workflow centered on interactive coordinates, parameter anchors, 10 timbres, global mood scales, and acoustic space presets.
  - **Pro Mode**: Unlocks ADSR envelopes, LPF/HPF/BPF filters, 16-step rhythm gate, track roles, 180-second multi-section timeline, master 3-band EQ, reverb/delay, and dynamic limiter.
  - Includes **12 curated presets**, up to **6 ensemble tracks** (with Mute/Solo), a live **XY Performance Pad**, undoable random variations, and offline audio export (MP3 / FLAC).
- **Universal AI Arrangement Assistant (OpenAI-Compatible & Anthropic)**
  - Supports both **OpenAI-compatible** and **Anthropic** REST APIs with built-in presets for OpenAI, Anthropic, DeepSeek, OpenRouter, Moonshot, Zhipu GLM, Qwen (DashScope), SiliconFlow, and custom endpoints.
  - Users only need to enter their API key locally in-app (`MODE_PRIVATE` preferences) to fetch online model lists, generate structured multi-track proposals, compare Before/After live audio previews, and apply or revert changes.
- **Luminous Glassmorphism UI & Day/Night Adaptive Theme**
  - Built with open-source real-time blur (**Haze**), ambient aurora backdrop, layered specular glass cards, floating top bar and bottom dock, and spring-physics controls with haptic feedback.
  - Full edge-to-edge and display cutout support with transparent system bars, plus **Adaptive (Follow System) / Day / Night** theme modes with smooth animated color transitions.

### Tech Stack

| Category | Technology |
| --- | --- |
| Language | Kotlin |
| UI Framework | Jetpack Compose + Material Design 3 |
| Real-Time Blur & Graphics | [Haze](https://github.com/chrisbanes/haze) (`1.5.2`) + Custom GPU Canvas |
| Architecture | MVVM (`ViewModel` + `StateFlow` + `collectAsStateWithLifecycle`) |
| Concurrency | Kotlin Coroutines & Flow |
| Audio & DSP | Real-time 44.1kHz Stereo `AudioTrack` Synth Engine + Offline Renderer |
| Networking | OkHttp (`4.10.0`) |
| Build & Testing | Gradle Kotlin DSL (`AGP 9.1.1`), JUnit 4, Robolectric |

### Project Structure

```text
app/src/main/java/com/example/
├── MainActivity.kt                  # Edge-to-edge, high refresh rate & adaptive theme entry
├── model/
│   └── SonifyModels.kt              # Project, track, math anchor, theme mode & 12 presets
├── math/
│   └── MathParser.kt                # Expression tokenizer, AST parser & evaluator
├── audio/
│   ├── AudioEngine.kt               # Real-time 44.1kHz multi-track stereo synth engine
│   ├── SonifyDspMath.kt             # Oscillators, filters, scale quantization & spatial DSP
│   └── AudioExporter.kt             # Offline audio rendering & export (MP3 / FLAC)
├── ai/
│   ├── AiProviderModels.kt          # OpenAI-compatible & Anthropic provider presets
│   ├── OpenAiMixerClient.kt         # REST client, online model listing & proposal parser
│   └── CapabilityRegistry.kt        # Structured arrangement validation & schema constraints
├── data/
│   └── ProjectSerialization.kt      # Project JSON serialization with backward compatibility
├── viewmodel/
│   └── SonifyViewModel.kt           # UI state, debounced persistence & audio/AI orchestration
└── ui/
    ├── SonifyScreen.kt              # Adaptive mobile/tablet layout & Haze glass container
    ├── theme/                       # Frost Light / Cosmic Dark palettes & animated transitions
    └── components/                  # Oscilloscope, formula workbench, anchors, mixer & dialogs
```

### Requirements & Building

- **Android Studio**: Latest version supporting AGP 9.x
- **JDK**: 17 (Java 11 bytecode target)
- **Android SDK**: `minSdk = 24` (Android 7.0), `targetSdk = 36`, `compileSdk = 36`

#### Build Debug APK Locally

```bash
./gradlew assembleDebug
```

> Note: `app/build.gradle.kts` includes an automatic `ensureDebugKeystore` task that decodes or generates a local `debug.keystore` via `keytool` when absent, so debug builds work out of the box in fresh clones and cloud CI environments.

Output APK path:

```text
app/build/outputs/apk/debug/app-debug.apk
```

#### Run Core Unit Tests

```bash
./gradlew :app:testDebugUnitTest --tests com.example.SonifyCoreTest
```

#### GitHub Actions CI

`.github/workflows/main.yml` automatically sets up Java 17, provisions a temporary debug keystore if needed, runs `./gradlew assembleDebug` on pushes to `main` or manual dispatch, and uploads the resulting APK as `app-debug-apk`.

### Configuring AI Arrangement

1. Open the **AI Arrange (AI 编曲)** tab and expand **Endpoint & Model Settings (接口与模型配置)**.
2. Choose a built-in provider preset (or a Custom OpenAI / Anthropic endpoint) and enter your API key.
3. Tap **Fetch Models (拉取模型)** to load available models online, or type a model ID directly.
4. Enter a musical direction prompt or tap a quick action to preview Before/After arrangements in real time.
