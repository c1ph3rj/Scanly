# Releases

Version policy and release history for Scanly.

## Current release

| Field | Value |
| --- | --- |
| Version name | `1.0.26` |
| Version code | `26` |
| Application ID | `in.c1ph3rj.scanly` |
| Room schema | `14` |
| Min SDK | 29 (Android 10) |
| Target / compile SDK | compile 37 / target 36 |
| Released | 2026-12-19 |
| Status | **Stable public release.** Replaces 1.0.25 |

Canonical source: `versionCode` and `versionName` in `app/build.gradle.kts`.

The version shown in Settings reads `versionName` via `DefaultSettingsRepository`.

### Release highlights

Version **1.0.26** is the stable public release (relative to `1.0.25`):

- **Page size** on the PDF export screen is a full sheet, with paper sizes drawn to scale and common sizes first
- Documents scanned in the ordinary mode can use the ID card layouts (**Large copy**, **ID copy**) when they have exactly two pages, and the book layouts (**Two side by side**, **Two stacked**) when they have two or more
- No database change

See the [v1.0.26 release notes](release-notes/v1.0.26.md), which the in-app update dialog shows.

Version **1.0.25** (relative to `1.0.22`, the public release before it). 1.0.23 and 1.0.24 were internal testing builds, so 1.0.25 is where their work reaches everyone:

- **New in 1.0.25:** the tools on Home are the same size as the Scan, Import and Folder cards, with larger pictures; **See all** in the Library opens the folder grid with a smooth animation (each folder moves into place), without the "No documents" flash on the way back; folder tiles cost less to draw
- **From 1.0.24:** upright and unusually shaped ID cards, ID copy at real card size, smooth zoom in the PDF reader, three favourite tools on Home, Help & FAQ per tool in 25 languages, new Favourite tools, Recent documents and ID card widgets, faster first opens
- **From 1.0.23:** ID card and Book scan modes with print-ready PDF layouts, searchable PDFs, Indra OCR by default with ML Kit as the fallback, tags and naming templates, sharing images into Scanly, sharing one page or the whole document, tablet and large-screen layouts
- Room schema 12 → 14; the migrations run automatically on first start

See the [v1.0.25 release notes](release-notes/v1.0.25.md).

Version **1.0.24** (relative to `1.0.23`; internal testing only, released publicly in 1.0.25):

- ID cards: the camera guide turns for upright cards (or is set with **Card direction**), and cards that aren't bank-card shaped are detected and cropped along their own edges
- **ID copy** prints real-size cards on a sheet cut to the card, or packed from the top of a paper size, with a matching preview
- PDF reader: double tap in page-by-page view zooms into the tapped spot
- Home shows three tools that adapt to what you use, and **View all tools**
- Help & FAQ rebuilt with a section per tool, in all 25 languages; holding a tool opens its section
- New **Favourite tools**, **Recent documents** and **ID card** widgets; the Actions widget resizes; taps and updates are reliable
- Tools and Help & FAQ open faster, and a baseline profile lets Android compile the most used screens at install
- Accent colour for selected tags, press highlights that fit their shapes, and corrected translations
- No database change

See the [v1.0.24 release notes](release-notes/v1.0.24.md).

**Release checks for 1.0.25** (carried over from 1.0.24, plus the Library animation):

- Scan real ID cards on a phone. Detection was measured on generated card photos, and cards on lined paper are its weakest case.
- Check a signed `playStoreRelease` build on a phone, including an update from 1.0.22 (schema 12 to 14).
- Place each widget on a phone's home screen, and update over an installed 1.0.22 with the Actions, Scan and QR widgets in place.
- Open and close **See all** in the Library on a phone. The folder animation was profiled only on the emulator, whose graphics path limits every app to about 16 frames a second.

Version **1.0.23** (relative to `1.0.22`; internal testing only, replaced by 1.0.24 and released publicly in 1.0.25):

- Scan modes: Document, ID card and Book, switched in the camera and remembered per document; **Scan ID card** and **Scan book** in Tools
- ID cards print as **Large copy** (default), **ID copy** (real card size) or **Separate pages**; book pages can go two to a sheet
- Searchable PDFs, on by default, in every language Scanly reads
- Indra OCR v1.2.0 is the default text engine, with ML Kit as the fallback; an engine you chose yourself is kept
- Tags and naming templates, each with its own Settings page; search filters match any or all tags, or untagged documents
- Share images from other apps into a new or existing document
- **Share** on an open page offers this page (image) or the whole document (PDF)
- Tablet and large-screen layouts for the Library, document workspace and page editor
- Full-page PDF export setup with a scan preview
- Cards lying on paper are cropped to the card, and book pages no longer include a strip of the facing page
- Room schemas 13 (scan modes) and 14 (tags, naming templates)

