# Cross-Platform Adapters (Future Phases)

All comedy, dialect packs, bartender prompts, and 3D UI forge assets live in `../shared/`.
Future thin device shells plug into `shared/` here:
- `adapters/web-pwa/` — Chrome Built-in AI + Core Engine fallback
- `adapters/windows/` — Windows AI APIs (Phi Silica / Aion Instruct) + `UserNotificationListener`
- `adapters/ios/` — Apple Foundation Models + Focus Modes / Share-Sheet companion
