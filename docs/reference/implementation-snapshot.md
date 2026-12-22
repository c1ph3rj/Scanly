# Implementation Snapshot

One-page technical summary of Scanly **v1.0.26**. For detail see the full docs index at [../README.md](../README.md).

## Release

| Field | Value |
| --- | --- |
| Version | `1.0.26` (code `26`) |
| Room schema | `16` (`MIGRATION_14_15` AI sharpen; `MIGRATION_15_16` straighten text and show-through; `MIGRATION_7_8`–`MIGRATION_9_10` Recently deleted; `MIGRATION_10_11` OCR engine provenance; `MIGRATION_11_12` derived search text; `MIGRATION_12_13` scan modes; `MIGRATION_13_14` tags and naming templates) |
| Released | `2026-12-19`, stable public release; replaces 1.0.25 |
| Min SDK | 29 |
| Target SDK | 36 |
| Module | `:app` only |
| Distribution | `githubRelease` (APK) + `playStoreRelease` (AAB) |

## Architecture

```
ScanlyApplication (WorkManager + Hilt)
  → MainActivity → onboarding gate → ScanlyNavHost (+ widget/shortcut launch actions, Open in Scanly for PDFs)
  feature/ (UI + ViewModels)
    → domain/usecase/
      → domain/repository/ (interfaces)
        → data/ (implementations)
          → core/ (ML, OpenCV, utils)
```

## Features (summary)

Home (shimmer loading, three favourite tools) · Pip helper with camera coaching and daily tips · Library and folder management · on-device OCR, extracted-text views, and full-text search · Tools (QR, PDF toolkit incl. Split PDF and PDF to images; reader hands its file to any tool) · Open PDFs from other apps · Sign PDFs and scanned pages, with reusable signatures · Scan modes (Document, ID card with an automatic upright or level guide, Book) · Searchable PDFs · Tags · Naming templates · Images shared from other apps · Camera scan + document gate + multi-model detection · Gallery import · Page preview/editor/crop/filter/adjust · Split a document into new documents · Groups · PDF/ZIP export with save destination · Storage cleanup (library backup/restore retired) · Document detection settings + model benchmark · Pure black theme · Onboarding · Six home-screen widgets + launcher quick actions · Help & FAQ per tool, translated · GitHub/Play update channels

## Data

- **Room v14:** documents, pages, groups, tags, naming templates, page text + FTS4, saved signatures, and editable page markups
- **Files:** `raw/` (immutable), `processed/`, optional clean `.base.jpg`, page-owned `markups/`, and `thumbs/` per document; reusable ink under `files/signatures/`
- **DataStore:** theme, pure black, onboarding, export destination, live/post models, automatic selection, document gate, Pip preferences (`pip_*`); tool use and the three favourites in a separate `tool_usage` store
- **Export cache:** `cache/exports/`; PDFs opened from other apps are copied to `cache/incoming_pdf/` (newest few kept)
- **Legacy cleanup:** leftover archive workspace files under `cache/library-archive/` and `files/library-archive-journal/` are cleaned after backup/restore removal
- **User-visible:** `Downloads/Scanly/` exports (or a custom SAF tree); library backup/restore is no longer available

## Processing

```
Raw JPEG
  → EXIF + user rotation
  → optional semantic gate (capture/import)
  → LiteRT corners (post model; book resolve) OR stored/manual/AI-detect quad
  → perspective warp
  → decode, capped at 2800px longest edge
  → OpenCV filter engine (analyze → paper-aware background at 360px → per-channel division → tone curve → vibrance / unsharp, or B&W threshold; strength via intensity)
  → optional brightness/contrast/saturation/sharpness adjustments
  → processed JPEG (q94, max 2800px) + thumbnail
```

Corner models: Lite (224) · Standard (288) · High (384). Gate: MobileNetV3-Small 160 px float16.

Page-text recognition runs on-device with Indra OCR (the default when its models are bundled) and ML Kit Text Recognition v2 as the fallback; `TextIndexWorker` fills the FTS4 index in the background.

## Editor surfaces

| Surface | Route / host | Notes |
| --- | --- | --- |
| Page editor | `editor/page/{pageId}` | Live result preview; retake/delete |
| Filter picker | Editor overlay | Live preview + presets |
| Filter adjust | Editor overlay | Sliders + Compare + scrollbar |
| Crop | `crop/page/{pageId}` | AI Detect, rotate, handles, Reset |
| Extracted text | `document/{documentId}/text` | Text / On page views, corrections, copy and share |
| Sign scan | `document/{documentId}/sign` | Editable marks composited onto page images |
| Sign PDF | `tools/pdf/sign?source={source}` | Sign a device or library PDF and save/share a new file |

## Background work

`TextIndexWorker` — WorkManager job that indexes pages with pending or stale OCR text; it requires battery-not-low and uses bundled on-device recognition.

## Stack

Kotlin · Compose · Material 3 · Hilt · Navigation Compose · CameraX · Room · DataStore · WorkManager · ML Kit Text Recognition v2 · LiteRT · OpenCV · PdfBox-Android · Play App Update · Coroutines/Flow

## Tests

150 JVM test source files (including in-memory fakes) · 33 instrumented-test source files · 39 Maestro UI flows · card photos drawn the same way for both in `src/sharedTest` · new unit coverage for signature ink, mark geometry/codec, and editor state · remaining gaps: repository round-trips, ZIP I/O, live camera

## Principles

Offline-first · preserve raw captures · derived processing · manual fallback · layer boundaries
