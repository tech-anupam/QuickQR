# Contributing to QuickQR

Thank you for helping improve **QuickQR**! Whether you are fixing a rendering edge case, adding a new module shape or SVG brand icon, or refining Compose layouts, this guide covers everything you need to contribute smoothly.

---

## Development Setup

### Prerequisites
- **JDK 17**
- **Android Studio** Ladybug or newer
- **Android SDK 36** (`minSdk = 26`, `targetSdk = 36`)
- **Gradle Wrapper** (included via `./gradlew` / `gradlew.bat`)

### Setup Steps
1. Fork and clone the repository:
   ```bash
   git clone https://github.com/tech-anupam/QuickQR.git
   cd QuickQR
   ```
2. Open the project in Android Studio (which generates `local.properties` automatically) or create `local.properties` pointing to your SDK:
   ```properties
   sdk.dir=/path/to/Android/Sdk
   ```
3. Verify the baseline debug build:
   ```bash
   ./gradlew assembleDebug
   ```

---

## Project Architecture & Extension Points

QuickQR splits responsibilities cleanly across 14 Gradle modules:

| Task | Module(s) to Edit |
| --- | --- |
| Add a new QR payload type | `:core` (`QrType`), `:core-qr` (`QrTypeEncoder`), `:feature-create` (`CreateScreen`) |
| Add a custom module shape | `:core-qr` (`CustomModuleShape`, `ModuleShapeRegistry`) & `:core` (`ModuleStyle`) |
| Add built-in SVG brand/utility icons | `:core-qr` (`QrSvgCatalog`) — automatically wired into preview, SVG export, and Studio Logo Picker |
| Add a one-tap template preset | `:core` (`QrTemplatePresets`) |
| Modify live QR preview or raster/vector export | `:core-qr` (`QrSceneBuilder`, `QrRenderer`, `QrCodeCanvas`) & `:core-export` (`ExportEngine`) |
| Modify Room entities or settings fields | `:core` (`QrSettings`), `:core-database` (`QuickQrDatabase` migration + schema export) |
| Update Compose design components | `:core-ui` & respective `:feature-*` module |

---

## Coding Standards

1. **Zero Source Comments**: Keep `.kt` and `.kts` source files clean and self-documenting without `//` or `/* */` comments. Extract well-named helper functions instead of inline explanatory comments.
2. **Preview & Export Parity**: Every styling feature (module shapes, brushes, eye configs, clear-zone plates, SVG icons, frames, canvas elements) must produce matching output across:
   - Live Jetpack Compose preview (`QrCodeCanvas`)
   - Raster / Animated exports (`PNG`, `JPG`, `WEBP`, `GIF`, `ANIMATED_WEBP`)
   - Vector exports (`SVG`, `PDF`)
3. **Scannability First**: Never bypass contrast (`fg` darker than `bg` with threshold checks), logo coverage caps, automatic `ErrorCorrection.H` escalation, or ZXing round-trip checks in `ScannabilityChecker`.
4. **Backward-Compatible Models & Migrations**: Every new field added to `QrSettings` must include a safe default value and preserve polymorphic Room JSON deserialization for older projects.
5. **Lightweight Dependencies**: Avoid adding heavy DI frameworks or third-party QR rendering wrappers.
6. **Clean Edge-to-Edge Insets**: Feature screens hosted inside `QuickQrApp` should specify `contentWindowInsets = WindowInsets(0)` on inner `Scaffold`s to avoid double status/navigation bar padding.

---

## Verification Checklist Before Opening a PR

- [ ] Project compiles cleanly: `./gradlew assembleDebug`
- [ ] Unit tests pass cleanly for engine, serialization, and export changes (`./gradlew :core-qr:testDebugUnitTest :core-database:testDebugUnitTest :core-export:testDebugUnitTest`)
- [ ] Visual parity checked between Studio preview and exported `PNG` / `SVG` / `PDF`
- [ ] No build artifacts, `local.properties`, `.apk` binaries, keystores, or `.kotlin/` logs staged

---

## Commit & Pull Request Guidelines

Use concise imperative commit messages grouped by scope:

- `feat:` New user-facing capability, QR shape, export option, or UI screen update
- `fix:` Rendering defect, layout overlap, scan guard edge case, or crash fix
- `docs:` Documentation updates (`README.md`, `CONTRIBUTING.md`)
- `chore:` Gradle, dependencies, `.gitignore`, or schema maintenance

Open a Pull Request against `main` with a brief summary of what changed, affected modules, and screenshots/clips for UI updates.
