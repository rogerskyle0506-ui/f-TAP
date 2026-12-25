# f-TAP — Privacy Policy

**Last Updated:** December 24, 2026

f-TAP is built to be **100% local, zero-account, and RAM-only**. We do not run cloud databases, analytics, ad networks, or user tracking servers.

## 1. What Stays Strictly in Temporary RAM (Never Saved to Disk)
- **Intercepted Notifications & Calls:** Sender names, caller labels, message previews, chaos scores, and bartender quips collected while *Last Call* or *On the Clock* is active stay in volatile RAM only. Tapping **Wipe Tab** or closing the app erases them completely.
- **Direct-Reply (`RemoteInput`) Hooks:** Live reply actions captured from chat notifications stay strictly in RAM and expire when wiped or closed.
- **Screenshot Drop-In & OCR:** Text extracted from shared or uploaded screenshots runs 100% offline on-device using Google ML Kit Latin Text Recognition and is never uploaded to any cloud server.
- **Anti-Karen Trap Counts:** Screenshot attempt counts stay in RAM only.

## 2. What Is Stored Privately on Your Device
- **App Settings (`SharedPreferences`):** Your chosen bartender, dialect, VIP contact names/numbers, safe words, alarm schedule, optional Home PC LAN URL, optional Slang OTA URL, and Terms acceptance version. Cloud backup and device transfer are disabled (`android:allowBackup="false"`).
- **Encrypted API Keys (`AndroidKeyStore`):** If you enter your own BYO-AI API key in the AI Switchboard, it is encrypted at rest using hardware-backed **AES-256-GCM** (`SecureKeyVault`).
- **Barstool Confessions (Optional):** Voice memos you record are saved strictly inside the app's private cache folder (`cacheDir/barstool_confessions/`) and can be permanently erased anytime with **Burn All**.
- **Optional Local AI Models:** Any `.litertlm` or `.task` model file you manually import is stored privately inside `filesDir/models/`.

## 3. Optional Network Features (Off by Default)
- **Home PC / BYO-AI Bridge:** Only connects when you enter a local Wi-Fi server URL (such as Ollama or LM Studio) or an HTTPS OpenAI-compatible endpoint. Cleartext `http://` is restricted strictly to private LAN/loopback addresses; public hosts require `https://`, redirects are disabled, and responses are capped at 128 KB.
- **Weekly Slang Scout OTA:** Only fetches a small JSON slang pack (capped at 24 KB) if you configure a URL and tap Sync.
- **GitHub Pages Web Companion:** Runs 100% locally in your browser with zero accounts, zero cookies, and zero tracking scripts.

## 4. Permissions We Request & Why
- **Notification Access (`NotificationListenerService`):** Required to silence/filter incoming chat notifications during *Last Call* and *On the Clock*.
- **Do Not Disturb Access (`ACCESS_NOTIFICATION_POLICY`):** Required to lock Android into total-silence Do Not Disturb during *Last Call* while letting VIPs, Safe Words, 3× Emergency Repeats, and the Sobriety Alarm pierce through.
- **Call Screening Role (`CallScreeningService`):** Required to silently block non-VIP phone calls during *Last Call* and let VIP / 3× Emergency callers ring through DND.
- **Contacts (`READ_CONTACTS`, Optional):** Only used locally on-device to match incoming caller numbers against names on your VIP Velvet Rope (never uploaded or stored).
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`):** Required for the lock-screen Sobriety Alarm to ring on time.
- **Microphone (`RECORD_AUDIO`, Optional):** Only used when you tap Record in *Barstool Confessions*.
- **Screen Capture Protection (`FLAG_SECURE` / `DETECT_SCREEN_CAPTURE`):** Blocks screenshots and screen recordings across the app.

## 5. No Data Sales & Contact
Because f-TAP collects zero personal data on external servers, we never sell, rent, or share your information with third parties. Questions can be raised via the repository issue tracker.
