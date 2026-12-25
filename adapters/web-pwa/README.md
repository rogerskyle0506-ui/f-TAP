# Web / PWA Adapter (Live on GitHub Pages)

The live browser companion for **The F-Tap** is deployed straight from this repository via GitHub Pages:

- **Live URL:** [https://rogerskyle0506-ui.github.io/f-TAP/](https://rogerskyle0506-ui.github.io/f-TAP/)
- **Source Files:** `../../docs/` (`index.html`, `styles.css`, `app.js`, `manifest.webmanifest`, `privacy.html`, `terms.html`) + root `../../index.html` dual-source loader (works seamlessly whether GitHub Pages is set to `main / (root)` or `main / docs`).
- **Auto-Synced Assets:** Running `python shared/scripts/ui_forge.py` automatically mirrors all 6 bartenders' pixel-locked WebP sprites, circular avatars, bar rail, whiskey prop, and Shared Brain JSON packs (`dialects/*.json` & `character_prompts/*.json`) into `docs/assets/` and `docs/data/`.

### Capabilities in the Browser
- Live 60 FPS animated bartender stage with all 6 bartenders (**Chill**, **Karen**, **Executive**, **Unfiltered**, **The Holy One [Clean Mode]**, **The Orange Barron**).
- 100% offline 3-Part Roast combiner across all 5 generation dialects + automatic `ProfanityScrubber` Clean Mode.
- Wingman Excuse Generator, Take the Bullet responder, Drop-In Chaos Scorer (Rule #1 `SafetyGate`), F-Tap Daily + Web Speech TTS Briefing + Complaint Bin Shredder, and direct Android APK download links.
