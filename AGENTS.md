# AGENTS.md

Guidance for AI coding agents working in the Scanly repository.

**Full documentation:** [docs/README.md](docs/README.md)

## Project Snapshot

- Single-module Android app (`:app`) using Kotlin + Jetpack Compose + Material 3.
- Package: `in.c1ph3rj.scanly` — escape `in` as ``package `in`.c1ph3rj.scanly``.
- Current version: `1.0.26` (version code `26`) — see `app/build.gradle.kts`, [VERSION.md](VERSION.md).
- Entry point: `MainActivity.kt` → onboarding gate → `ScanlyNavHost`.
- Offline-first document scanner: camera capture, page editing, local persistence, PDF/image export, on-device page text (OCR) and full-text search.

## Architecture and Code Layout

```
app/src/main/java/in/c1ph3rj/scanly/
├── ui/theme/          # ScanlyTheme, colors, typography
├── navigation/        # ScanlyDestination, ScanlyNavHost
├── feature/           # Screens + ViewModels (home, library, tools, camera, editor, widgets, …)
├── domain/            # Models, repository interfaces, use cases
├── data/              # Room, storage, export, text, signing, settings, update implementations
├── core/              # ML (corners + gate), OpenCV filter engine, editing math, shared UI utilities
└── di/                # Hilt modules (+ flavor-specific update bindings)
```

**Layer rules:** ViewModels call use cases; use cases call repository interfaces; repositories handle Room/files/network. Never call DAOs or DataStore from Compose screens or ViewModels directly.

| Doc | Contents |
| --- | --- |
| [docs/architecture/overview.md](docs/architecture/overview.md) | Layers, DI, connection maps |
| [docs/architecture/navigation.md](docs/architecture/navigation.md) | Routes and user flows |
| [docs/development/setup.md](docs/development/setup.md) | Build commands |
| [docs/development/running-and-testing.md](docs/development/running-and-testing.md) | Install/run debug app, JVM flow tests, device UI automation |
| [docs/development/conventions.md](docs/development/conventions.md) | Adding screens, migrations |

## Build and Test (Windows/PowerShell)

- Gradle wrapper: 9.9.4 (`gradle/wrapper/gradle-wrapper.properties`).
- Daemon JVM: Java 21 (`gradle/gradle-daemon-jvm.properties`).
- Compile target: Java 11; SDK 37 compile / 36 target, min SDK 29.

```powershell
./gradlew.bat assembleDebug
./gradlew.bat testDebugUnitTest
./gradlew.bat lintDebug
./gradlew.bat connectedDebugAndroidTest   # needs adb device
.maestro/run.ps1 -Tags smoke              # Maestro UI flows; needs adb device and Maestro
```

- **Debug** — no minify; `UPDATE_CHANNEL = "github"`.
- **githubRelease** / **playStoreRelease** — R8 + shrink resources; the generic `release` variant is disabled.
- Release signing via `SCANLY_RELEASE_*` (gradle props, env vars, or `local.properties`).

## Project-Specific Conventions

- Add new UI as composables under `feature/`; wrap screens in `ScanlyTheme`.
- Add business logic as use cases in `domain/usecase/`; bind repositories in `di/`.
- Keep dependency versions in `gradle/libs.versions.toml`; reference via `libs.*` in Gradle scripts.
- Compose deps use BOM (`implementation(platform(libs.androidx.compose.bom))`).
- Preserve raw captures — never overwrite files under `raw/`; regenerate `processed/` and `thumbs/`.
- Room schema is version `17` (v17 adds `scan_pages.aiCleanup` and `scan_pages.aiFlatten`; v16 adds `scan_pages.straightenText` and `scan_pages.removeShowThrough`; v15 adds `scan_pages.filterAiSharpen` for AI sharpen; v14 adds `tags` (unique `nameKey`), `document_tags` and `naming_templates`; v12 adds `page_texts.derivedText`/`derivedVersion` and rebuilds the FTS index; v13 adds scan modes: `documents.preferredScanMode`, `scan_pages.scanMode`, `idCardPairId`, `idCardSide`; v7 adds `signatures` and `page_markups`; v8–v10 add Recently deleted: `deletedAtMillis` on `documents`, `document_groups` and `scan_pages`, plus `documents.deletedWithGroup`, `documents.releasedFromGroupId` ("Delete folder only") and `scan_pages.deletedFromIndex`; v11 adds `page_texts.engine`, `requestedEngine` and `fallbackReason` — which OCR engine read the page, which one the user had selected, and why ML Kit stepped in or is still awaited (`ML_KIT_NOT_READY`); null engine = nothing recognized). Live queries must filter `deletedAtMillis IS NULL`; a trashed page sits at a negative `pageIndex`. Repository `delete*` methods are permanent — UI deletes go through `MoveDocumentToTrashUseCase` / `MoveGroupToTrashUseCase` / `MovePageToTrashUseCase`. Retention lives in `TrashKind` (pages 2 days, documents and folders 7). Any schema change requires a `Migration_X_Y` in `ScanlyDatabase.kt` and version bump.
- Page text lives in `page_texts` with an FTS4 external-content index `page_texts_fts` (Room triggers keep it in sync — always replace rows with delete + insert, never `REPLACE`). `page_texts_terms` (fts4aux) is created on open for spelling suggestions. `TextIndexScheduler` re-reads any page whose `updatedAtMillis` differs from its text row, so features never need to call the indexer.
- ML model assets under `app/src/main/assets/models/`: corner variants (Lite/Standard/High) + `scanly_document_gate_float16.tflite` (keep `noCompress += "tflite"`). Page restoration models live in `models/restore/` (tracked; see `core/ml/restore/PageRestorer.kt`). AI tools (`AiPageTools`, stored per page) run before the filter through `PageRestoration` inside `PageEngine` (`core/engine/`), never call the restorer directly from UI.
- All page work goes through the page engine (`core/engine/`), so saving and the editor preview give the same page: add a step to `PageSteps`, never to a caller. See `docs/architecture/page-engine.md`.
- Document detection prefs in DataStore: live/post models, automatic selection, document gate; pure black theme is separate (`pure_black_enabled`).
- Gallery import limit: 50 images via the system image picker (`ImageImportSupport`, `GetMultipleContents` so gallery apps appear; do not switch back to `OpenMultipleDocuments`, which hides them).
- UI text lives in `res/values/strings.xml` (plus `values-<lang>/` translations for the 25 languages in `AppLanguage`). Never hard-code user-visible text: use `stringResource` in composables and `appString`/`appPluralString` elsewhere, and add every new string to all translations (lint fails on missing ones). Use whole-sentence strings with positional placeholders instead of splicing words together. The in-app language is applied by `AppLocales` (LocaleManager on Android 13+, a wrapped context on 10–12).
- Export saves go to `Downloads/Scanly` by default; custom SAF trees persist via DataStore (`export_tree_uri`, `export_tree_label`).

