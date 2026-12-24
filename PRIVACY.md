# f-TAP — Privacy Policy

**Last Updated:** December 23, 2026

f-TAP is built to be **100% local, zero-account, and RAM-only**. We do not run cloud databases, analytics, ad networks, or user tracking servers.

## 1. What Stays Strictly in Temporary RAM (Never Saved to Disk)
- **Intercepted Notifications:** Sender names, message previews, chaos scores, and bartender quips collected while *Last Call* or *On the Clock* is active stay in volatile RAM only. Tapping **Wipe Tab** or closing the app erases them completely.
- **Direct-Reply (`RemoteInput`) Hooks:** Reply actions captured from chat notifications stay strictly in RAM and expire when wiped or closed.
- **Screenshot Drop-In & OCR:** Text extracted from shared or uploaded screenshots runs 100% offline on-device using Google ML Kit Latin Text Recognition and is never uploaded to any cloud server.
- **Anti-Karen Trap Counts:** Screenshot attempt counts stay in RAM only.

## 2. What Is Stored Privately on Your Device
- **App Settings (`SharedPreferences`):** Your chosen bartender, dialect, VIP contact names, safe words, alarm time, optional Home PC LAN URL, optional Slang OTA URL, and Terms acceptance version. Cloud backup is disabled (`android:allowBackup="false"`).
- **Barstool Confessions (Optional):** Voice memos you record are saved strictly inside the app's private cache folder (`cacheDir/barstool_confessions/`) and can be permanently deleted anytime with **Burn All**.
- **Optional Local AI Models:** Any `.litertlm` or `.task` model file you manually import is stored privately inside `filesDir/models/`.

## 3. Optional Network Features (Off by Default)
- **Home PC AI Bridge:** Only connects when you enter your own local Wi-Fi server URL (such as Ollama or LM Studio). Cleartext `http://` is restricted strictly to private LAN/loopback addresses; any public host requires `https://`.
- **Weekly Slang Scout OTA:** Only fetches a small JSON slang pack if you configure a URL and tap Sync.

## 4. Permissions We Request & Why
- **Notification Access (`NotificationListenerService`):** Required to silence/filter incoming chat notifications during *Last Call* and *On the Clock*.
- **Do Not Disturb Access & Exact Alarms:** Required for the lock-screen Sobriety Alarm to ring reliably.
- **Microphone (`RECORD_AUDIO`):** Optional; only used when you tap Record in *Barstool Confessions*.
- **Screen Capture Protection (`FLAG_SECURE` / `DETECT_SCREEN_CAPTURE`):** Blocks screenshots and screen recordings across the app.

## 5. No Data Sales & Contact
Because f-TAP collects zero personal data on external servers, we never sell, rent, or share your information with third parties. Questions can be raised via the repository issue tracker.
