# The F-Tap (v1.2 — Final Release)

**Rabbit Productions** · **Offline-First Android Privacy & Auto-Responder App**  
**Release:** `v1.2` (`versionName = "1.2.0"`, `versionCode = 32`) · **APK:** `f-TAP-v1.2.apk`

The F-Tap puts a bartender between your phone and late-night chaos. Built to run **100% offline** with zero cloud tracking, hardware-backed encryption, and embedded neural voices, it intercepts incoming messages during **Last Call**, responds in character, tracks repeat texters, and hands you a morning broadsheet—before wiping overnight memory clean.

---

## Key Features

### 11-Character Bartender Cast
Switch bartenders on the fly from the 3-column Tavern grid. Clean Mode (`PG`) characters automatically scrub profanity across every screen, auto-reply, and morning briefing.

| Bartender | Short Label | Mode | Offline Voice Pack (`Voices` Release) |
| :--- | :--- | :--- | :--- |
| **The Chill Bartender** | Chill | Standard | Built-in Offline Neural Voice |
| **The Karen** | Karen | Standard | Built-in Offline Neural Voice |
| **The Executive** *(The Professional)* | Executive | Standard | `GeorgeCarlinVoice.zip` |
| **The Unfiltered** | Unfiltered | Standard | Built-in Offline Neural Voice |
| **The Holy One** | Holy One | Clean (PG) | Built-in Offline Neural Voice |
| **The Orange Barron** | Barron | Standard | `OrangeBarronVoice.zip` |
| **Sector 7G Dad** | Donut Dad | Standard | `DonutDadVoice.zip` |
| **8-Mile Slim** | Slim | Standard | `SlimLyricistVoice.zip` |
| **El Skater** | Skater | Standard | `ElSkaterVoice.zip` |
| **B-Mode** | B-Mode | Clean (PG) | `BModeVoice.zip` |
| **J-Core** | J-Core | Clean (PG) · Live Hologram | `JCoreVoice.zip` |

* **J-Core Live 60 FPS Hologram:** Renders a real-time floating 3D holographic code matrix that breathes **emerald ↔ aqua-cyan** when all clear, pulses **crimson-red** on intercepted messages or No-Snitch alerts, and cycles multi-color waveforms synced to live speech.