## Navigation Quick Reference

Top-level tabs: `home`, `library`, `tools`, `settings`.

Typed routes (real flows):

- `document/{documentId}` — document detail
- `camera/session/{documentId}?replacePageId={pageId}` — scan session
- `preview/page/{pageId}` — page preview
- `editor/page/{pageId}` — page editor (live preview; full-screen Filters + Adjust overlays; retake/delete)
- `crop/page/{pageId}` — AI Detect, rotate, four-point crop, reset, apply
- `group/{groupId}?action={add|export}` — group detail, optionally with that sheet open
- `legal/{documentType}` — privacy/licenses viewer
- `library/search?scope={scope}` — name + page-text search, optionally started in a Library scope
- `library/trash` — Recently deleted (folders, documents, pages; opened from Settings; purged on app start and on open)
- `document/{documentId}/text?page={page}&query={query}` — extracted text (Text / On page views)
- `settings/tags`, `settings/naming` — manage tags (`TagsManageRoute`) and naming templates (`NamingTemplatesRoute`); tags are edited per document from document detail, filtered in search via `SearchFilters.tagIds`; templates feed `TitleSuggestionOption` lists (`buildTitleSuggestionOptions`) and `SuggestDocumentTitleUseCase()`
- `settings/appearance`, `settings/language`, `settings/pip`, `settings/detection`, `settings/widgets`, `settings/about`, `settings/faq?toolId={toolId}` (Help & FAQ, `feature/help/`; `SettingsFaqDestination.createRoute(toolId)` opens a tool's section), `settings/licenses`, `settings/storage`, `settings/model-benchmark` — settings hub sub-screens
- `tools/qr` — QR scan + generate
- `tools/text` — Image to text (photos → new document → `document/{documentId}/text`)
- `tools/pdf/reader`, `tools/pdf/merge`, `tools/pdf/split`, `tools/pdf/compress`, `tools/pdf/to-images`, `tools/pdf/password`, `tools/pdf/watermark`, `tools/pdf/sign`, `tools/pdf/import` — PDF toolkit (tool routes take an optional `?source=` so the reader can hand over its open file; see `PdfToolSourceArgument.kt`)
- `document/{documentId}/split` — split a document into new documents (copies page files, `page_texts`, `page_markups`; never edits the original; "don't keep" = Recently deleted)
- `document/{documentId}/sign?page={page}` — sign a scan in place (marks composited into `processed/`, clean image kept as `processed/page_NNN.base.jpg`, layer data in `page_markups`)
- `signatures/manage`, `signatures/create?kind={kind}` — saved signatures (`files/signatures/{id}/ink.png`, black ink alpha masks)

Legacy placeholder routes (`camera`, `review`, `editor` top-level) use `FeaturePlaceholderScreen` — do not wire new features there.

PDFs opened or shared from other apps ("Open in Scanly", `ACTION_VIEW` / `ACTION_SEND`) are copied to `cache/incoming_pdf/` by `IncomingPdf` and open in the reader after onboarding.

Images shared from other apps (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`, `image/*`) are read by `IncomingImages` (content URIs from other apps only), copied to `cache/incoming_images/{batch}/` by `StageSharedImagesUseCase`, and imported by `LaunchActionViewModel` after `SharedImagesSheet` (New document / add pages to an existing document). Reuse `ImportImagesUseCase`; don't add another import or editor path.

Home-screen widgets / quick actions use `in.c1ph3rj.scanly.action.{SCAN,IMPORT,QR,LIBRARY,TOOLS,TOOL,DOCUMENT}` (arguments checked by `ScanlyLaunchRequest`) → `LaunchActionViewModel` (see [docs/architecture/navigation.md](docs/architecture/navigation.md)).

## Testing Reality

- Unit tests: `app/src/test/java/in/c1ph3rj/scanly/` (150 Kotlin test files).
- Instrumented: `app/src/androidTest/` (onboarding UI, OpenCV filter processor, smoke).
- Maestro: `.maestro/` (40 UI flows). Always run them with `.maestro/run.ps1`, which backs up and restores the app's data; flows clear it. See [.maestro/README.md](.maestro/README.md).
- See [docs/development/testing.md](docs/development/testing.md) for gaps.

## Agent Guardrails

- Keep changes confined to `:app` unless build-system updates are explicitly required.
- Match existing Kotlin style (`kotlin.code.style=official` in `gradle.properties`).
- When adding modules/dependencies, update `settings.gradle.kts` and `libs.versions.toml` together.
- Update `licenses.json` when adding third-party libraries.
- On user-facing behavior changes, update [CHANGELOG.md](CHANGELOG.md) and relevant `docs/` pages; on releases, also [VERSION.md](VERSION.md) and [README.md](README.md).
- Do not commit `local.properties`, keystore files, or build outputs.
- Do not change on-disk storage layout without a migration plan.

## Docs updates — ask the user first (required)

Whenever the user asks to **update the docs**, **update documentation**, **update the docs folder**, **refresh docs**, **docs/site config**, or similar, **do not invent content**. Stop and ask the user first:

1. **What's landing next?** — Which features, fixes, or work-in-progress should be documented as upcoming / in development?
2. **What must go into docs?** — Which topics, screens, APIs, user flows, release notes, architecture notes, or site-config fields need updating?
3. **What is required for this docs pass?** — Scope (overview vs deep technical), audience, files to touch, version/tag, and anything that must *not* change.

Only after the user answers those questions, edit under `docs/` (including `docs/site/config.json` for marketing product data). Prefer precise updates over rewriting whole trees.

Related product-config authoring notes: [docs/site/README.md](docs/site/README.md).

## Key Files

| File | Purpose |
| --- | --- |
| `MainActivity.kt` | App shell, onboarding gate, theme / pure black, update dialog, widget/shortcut redirects, Open in Scanly PDF hand-off |
| `feature/launch/` | `ScanlyLaunchAction`, `LaunchActionViewModel` |
| `feature/widget/` | Widgets (Actions, Tools, Recent, Scan, ID card, QR); `ScanlyWidgetUpdater` draws them. Never rename the provider classes |
| `feature/help/HelpCatalog.kt` | Help topics and questions; every `ToolActionId` needs a topic, text is in `strings_help.xml` |
| `FavoriteToolsPolicy.kt` / `ToolOpenTracking.kt` | Which three tools Home and the Tools widget show; the one place tool opens are counted |
| `res/xml/shortcuts.xml` | Launcher quick actions |
| `ScanlyNavHost.kt` | Navigation registration and chrome |
| `ScanlyDatabase.kt` | Room schema, entities, migrations |
| `DefaultPageRepository.kt` | Capture finalize and page edit persistence |
| `DocumentEngine` / `DefaultDocumentEngine` | Photo file to saved page (`process`: capture, import, retake, edit) and AI Detect (`findOutline`) |
| `core/engine/` | Page engine: `PageEngine` (pixels), `PageSteps` (their order), `PageLooks`, `PageLocator` (finds the page), `PagePhotos` (reading and writing) |
| `LiteRtDocumentCornerDetector` / `LiteRtDocumentGateDetector` | Multi-model corner + semantic gate inference |
| `PageCropViewModel` / `PageCropScreen` | Crop route (AI Detect, rotate, handles) |
| `FilterPickerScreen` / `FilterCustomizeScreen` | Full-screen filter pick + adjust overlays |
| `DefaultDocumentExportRepository.kt` | PDF/ZIP export and share |
| `DefaultPageTextRepository.kt` | Page text recognition, user text edits, FTS search |
| `MlKitModule.kt` / `MlKitWaitingPages.kt` | Download of the ML Kit text model through Google Play services (not in the APK); pages waiting for it |
| `LibrarySearchRanker.kt` | Pure ranking of name + page-text matches (unit tested) |
| `DefaultExportStorageRepository.kt` | Save exports to configured destination |
| `app/build.gradle.kts` | SDK levels, version, signing, dependencies |
