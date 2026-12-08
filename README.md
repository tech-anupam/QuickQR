# QuickQR

**QuickQR** is an offline-first Android QR code creation, design, and scanning studio built with Kotlin and Jetpack Compose (Material 3). It turns plain black-and-white QR codes into branded, scannable designs while verifying scan reliability in real time.

---

## Highlights (For Users & Product Demos)

- **19 Ready-to-Use QR Types**: URL, Text, Phone, SMS, Email, Wi-Fi, Contact, Location (interactive OpenStreetMap picker), UPI Payment, WhatsApp, Instagram, YouTube, Telegram, Calendar Event, App Link, Bitcoin, vCard 3.0, Plain Number, and Custom Data.
- **Interactive OpenStreetMap Location Picker**: Search places or drop and drag a map pin with GPS snap and zoom controls (`osmdroid`) right inside the creation flow.
- **Creative Studio**:
  - **One-Tap Templates**: `Sky Liquid`, `Insta Mint`, `Crimson Wave`, `Royal Gold`, `View PDF`, `Connect Wi-Fi`, `Pay / UPI`, `Find Us`, `Business Card`, and `Classic`.
  - **Custom Shapes & Liquid Blobs**: Smooth connected `Liquid` paths, rounded/dot/soft-dot/diamond/star/hexagon/cross/squircle/bar modules, distance/noise module scaling, and extensible `CustomModuleShape` patterns.
  - **Independent Finder Eyes**: Configure outer eye frame and inner pupil shapes and brushes globally or per corner (`Top-L`, `Top-R`, `Bot-L`).
  - **Colors, Gradients & Image Fill**: Solid palettes, linear/radial/sweep gradients, position-based color maps, and image clipping masks.
  - **SVG Brand Logos & Custom Plates**: Upload any gallery logo or choose from 43 built-in vector SVG app/utility icons (YouTube, Instagram, WhatsApp, Telegram, X, Facebook, Spotify, Discord, PayPal, Bitcoin, UPI, Wi-Fi, and more) with shaped clear zones and automatic Error Correction `H` escalation.
  - **Frames & Canvas Overlays**: 9 framing styles (`ACTION_CARD`, `BOTTOM_PILL`, `TOP_BADGE`, `POLAROID`, `ELEGANT_BORDER`, `MODERN_CARD`, `BALLOON_POP`, `PHONE_MOCKUP`, `NONE`) with auto-fitted labels and custom text/shape layers.
- **Live Scannability Guard & Auto Fix**: Runs contrast, quiet-zone margin, logo coverage, and real ZXing bitmap decode checks on every change, with a one-tap **Auto Fix** button in plain language (`Ready to scan` / `Scannable · May need tweaking` / `Hard to scan`).
- **Built-in Scanner & Organization**: Live CameraX + Google ML Kit scanner with gallery decode and Scan-to-Create handoff, floating pilled bottom bar, 3D layered folder cards, and Trash recovery.
- **Multi-Format Exports (`512px` to `4096px`)**: Identical output pipeline across live preview, `PNG` (optional transparent background), `JPG`, `WEBP`, vector `SVG`, printable vector `PDF`, plus animated `GIF` and `ANIMATED_WEBP` (reveal/gradient motion ending on a held scannable frame).
- **Coming Soon Preview**: Future attachment and smart-access placeholders (`PDF File`, `Videos`, `Images`, `Documents`, `Limited-Time QR`, `Dynamic QR`) are previewed as disabled cards in the creator.

---

## Architecture (For Developers)

QuickQR uses a **14-module** Kotlin + Jetpack Compose architecture with manual singleton/repository DI, Room persistence (`schemaVersion = 2` with `MIGRATION_1_2` and polymorphic kotlinx-serialization JSON canvas storage), and a custom ZXing + Compose Canvas vector pipeline:

| Module | Responsibility |
| --- | --- |
| `:app` | Single-activity entry (`MainActivity`), animated launch splash, floating pill navigation (`QuickQrNavHost`), app theme |
| `:core` | Domain models (`QrProject`, `QrSettings`, `QrBrush`, `EyeConfig`, `QrTemplatePresets`, `QrType`, `ExportFormat`) |
| `:core-database` | Room v2 DB (`QuickQrDatabase`), DAOs, `ProjectMapper`, `QrProjectRepository`, exported Room schemas (`1.json`, `2.json`) |
| `:core-qr` | `QrEncoder`, `QrMatrix`, `LiquidComponentTracer`, `CustomModuleShape`, `QrSceneBuilder`, `QrPathCache`, `QrRenderer`, `QrCodeCanvas`, `ScannabilityChecker`, `QrSvgCatalog` |
| `:core-export` | `ExportEngine` (raster PNG/JPG/WEBP, vector SVG, PdfDocument PDF) and animated `GifEncoder` / `AnimatedWebpEncoder` / `AnimatedQrExporter` |
| `:core-ui` | Reusable UI components (`LayeredFolderCard`, `LayeredSvgPocketBadge`, `QrSvgIcon`, `QrTypeBadge`, `StudioPills`, `ColorPickerView`) |
| `:core-permissions` | Runtime camera, location, and media/storage permission helpers |
| `:feature-home` | Dashboard, favorites, recent projects, search, quick style & type shortcuts |
| `:feature-create` | Guided 2-step creator, Quick Style presets, 3D type grid, OpenStreetMap `LocationPickerSection` |
| `:feature-studio` | Real-time QR editor with plain-language scan status, visual swatches, categorized SVG logo picker, and export sheet |
| `:feature-myqr` | 3D layered folder management, grid/list toggle, sorting, search, move/duplicate/trash actions |
| `:feature-scanner` | CameraX + ML Kit live & gallery scanner with laser overlay, torch, and contextual actions |
| `:feature-trash` | Soft-deleted project restore and permanent purge |
| `:feature-settings` | Offline preferences and app configuration |

---

## Getting Started (Build & Run)

### Requirements
- **Android Studio** Ladybug or newer
- **JDK 17**
- **Android SDK 36** (`minSdk = 26`, `targetSdk = 36`)
- Connected Android device (API 26+) or emulator

### Local Setup

```bash
git clone https://github.com/tech-anupam/QuickQR.git
cd QuickQR
```

Open in Android Studio (which creates your machine-local `local.properties` automatically) or run from terminal after setting `sdk.dir` in `local.properties`:

```bash
# macOS / Linux
./gradlew assembleDebug
./gradlew installDebug

# Windows PowerShell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
```

Launch on a connected device:

```bash
adb shell am start -n dev.quickqr.anupam/.MainActivity
```

---

## Author & License

Created by **Anupam Jha** ([github.com/tech-anupam](https://github.com/tech-anupam)).

- **Portfolio**: https://anupambuilds.store/about
- **Instagram**: https://instagram.com/tech.anupam (`@tech.anupam`)
- **Email**: triggeredgamerxdiscord@gmail.com

Licensed under the [MIT License](LICENSE).