### 1-to-50 Re-Offender Escalation & Smart Intent Detection
* **Bot-Aware Responses:** Detects whether a repeat sender is bantering with the bartender or ignoring the bot and continuing to text you, responding in character.
* **50-Step Non-Generic Ladder:** Escalates across 6 distinct stages (First Cutoff → Reminder → Losing Patience → Full Bouncer Mode → Hall of Fame Chaos → Final Boss Cutoff at message #50) with zero generic repeats.
* **Smart 3x Emergency Guard:** Friends joking around with the bartender won't trip the 3x Emergency Repeat DND bypass—while **Safe Words** (`911`, `emergency`, `hospital`, etc.) and ignored urgent pings still break through immediately.
* **Automatic Morning Memory Wipe:** All re-offender counters and reply slots live strictly in RAM (never written to disk) and flush automatically when the morning Sobriety Alarm fires or clears, when you open **The F-Tap Daily**, or when you switch back to **Open Bar**.

### Unmistakable Bartender Identity & Zero Self-Echo
* **Branded Auto-Replies:** Every intercepted reply clearly identifies the active bartender (`[The F-Tap • <Bartender>]`), uses natural first-name greetings (`Hey Alex`), and includes a footer confirming the bartender replied on your behalf.
* **Compact Transparent PNG Share Cards:** Sharing from **Take the Bullet** or **Wingman** attaches a crisp `240×300` transparent bartender cutout PNG alongside the message (and attaches automatically to notification Quick Replies on messaging apps that support `image/png`).
* **4-Layer Self-Echo Protection:** Filters out WhatsApp/messaging self-echo `"You"` notifications so the app never replies to its own outgoing messages.

### 100% Offline Neural Voices (`sherpa-onnx`)
* **Built-In Offline Engine:** Ships with an embedded `sherpa-onnx` runtime and bundled offline neural voices for immediate 24/7 offline speech with sentence-by-sentence streaming and zero sentence end-clipping.
* **1-Tap Voice Studio Auto-Install:** Open the **AI** tab → **Voice Studio** to auto-download, unpack, and patch any of the 7 custom Piper `.onnx` voice packs directly from the permanent **`Voices`** GitHub release, or import local `.zip` / `.onnx` files offline.

### Core Tavern Suite
* **Last Call / On the Clock / Open Bar:** One-tap DND & auto-responder modes with a Quick Settings tile.
* **No-Snitch Trap:** Full-screen scroll-safe roast overlay with a 5-second countdown if someone grabs your phone.
* **The F-Tap Daily:** Morning newspaper broadsheet summarizing overnight activity with optional spoken briefing.
* **Sobriety Lock Alarm:** Morning wake-up alarm with bartender roasts and automatic overnight memory cleanup.
* **Privacy & Security:** Hardware-backed **AES-256-GCM** Android Keystore storage, R8 minification, and zero telemetry.

---

## Installation

1. Open the **[Releases](../../releases)** page and download **`f-TAP-v1.2.apk`** from the **`v1.2.0`** release.
2. Install the APK on Android (allow installs from your browser/files app if prompted).
3. Grant **Notification Access** and **Do Not Disturb** permissions when prompted inside the app so Last Call can intercept and reply to messages.
4. *(Optional)* Open **AI → Voice Studio** and tap **`AUTO-INSTALL`** on any custom character voice pack to pull it from the permanent **`Voices`** release.

---

## Repository Structure

```text
f-TAP/
├── .github/workflows/
│   ├── build_apk.yml              # Builds assets, runs unit tests, signs & publishes f-TAP-v1.2.apk
│   ├── clean_repo.yml             # Manual repository cleanup workflow
│   ├── deploy_pages.yml           # Deploys docs/ showcase to GitHub Pages
│   ├── generate_keystore.yml      # Release signing keystore helper
│   ├── optimize_voices.yml        # Voice pack optimization utility
│   ├── slang_scout.yml            # Weekly offline slang pack updater
│   └── unzip_repo.yml             # Multi-ZIP extractor (supports split part1-art + part2-app uploads)
├── android/app/src/main/java/com/theftap/
│   ├── MainActivity.kt            # App entry, navigation, share intents & voice import hooks
│   ├── SobrietyAlarmActivity.kt   # Morning Sobriety Lock alarm & RAM memory flush
│   ├── data/                      # BlackoutStore & AES-256-GCM SecureKeyVault
│   ├── engine/                    # Core offline engines:
│   │   ├── ReOffenderEscalationEngine.kt  # 1-to-50 escalation & bot-vs-user intent detection
│   │   ├── ReplyCombinerCore.kt           # 11-character reply builder & Clean Mode scrubber
│   │   ├── SherpaOfflineVoiceEngine.kt    # Embedded sherpa-onnx streaming TTS worker
│   │   ├── OfflineVoicePackManager.kt     # 1-tap Voices release downloader & ZIP importer
│   │   ├── OnnxVoicePatcher.kt            # Pure-Kotlin on-device ONNX metadata patcher
│   │   ├── BartenderShareMedia.kt         # Compact 240x300 transparent PNG share exporter
│   │   ├── ChaosScorer.kt                 # RAM-only re-offender tracker & self-echo guard
│   │   └── DailyBroadsheetEngine.kt       # Morning F-Tap Daily broadsheet generator
│   ├── model/                     # BartenderModels (11 characters, badges, voice slots)
│   ├── service/                   # BlackoutService, DirectReplyQueue, AlarmReceiver, DND & Call Screening
│   ├── ui/                        # Jetpack Compose screens, 60 FPS AnimatedBartenderStage & VoiceStudioCard
│   └── viewmodel/                 # TavernViewModel (isolated 20 Hz lip-sync & morning wipe hooks)
├── android/app/src/test/          # JUnit test suite (escalation, echo guard, privacy, animations, legal)
├── shared/
│   ├── assets/art/                # Lossless master PNG portraits & hero artwork
│   ├── assets/character_prompts/  # Persona definitions for all 11 bartenders
│   ├── assets/dialects/           # Offline dialect & slang packs
│   └── scripts/                   # build_assets.py, slang_scout.py, inject_barron_voice.py
└── docs/                          # GitHub Pages web preview & synced WebP sprites
```

---

## Release & Voice Hosting Notes

* **Permanent `Voices` Release:** All 7 custom voice ZIPs (`OrangeBarronVoice.zip`, `GeorgeCarlinVoice.zip`, `DonutDadVoice.zip`, `SlimLyricistVoice.zip`, `ElSkaterVoice.zip`, `BModeVoice.zip`, `JCoreVoice.zip`) live in the dedicated `Voices` release tag, which is protected from automatic release pruning.
* **Split Archive Uploads:** Large updates can be uploaded to the repository root as `f-TAP-v1.2.0-part1-art.zip` (lossless master PNGs) and `f-TAP-v1.2.0-part2-app.zip` (app code & workflows); `unzip_repo.yml` extracts both in sorted order and triggers the full build pipeline automatically.

---

## Documentation & Legal

* [Installation Guide](INSTALL.md)
* [User Guide](USER_GUIDE.md)
* [Release Notes](RELEASE_NOTES.md)
* [Privacy Policy](PRIVACY.md)
* [Terms of Use](TERMS.md)

© 2026 **Rabbit Productions**. All rights reserved.