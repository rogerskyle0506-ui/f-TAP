# Web / PWA Adapter (Shared Brain Consumer)
Consumes `../../shared/assets/dialects/*.json` and `../../shared/assets/character_prompts/*.json`.
- **Tier 1:** Chrome Built-in AI (`LanguageModel` / Prompt API) when supported.
- **Tier 2:** Local Ollama (`http://localhost:11434/v1`) or LM Studio (`http://localhost:1234/v1`).
- **Tier 3:** Universal Core Engine 3-Part Reply Combiner (works 100% offline in any browser).
