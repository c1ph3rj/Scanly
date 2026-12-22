# Architecture Overview

How Scanly is structured at **v1.0.26**. For navigation detail see [navigation.md](navigation.md). For screen inventory see [screens.md](screens.md).

## Layer diagram

```
┌─────────────────────────────────────────────────────────┐
│  feature/          Compose screens + ViewModels         │
├─────────────────────────────────────────────────────────┤
│  domain/           Use cases + repository interfaces    │
│                    + domain models                      │
├─────────────────────────────────────────────────────────┤
│  data/             Room, files, export, settings,     │
│                    update implementations               │
├─────────────────────────────────────────────────────────┤
│  core/             ML, OpenCV, editing math, UI utils  │
└─────────────────────────────────────────────────────────┘
         ▲                              ▲
         │         di/ (Hilt)           │
         └──────────────────────────────┘
```

**Call direction:** `feature` → `domain` → `data` → `core`. Never skip layers.

## Application shell

| Component | File | Role |
| --- | --- | --- |
| Application | `ScanlyApplication.kt` | `@HiltAndroidApp`; custom WorkManager + `HiltWorkerFactory` |
| Activity | `MainActivity.kt` | Onboarding gate, theme, NavHost, update dialog, widget/shortcut launch actions, Open in Scanly PDF intents (`IncomingPdf`) |
| Theme | `ui/theme/` | `ScanlyTheme`, colors, typography |
| Navigation | `navigation/ScanlyNavHost.kt` | Route registration, bottom nav / rail |

`MainActivity` hosts four top-level ViewModels:

- `AppSettingsViewModel` — observes theme mode and pure black preference
- `OnboardingViewModel` — first-run gate
- `AppUpdateViewModel` — update checks and dialog state
- `LaunchActionViewModel` — widget/shortcut actions (scan, import, QR, library, a tool, a document)

`AppLocaleProvider` supplies the saved language’s context, resources, configuration and layout direction to the existing composition. Welcome applies a selection immediately. `SettingsLanguageRoute` keeps the selection in screen state and calls `AppLocales.setLanguage` when the user taps **Apply**. Applying a language preserves the activity, window, navigation and scroll state. `AppLocales` uses the platform per-app locale on Android 13+ and a private preference on Android 10–12. MainActivity handles `locale|layoutDirection|screenLayout` changes without recreation. Application configuration callbacks refresh Compose resources, the non-Compose `AppStrings` cache and widget bindings.

## Package layout

All code under `app/src/main/java/in/c1ph3rj/scanly/`:

| Package | Responsibility |
| --- | --- |
| `ui/theme/` | Material 3 theming |
| `navigation/` | Destinations and NavHost |
| `feature/` | Screen UI and ViewModels |
| `feature/library/` | Library and combined name/page-text search |
| `feature/text/` | Extracted page-text reading and correction |
| `feature/sign/` | PDF and scan signing, signature creation and management |
| `feature/pip/` | Pip mascot: art, speech bubble, lines, `PipViewModel`, `LocalPipPreferences` |
| `feature/tools/` | Tools hub, shared tool components, and tool artwork (`ToolArtCache`) |
| `feature/tools/pdf/` | PDF reader and tools; `IncomingPdf` (Open in Scanly), `PdfReaderMenu` (hand-off to tools) |
| `feature/launch/` | Widget/shortcut launch action parsing and redirects |
| `feature/widget/` | Six app widgets. `ScanlyWidgetUpdater` draws them and follows the library, favourite tools and language. Provider class names must never change: launchers store them |
| `feature/help/` | Help & FAQ: `HelpCatalog` (topics and questions), search and screen |
| `domain/model/` | Business models |
| `domain/repository/` | Repository contracts |
| `domain/usecase/` | Business operations |
| `domain/tools/` | `FavoriteToolsPolicy`: which three tools Home and the Tools widget show |
| `domain/processing/` | `DocumentEngine` interface and its job and result types |
| `data/local/db/` | Room database, entities, DAOs |
| `data/document/` | Document repository |
| `data/page/` | Page repository and capture finalize |
| `data/group/` | Group repository |
| `data/export/` | PDF/ZIP export |
| `data/text/` | On-device OCR, page-text persistence/search, background indexing |
| `data/sign/` | Saved signatures, editable page markups, image compositing |
| `data/storage/` | App-private file manager |
| `data/settings/` | DataStore and bundled assets |
| `data/update/` | Build-selected GitHub or Google Play update checks |
| `data/processing/` | `DefaultDocumentEngine`: files and settings around the page engine |
| `core/ml/` | LiteRT corner models, document gate, book/quad policies, auto model selection |
| `core/engine/` | The page engine: finds the page, runs the ordered steps, draws the look. See [page-engine.md](page-engine.md) |
| `core/processing/` | Perspective warp, OpenCV filter engine (`filter/`), filter adjustments |
| `core/editing/` | Crop quad editor and signature ink stroke processing |
| `core/ui/` | Thumbnail cache, adaptive layout helpers |
| `core/common/` | Result types, formatters |
| `di/` | Hilt modules |

## Design principles