See the [v1.0.23 release notes](release-notes/v1.0.23.md).

Version **1.0.22** (relative to `1.0.21`):

- Google Play installs include all 25 app languages, so the welcome screen and introduction switch immediately, even offline.
- In **Settings › Language**, choose a language or **System default** and tap **Apply** to save it and switch. Leaving the screen discards a pending choice.

See the compact [v1.0.22 release notes](release-notes/v1.0.22.md) for the in-app update dialog.

Version **1.0.21** (relative to `1.0.20`):

- Welcome screen on first launch: Scanly logo, one-line summary and app language (Phone language or any of 25), searchable by native, current-language or English name; two panes on tablets and landscape phones
- Preview a PDF full screen from inside Split, Compress, Add password, PDF to JPG, Add to library and Merge
- Split PDF: **Custom** ranges (with an optional merge into one PDF), **Every N pages**, or **Extract** pages; parts can be renamed, opened, saved as PDFs or one ZIP, or shared
- Split a document into new documents; page images, text and signature layers are copied, and the original is kept unless you choose otherwise (then it goes to Recently deleted)
- A document's ⋮ menu opens Compress, Merge, Split, Password, Watermark and Save pages as images with that document already chosen
- Tools hub tiles show a small coloured picture of each tool, now in paired rows
- New Capture, Find and Finish introduction artwork with a scan beam and search reveal
- Spring-driven screen transitions; lists, documents, Tools and Settings open without placeholders or hitches
- Auto-capture: no duplicate pages, steadier outline and countdown, ID cards detected, no false "blurry" on clean pages, Accurate model captures, tighter edges and book gutters
- 861 translation corrections across the 24 translated languages
- Send feedback from Settings with up to 5 prepared image attachments
- Rate Scanly opens Google Play reliably; feedback image picker respects the remaining slots
- Room schema unchanged (12)

The compact GitHub release description used by the in-app update dialog is available in [release-notes/v1.0.21.md](release-notes/v1.0.21.md).

Version **1.0.20** (relative to `1.0.18`):

- Scanly in 25 languages, chosen in Settings or following the phone's language; switching updates the screen in place
- Indra OCR (experimental): a second on-device, multi-script text engine with ML Kit fallback, crash guard and background re-read
- Text recognition gets its own Settings page; ML Kit stays the default
- Recently deleted with Undo: pages kept 2 days, documents and folders 7 days; folder delete asks whether to keep its documents
- Add PDF to library, Image to text, and My signatures tools
- Search: filters and sort, word suggestions, `-exclude` and `OR`, English spelling finds Indic text, close-word and OCR-misread matches, BM25 ranking, number/date/hyphen matching
- New illustrated first-run introduction; layouts adapted for tablets, foldables, landscape and short windows
- Import opens the system photo picker; QR tool renamed "QR & barcode"
- Opts out of Google Drive auto-backup (device-to-device transfer still works)
- Slim self-built OpenCV 5.0.0 (~32 MB smaller APK)
- Room schemas 8–12; many stability fixes across signing, PDF tools, camera, import, crop and Indic search

The compact GitHub release description used by the in-app update dialog is available in [release-notes/v1.0.20.md](release-notes/v1.0.20.md).

Version **1.0.18** (relative to `1.0.17`):

- On-device OCR indexes scanned pages; Library search can match page text, highlight excerpts, filter by document type, and suggest corrections
- Extracted text has Text and On page views, with copy, share, and editable corrections
- Sign PDFs from the device or Scanly library; place signatures, initials, dates, text, and checkboxes across pages
- Sign scanned pages in place; marks remain editable and persist through page reprocessing
- Save signatures or initials by drawing them or extracting ink from a photo
- Pip, an optional pixel helper: lines on empty screens, camera coaching, a daily Home tip, and its own Settings screen
- PDF to images (JPG/PNG, Sharing or Print size) and **Open in Scanly** for PDFs from other apps; the reader's ⋮ menu hands the open file to every PDF tool
- Camera step in onboarding, redesigned camera and camera-permission screen, new generated covers, shimmer loading on Home, and cover thumbnails in the Add documents sheet
- Room schema 7 adds saved signatures and per-page markups; prior schema 5 installs migrate through the page-text index in schema 6
- Help & FAQ and Settings storage were refreshed; Library backup and restore were removed
- Fixes for legal-page dark-mode contrast, PDF-tool back navigation, and Settings rating-card loading

