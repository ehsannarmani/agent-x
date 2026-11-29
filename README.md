# AgentX

An open-source **AI coding agent and Linux developer workspace for Android** — powered by the **Termux terminal** and a rootless **Debian GNU/Linux** environment.

AgentX turns your Android phone into a portable coding environment where an autonomous AI agent can **build websites, mobile apps, APIs, and scripts — writing and editing code, installing packages, running shell commands, and executing projects** directly on your device.

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0%2B)-3DDC84?logo=android&logoColor=white)
![Terminal](https://img.shields.io/badge/Terminal-Powered%20by%20Termux-000000?logo=gnu-bash&logoColor=white)

![AgentX On-Device Flow](docs/screenshots/hero-banner.png)

---

## Why AgentX?

Most mobile AI apps are plain chat wrappers. **AgentX** gives the AI real hands inside a full Linux userspace on your phone:

- **Build Websites, Apps & More on Mobile:** Ask the agent to scaffold a website, web app, Android project, or Python script, edit files with inline diffs, and iterate inside workspaces bound directly to your device storage.
- **Compile, Run & Test Locally:** Install compilers, runtimes, and CLI tools via `apt` (`python`, `git`, `nodejs`, `openjdk`, Gradle, etc.) and run them inside an isolated Debian environment without root access.
- **Preview Websites & Open Outputs on Your Phone:** Start a local web server and preview the website right in your mobile browser, or launch Android's package installer for generated APKs directly from the agent.

---

## Powered by Termux Terminal & Rootless Linux

Under the hood, AgentX combines **Termux's battle-tested terminal stack** with a self-contained Debian runtime:

- **Termux Terminal Emulator (`com.termux.terminal` & `com.termux.view`):** Embedded interactive terminal view backed by native C/JNI pseudoterminal (`terminal-pty`) subprocess management (`terminal_pty.c` + `PtyBridge`).
- **Rootless Debian 12 (Bookworm) Userspace:** Automatically bootstraps an `aarch64` Debian rootfs sourced from [`termux/proot-distro`](https://github.com/termux/proot-distro) and runs it via **PRoot** — no root required.
- **Cryptographic Verification:** Rootfs and PRoot binaries are verified with SHA-256 checksums during setup.
- **Live Bind-Mounted Workspaces:** Host project directories are bind-mounted into PRoot (`All Files Access`) so edits made by the agent, the interactive terminal, or external Android editors stay instantly synchronized.

---

## Key Features

### Autonomous Coding Agent & Tooling
AgentX uses a streaming tool-calling loop with automatic context-window tracking and conversation compaction (`ContextCompressor`) so long coding sessions stay within model limits.

| Tool | Environment | Purpose |
| :--- | :--- | :--- |
| `run_command` | Linux (PRoot) | Execute bash commands, builds, package installs, and background daemons |
| `stop_daemon` | Linux (PRoot) | Terminate long-running background processes started by the agent |
| `read_file` | Linux / Workspace | Inspect source files, logs, and configs with line ranges |
| `write_file` | Linux / Workspace | Create or modify files with inline Git-style diff visualization |
| `list_files` | Linux / Workspace | Browse workspace and container directory structures |
| `search_files` | Linux / Workspace | Search across project files for symbols, patterns, and references |
| `open_file` | Android Host | Open/share outputs or launch Android's package installer for built `.apk` files |
| `open_url` | Android Host | Open documentation links or local `localhost` web previews in the Android browser |

### Extensible AI Provider Support
- **Pluggable Provider Architecture:** Built around a modular `ProviderRegistry` so new AI providers can be added easily — currently supporting **OpenAI-compatible** endpoints (**OpenAI**, **OpenRouter**, **Groq**, **Ollama**, **vLLM**, **LM Studio**, and custom/self-hosted servers), with more native providers planned and open for community contributions.
- **Auto-Discovery & Context Tuning:** Automatically fetches available models via `GET /v1/models`, supports auto-detected and custom context window limits, and lets you configure custom models anytime in Settings.
- **Free LLM Providers Guide:** Check out [FREE_LLM_PROVIDERS.md](FREE_LLM_PROVIDERS.md) for a curated list of free cloud tiers and local servers you can use right away (PRs to expand the list are welcome!).

### Developer-First Mobile UI
- **Jetpack Compose + Material 3:** Graphite & Electric Blue design system with animated Dark and Light theme support.
- **Interactive Terminal Screen:** Jump into a full Termux-backed shell inside any workspace at any time.
- **Rich Markdown & RTL/BiDi Support:** Renders headings, lists, blockquotes, syntax-styled code blocks, and inline diffs, with smart bidirectional (`BidiUtils`) support for mixed RTL/LTR languages (e.g., Persian/Arabic with inline English code).

---

## Architecture

AgentX follows **Clean Architecture + MVI** (`ViewModel`, `StateFlow`, `Intent`, `Effect`):

```text
app/src/main/
├── cpp/                        # Native PTY JNI bridge (CMake + terminal_pty.c)
└── java/
    ├── com/termux/             # Embedded Termux terminal emulator & TerminalView
    └── io/github/ehsannarmani/agentx/
        ├── core/               # Agent engine, tools, prompt builder, PRoot/Linux runtime, design system, utils
        ├── data/               # Room DB, DataStore, Keystore security, LLM provider implementations, repositories
        ├── domain/             # Models, repository interfaces, use cases
        ├── di/                 # Koin dependency injection modules
        └── presentation/       # Onboarding, Workspaces, Agent chat, Terminal, and Settings screens
```

---

## Getting Started (Building from Source)

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.5.1` and Kotlin `2.2.10`)
- **JDK 17+**
- **Android NDK** (`29.0.14206865` configured in `app/build.gradle.kts`) & **CMake 3.22.1+**
- **Android Device:** `arm64-v8a` device running Android 7.0+ (API 24+) is recommended for the Debian ARM64 Linux runtime.

### Clone & Build

```bash
git clone https://github.com/ehsannarmani/agent-x.git
cd agent-x

# Build Debug APK
./gradlew assembleDebug

# Run Unit Tests
./gradlew testDebugUnitTest
```

### First-Launch Setup
1. **Welcome:** Launch AgentX and start the setup wizard.
2. **Provider Config:** Configure your AI provider Base URL (e.g. `https://api.openai.com/v1`, `https://openrouter.ai/api/v1`, or your local Ollama URL) and optional API key — see [FREE_LLM_PROVIDERS.md](FREE_LLM_PROVIDERS.md) for free options.
3. **Model Discovery:** Select the inference models you want available in your workspaces.
4. **Linux Environment:** Grant `All Files Access` (for bind-mounting workspaces) and notification permissions, then download & bootstrap the Debian 12 userspace (~43 MB compressed).
5. **Create a Workspace & Code:** Pick or create a project directory and start prompting the agent or opening the Termux terminal.

---

## Acknowledgments

- **[Termux](https://github.com/termux/termux-app)** & **[proot-distro](https://github.com/termux/proot-distro)** — for the terminal emulator, terminal view components, and Debian rootfs distribution powering AgentX's terminal and Linux runtime.
- **[PRoot](https://proot-me.github.io/)** — for enabling rootless Linux userspace execution on Android.

---

## Contributing

Contributions, bug reports, and pull requests are welcome!
1. Fork the repository
2. Create a feature branch (`git checkout -b feat/my-feature`)
3. Run tests (`./gradlew testDebugUnitTest`)
4. Open a Pull Request
