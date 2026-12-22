# Scanly Documentation

Complete documentation for **Scanly v1.0.26** — an offline-first Android document scanner with on-device text search and document signing.

Website: https://www.usescanly.co.in · Google Play: https://play.google.com/store/apps/details?id=in.c1ph3rj.scanly

If you are new to this project, start here. This folder contains everything needed to understand what Scanly is, how users interact with it, and how the codebase is built.

## What is Scanly?

Scanly is a local-only document scanner for Android. Users capture or import pages, correct page geometry, apply filters, organize documents, search text recognized on scans, sign PDFs or scanned pages, and export results — all without a backend or cloud sync.

| Attribute | Value |
| --- | --- |
| Platform | Android 10+ (API 29), targets API 36 |
| UI | Jetpack Compose + Material 3 |
| Architecture | Single module (`:app`), clean-architecture-style layers |
| Data | Room database, app-private files, DataStore preferences |
| Processing | CameraX capture, LiteRT multi-model corners + semantic gate, OpenCV filters, on-device text recognition |
| Background work | WorkManager page-text indexing (`TextIndexWorker`) |
| Export | PDFBox PDFs and image archives; signed PDFs can be saved or shared |
| Distribution | `githubRelease` (GitHub updates) and `playStoreRelease` (Play in-app updates) |
| License | AGPL-3.0-only ([LICENSE](../LICENSE)) |
| Current version | `1.0.26` (version code `26`), stable public release (2026-12-19) |

## Core workflow

```
Capture or import image
  → Optional physical-document gate
  → Detect document corners (selected LiteRT model) or crop-screen AI Detect / manual handles
  → Perspective correction + filter preset + optional fine adjustments
  → Save as page in a local document
  → Organize in library / groups
  → Search on-device recognized text or open editable extracted text
  → Sign a PDF or add editable marks to a scan
  → Export PDF or share images (save to Downloads/Scanly or custom folder)
```

**Design principles:** offline-first, preserve raw captures, treat processed output as derived, keep manual controls when automation fails.

## Reading paths

Choose a path based on your goal:

| I want to… | Start with |
| --- | --- |
| Understand the product and features | [overview/what-is-scanly.md](overview/what-is-scanly.md) → [overview/features.md](overview/features.md) |
| Learn how users interact with the app | [overview/user-guide.md](overview/user-guide.md) |
| Understand code structure and layers | [architecture/overview.md](architecture/overview.md) |
| Trace navigation and screen flows | [architecture/navigation.md](architecture/navigation.md) |
| Understand persistence and storage | [data/database.md](data/database.md) → [data/file-storage.md](data/file-storage.md) |
| Understand the scan/processing pipeline | [architecture/page-engine.md](architecture/page-engine.md) → [processing/capture-and-scan.md](processing/capture-and-scan.md) → [processing/image-processing.md](processing/image-processing.md) |
| Build, test, or contribute code | [development/setup.md](development/setup.md) → [development/running-and-testing.md](development/running-and-testing.md) → [development/conventions.md](development/conventions.md) |
| Look up models, use cases, or dependencies | [reference/](reference/) |
| See release history | [releases.md](releases.md) |

## Documentation map

### Overview — product context

| Document | Contents |
| --- | --- |
| [what-is-scanly.md](overview/what-is-scanly.md) | Vision, principles, tech summary, repository layout |
| [features.md](overview/features.md) | Complete feature inventory by area |
| [user-guide.md](overview/user-guide.md) | End-user workflows: scan, edit, organize, export, settings |

### Architecture — how the app is built

| Document | Contents |
| --- | --- |
| [overview.md](architecture/overview.md) | Layers, packages, DI, connection maps |
| [navigation.md](architecture/navigation.md) | Routes, transitions, user flow diagrams |
| [screens.md](architecture/screens.md) | Every screen, ViewModel, and responsibility |
| [page-engine.md](architecture/page-engine.md) | How a photo becomes a page: layers, ordered steps, rules, adding a step |
| [ocr-engines.md](architecture/ocr-engines.md) | Page text engines (ML Kit, Indra OCR), fallback ladder, crash guard, re-reading |

### Data — persistence and storage

| Document | Contents |
| --- | --- |
| [database.md](data/database.md) | Room schema v14, entities, migrations, DAOs |
| [file-storage.md](data/file-storage.md) | On-disk layout, raw/processed/thumbs, export cache |
| [library-backup.md](data/library-backup.md) | Legacy `.scanly` format (backup and restore retired in v1.0.18) |
| [settings-and-updates.md](data/settings-and-updates.md) | DataStore prefs, favourite tools, licenses, GitHub/Google Play update variants |