The compact GitHub release description used by the in-app update dialog is available in [release-notes/v1.0.18.md](release-notes/v1.0.18.md).

Version **1.0.17** (relative to `1.0.16`):

- Rebuilt page filter engine (paper-aware lighting model, eight presets, Intensity 0–150 %); Room schema 5
- Library redesign: search field, folder shelf with See all, dated document sections, dedicated search screen
- Home search bar; Home, Library and search share one field style
- Tools redesign: Scan / PDF / Utilities groups; every PDF tool is choose a file → options → done
- Full-screen PDF picker (empty scans hidden), real result preview, editable output name, Save to phone / Share
- Watermark engine rebuilt: correct on rotated pages, fitted single stamps, angle-aligned tiles, colours, presets, date
- Password can restrict editing; Merge orders files before merging; Reader adds a pages grid
- QR: scan with torch and photo import, typed results (link, UPI, Wi-Fi, contact…), five create types, history
- Clearer light theme; navigation bar strip fixed; status bar stays visible on dark camera/reader screens

The compact GitHub release description used by the in-app update dialog is available in [release-notes/v1.0.17.md](release-notes/v1.0.17.md).

## Versioning policy

- **Version name** — semantic-style `MAJOR.MINOR.PATCH` for user-facing releases.
- **Version code** — monotonically increasing integer required by Play Store.
- **Distribution build types** — `githubRelease` and `playStoreRelease` share the same version and application ID; only their update provider differs.
- Bump both together on every public release.
- Record user-visible changes in [CHANGELOG.md](../CHANGELOG.md).
- Keep [VERSION.md](../VERSION.md) aligned with Gradle values.

## Recent releases

### 1.0.26 (code 26) — 2026-12-19 (stable public release)

- Roomier **Page size** sheet with paper sizes drawn to scale
- ID card and book layouts for documents scanned in the ordinary mode
- Room schema 14, unchanged

### 1.0.25 (code 25) — 2026-12-18 (public release)

- The public release of everything in 1.0.23 and 1.0.24
- Larger tools on Home, matching the quick actions
- Animated folder grid behind **See all** in the Library, without the "No documents" flash
- Room schema 14 (12 in 1.0.22)

### 1.0.24 (code 24) — 2026-12-16 (internal testing only; released in 1.0.25)

- Upright and unusually shaped ID cards; ID copy without empty pages
- Favourite tools on Home, Help & FAQ per tool, three new widgets
- Smooth zoom in the PDF reader, faster first opens, corrected translations
- Room schema stays at 14

### 1.0.23 (code 23) — 2026-12-15 (internal testing only; released in 1.0.25)

- ID card and Book scan modes with print-ready PDF layouts
- Searchable PDFs; Indra OCR by default with ML Kit fallback
- Tags, naming templates, and sharing images into Scanly
- Share one page or the whole document
- Tablet and large-screen layouts
- Room schema 14

### 1.0.22 (code 22) — 2026-11-20

- Immediate offline language switching on Welcome for Google Play installs
- Explicit **Apply** step in Settings › Language
- Room schema 12

### 1.0.21 (code 21) — 2026-11-19

- Welcome screen with app language choice
- Split PDF tool (custom ranges, every N pages, extract)
- Split a document into new documents
- PDF preview inside tools; PDF tools from a document's ⋮ menu
- Illustrated Tools hub tiles; new introduction artwork; smoother screen transitions
- Steadier, duplicate-free auto-capture; translation corrections in 24 languages
- Send feedback with image attachments; Rate Scanly fix
- Schema 12 (unchanged)

### 1.0.20 (code 20) — 2026-11-09

- 25 app languages with in-place switching
- Indra OCR (experimental) with ML Kit fallback and a dedicated Text recognition page
- Recently deleted with Undo and folder-delete choices
- Add PDF to library, Image to text, My signatures
- Search filters, suggestions, exclusions, OR, Indic transliteration, close and OCR-variant matches, better ranking
- New onboarding; tablet, foldable and landscape layouts
- Slim OpenCV build; no Google Drive auto-backup; schema 12

### 1.0.18 (code 18) — 2026-10-20

- On-device OCR, extracted text, and full-text Library search
- Sign PDFs and scans; save signatures and initials for reuse
- Pip helper, PDF to images, Open in Scanly, reader-to-tool hand-off, onboarding camera step
- Camera, permission screen, empty states, covers, and Home loading redesigned
- Schema 7 adds signature records and editable page markups
- Help & FAQ and storage settings refresh; Library backup and restore removed
- Legal-page dark-mode and Settings rating-card fixes

