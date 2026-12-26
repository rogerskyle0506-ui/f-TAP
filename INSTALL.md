# Installing The F-Tap (Version 1.2)

**The F-Tap is 100% free**—there are no subscriptions, no accounts, no ads, and no hidden fees. Because The F-Tap is distributed directly as an official signed Android package (`.apk`) rather than through the Google Play Store, Android will walk you through a few standard security checks the first time you install it.

This guide walks you through every screen you will see, including **Google Play Protect** and **Android Restricted Settings**, in plain English.

---

## Requirements

- **Android 8.0 or newer** (supports Android 8 through Android 16)
- **No SIM card required** for Wi-Fi chat apps (WhatsApp, Messenger, Discord, Telegram) or offline features
- **No account or sign-in required**
- **Standalone Offline Download (~55–75 MB):** The F-Tap includes its own built-in offline human voice engine right inside the app—nothing is streamed from a company backend, so you own it 100% and it works 24/7 even without internet.

---

## Step 1: Download the Official v1.2 APK

1. Download **`f-TAP-v1.2.apk`** using either official link:
   - **Official Web App:** Open **[https://rogerskyle0506-ui.github.io/f-TAP/](https://rogerskyle0506-ui.github.io/f-TAP/)** and tap **Get Android APK**.
   - **Official GitHub Releases:** Open **[GitHub Releases (Latest)](https://github.com/rogerskyle0506-ui/f-TAP/releases/latest)** and tap **`f-TAP-v1.2.apk`** under **Assets**.
2. Wait for the download to finish. The file will save to your phone's **Downloads** folder.

> **Security Tip:** Only download The F-Tap from the official Rabbit Productions links above. Official releases are digitally signed with our permanent release key so future updates install cleanly right over Version 1.2 without losing your settings.

---

## Step 2: Allow Installation From Your Browser or Files App

1. Open your **Downloads** notification (or open **Files** / **My Files → Downloads**) and tap **`f-TAP-v1.2.apk`**.
2. If Android displays *"For your security, your phone isn't allowed to install unknown apps from this source"*:
   - Tap **Settings** on the popup.
   - Toggle **Allow from this source** to **ON**.
   - Press **Back** once to return to the installer.
3. Tap **Install**.

*(You can turn "Allow from this source" back OFF after installing if you prefer—The F-Tap will keep working normally.)*

---

## Step 3: Google Play Protect Scan (Expected & Safe)

Because **`f-TAP-v1.2.apk`** is installed directly rather than from the Google Play Store, **Google Play Protect** may pop up a prompt before installation finishes. **This is completely normal for direct Android releases.**

1. **Keep Google Play Protect turned ON.** You do **not** need to disable your phone's security.
2. When Play Protect asks to scan the app, tap **Scan app**.
   - Google Play Protect inspects the package to confirm it is clean and free of malware.
   - **The F-Tap passes this scan.** Once the scan finishes, tap **Install** or **Continue**.
3. If your device instead shows a generic *"Unrecognized app"* / *"Install anyway"* notice because it is a new direct release:
   - Tap **More details**.
   - Tap **Install anyway** to continue.
4. Once Android shows **App installed**, tap **Open**.

---

## Step 4: First-Launch House Rules

On your first launch, review the short **House Rules & Privacy Summary** (confirming 18+ adult comedy options, Clean Mode availability, and zero cloud tracking) and tap **I'm 18+ & Agree to House Rules**.

---

## Step 5: Unlocking Android "Restricted Settings" (Android 13–16)

To let your bartender silence incoming chats and send automatic quick-replies during **Last Call**, Android requires **Notification Access**. Starting with Android 13, Android locks Notification Access under a safety guard called **Restricted Settings** for all apps installed outside the Play Store.

If the toggle for **The F-Tap** is grayed out when you tap **ENABLE** on **Notification Access**, follow these exact steps:

1. **Trigger the notice once:** In **The F-Tap**, open the **Bouncer** tab, tap **ENABLE** next to **Notification Access**, tap **The F-Tap** in Android's list, and tap **OK** on the *"Restricted setting"* popup.
2. **Open App Info:**
   - Open your phone's **Settings** app.
   - Tap **Apps** → **See all apps** → **The F-Tap**.
   - *(Stay on the main **App info** screen—do not tap into the "Permissions" sub-menu.)*
3. **Allow Restricted Settings:**
   - Tap the **three-dot menu (`⋮`)** in the top-right corner of the **App info** screen.
   - Tap **Allow restricted settings**.
   - Confirm with your phone PIN, pattern, or fingerprint.
   - *(On some Xiaomi/HyperOS phones, this option appears at the bottom of the App info screen instead of the three-dot menu.)*
4. **Turn On Notification Access:**
   - Return to **The F-Tap → Bouncer tab → Notification Access → ENABLE**.
   - The switch for **The F-Tap** is now unlocked—toggle it **ON** and tap **Allow**.

---

## Step 6: Finish Quick Bouncer Permissions (One-Time Setup)

Open the **Bouncer** tab inside **The F-Tap** and tap **ENABLE** on the features you want active:

- **Notification Access** *(Required for Last Call silence & auto-replies)*
- **Do Not Disturb Lock & Red Rope** *(Required so Last Call silences the whole phone while letting VIPs, Safe Words, 3× Repeats & your Alarm ring through)*
- **Call Bouncer (Block Calls)** *(Optional—sets The F-Tap as your Call Screening app to silently reject non-VIP calls during Last Call)*
- **VIP Caller ID Lookup** *(Optional—lets you whitelist VIP callers by contact name instead of typing their phone number)*
- **Battery Whitelist** *(Recommended—keeps Last Call and your Morning Alarm reliable overnight)*

To learn **why** each permission is requested and what stays on your phone, see **[USER_GUIDE.md](USER_GUIDE.md)** and **[PRIVACY.md](PRIVACY.md)**.

---

## Updating to Future Releases

When a new signed release is published:
1. Download the new APK from **[GitHub Releases](https://github.com/rogerskyle0506-ui/f-TAP/releases/latest)** or the **[Web App](https://rogerskyle0506-ui.github.io/f-TAP/)**.
2. Tap the downloaded APK and choose **Update**.
3. Your bartender choice, VIP list, Safe Words, alarm schedule, and permissions carry over automatically—no need to uninstall first.
