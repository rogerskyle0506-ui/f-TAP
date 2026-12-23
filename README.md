# THE F-TAP (WITH LAST CALL MODE) — Phase 8 (All-In-One Flagship Build)

Complete Android APK repository (Kotlin + Jetpack Compose + Python 3D Tavern & Cutout Animation Forge) built on the **Cross-Platform Shared Brain** (`shared/` + `android/` + `adapters/`).

### Phase 7 & 8 Highlights — Photorealistic Transparent Cutouts, Live Animations & Security Hardening
- **Photorealistic Seamless Bartender Cast (`shared/assets/art/`):** Replaced cartoonish portraits with 4 unmistakable, high-definition transparent cutouts—including the brand-new deadpan bald/bearded dive-bar veteran **Unfiltered**, **The Chill Bartender**, **The Executive**, and **The Karen**.
- **Python Cutout Animation Forge (`shared/scripts/ui_forge.py`):** Auto-aligns head/shoulder anchors across frames (zero jitter), strips white alpha fringes, feathers lower torsos to merge behind the 3D charred-oak bar rail (`bar_counter_ledge.webp`), and compresses all 16 animation frames + props into **~528 KB total WebP**.
- **60 FPS Live Bartender Stage (`AnimatedBartenderStage.kt` + `BartenderAnimationEngine.kt`):**
  - Seamless in-scene compositing directly behind the bar top (no boxes or cards), GPU-only breathing & amber rim-light flicker, and syllable-paced talking lip-sync (plus live TTS sync).
  - **Signature Action Poses:** Chill slides a photorealistic crystal whiskey rocks glass (`prop_whiskey_glass.webp`) smoothly across the bar; Executive taps his silver watch; Unfiltered jerks his tattooed thumb toward the exit; **The Karen** fires her 3-pose *"I want your manager!"* disgust/shout facial sequence (`action` → `action_disgust` → `action_manager`) on Last Call and Caught Red-Handed.
- **Performance, Leak & Security Audit Hardening:**
  - `ConfessionVault.kt`: Guaranteed `try/finally` native `MediaMetadataRetriever` & codec release + strict regex path-traversal guard.
  - `BartenderNotifier.kt`: Bounded 4-entry `EnumMap` bitmap cache eliminates repeated bitmap decoding during notification floods.
  - `AlarmReceiver.kt`: Explicit `try/finally` WakeLock release prevents battery drain.
  - `HomePcBridgeClient.kt` + `AiSwitchboardCore.kt` + `SlangOtaClient.kt`: Restricts cleartext `http://` strictly to private LAN/loopback IPs (public hosts require HTTPS) + enforces a 128 KB bounded HTTP response cap (anti-OOM).
  - `LiteRtModelScanner.kt`: Canonical path containment verification + partial file cleanup on import error.