### 1.0.17 (code 17) — 2026-10-14

- Professional filter engine with Intensity; legacy presets remapped (schema 5)
- Library and Home redesign with shared search
- Tools redesign: step-based PDF tools with result preview and file naming
- Rebuilt watermark engine; password editing restriction; merge ordering; reader pages grid
- QR typed results, create types, and on-phone history
- Light theme contrast and navigation bar fixes

### 1.0.16 (code 16) — 2026-09-16

- Paper library/home cards and overflow actions
- Portrait document pages and document-style PDF reader
- Tools studio chrome (QR, merge, compress, password, watermark)
- Camera permission asks before Settings; OpenCV 16 KB page-size fix
- Professional page filter engine (look stays connected to the capture)
- Closed-loop filter strength (avoids overblown and underdone pages)
- Picker, live preview, and save use the same filter analysis

### 1.0.14 (code 14) — 2026-07-24

- Shared illustrated empty states across the app
- Multi-select add-to-folder workflow
- Refined empty-state spacing, sizing, and wording

### 1.0.13 (code 13) — 2026-07-18

- QR Scan and Create QR release-build crash fix
- ML Kit and CameraX startup lifecycle hardening
- Release shrinker configuration for QR barcode dependencies

### 1.0.11 (code 11) — 2026-07-17

- Home-screen widgets, launcher quick actions, and library cleanup
- Dedicated crop screen with AI Detect and four-point handles
- Full-screen Filters and Adjust with per-page filter adjustments
- Live cropped editor preview and two-pane large-screen editor layouts
- Tighter document detection overlays and improved filter picker controls

### 1.0.10 (code 10) — 2026-07-13

- Tools hub, QR code tool, and offline PDF toolkit (reader / merge / compress / password / watermark)
- Multi-model detection ladder, semantic gate, automatic selection default on, model benchmark
- Book-page isolation, stable overlays, rebuilt filters, pure black theme
- Tablet and landscape layout improvements for Tools and PDF flows

### 1.0.9 (code 9) — 2026-07-05

- Configurable export destinations and `.scanly` library backup/restore
- Advanced PDF export controls and ten enhancement filters
- Suggested duplicate-safe document and folder names
- Improved page preview, onboarding, capture layouts, and library filters
- Separate GitHub and Google Play update channels
- Refined portrait/landscape capture layouts
- Improved capture feedback (lighting, blur, obstruction, framing)
- Retake returns directly to editor after capture
- Renaming no longer replaces first-page thumbnail

### 1.0.8.betaq (code 8) — 2026-06-27

- Removed `REQUEST_INSTALL_PACKAGES`; update opens GitHub release page (superseded by Google Play in-app updates on `playStoreRelease` builds)

### 1.0.7 (code 7) — 2026-06-27

- Update dialog rate-limited to once per 6 hours

### 1.0.4 (code 4) — 2026-06-15

Major feature release:

- Document groups (collections)
- Gallery import (≤10 images)
- Library screen with search and sort
- Storage usage panel and clear-all-data
- Group PDF export (merged and zipped)
- Room schema v3

### 1.0.0 (code 1) — initial

- Offline scanning, editing, persistence, PDF/image export, settings

Full details: [CHANGELOG.md](../CHANGELOG.md)

## Upgrade notes

### From 1.0.25 to 1.0.26 (schema 14)

- No database changes and no manual migration steps.

### From 1.0.24 to 1.0.25 (schema 14)

- No database changes and no manual migration steps.

### From 1.0.23 to 1.0.24 (schema 14)

- No database changes and no manual migration steps.
- Placed widgets keep working: the provider class names are unchanged.
- Tool use is counted from the first start of 1.0.24, so Home begins with the default three tools.

### From 1.0.22 to 1.0.25 (schema 12 → 14), the public update

- The steps for 1.0.23 below apply, then those for 1.0.24 and 1.0.25 above. They run automatically on first start; nothing needs to be done by hand.
- Tool use is counted from the first start of 1.0.25, so Home begins with the default three tools.

### From 1.0.22 to 1.0.23 (schema 14)

- `MIGRATION_12_13` adds scan modes: `documents.preferredScanMode`, and `scan_pages.scanMode`, `idCardPairId` and `idCardSide`. Existing documents and pages become `document`.
- `MIGRATION_13_14` adds the `tags`, `document_tags` and `naming_templates` tables. Existing rows are unchanged.
- New pages are read with Indra OCR unless you picked an engine yourself. Pages already read keep their text until **Re-read existing pages**.
- No manual migration steps are required.