### Processing — capture, ML, filters, export

| Document | Contents |
| --- | --- |
| [capture-and-scan.md](processing/capture-and-scan.md) | CameraX session, quality feedback, finalize flow |
| [image-processing.md](processing/image-processing.md) | LiteRT corners, warp, filters, adjustments, editor AI detect |
| [export.md](processing/export.md) | PDF, image archive, group export, FileProvider share |

### Development — build and contribute

| Document | Contents |
| --- | --- |
| [setup.md](development/setup.md) | Prerequisites, build commands, release signing |
| [running-and-testing.md](development/running-and-testing.md) | Install/run the debug app, emulator/adb, JVM flow tests, device UI automation |
| [conventions.md](development/conventions.md) | Layer rules, adding screens, Room migrations |
| [testing.md](development/testing.md) | Test inventory, gaps, how to run tests |
| [.maestro/README.md](../.maestro/README.md) | Maestro UI test suite: running it, what each flow checks, writing a flow |
| [releasing.md](development/releasing.md) | Version bump checklist, docs to update |

### Design — the website

| Document | Contents |
| --- | --- |
| [design/README.md](design/README.md) | Website colour, type, layout and motion system, page components, design QA, and work in progress |

### Reference — quick lookup

| Document | Contents |
| --- | --- |
| [implementation-snapshot.md](reference/implementation-snapshot.md) | One-page technical snapshot |
| [tech-stack.md](reference/tech-stack.md) | Dependencies and versions from `libs.versions.toml` |
| [domain-models.md](reference/domain-models.md) | All domain model classes |
| [use-cases.md](reference/use-cases.md) | Use cases grouped by area |
| [repository-layout.md](reference/repository-layout.md) | Root repo file and folder guide |

### Releases

| Document | Contents |
| --- | --- |
| [releases.md](releases.md) | Version policy, current release, links to changelog |

## Root-level documents (outside `docs/`)

These files live at the repository root for GitHub conventions and quick access:

| File | Purpose |
| --- | --- |
| [README.md](../README.md) | Public landing page with screenshots and quick start |
| [CHANGELOG.md](../CHANGELOG.md) | User-facing release notes |
| [VERSION.md](../VERSION.md) | Version metadata and upgrade notes |
| [CONTRIBUTING.md](../CONTRIBUTING.md) | Contribution workflow |
| [SECURITY.md](../SECURITY.md) | Vulnerability reporting |
| [AGENTS.md](../AGENTS.md) | AI coding agent guidance |
| [LICENSE](../LICENSE) | AGPL-3.0-only |

## Key source locations

| Area | Path |
| --- | --- |
| Entry point | `app/src/main/java/in/c1ph3rj/scanly/MainActivity.kt` |
| Navigation | `app/src/main/java/in/c1ph3rj/scanly/navigation/` |
| Features (UI) | `app/src/main/java/in/c1ph3rj/scanly/feature/` |
| Domain logic | `app/src/main/java/in/c1ph3rj/scanly/domain/` |
| Data layer | `app/src/main/java/in/c1ph3rj/scanly/data/` |
| ML / processing | `app/src/main/java/in/c1ph3rj/scanly/core/` |
| Page text | `app/src/main/java/in/c1ph3rj/scanly/data/text/` and `feature/text/` |
| Signing | `app/src/main/java/in/c1ph3rj/scanly/data/sign/` and `feature/sign/` |
| Export storage | `app/src/main/java/in/c1ph3rj/scanly/data/export/DefaultExportStorageRepository.kt` |
| Build config | `app/build.gradle.kts`, `gradle/libs.versions.toml` |
| ML models | `app/src/main/assets/models/` (Lite/Standard/High corners + document gate) |

## Screenshots

Images are in [`../screenshots/`](../screenshots/):

| Folder | Contents |
| --- | --- |
| `screenshots/store/` | The Google Play images of v1.0.24, as WebP copies sized for the web: feature graphic, phone, 7-inch tablet (`tablet-7/`), 10-inch tablet (`tablet-10/`) and foldable. The root [README.md](../README.md) shows them, and the website config lists the phone ones |
| `screenshots/mobile/` | Plain app screenshots, `image-1.jpeg` to `image-8.jpeg`. Keep these names: the website loads them from this repository when it falls back to its built-in config |
