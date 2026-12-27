# The F-Tap — Version 1.2 (Final Release)

**Your 100% Free, Offline-First Privacy Bouncer, Call Blocker, Sobriety Alarm & Comedy Tavern for Android**  
*Published by Rabbit Productions*

**The F-Tap** puts a bartender between your phone and late-night chaos. Turn on **Last Call** before bed or during downtime to silence incoming calls and chat notifications automatically, let only your **VIPs and real emergencies** break through, let your bartender banter with repeat texters on a **1-to-50 escalation ladder**, and wake up to a **3-Step Sobriety Alarm** and your personalized morning newspaper—all with **zero accounts, zero ads, zero subscriptions, and zero cloud tracking**.

---

## Quick Links

- **Download The F-Tap v1.2 (Free Signed APK):** [Latest GitHub Release (`f-TAP-v1.2.apk`)](https://github.com/rogerskyle0506-ui/f-TAP/releases/latest)
- **Offline Custom Voice Packs:** [Permanent `Voices` Release](https://github.com/rogerskyle0506-ui/f-TAP/releases/tag/Voices)
- **Try the Live Web Companion:** [https://rogerskyle0506-ui.github.io/f-TAP/](https://rogerskyle0506-ui.github.io/f-TAP/)
- **Installation & Permissions Setup Guide:** [INSTALL.md](INSTALL.md)
- **Complete User Guide & AI Setup:** [USER_GUIDE.md](USER_GUIDE.md)
- **Privacy Policy & Data Transparency:** [PRIVACY.md](PRIVACY.md)
- **Terms of Service & House Rules:** [TERMS.md](TERMS.md)
- **Version 1.2 Release Notes:** [RELEASE_NOTES.md](RELEASE_NOTES.md)

---

## Final v1.2 Feature Highlights

### Eleven Animated Bartenders — Including Clean Mode & Live Hologram
Switch bartenders anytime from **The Bar**. Every character includes lip-synced speech animation, custom reactions, a dedicated portrait card, and their own **1,250–1,350+ line catchphrase & lore library (14,642 unique lines total)** dealt from a no-repeat shuffle bag:

| Bartender | Style | Signature Behavior |
| :--- | :--- | :--- |
| **The Chill Bartender** | Laid-back & steady | Calm voice of reason who slides a whiskey rocks glass across the bar. |
| **The Karen** | Strict house policy | Rules-obsessed enforcer with an animated *"I want your manager!"* rant sequence. |
| **The Executive** | Dry corporate | Formal cutoff notices, risk assessments, and zero-nonsense compliance lines. |
| **Unfiltered** | Dive-bar veteran | Blunt, scorched-earth adult comedy with zero apologies. |
| **The Holy One** | **Clean Mode (PG)** | 100% profanity-free, family-friendly mode with corny biblical dad jokes. |
| **The Orange Barron** | **Exclusive Speech Pack** | Isolated hyperbolic speech engine with over a million unique roasts, excuses, and reactions. |
| **Sector 7G Dad** | Donut-fueled inspector | Goofy blue-collar safety inspector guarding your tab between pink frosted donuts. |
| **8-Mile Slim** | Rapid-fire lyricist | Sharp-tongued battle-rap bouncer shutting down 2 AM drama on the mic. |
| **El Skater** | Street prankster | Cheeky skateboard-carrying prankster kicking late-night texts to the curb. |
| **B-Mode** | **Clean Mode (PG)** | Cozy retro handheld arcade buddy with animated pixel talking screen. |
| **J-Core** | **Clean Mode (PG) • Live Hologram** | Refined British holographic butler rendered as a live 60 FPS pulsing 3D code matrix (emerald/aqua all-clear, crimson alert pulse, multi-color speech sync). |

### 1-to-50 Re-Offender Escalation & Smart Auto-Replies
- **Intent-Aware Repeat Detection:** Recognizes whether a repeat texter is bantering with the bartender or ignoring the bot and still trying to reach you, responding differently in character.
- **50-Step Non-Generic Ladder:** Escalates smoothly across 6 stages (**First Cutoff → Reminder → Losing Patience → Full Bouncer → Hall of Fame → Strike 50 Final Cutoff**) with 49 distinct strike beats, rotating character openers/closers, and a 10-second anti-loop guard.
- **Unmistakable Bartender Identity & Portrait Cards:** Clearly labels every outgoing auto-reply (`[The F-Tap • <Bartender>]`), attaches a compact transparent PNG where messaging apps allow `RemoteInput` media, includes a hosted portrait card link on the opening message for text-only apps, and drops WhatsApp `"You"` self-echo notifications cleanly.
- **Automatic Morning Memory Wipe:** Overnight re-offender RAM counters and temporary reply handles automatically clear whenever your morning alarm fires or clears, when you open **The F-Tap Daily**, or when you switch back to **Open Bar**—keeping app memory lean with zero bloat.

### 100% Offline Neural Voices & 7 One-Tap Voice Packs
Powered by an embedded **`sherpa-onnx`** neural voice engine with sentence-by-sentence streaming and on-device caching—plus **7 one-tap offline voice slots** hosted in the permanent **`Voices`** release:
- `OrangeBarronVoice.zip` — **The Orange Barron**
- `GeorgeCarlinVoice.zip` — **George Carlin** (optional for Unfiltered, Executive, Holy One & Chill)
- `DonutDadVoice.zip` — **Sector 7G Dad**
- `SlimLyricistVoice.zip` — **8-Mile Slim**
- `ElSkaterVoice.zip` — **El Skater**
- `BModeVoice.zip` — **B-Mode**
- `JCoreVoice.zip` — **J-Core**

### Total-Silence Last Call, Red Rope, Sobriety Alarm & The F-Tap Daily
- **Total-Silence Last Call & Call Blocker:** Engages Android Do Not Disturb, silently rejects non-VIP calls, and keeps a quiet status card on your lock screen.
- **3-Layer Red Rope Breakthrough:** **VIP Whitelist** contacts, custom **Safe Words** (`911`, `hospital`, `emergency`, etc.), and **3× Rapid Emergency Repeats** pierce DND with sound and vibration (while friendly banter with the bartender pauses false 3× wake-ups).
- **3-Step Morning Sobriety Alarm:** Pierces DND and requires **Reverse Math → Reaction Tap → Steady-Hand Balance Check** with optional **Shame Mode** lockouts.
- **The F-Tap Daily, Confessions, Wingman & No-Snitch Shield:** RAM-only morning newspaper, local voice memos with one-tap **Burn All**, offline screenshot OCR (**Drop-In**), **Wingman & Take the Bullet** studio, and permanent screenshot blocking with a 5-second **Caught Red-Handed** roast window.

---

## Repository Structure

```text
f-TAP/
├── .github/workflows/       # Automated unzip (force-overwrite), slang scout, APK build & Pages deploy
├── android/                 # Native Kotlin + Jetpack Compose Android app (v1.2.0 / versionCode 32)
├── docs/                    # Live GitHub Pages companion app & hosted bartender portrait cards (docs/b/)
├── shared/
│   ├── assets/art/          # Lossless master PNG portraits & hero artwork (Part 1 archive)
│   ├── assets/              # Character prompts, dialect banks & animation manifest
│   └── scripts/             # Asset compiler (build_assets.py), slang scout & voice tools
├── INSTALL.md               # APK install & Android permissions guide
├── USER_GUIDE.md            # Complete manual & optional custom AI setup
├── PRIVACY.md               # Zero-cloud privacy transparency
├── TERMS.md                 # License & House Rules
└── RELEASE_NOTES.md         # Version 1.2 changelog
```

---

## Privacy First, Always Free

- **100% Free:** Zero accounts, zero ads, zero paywalls, and zero subscriptions.
- **Local-First by Default:** Intercepted messages and escalation counters live strictly in temporary RAM and clear automatically in the morning or on **Wipe Tab**. Optional external API keys are encrypted locally using hardware-backed AES-256-GCM Android Keystore storage.

---

## License & Legal

**The F-Tap** is proprietary software published by **Rabbit Productions** (**All Rights Reserved**). Free for personal use. See [TERMS.md](TERMS.md) and [PRIVACY.md](PRIVACY.md) for full details.