### From 1.0.21 to 1.0.22 (schema 12)

- The saved app language carries over when you update. Room schema 12 requires no migration for this update.

### From 1.0.20 to 1.0.21 (schema 12)

- No database changes and no manual migration steps.

### From 1.0.18 to 1.0.20 (schema 12)

- `MIGRATION_7_8` → `MIGRATION_9_10` add Recently deleted columns (`deletedAtMillis`, `deletedWithGroup`, `deletedFromIndex`, `releasedFromGroupId`); expired items are purged on app start.
- `MIGRATION_10_11` records which OCR engine read each page; existing rows are marked as ML Kit reads.
- `MIGRATION_11_12` adds derived search text and rebuilds the FTS4 index; existing pages are re-derived in the background without being read again.
- No manual migration steps are required.

### From 1.0.17 to 1.0.18 (schema 7)

- `MIGRATION_6_7` adds the `signatures` and `page_markups` tables. Existing scanned pages are unchanged.
- Installs still on schema 5 also run `MIGRATION_5_6`, which creates the page-text table and FTS4 search index; existing pages are indexed in the background.
- No manual migration steps are required. Library backup and restore are no longer available in v1.0.18.

### From 1.0.16 to 1.0.17 (schema 5)

- Room schema **5** via `ScanlyDatabase.MIGRATION_4_5`: adds `scan_pages.filterIntensity` (default `1`, the tuned look).
- Legacy presets are remapped in `scan_pages.filterPreset` and `documents.preferredFilterPreset`: Enhanced Color → Natural, Shadow Reduction → Magic Color, Clean → Grayscale, Soft Black & White and Receipt → Faded Text.
- Existing pages keep their stored adjustments and get the new engine the next time they are captured or saved from the editor.
- `.scanly` backups written after this change include `filterIntensity`; older archives restore with `1`.
- No manual steps required.

### From 1.0.14 to 1.0.16

- No Room schema change.
- Existing pages keep their stored preset and adjustments. The new filter engine is used the next time a page is captured or saved from the editor.
- Filter picker chips, live preview, and saved JPEGs now share one analysis profile.
- Library, document, PDF reader, and Tools screens are visual-only; search, sort, export, and PDF processing semantics are unchanged.
- Play Store 16 KB page-size support requires the OpenCV `5.0.0.1` native libraries bundled in this build.

### Room schema 3 → 4 (v1.0.11)

- Adds per-page filter adjustment columns: `filterBrightness`, `filterContrast`, `filterSaturation`, `filterSharpness` (defaults `0`).
- Applied by `ScanlyDatabase.MIGRATION_3_4` registered in `DatabaseModule`.
- No manual steps; existing pages keep default (identity) adjustments.
- `.scanly` backups written after this change include the four floats; older archives restore with defaults.

### From 1.0.10 to 1.0.11

- Existing libraries migrate automatically through `MIGRATION_3_4`.
- Per-page filter adjustments default to identity values for existing pages.
- Older `.scanly` archives restore with default adjustment values; new archives include the four adjustment fields.

### From 1.0.9 to 1.0.10

- Model labels are Lite / Standard / High / Accurate; storage keys keep the same underlying weights.
- Automatic model selection defaults to **on** when unset; existing explicit off preference is preserved.
- The public 1.0.10 tag used Room schema **3**; v1.0.11 adds schema **4** for filter adjustments.

### From 1.0.0 to current

- Room migrates automatically along `1→2→3→4→5→6→7` (filter presets, document groups, filter adjustments, intensity and legacy preset remapping, page text and search index, then signatures and page markups).
- Existing documents remain; they appear ungrouped until moved into a collection.
- **Clear all data** (added in 1.0.4) is destructive and cannot be undone.
- `.scanly` backup files created by earlier app versions are external files and are not affected by clear-all-data; current versions no longer restore them.
- No manual migration steps required.

See [VERSION.md](../VERSION.md) for extended upgrade guidance.

## Where version is defined

| Location | Purpose |
| --- | --- |
| `app/build.gradle.kts` | Canonical `versionCode` and `versionName` |
| `DefaultSettingsRepository` | Package version for Settings screen |
| `VERSION.md` / `docs/releases.md` | Human-readable metadata |
| `docs/release-notes/vX.Y.Z.md` | Compact notes for GitHub / in-app update dialog |
| `CHANGELOG.md` | Full user-facing release notes |
