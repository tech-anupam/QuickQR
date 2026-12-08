<div align="center">

<img src="docs/icons/qr-code.svg" width="52" height="52" alt="QuickQR" />

# QuickQR

Offline-first Android QR design studio and smart scanner built with Kotlin and Jetpack Compose (Material 3).

[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![JDK](https://img.shields.io/badge/JDK-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://adoptium.net)
[![Release](https://img.shields.io/github/v/release/tech-anupam/QuickQR?style=flat-square&logo=github&color=6C47FF)](https://github.com/tech-anupam/QuickQR/releases)
[![License](https://img.shields.io/badge/License-MIT-0EA5E9?style=flat-square)](LICENSE)

[Features](#features) · [QR Types](#supported-qr-types) · [Exports](#exports) · [Architecture](#architecture) · [Build](#build-and-run) · [Contributing](CONTRIBUTING.md)

</div>

---

## Overview

| | Standard QR Apps | QuickQR |
| --- | --- | --- |
| **Visual Styling** | <img src="docs/icons/cross.svg" width="15" /> Fixed black-and-white grid | <img src="docs/icons/check.svg" width="15" /> Liquid paths, 14 module styles, independent corners, 9 frames |
| **Logos & Assets** | <img src="docs/icons/cross.svg" width="15" /> Often breaks decoding | <img src="docs/icons/check.svg" width="15" /> 43 built-in SVG brand icons + photo plates with auto `EC H` |
| **Scan Verification** | <img src="docs/icons/cross.svg" width="15" /> No reliability check | <img src="docs/icons/check.svg" width="15" /> Live ZXing decode check, contrast guard, 1-tap **Auto Fix** |
| **Print & Vector** | <img src="docs/icons/cross.svg" width="15" /> Low-res raster only | <img src="docs/icons/check.svg" width="15" /> Vector `SVG` & `PDF`, transparent `PNG`, animated `GIF`/`WEBP` |
| **Privacy** | <img src="docs/icons/cross.svg" width="15" /> Account walls & link tracking | <img src="docs/icons/check.svg" width="15" /> Fully offline on-device Room storage |

---

## Features

<table>
<tr>
<td width="50%" valign="top">

### <img src="docs/icons/shapes.svg" width="18" /> Shapes & Liquid Engine
Connected 4-neighbor `Liquid` contours, rounded, dots, soft dots, diamond, star, hexagon, cross, squircle, bars, size variation modes, and extensible `CustomModuleShape` plugins (`Clover`, `Octagon Gem`, `Shield Tile`).

</td>
<td width="50%" valign="top">

### <img src="docs/icons/palette.svg" width="18" /> Brushes, Logos & Templates
One-tap palettes, gradients (`Linear`, `Radial`, `Sweep`), color maps, `ImageFill` module clipping, 10 ready-made templates, and 43 built-in SVG logos alongside gallery uploads.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### <img src="docs/icons/shield-check.svg" width="18" /> Live Scannability Guard
Enforces foreground/background contrast, quiet-zone margins (`>= 4` modules by default), and logo area caps alongside a live 512px ZXing bitmap decode check with 1-tap **Auto Fix**.

</td>
<td width="50%" valign="top">

### <img src="docs/icons/scan.svg" width="18" /> ML Kit Scanner & Scan-to-Studio
Real-time CameraX + ML Kit barcode scanner and gallery image decoder with contextual one-tap actions and direct **Scan-to-Studio** redesign.

</td>
</tr>
<tr>
<td width="50%" valign="top">

### <img src="docs/icons/map-pin.svg" width="18" /> OpenStreetMap Picker
Interactive `osmdroid` map picker for `LOCATION` QR codes with place search, GPS snap, zoom pills, and draggable pin markers.

</td>
<td width="50%" valign="top">

### <img src="docs/icons/folder.svg" width="18" /> Layered Folders & Navigation
Frosted 3D folder cards in `My QR`, Trash soft-delete recovery, search/sort/grid controls, and a floating pill bottom navigation bar.

</td>
</tr>
</table>

---

## Supported QR Types

<details>
<summary>19 Offline Types + Coming Soon Smart Placeholders</summary>

| Group | Types |
| --- | --- |
| **Web & Social** | `URL`, `Instagram`, `YouTube`, `Telegram`, `WhatsApp`, `App Link` |
| **Payments** | `UPI Payment`, `Bitcoin` |
| **Utility** | `Wi-Fi`, `Location`, `Calendar Event` |
| **Contacts & Messages** | `vCard`, `Contact`, `Phone`, `SMS`, `Email` |
| **General** | `Text`, `Plain Number`, `Custom Data` |
| **Coming Soon (Disabled UI)** | `PDF File`, `Videos`, `Images`, `Documents`, `Limited-Time QR`, `Dynamic QR` |

</details>

---

## <img src="docs/icons/download.svg" width="18" /> Exports

Preview and export share identical layout, frames, SVG logos, brushes, and canvas layers across `512px`, `1024px`, `2048px`, and `4096px`:

| Format | Kind | Notes |
| --- | --- | --- |
| `PNG` | Raster | Lossless export with optional transparent background |
| `JPG` | Raster | Compact photo share |
| `WEBP` | Raster | Lossless / high-efficiency web raster |
| `SVG` | Vector | Pure `<path>` and `<g>` scalable vector artwork |
| `PDF` | Vector Print | Vector `PdfDocument` print sheet |
| `GIF` / `ANIMATED_WEBP` | Animated | `MODULE_REVEAL` or `GRADIENT_SHIFT`, ending on a held scannable frame |

---

## <img src="docs/icons/layers.svg" width="18" /> Architecture

**14 decoupled Gradle modules** with Room v2 (`MIGRATION_1_2` + polymorphic JSON canvas serialization), ZXing `BitMatrix` + Compose Canvas rendering, and manual repository DI.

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

## Build and Run

Requires **JDK 17**, **Android Studio Ladybug+**, and **Android SDK 36** (`minSdk = 26`).

```bash
git clone https://github.com/tech-anupam/QuickQR.git
cd QuickQR
./gradlew assembleDebug
./gradlew installDebug
```

Windows PowerShell: use `.\gradlew.bat` instead of `./gradlew`.

---

## Contributing & License

See **[CONTRIBUTING.md](CONTRIBUTING.md)** for setup, module guidelines, and code style standards.

<div align="center">

Created by **Anupam Jha** · [GitHub](https://github.com/tech-anupam) · [Portfolio](https://anupambuilds.store/about) · [Instagram](https://instagram.com/tech.anupam) · [Email](mailto:triggeredgamerxdiscord@gmail.com)

Licensed under the [MIT License](LICENSE).

</div>
