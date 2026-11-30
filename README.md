<div align="center">

<img src="mintgram_icon.png" alt="Mintgram" width="110" height="110" />

# 🌿 Mintgram

**Material 3 Expressive & Mint-Powered Telegram Client for Android**

[![GitHub Stars](https://img.shields.io/github/stars/SomeoneStoleMyFood/Mintgram?style=for-the-badge&logo=github&color=006C51)](https://github.com/SomeoneStoleMyFood/Mintgram/stargazers)
[![GitHub Forks](https://img.shields.io/github/forks/SomeoneStoleMyFood/Mintgram?style=for-the-badge&logo=github&color=4C635A)](https://github.com/SomeoneStoleMyFood/Mintgram/network/members)
[![GitHub Issues](https://img.shields.io/github/issues/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=3E6374)](https://github.com/SomeoneStoleMyFood/Mintgram/issues)
[![Last Commit](https://img.shields.io/github/last-commit/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=6CDAB7)](https://github.com/SomeoneStoleMyFood/Mintgram/commits/main)
[![License](https://img.shields.io/github/license/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=00513C)](LICENSE)

![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Design](https://img.shields.io/badge/Design-Material%203%20Expressive-006B58?style=flat-square&logo=materialdesign&logoColor=white)
![Package](https://img.shields.io/badge/Package-com.somek.mintgram-006C51?style=flat-square)

</div>

---

## 🌿 Material 3 Expressive, M3E Shapes & Mint Lighting

- **Built-in Light & Dark Mint Themes**: One-tap M3E mint tonal palettes (`#006B58` / `#6CDAB7`) with squircle & pill surfaces.
- **M3E Shapes & Mint Lighting**: Expressive Material 3 shapes (squircles, pills, rounded `28dp` containers) paired with soft ambient **Mint Lighting** (`Мятное сияние`) and atmospheric background overlays.
- **Expressive Motion & Crisp Haptics**: Overshoot spring animations on cards and debounced, crackle-free haptic feedback.
- **Total Visual Control**: Custom avatar corner radius (`0%`–`50%`), bubble radius, custom chat list title, and profile photo banners.

## 👻 Ghost Mode, Anti-Delete & Edit History

- **Ghost Deleted Messages**: Keep deleted messages in chats & channels with customizable **opacity**, **dimming overlay**, and **custom emoji** instead of the default trash icon.
- **Interactive Edit History**: Customize the edited message emoji and **tap any edited message timestamp** to inspect every previous version.
- **Full Stealth**: Block read receipts, hide typing/recording status, stay offline, and view stories anonymously.

## ⚡ Telegram-Group Sync, Modules & Linux/Shizuku Commands

- **Telegram-Group Sync (`@mintgram_sync`)**: Automatically syncs Rich Presence & profile banners across Mintgram users with zero third-party servers.
- **On-Demand Downloadable Modules**: Keep the base APK lightweight and download **Linux Kernel & BusyBox CLI**, **Shizuku & ADB Commands**, **Extra Python Utilities**, and **M3E Theme Packs** separately inside **Mintgram Settings → Modules**.
- **Built-in Chat, Linux & Shizuku Commands**:
  - `.ping` — Live Telegram DC latency check
  - `.info` — Device model, Android SDK, RAM, battery, and Shizuku status
  - `.linux` / `.neofetch` — Linux kernel (`/proc/version`), load avg, uptime, and architecture fetch
  - `.lx <cmd>` — Run Linux commands via downloadable BusyBox CLI
  - `.adb <cmd>` / `.sh <cmd>` — Execute shell/ADB commands directly via **Shizuku**

## 🧩 Supercharged Python + Pine Plugin Engine

Run `.plugin` scripts with full **exteraGram API compatibility** plus runtime Java/Dalvik hooking (`hook_utils`, `replace_method`, `find_and_hook_constructor`, `load_dex`, `shizuku_utils`, `theme_utils`, `ui.alert`, `ui.bulletin`, `file_utils`, `client_utils`).

---

## Building from Source

> [!NOTE]
> API keys are intentionally excluded from Git and read from `local.properties` (gitignored).

1. Obtain your `api_id` and `api_hash` at [my.telegram.org](https://my.telegram.org).
2. Add them to `local.properties` in the project root:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   APP_ID=YOUR_API_ID
   APP_HASH=YOUR_API_HASH
   ```
3. Build the release APK with JDK 21:
   ```bash
   ./gradlew :TMessagesProj_App:assembleAfatRelease
   ```

---

<div align="center">
  <sub>Licensed under GNU GPL v3 • Based on Telegram for Android</sub>
</div>
