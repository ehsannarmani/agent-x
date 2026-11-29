# Free LLM API Providers

Looking to run **AgentX** without paying up front? Below is a community-maintained list of **free** and **free-tier** OpenAI-compatible LLM API providers—as well as local self-hosted options—that you can plug directly into AgentX during onboarding or in **Settings → Edit Connection**.

> **Tip for AgentX:** Because AgentX executes multi-step coding workflows using tool calls (`run_command`, `read_file`, `write_file`, etc.), select models that support **function / tool calling** for the best experience.

---

## Cloud Providers (Free Tier)

| Provider | Base URL (for AgentX) | API Key / Auth | Notes |
| :--- | :--- | :--- | :--- |
| **[CoArena](https://coarena.ai/)** | `https://coarena.ai/api/v1` | Free account API key | Offers a free daily usage tier with access to frontier & open-weight models |
| **[OpenRouter](https://openrouter.ai/)** | `https://openrouter.ai/api/v1` | Free account API key (`sk-or-...`) | Offers a catalog of `:free` models; filter by `:free` after model discovery |
| **[Groq](https://console.groq.com/)** | `https://api.groq.com/openai/v1` | Free account API key (`gsk_...`) | Very fast inference with generous free rate limits (no card required) |
| **[Google AI Studio (Gemini)](https://aistudio.google.com/)** | `https://generativelanguage.googleapis.com/v1beta/openai` | Gemini API key | Free tier available for Gemini models with strong tool-calling support |
| **[Cerebras](https://cloud.cerebras.ai/)** | `https://api.cerebras.ai/v1` | Free account API key (`csk-...`) | High-speed inference free tier for open-weight models |
| **[Mistral AI (La Plateforme)](https://console.mistral.ai/)** | `https://api.mistral.ai/v1` | Mistral API key | Free Experiment tier for prototyping with Mistral & Codestral models |
| **[GitHub Models](https://github.com/marketplace/models)** | `https://models.inference.ai.azure.com` | GitHub Personal Access Token (PAT) | Free prototyping quota for multiple flagship & open models with a GitHub account |
| **[NVIDIA NIM](https://build.nvidia.com/)** | `https://integrate.api.nvidia.com/v1` | NVIDIA Build API key (`nvapi-...`) | Free developer credits/tier for hosted open-weight models |
| **[Hugging Face Inference](https://huggingface.co/settings/tokens)** | `https://router.huggingface.co/v1` | Hugging Face access token (`hf_...`) | Unified OpenAI-compatible router across inference providers |

> **Note:** Cloud provider free tiers, rate limits, and supported models change frequently. Always verify current quotas and terms on the provider's official dashboard.

---

## Local & Self-Hosted (100% Free)

You can leave the **API Key** field empty for local servers running on your PC over LAN or directly on your device:

| Runtime | Typical Base URL | Notes |
| :--- | :--- | :--- |
| **[Ollama](https://ollama.com/)** | `http://<your-ip>:11434/v1` | Run open-weight coding models locally on your computer or local network |
| **[LM Studio](https://lmstudio.ai/)** | `http://<your-ip>:1234/v1` | Enable Local Server + CORS/LAN access in LM Studio settings |
| **[vLLM](https://docs.vllm.ai/)** / **[llama.cpp](https://github.com/ggml-org/llama.cpp)** | `http://<your-ip>:<port>/v1` | Any self-hosted OpenAI-compatible server exposing `/models` & `/chat/completions` |

---

## How to Configure in AgentX

1. Open **Onboarding → Provider Configuration** (or **Settings → Edit Connection**).
2. Paste one of the **Base URL** values above.
3. Enter your **API Key** (or leave blank for local servers like Ollama).
4. Proceed to **Model Discovery** to fetch available models automatically, or add a model ID manually.

---

## Contribute to This List

Know another free LLM API provider, updated endpoint, or great free coding model that works well with AgentX? **Contributions are very welcome!**

1. Fork the repository.
2. Add or update the entry in `FREE_LLM_PROVIDERS.md` (include the official provider link, OpenAI-compatible Base URL, and auth notes).
3. Submit a Pull Request so the whole community can benefit!
