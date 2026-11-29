<div align="center">

<img src="mintgram_icon.png" alt="Mintgram" width="110" height="110" />

# Mintgram

**Material 3 Expressive Telegram Client for Android**

[![GitHub Stars](https://img.shields.io/github/stars/SomeoneStoleMyFood/Mintgram?style=for-the-badge&logo=github&color=006C51)](https://github.com/SomeoneStoleMyFood/Mintgram/stargazers)
[![GitHub Forks](https://img.shields.io/github/forks/SomeoneStoleMyFood/Mintgram?style=for-the-badge&logo=github&color=4C635A)](https://github.com/SomeoneStoleMyFood/Mintgram/network/members)
[![GitHub Issues](https://img.shields.io/github/issues/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=3E6374)](https://github.com/SomeoneStoleMyFood/Mintgram/issues)
[![Last Commit](https://img.shields.io/github/last-commit/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=6CDAB7)](https://github.com/SomeoneStoleMyFood/Mintgram/commits/main)
[![License](https://img.shields.io/github/license/SomeoneStoleMyFood/Mintgram?style=for-the-badge&color=00513C)](LICENSE)

![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white)
![Design](https://img.shields.io/badge/Design-Material%203%20Expressive-6750A4?style=flat-square&logo=materialdesign&logoColor=white)
![Package](https://img.shields.io/badge/Package-com.somek.mintgram-006C51?style=flat-square)

</div>

---

## Features

| Category | What's Included |
| :--- | :--- |
| **Material You & AMOLED** | Dynamic wallpaper-based **Material You** (Light & Dark) + pure `#000000` **AMOLED** theme + Classic Telegram Blue |
| **Material 3 Expressive UI** | Segmented chat & search cards, tonal floating pill bottom bar, circular `56dp` FABs, M3 switches, `24dp` dialogs & bottom sheets with drag handle, wavy progress indicators, morphing pull-to-refresh |
| **Ghost Mode** | Block read receipts, hide typing/recording status, stay offline, and avoid marking stories as viewed |
| **Deleted Messages** | Keep deleted messages locally in chats & channels with a `🗑` indicator |
| **Mintgram Badges** | Remote JSON user badges rendered next to names with a **3D rotating badge BottomSheet** on tap |
| **Customization** | Hide phone number, hide stories, show seconds in message time, hide keyboard on scroll, disable swipe to next channel, double-tap to reply, show user ID in profile |
| **Plugins** | Import `.plugin` files with exteraGram-style metadata (`__id__`, `__name__`, `__description__`, `__author__`, `__version__`) + outgoing message command/replace hooks |

---

## Mintgram Badges (`bdgs.json`)

Badges are fetched from [`bdgs.json`](https://raw.githubusercontent.com/SomeoneStoleMyFood/Mintgram/refs/heads/main/bdgs.json) and refreshed automatically when opening profiles or pulling down on a profile header.

<details>
<summary><b>JSON Schema Example</b></summary>

```json
[
  {
    "Name": "Creator",
    "Description": "Создатель Mintgram",
    "Owner": "someonestolemyfood",
    "Image": "https://example.com/badge.png"
  }
]
```

- **`Name`**: Badge title shown in the 3D BottomSheet
- **`Description`**: Supporting text shown below the title
- **`Owner`**: Username (with or without `@`) or numeric Telegram User ID
- **`Image`**: Direct image URL (rendered circularly with `6dp` spacing when multiple badges exist)

</details>

---

## Built-in Plugin Commands

| Command | Output |
| :--- | :--- |
| `.shrug` | `¯\_(ツ)_/¯` |
| `.lenny` | `( ͡° ͜ʖ ͡°)` |
| `.tableflip` | `(╯°□°）╯︵ ┻━┻` |
| `.unflip` | `┬─┬ノ( º _ ºノ)` |
| `.reverse <text>` | Reverses `<text>` |
| `.mock <text>` | `mOcKiNg TeXt` |
| `.owo <text>` | `UwU`-styled `<text>` |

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