1. **Offline-first** — core flows need no network.
2. **Non-destructive captures** — `raw/` files are immutable.
3. **Derived processing** — processed images and thumbnails regenerate on edit.
4. **Manual fallback** — AI Detect, crop, rotate, filters, and fine adjustments always available; `NEEDS_REVIEW` state for failures.
5. **Testable boundaries** — use cases encapsulate business rules; repositories encapsulate I/O.

## Layer rules

| Layer | May call | Must not call |
| --- | --- | --- |
| `feature/` | `domain/usecase/`, `core/ui/`, `core/engine/` (previews and live detection) | Room DAOs, DataStore, filesystem |
| `domain/` | Repository interfaces | Android framework, Room, Compose |
| `data/` | Room, files, network, `core/` | Compose, ViewModels |
| `core/` | Other `core/` utilities | Feature screens, ViewModels |

## Dependency injection

Hilt modules in `di/` install into `SingletonComponent`:

| Module | Provides / binds |
| --- | --- |
| `DatabaseModule` | `ScanlyDatabase`, DAOs, migrations |
| `DocumentDataModule` | Document, page, group repos; storage manager |
| `ExportModule` | `DocumentExportRepository`, `ExportStorageRepository` |
| `PageTextModule` | `PageTextRepository`, `SearchHistoryRepository` |
| `SignatureModule` | `SignatureRepository`, `PageMarkupRepository` |
| `RatingModule` | Rating-prompt repository |
| `PipModule` | `PipRepository` → `DefaultPipRepository` (DataStore `pip_*` keys) |
| `SettingsModule` | `SettingsRepository` |
| `AppDataModule` | `AppDataRepository` |
| `ProcessingModule` | `DocumentEngine` → `DefaultDocumentEngine` |
| `PdfToolkitModule` | PDF toolkit repository |
| `MlModule` | `DocumentCornerDetector` → `LiteRtDocumentCornerDetector`; `DocumentGateDetector` → `LiteRtDocumentGateDetector` |
| `AppUpdateModule` | Shared update notes, Play coordinator, and prompt storage |
| `DistributionAppUpdateModule` | Build-type-specific `AppUpdateRepository` binding |
| `CoroutineModule` | `ScanlyDispatchers` |

## Connection maps

### Camera capture

```
ScanSessionViewModel
  → live path: PageLocator → DocumentGateDetector → DocumentCornerDetector(live model)
    → DocumentQuadPolicy / StableCornerSelector → overlay + auto-capture
  → PreparePageCaptureUseCase → PageRepository.prepareCapture
  → CameraX writes raw JPEG
  → FinalizeCapturedPageUseCase → PageRepository.finalizeCapture
    → DocumentEngine.process → PageLocator (corners with the post model, gate) → PageEngine (crop, clean, look, adjustments)
    → Room + file storage
```

### Page edit

```
PageEditorViewModel
  ├─ Filters / Adjust overlays (same ViewModel drafts)
  └─ UpdatePageEditsUseCase → PageRepository.updatePageEdits
        → DocumentEngine.process (crop + rotation + filter + adjustments)
        → Room update + thumbnail invalidation

PageCropViewModel
  ├─ DetectDocumentCornersUseCase → DocumentEngine.findOutline
  └─ UpdatePageEditsUseCase (apply crop + rotation; keep filter/adjustments)
```

### Export

```
DocumentDetailViewModel / GroupDetailViewModel
  → Export*UseCase → DocumentExportRepository
    → Room (page paths) + PdfDocument (+ PdfBox-Android encryption when requested) → cache/exports
  → SaveExportArtifactUseCase → configured Downloads/SAF destination
```

### Page text search

```text
LibrarySearchViewModel
  → PageTextRepository → Room page_texts + FTS4 index
    → TextIndexScheduler → WorkManager TextIndexWorker → SelectablePageTextRecognizer (Indra OCR with ML Kit fallback, or ML Kit)
```

### Document signing

```text
PDF signing: PdfSignViewModel → open/sign session use cases → PdfToolkitRepository → new signed PDF in export cache
Scan signing: DocumentSignViewModel → PageMarkupRepository → page_markups + composed processed image
Reusable signatures: SignatureRepository → Room signatures + files/signatures/{id}/ink.png
```

### Clear all data

```
SettingsViewModel
  → ClearAllAppDataUseCase → AppDataRepository
    → Room clear + files wipe + cache wipe + ThumbnailCache.clearAll
```

## Permissions

| Permission | Purpose |
| --- | --- |
| `CAMERA` | Document capture |
| `INTERNET` | Google Play update check, GitHub release notes. Google Play services also download the ML Kit text model once |

Camera hardware is optional (`android:required="false"`). No `REQUEST_INSTALL_PACKAGES`.

FileProvider: `${applicationId}.fileprovider` for export/share URIs.

## Related docs

- [navigation.md](navigation.md) — routes and user flows
- [page-engine.md](page-engine.md) — how a photo becomes a finished page
- [ocr-engines.md](ocr-engines.md) — page text engines, fallback ladder and crash guard
- [screens.md](screens.md) — screen and ViewModel table
- [../data/database.md](../data/database.md) — Room schema
- [../processing/](../processing/) — capture and image processing
