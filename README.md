<div align="center">

# QuickQR

**Offline-first Android QR Design Studio & Smart Scanner built with Kotlin & Jetpack Compose**

Create, style, validate, organize, scan, and export scannable 4K QR codes right on your device.

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![JDK](https://img.shields.io/badge/JDK-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net)
[![License: MIT](https://img.shields.io/badge/License-MIT-0EA5E9?style=for-the-badge)](LICENSE)

[![Latest Release](https://img.shields.io/github/v/release/tech-anupam/QuickQR?style=flat-square&logo=github&label=Release&color=6C47FF)](https://github.com/tech-anupam/QuickQR/releases)
[![Downloads](https://img.shields.io/github/downloads/tech-anupam/QuickQR/total?style=flat-square&logo=android&color=059669)](https://github.com/tech-anupam/QuickQR/releases)
[![Last Commit](https://img.shields.io/github/last-commit/tech-anupam/QuickQR?style=flat-square&color=F59E0B)](https://github.com/tech-anupam/QuickQR/commits/main)
[![Architecture](https://img.shields.io/badge/Modules-14%20Decoupled-4F46E5?style=flat-square)](#architecture-for-developers)

[Features](#what-you-can-create) • [Creative Studio](#creative-studio) • [Exports](#export-pipeline) • [Architecture](#architecture-for-developers) • [Build & Run](#getting-started) • [Contributing](CONTRIBUTING.md)

</div>

---

## Why QuickQR?

| Capability | Traditional QR Generators | QuickQR |
| --- | --- | --- |
| Visual Styling | ❌ Plain black & white squares | ✅ Liquid blobs, 14 dot styles, independent corners & gradients |
| Brand Logos | ❌ Breaks scan or manual editing needed | ✅ 43 built-in SVG icons + gallery upload with auto `EC H` protection |
| Scan Reliability | ❌ Guessing whether styled QRs work | ✅ Live ZXing decode check + contrast & border validation + **Auto Fix** |
| Map Location Pins | ❌ Manual coordinate lookup | ✅ Built-in **OpenStreetMap** picker with search & GPS pin |
| Print & Web Exports | ❌ Low-res screenshots only | ✅ `PNG`, `JPG`, `WEBP`, vector `SVG`, vector `PDF`, animated `GIF`/`WEBP` up to `4096px` |
| Privacy | ❌ Cloud tracking & ads | ✅ **100% offline & local** on-device storage |

---

## What You Can Create

<details open>
<summary><strong>19 Ready-to-Use Offline QR Types + Smart Preview Cards</strong></summary>

| Category | Supported Types |
| --- | --- |
| 🌐 **Web & Social** | `URL`, `Instagram`, `YouTube`, `Telegram`, `WhatsApp`, `App Link` |
| 💳 **Payments & Finance** | `UPI Payment` (Payee, Amount, Note), `Bitcoin` |
| 📶 **Wi-Fi & Utilities** | `Wi-Fi` (WPA/WEP/Open), `Location` (Interactive OpenStreetMap Pin), `Calendar Event` |
| 📞 **Contacts & Comms** | `vCard 3.0`, `Contact`, `Phone`, `SMS`, `Email` |
| 📝 **General & Dev** | `Text`, `Plain Number`, `Custom Data` |
| ⏳ **Coming Soon Showcase** | Disabled preview tiles in Create QR for `PDF File`, `Videos`, `Images`, `Documents`, `Limited-Time QR`, and `Dynamic QR` |

</details>

---

## Creative Studio

Designed to stay effortless for non-technical users while giving designers pixel-level control:

- **🎨 One-Tap Templates**: `Sky Liquid`, `Insta Mint`, `Crimson Wave`, `Royal Gold`, `View PDF`, `Connect Wi-Fi`, `Pay / UPI`, `Find Us`, `Business Card`, and `Classic`.
- **🫧 Liquid & Custom Shapes**: Connected 4-neighbor liquid component paths with adjustable corner radius, `Rounded`, `Dots`, `Soft Dots`, `Diamond`, `Star`, `Hexagon`, `Cross`, `Squircle`, `Bars`, distance/noise module scaling, and extensible `CustomModuleShape` plugins (`Clover`, `Octagon Gem`, `Shield Tile`).
- **👁️ Independent Finder Eyes**: Customize outer frame (`Square`, `Rounded`, `Circle`, `Leaf`, `Shield`, `Octagon`) and inner pupil (`Square`, `Rounded`, `Circle`, `Diamond`, `Leaf`, `Star`, `Cross`) globally or per corner (`Top-L`, `Top-R`, `Bot-L`).
- **🌈 Brushes & Photo Fill**: One-tap palettes plus `Solid`, `LinearGradient`, `RadialGradient`, `SweepGradient`, `PositionColorMap`, and `ImageFill` (clips any gallery image through the module mask).
- **🏷️ Categorized SVG Logo Picker**: 43 built-in vector SVG logos (YouTube, Instagram, WhatsApp, Telegram, X, Facebook, Spotify, Discord, TikTok, GitHub, PayPal, Bitcoin, Google Maps, Play Store, Apple, UPI, Wi-Fi, and more) or custom photo logos with shaped clear-zone plates (`Circle`, `Rounded`, `Squircle`, `Hexagon`, `Diamond`) and automatic Error Correction `H` escalation.
- **🖼️ Frames & Overlays**: 9 framing styles (`Action Card`, `Scan Pill`, `Header Badge`, `Polaroid`, `Border`, `Modern Card`, `Bubble`, `Phone`, `None`) with auto-fitted labels and movable text/shape layers.
- **🛡️ Live Scannability Guard**: Runs foreground-darker-than-background contrast checks, quiet-zone checks (`>= 4` modules by default), logo area caps (`<= 28%` ratio / `<= 22%` data modules), and a real 512px ZXing bitmap decode check — showing plain status (`Ready to scan` / `Hard to scan`) with a 1-tap **Auto Fix** button.

---

## Built-In Scanner & Workspace

- **📷 CameraX + ML Kit Live Scanner**: Real-time barcode detection with laser guide overlay, flashlight toggle, and gallery image decode.
- **⚡ Scan-to-Studio**: Immediately open scanned QR payloads inside the creator/studio to restyle existing plain QR codes.
- **🗂️ 3D Layered Folder Organizer**: Frosted glass folder cards (`All QR`, custom subfolders, grid/list toggle, favorites, search, sort, and Trash recovery) plus a floating spring-animated pilled bottom navigation bar.

---

## Export Pipeline

Every frame, liquid path, SVG logo, brush gradient, and canvas layer renders identically between live preview and export:

| Format | Type | Transparency | Resolutions | Notes |
| --- | --- | --- | --- | --- |
| `PNG` | Raster | Optional | `512px`, `1024px`, `2048px`, `4096px` | Lossless crisp output |
| `JPG` | Raster | Background fill | `512px`, `1024px`, `2048px`, `4096px` | Compact photo share |
| `WEBP` | Raster | Optional | `512px`, `1024px`, `2048px`, `4096px` | Modern small file size |
| `SVG` | Vector | Native | Infinite | Pure `<path>` + `<g>` SVG icons & text |
| `PDF` | Vector Print | White / Frame | Scalable | Vector `PdfDocument` page output |
| `GIF` / `ANIMATED_WEBP` | Motion | Background fill | `512px`–`4096px` | `MODULE_REVEAL` or `GRADIENT_SHIFT`, ending on a held scannable static frame |

---

## Architecture (For Developers)

QuickQR follows a **14-module** offline Kotlin + Jetpack Compose architecture with manual singleton/repository DI, Room v2 (`MIGRATION_1_2` + polymorphic JSON canvas serialization), and zero-wrapper ZXing Canvas rendering.

```mermaid
flowchart TB
    APP[":app (Splash, Pill Nav, Theme)"]
    FEAT[":feature-home · :feature-create · :feature-studio · :feature-myqr · :feature-scanner · :feature-trash · :feature-settings"]
    UI[":core-ui (Layered Cards, SVG Badges, Color Picker)"]
    EXP[":core-export (PNG, JPG, WEBP, SVG, PDF, GIF, AnimWEBP)"]
    QR[":core-qr (ZXing Matrix, Liquid Tracer, Guard, SvgCatalog)"]
    DB[":core-database (Room v2, JSON Mapper, Repositories)"]
    PERM[":core-permissions (Camera, Location, Media)"]
    CORE[":core (Models, Brushes, Templates, Formats)"]

    APP --> FEAT
    FEAT --> UI
    FEAT --> EXP
    FEAT --> QR
    FEAT --> DB
    FEAT --> PERM
    UI --> QR
    EXP --> QR
    QR --> CORE
    DB --> CORE
    EXP --> CORE
    UI --> CORE
```

---

## Getting Started

### Requirements
- **Android Studio** Ladybug or newer
- **JDK 17**
- **Android SDK 36** (`minSdk = 26`, `targetSdk = 36`)

### Build & Install

```bash
git clone https://github.com/tech-anupam/QuickQR.git
cd QuickQR
```

Open in Android Studio or build directly with the Gradle wrapper (`sdk.dir` configured in your local `local.properties`):

```bash
# Build Debug APK
./gradlew assembleDebug

# Install onto a connected Android device or emulator
./gradlew installDebug

# Launch app
adb shell am start -n dev.quickqr.anupam/.MainActivity
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

---

## Contributing

Contributions are welcome! Please read **[CONTRIBUTING.md](CONTRIBUTING.md)** for setup steps, module conventions, the zero-comment source guideline, and verification checks before opening a pull request.

---

## Author & License

<div align="center">

Created by **Anupam Jha**

[![GitHub](https://img.shields.io/badge/GitHub-tech--anupam-181717?style=flat-square&logo=github)](https://github.com/tech-anupam)
[![Portfolio](https://img.shields.io/badge/Portfolio-anupambuilds.store-6C47FF?style=flat-square&logo=googlechrome&logoColor=white)](https://anupambuilds.store/about)
[![Instagram](https://img.shields.io/badge/Instagram-%40tech.anupam-E4405F?style=flat-square&logo=instagram&logoColor=white)](https://instagram.com/tech.anupam)
[![Email](https://img.shields.io/badge/Email-Contact-EA4335?style=flat-square&logo=gmail&logoColor=white)](mailto:triggeredgamerxdiscord@gmail.com)

Open-source under the [MIT License](LICENSE).

</div>
