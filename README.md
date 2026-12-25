# THE F-TAP (with Last Call Mode)

**100% Local, Zero-Account, RAM-Only Android Privacy Bouncer, Sobriety Alarm & Comedy Tavern** — built on a **Cross-Platform Shared Brain** (`shared/` + `android/` + `docs/` + `adapters/`).

- **Live Web App & Showcase (GitHub Pages):** **[https://rogerskyle0506-ui.github.io/f-TAP/](https://rogerskyle0506-ui.github.io/f-TAP/)**
- **Latest Build:** `v1.1.4` (raw downloadable APK: **`f-TAP-v1.1.apk`**)
- **Zero Cloud / Zero Tracking / Zero Ads:** No logins, no analytics SDKs, no subscriptions. Intercepted notifications stay strictly in volatile RAM until wiped.

---

## Meet the 6 Photorealistic Animated Bartenders

All 6 bartenders run at 60 FPS seamlessly behind the 3D charred-oak bar rail (`bar_counter_ledge.webp`) with pixel-locked zero-jitter lip-sync (`idle ↔ talk`) and tap-to-act signature animations:

| Bartender | Short Name | Voice & Special Behavior |
| :--- | :--- | :--- |
| **The Chill Bartender** | `Chill` | Calm neighborhood voice of reason. Slides a crystal whiskey rocks glass across the bar. |
| **The Karen** | `Karen` | Rules-obsessed policy enforcer. Fires a 3-pose *"I want your manager!"* disgust/shout sequence. |
| **The Executive** | `Exec` | Dry corporate risk mitigation & compliance notices. |
| **Unfiltered** | `Unfiltered` | Scorched-earth dive-bar veteran, zero apologies. Slides a whiskey glass on pour. |
| **The Holy One** | `Holy One` | **Automatic Clean Mode (PG / Anti-Profanity Filter)** with corny, non-offensive biblical dad jokes. |
| **The Orange Barron** | `Barron` | **Exclusive Barron Weave Engine (`orange_barron_pack.json`)** — 100% isolated speech patterns, "The Weave" tangents, "Sir" stories, nicknames & 500,000+ exclusive responses/excuses (zero mixing with other bartenders). |

### Rule #1 vs. Clean Mode
- **Rule #1 (Default Cast):** Everyday adult profanity is wide open. `SafetyGate.kt` enforces **two hard lines only**: explicit hate speech/racism and threats of murder, violence, or physical harm.
- **Automatic Clean Mode (`The Holy One`):** Selecting **The Holy One** activates `ProfanityScrubber` app-wide—scrubbing profanity from *The F-Tap Daily* headlines, Bar Credit verdicts, TTS morning briefings, *Take the Bullet*, *Wingman*, *Sobriety Alarm*, *Drop-In*, and *AI Switchboard* replies automatically.

---

## Core Android Features

### 1. Total-Silence Last Call Mode & Red Rope Call Bouncer
- **Automatic Do Not Disturb Lock (`BlackoutDndManager.kt`):** Turning **Last Call** ON automatically engages Android Do Not Disturb (using a dedicated `AutomaticZenRule` with `allowPriorityChannels(true)` on Android 15+, or strict priority policy with automatic restore on Android 8–14). Reopening the bar or passing your Morning Alarm restores normal sound automatically.
- **Zero Self-Spam:** Blocked texts and calls never wake your screen, chime, or pop up—they update a strictly silent tray counter (`IMPORTANCE_MIN`) and wait in RAM for your morning paper.
- **Real Phone Call Blocker (`BlackoutCallScreeningService.kt`):** Silences and rejects non-VIP incoming calls during Last Call via Android's `CallScreeningService`.
- **3-Layer Red Rope Breakthrough (Pierces DND):**
  1. **VIP Velvet Rope:** Whitelist contacts by name or phone number—their texts and calls pierce DND immediately.
  2. **Safe Words:** Custom trigger words (`911`, `hospital`, `emergency`, etc.) punch straight through DND with full message relay.
  3. **3× Rapid Emergency Repeat:** 3 texts or 3 calls from the same sender inside 2 minutes automatically break through DND.

### 2. Morning Sobriety Alarm & Barstool Confessions
- **3-Step Sobriety Lock (`SobrietyAlarmActivity.kt` + `SobrietyEngine.kt`):** Pierces Do Not Disturb and the lock screen. Silence it by passing **(1) Reverse Math** → **(2) Reaction Tap** → **(3) Steady-Hand Balance Check** (Standard or Brutal difficulty, with escalating **Shame Mode** lockouts).
- **Zero Ghost Alarms (`SobrietyAlarmController.kt`):** Singleton audio/vibration controller + single-task activity routing guarantees jumping between apps never hides or doubles an active alarm.
- **Barstool Confessions (`ConfessionVault.kt`):** Private bedtime voice memos stored strictly inside app cache (`cacheDir/barstool_confessions/`) with one-tap **Burn All** incineration.

### 3. The F-Tap Daily, Wingman Studio & Offline OCR Drop-In
- **The F-Tap Daily (`DailyBroadsheetEngine.kt`):** Vintage morning broadsheet summarizing RAM-only chaos stats, Bar Credit Score, 4 Heraldic Trophies, local Android TTS Morning Briefing (with voice-engine switcher), and an animated **Complaint Bin Shredder**.
- **Wingman & Take the Bullet (`ReplyCombinerCore.kt`):** 5 Generation Dialects (`Old School`, `Gen X`, `Millennial`, `Gen Z`, `Gen Alpha`) × 6 Bartenders × Weekly Slang OTA packs + live Android `RemoteInput` Direct Shade Reply queue.
- **Offline Screenshot Drop-In (`ScreenshotOcrEngine.kt`):** Share any text or screenshot straight into f-TAP for 100% offline ML Kit OCR, Chaos Scoring, and an instant bartender roast.

### 4. Sandboxed 3-Tier AI Switchboard & Release Security
- **Tier 1 (Chip AI):** Foreground detection for Android AICore / ML Kit GenAI Prompt API.
- **Tier 2 (Home PC / BYO-AI / LiteRT):** Connect to your own LAN Ollama (`:11434`) or LM Studio (`:1234`), local `.litertlm`/`.task` weights, or your own OpenAI-compatible HTTPS API key.
- **Hardware-Backed Encryption (`SecureKeyVault.kt`):** User-supplied API keys are encrypted at rest with **AES-256-GCM** inside `AndroidKeyStore`.
- **Anti-Karen Screenshot Shield:** `FLAG_SECURE` blacks out screenshots and screen recordings across the app, triggering a 5-second `#000000` **Caught Red-Handed** flash.
- **Hardened Release Build:** R8 code minification (`isDebuggable = false`), system-CA-only `network_security_config.xml`, HTTP redirect blocking, private-LAN-only cleartext enforcement, and `android:allowBackup="false"`.

---

## GitHub Pages Web App

The interactive browser companion lives in `docs/` (with a matching root `index.html` loader so GitHub Pages works seamlessly whether your Pages source is set to **`main / (root)`** or **`main / docs`**):

- **Live URL:** [https://rogerskyle0506-ui.github.io/f-TAP/](https://rogerskyle0506-ui.github.io/f-TAP/)
- Includes all 6 live animated WebP bartenders, 3-Part Roast generator, Wingman & Take the Bullet Studio, Drop-In Chaos Scorer, F-Tap Daily + TTS Briefing + Complaint Shredder, Privacy/Terms pages, and Android APK download links.

---

## Repository Layout

```text
f-TAP/
├── index.html                        # Root GitHub Pages entrypoint (loads docs/ seamlessly)
├── docs/                             # Full GitHub Pages Web Companion & PWA (assets + Shared Brain JSON)
├── android/                          # Native Android app (Kotlin + Jetpack Compose + Gradle 9.9.4 / AGP 9.5.3)
├── shared/
│   ├── assets/art/                   # Master photorealistic cutouts & hero art (all 6 bartenders)
│   ├── assets/character_prompts/     # Shared bartender prompt JSONs
│   ├── assets/dialects/              # 5 generation dialects + Wingman bank + Weekly Slang OTA
│   └── scripts/
│       ├── ui_forge.py               # Pixel-lock WebP animation forge + Android & docs/ asset sync
│       └── slang_scout.py            # Weekly Slang OTA generator
├── adapters/                         # Cross-platform adapter guides (Web/PWA, iOS, Windows)
├── PRIVACY.md                        # Plain-English Privacy Policy
└── TERMS.md                          # Terms of Service & House Rules
```

---

## Automated GitHub Actions Build & Release Signing

1. **Asset Forge & Unit Tests:** `.github/workflows/build_apk.yml` automatically runs `slang_scout.py`, `ui_forge.py`, all JVM unit tests (`gradle testDebugUnitTest`), and compiles signed release + debug APKs on Gradle `9.9.4` / JDK 17.
2. **Short Downloadable APK Name:** Release APKs are automatically renamed from `app-release.apk` to **`f-TAP-v<major>.<minor>.apk`** (for example, `1.1.4` outputs **`f-TAP-v1.1.apk`**), while keeping the full version (`1.1.4`) inside Android's package manifest and the GitHub Actions artifact name (`f-TAP-v1.1.4-SIGNED-release-apk`).
3. **Permanent Release Signing:** Add `FTAP_KEYSTORE_BASE64`, `FTAP_KEYSTORE_PASSWORD`, `FTAP_KEY_ALIAS`, and `FTAP_KEY_PASSWORD` in **Repository Settings → Secrets and variables → Actions** (or generate one via **Actions → Generate Signing Keystore**) so every release updates cleanly over previous installs.
4. **Automated ZIP Extraction:** With the `WORKFLOW_PAT` secret configured, pushing a new `f-TAP-v*.zip` archive triggers `unzip_repo.yml` to unpack all source files and `.github/workflows/` directly in place.

---

## Legal
- [Privacy Policy](PRIVACY.md) • [Terms of Service & House Rules](TERMS.md)
- Proprietary Software — **All Rights Reserved**.
