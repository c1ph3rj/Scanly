# Scanly

**[Website](https://www.usescanly.co.in)** · **[Get it on Google Play](https://play.google.com/store/apps/details?id=in.c1ph3rj.scanly)** · **[Docs](https://www.usescanly.co.in/docs)** · **[Video](https://www.youtube.com/watch?v=-52TZ5IMoPk)** · **[Privacy](https://www.usescanly.co.in/privacy-policy)**

<p align="center">
  <img src="screenshots/store/feature-graphic.webp" alt="Scans paper. Keeps secrets. Pip, the pixel paper mascot, in sunglasses, with the Scanly logo and usescanly.co.in" width="900" />
</p>

Scanly is a free, open-source, offline-first **document scanner for Android** — scan paper, receipts, notes, and ID cards into clean PDFs on your phone with no account, no ads, no watermark, and no cloud upload. Built with Kotlin, Jetpack Compose, and Material 3.

It is designed for a practical, local-only scanning workflow:

1. capture a document with the camera or import images from the gallery
2. detect and correct page geometry
3. refine pages with editing tools
4. store and organize multi-page documents locally, including collections
5. export as PDF or image sets

## Why Scanly

- **Works fully offline** — scanning, editing, storage, and export run on your device.
- **No account or sign-up** — open the app and start scanning.
- **No ads, no watermark, and no subscription** for core scanning.
- **Documents stay on your device** until you export or share them.
- **Open source (AGPL-3.0-only)** — the privacy claims are verifiable in the code.
- **A privacy-first alternative** to cloud scanners like CamScanner, Adobe Scan, and the retired Microsoft Lens (Microsoft retired Lens in early 2026).

## Download

- **Google Play:** [Scanly on Google Play](https://play.google.com/store/apps/details?id=in.c1ph3rj.scanly)
- **Website:** [www.usescanly.co.in](https://www.usescanly.co.in)

## Watch the video

<p align="center">
  <a href="https://www.youtube.com/watch?v=-52TZ5IMoPk">
    <img src="screenshots/store/video-thumbnail.webp" alt="Play the video: Meet Scanly. A Document Scanner That Minds Its Own Business." width="720" />
  </a>
</p>

[Meet Scanly. A Document Scanner That Minds Its Own Business.](https://www.youtube.com/watch?v=-52TZ5IMoPk) (YouTube)

## Highlights

- offline-first by default
- document library with searchable collections (groups), paper-shaped cards, and a recent-item home dashboard
- manual camera capture with live document guidance, multi-model corner detection, and a physical-document semantic gate
- import images from the gallery to create or extend documents
- page editor with live cropped preview, full-screen filters/adjust, and a crop screen (AI Detect, rotate, handles)
- document filters (Magic Color, Natural, Vivid, Screen, Grayscale, B&W, Whiteboard, Faded Text, and Auto) with an adjustable intensity; paper presets use a paper-aware lighting model, and Screen and Vivid use global color looks
- in-app PDF reader (title, page n of m, paged or continuous, pinch-zoom) that hands its file to any offline PDF tool (merge, compress, password, watermark, sign, PDF to images)
- open PDFs from other apps with **Open in Scanly** (Files, mail, chat, cloud apps)
- scan modes for documents, ID cards (level or upright, front and back on one sheet) and books (one page at a time, hands-free)
- searchable PDF export: the words in a scan can be found, selected and copied in any PDF app
- tags alongside folders, and reusable naming templates
- share images from other apps straight into a new or existing document
- layouts for phones, foldables and tablets
- the tools you use most on Home, and help for any tool by holding it
- home-screen widgets for quick actions, favourite tools, recent documents and single-tap scans
- on-device OCR and searchable page text, with editable text corrections and extracted-text reading
- sign PDFs or scanned pages with saved signatures, initials, dates, text, and checkboxes
- Pip, an optional pixel helper for empty screens, camera coaching, and a daily tip (all switchable in Settings)
- Advanced PDF export/share with password protection, page numbering, auto orientation, print sizes, margins, and group-level export
- direct export saving to `Downloads/Scanly` or a user-selected folder
- settings with look & feel (including pure black AMOLED), configurable document detection models, storage usage, clear-all-data, Help & FAQ, and license info

**Current version:** `1.0.26` (version code `26`), the stable public release — see [VERSION.md](VERSION.md) and [CHANGELOG.md](CHANGELOG.md).

## Screenshots

### Phone

<p align="center">
  <img src="screenshots/store/phone/1-scans-paper.webp" alt="Scans paper. Keeps secrets. The camera finds the edges of a bakery receipt." width="24%" />
  <img src="screenshots/store/phone/2-flatbed-results.webp" alt="Flatbed results. No flatbed. The Magic Color filter on a bakery receipt." width="24%" />
  <img src="screenshots/store/phone/3-finds-the-receipt.webp" alt="Finds the receipt you swore you kept. A word highlighted on a scanned receipt." width="24%" />
  <img src="screenshots/store/phone/4-front-and-back.webp" alt="Front and back. On the same page. Both sides of a library card in one PDF." width="24%" />
  <img src="screenshots/store/phone/5-files-everything.webp" alt="Files everything. Even the cat. The library with folders and documents." width="24%" />
  <img src="screenshots/store/phone/6-pdf-toolbox.webp" alt="A PDF toolbox. No printers harmed. The Tools screen." width="24%" />
  <img src="screenshots/store/phone/7-sign-it-now.webp" alt="Sign it now. Find the pen later. A signature placed on a rental agreement." width="24%" />
  <img src="screenshots/store/phone/8-no-drama.webp" alt="No account. No cloud. No drama. The home screen." width="24%" />
</p>

### Tablet

<p align="center">
  <img src="screenshots/store/tablet-10/1-whole-desk.webp" alt="Your whole desk. Minus the mess. The home screen on a tablet." width="49%" />
  <img src="screenshots/store/tablet-10/2-files-everything.webp" alt="Files everything. Even the cat. The library on a tablet." width="49%" />
  <img src="screenshots/store/tablet-10/3-keeps-your-notes.webp" alt="Keeps your notes. Grades are on you. A scanned page of physics notes on a tablet." width="49%" />
  <img src="screenshots/store/tablet-10/4-flatbed-results.webp" alt="Flatbed results. No flatbed. The page editor on a tablet." width="49%" />
</p>

<p align="center">
  <img src="screenshots/store/tablet-7/1-whole-desk.webp" alt="Your whole desk. Minus the mess. The home screen on a tablet." width="24%" />
  <img src="screenshots/store/tablet-7/2-files-everything.webp" alt="Files everything. Even the cat. The library on a tablet." width="24%" />
  <img src="screenshots/store/tablet-7/3-keeps-your-notes.webp" alt="Keeps your notes. Grades are on you. A scanned page of physics notes on a tablet." width="24%" />
  <img src="screenshots/store/tablet-7/4-flatbed-results.webp" alt="Flatbed results. No flatbed. The page editor on a tablet." width="24%" />
</p>

### Foldable

<p align="center">
  <img src="screenshots/store/foldable/1-inner-1x1-your-phone-folds.webp" alt="Your phone folds. Your paper shouldn't. The library on an unfolded screen." width="49%" />
  <img src="screenshots/store/foldable/4-inner-1x1-tiny-receipt.webp" alt="Bigger screen. Same tiny receipt. The page editor on an unfolded square screen." width="49%" />
</p>

<p align="center">
  <img src="screenshots/store/foldable/2-inner-4x3-flatbed-results.webp" alt="Flatbed results. No flatbed. The page editor on an unfolded 4:3 screen." width="62%" />
  <img src="screenshots/store/foldable/3-outer-10x16-fold-it-shut.webp" alt="Fold it shut. It still scans. The home screen on the folded outer screen." width="29%" />
</p>

## Tech Stack

- Kotlin
- Jetpack Compose + Material 3
- Hilt
- Navigation Compose
- CameraX
- Room
- DataStore
- LiteRT
- OpenCV
- Coroutines and Flow

## Project Structure

- `app/` – Android application source and module build files
- `.maestro/` – Maestro UI tests
- `docs/` – complete project documentation (start at [docs/README.md](docs/README.md))
- `scanly-web/` – separately versioned React website checkout that renders GitHub-backed marketing content and these docs — live at https://www.usescanly.co.in
- `gradle/` – wrapper and version catalog configuration

## Current Architecture

The repository is organized as a production-style single-module app:

- `:app` is the only Android module
- entry point: `app/src/main/java/in/c1ph3rj/scanly/MainActivity.kt`
- app wiring: `ScanlyApplication`, navigation, Hilt modules, feature screens, and domain/data layers live under `app/src/main/java/in/c1ph3rj/scanly/`
- local data: Room, DataStore, page-text search index, signatures, and app-private file storage
- camera and processing stack: CameraX, LiteRT, and OpenCV-based page processing

## Build and Run

From the repository root on Windows:

```powershell
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest
```

Install on a connected device or emulator (`adb devices` must show `device`):

```powershell
./gradlew.bat installDebug
./gradlew.bat connectedDebugAndroidTest
```

Run the Maestro UI tests ([.maestro/README.md](.maestro/README.md)):

```powershell
.maestro/run.ps1 -Tags smoke
```

Full run, emulator, and test-suite instructions: [docs/development/running-and-testing.md](docs/development/running-and-testing.md).

For an additional verification pass:

```powershell
./gradlew.bat lintDebug
```

## Documentation

**Full documentation lives in [`docs/`](docs/).** Start at [docs/README.md](docs/README.md) for complete project context.

| Document | Purpose |
| --- | --- |
| [docs/README.md](docs/README.md) | Documentation index and reading paths |
| [docs/overview/](docs/overview/) | What Scanly is, features, user guide |
| [docs/architecture/](docs/architecture/) | Layers, navigation, screens |
| [docs/data/](docs/data/) | Room database, file storage, settings |
| [docs/processing/](docs/processing/) | Capture, ML, filters, export |
| [docs/development/](docs/development/) | Setup, conventions, testing, releasing |
| [docs/reference/](docs/reference/) | Models, use cases, tech stack |
| [VERSION.md](VERSION.md) | Release metadata and upgrade notes |
| [CHANGELOG.md](CHANGELOG.md) | User-facing release history |
| [CONTRIBUTING.md](CONTRIBUTING.md) | Contribution workflow |
| [SECURITY.md](SECURITY.md) | Vulnerability reporting |
| [AGENTS.md](AGENTS.md) | AI coding agent guidance |
| [LICENSE](LICENSE) | GNU AGPL-3.0-only |

## Links

- Website: [https://www.usescanly.co.in](https://www.usescanly.co.in)
- Google Play: [https://play.google.com/store/apps/details?id=in.c1ph3rj.scanly](https://play.google.com/store/apps/details?id=in.c1ph3rj.scanly)
- Docs: [https://www.usescanly.co.in/docs](https://www.usescanly.co.in/docs)
- Video: [https://www.youtube.com/watch?v=-52TZ5IMoPk](https://www.youtube.com/watch?v=-52TZ5IMoPk)
- llms.txt (AI-readable summary): [https://www.usescanly.co.in/llms.txt](https://www.usescanly.co.in/llms.txt)
- Privacy policy: [https://www.usescanly.co.in/privacy-policy](https://www.usescanly.co.in/privacy-policy)
- Terms: [https://www.usescanly.co.in/terms-and-conditions](https://www.usescanly.co.in/terms-and-conditions)
- Source: [https://github.com/c1ph3rj/Scanly](https://github.com/c1ph3rj/Scanly)

## License

Scanly source code in this repository is licensed under `AGPL-3.0-only`.

Third-party dependencies and model assets can have their own license terms. Review
`app/src/main/assets/settings/licenses.json` and upstream sources before redistribution.

## Project Principles

- offline-first by default
- preserve raw captures and avoid destructive edits
- keep manual controls available even when automation is imperfect
- prefer small, testable domain and data boundaries

## Contributing

Before sending changes, run the Gradle checks above and keep new code aligned with the existing package structure under `in.c1ph3rj.scanly`.

If you are planning a change that affects public behavior, update the relevant docs in `docs/` and [CHANGELOG.md](CHANGELOG.md) before or alongside the code change.

