# Features

Complete inventory of Scanly features as of **v1.0.26**.

## Home dashboard

- **Search bar** under the greeting opens library search (same field style as the Library)
- Quick actions: **Scan**, **Import**, **Folder**
- **Recent folders** row: **New folder**, up to three recent folders, and a **View all** tile when more exist
- **Recent documents** — up to four, as compact rows with a cover thumbnail, page count, and edited date
- **Tools** — three tools below the recents (beside them on wide screens) and **View all tools**, in tiles as large as the Scan, Import and Folder cards, each with its picture across the top. They start as Scan ID card, Read PDF and Merge. A tool opened at least three times can take a place; it gives the place back once it is hardly used. Holding a tool opens its help
- **Loading placeholders** — shimmering folder tiles and document rows show until the library's first load, so Home never flashes its empty state
- **Daily tip** — one closable Pip tip a day about a real feature, under the greeting (see [Pip](#pip-the-helper))
- **Gallery import** — pick up to 50 images from the system image picker (photo picker, Gallery, Google Photos, Files, Drive) to start a new document
- **Default names** — new document and folder dialogs open with a duplicate-safe suggested name selected; a clear control empties the field, and **Suggest name** cycles date-based formats
- Shortcut into the full Library
- Adaptive layout: bottom navigation on phone, navigation rail on tablet

## Library

- Primary place to search, browse, and manage all content
- **Folder shelf** above the documents: **New folder**, your recent folders, and **See all**, which opens every folder as a grid in the same place. Each folder moves smoothly from the shelf into the grid, the documents step aside, and Back (or the arrow beside **Folders**) returns to the shelf
- **Search** across document and group titles, with page-text matches in the dedicated search screen
- **Six sort options** (name, date created, date updated — ascending and descending)
- Paper-shaped document and folder cards with title and compact metadata; tap opens the item
- Rename, move, delete, and remove-from-folder from a single overflow or long-press menu (not always-visible icon rows)
- Create, rename, and delete documents and groups; new items start with a suggested name plus clear / **Suggest name**
- Move documents between groups or create a new group inline when moving
- Open document detail or group detail from any list item
- **All documents:** the document list includes documents that are in folders; open a folder to see only its documents

On tablets, the Library uses a sidebar or filter chips for document types and folders. Tapping a scan opens it; its Details panel is part of the document screen. Drag the divider to resize the sidebar, or hide it from the toolbar. A folder's menu has **Add documents** and **Export and share**. Use **Select** to check several scans and open **Merge PDFs** with those scans in selection order.

### Search inside scans

- Indra OCR reads pages on-device, with ML Kit, downloaded once by Google Play services, as the fallback (or the engine you pick in **Settings › Text recognition**); page images and recognized text are not uploaded
- Library search can match recognized or corrected page text as well as document and folder names
- Results include highlighted excerpts and page numbers; documents with page-text matches rank above name-only matches
- Search launched from a folder, unfiled scans or a document type starts with that filter. Expanded search previews a document cover or the selected page hit and opens the matching page in the reader.
- Prefix matching, accent/case folding, exact quoted phrases, typo-tolerant names, correction suggestions, and filters for Everywhere / Names / Text in pages and document type
- Open extracted text in **Text** view or **On page** view; copy, share, edit recognized text, or inspect text regions over the scan
- Page indexing runs in the background after capture, import, retake, or edits; search indicates when pages are still being indexed

## Document scanning (camera session)

- **Camera permission** — asked with context in onboarding, otherwise on first Scan/QR; the permission screen shows an empty viewfinder with Pip, an in-app retry if denied, and spells out the trip to **Settings** only after a permanent block
- **Camera layout** — rounded 3:4 preview, Pip's coaching line at the bottom of the preview (with the auto-capture countdown), captures on the left, a labelled **AUTO** pill, quieter flash and grid buttons (in ID card mode, **Card direction** replaces the grid), and a fully tappable shutter ring
- **Done** — once a page is captured, a teal **Done** button opens the document
- **CameraX**-based manual capture with live preview
- **Physical-document semantic gate** — rejects digital screens and non-documents before corner inference (optional; Settings toggle)
- **ML corner overlay** — LiteRT multi-model detection (Lite / Standard / High) with independent live vs post-processing selection
- **Automatic model selection** — on by default; on-device calibration picks the best models within latency budgets
- **Stable outlines** — temporal confirmation, High verification for ambiguous quads, and worst-corner stability against nearby false edges
- **Book-page isolation** — gutter-aware trim for off-centre adjacent pages; ambiguous two-page spreads ask the user to move closer
- **Quality feedback** — lighting, blur, lens obstruction, framing guidance
- **Auto-capture** — stability tracker phases (`SEARCHING` → `HOLD_STEADY` → `COUNTDOWN` → `CAPTURING` → `COOLDOWN`) gate automatic shutter when the frame is steady
- **Manual capture** — tap shutter at any time
- **Torch/flash** toggle and **alignment grid** toggle
- **Tap-to-focus** on preview
- **Multi-page sessions** — capture multiple pages into one document in a single session
- **Page replacement (retake)** — replace an existing page; returns to editor after capture (v1.0.9)
- Portrait and landscape layouts with theme-aligned controls (v1.0.9)
- Live camera keeps a clean overlay (no permanent model/latency HUD); use **Model benchmark** for measurements

### Scan modes

- **Document, ID card and Book** — switch above the shutter (beside the preview in landscape). Each document remembers its mode; a retake uses the page's own mode
- **ID card orientation** — the guide starts in landscape and turns by itself for an upright card. **Card direction** sets Automatic, Landscape or Portrait. The back starts the way the front was
- **ID card sizes** — cards from about 1.25 to 1.9 times as long as they are wide are detected and cropped along their own edges, not forced into the bank-card shape
- **ID card** — a card-shaped guide, front then back linked as one card, **Front only** to skip the back, and a glare warning that holds auto-capture
- **Book** — one page per capture inside a dashed guide, with the facing page trimmed off. After each capture the camera waits for the page to turn, for hands-free scanning

## Gallery import

- Import up to **50 images** per pick from the system image picker (`ImageImportSupport`, `ACTION_GET_CONTENT`): gallery apps such as Gallery and Google Photos appear alongside Files, Downloads and Drive
- Available on **Home**, **Tools**, and **Document detail** (extend existing documents)
- Reuses the same capture finalize pipeline as camera captures

## Tools hub

Fourth bottom-nav tab, grouped into **Scan**, **PDF**, and **Utilities**. Press and hold any tool to open its section in [Help & FAQ](#help--faq), also in a document's PDF tools:

- **Scan a document** — create a document and open the camera session
- **Scan ID card** and **Scan book** — open the camera in that mode
- **Images to PDF** — gallery import (max 50 images) into a new document
- **QR & barcode** — opens straight into scanning; Create is a tab on the same screen
- **Image to text** — pick photos (max 50) or a Scanly scan; photos become a new document, then the [Extracted text](#search-inside-scans) screen reads them on-device
- **My signatures** — opens Your signatures (see [Sign documents](#sign-documents))

### QR & barcode

- **Scan** — CameraX + ML Kit; torch; **From photo** decodes a gallery image. A found code shows a result card over the camera and is saved to history
- **Typed results** — Link (full domain, http warning), UPI (payee, UPI ID, amount; hands off to a UPI app — Scanly never pays), Wi-Fi (one-tap join on Android 11+, copy password otherwise), Contact (save / call), Email, Phone, Text. Raw content is always available
- **Create** — Link, Text, Wi-Fi, UPI, and Contact payloads; live preview; optional caption printed under the code; dark ink colours only; Save image (PNG, 1024 px) or Share
- **History** — on-phone list of scanned and created codes with search, All / Scanned / Created filters, and Clear history

### PDF tools

Operate on **device PDFs** (system document picker) or **Scanly library documents** (exported to a temporary PDF first). Every tool follows the same steps:

1. **Choose a file** — full-screen picker: Phone storage, then Scanly documents as page thumbnails with search and sort; empty scans are hidden
2. **Options** — tool-specific settings with one primary action
3. **Done** — first-page preview of the result (tap to open in the reader), editable file name, a summary of what was applied, **Save to phone** and **Share**. The original is never changed

| Tool | Behavior |
| --- | --- |
| Reader | Real file name, one page counter, paged or continuous, pinch-zoom, tap to hide chrome, **Pages** grid to jump, Share; password unlock when required. The ⋮ menu hands the open file straight to Sign, Compress, Merge, Split, Password, Watermark, or PDF to images (Back returns to the reader), or opens another PDF |
| Merge | Multi-select in tap order, then reorder (move up / down), see page totals, and name the output before merging |
| Split | Pick one PDF, then **Custom** ranges (typed `1-3, 6-8` or range cards, with a "Pages included" strip and an optional merge into one PDF), **Every N pages** (−/+ with a preview of each part) or **Extract** (pick or type pages; one PDF or one per page, optionally the rest as another). Done lists every part to rename, open, save (separate PDFs or one ZIP) or share |
| Compress | High / Balanced / Smallest quality via page re-encode; result shows the saving and before/after sizes, with "Try another quality" |
| Password | Unlocked files open **Add password** (strength meter, live match check, optional **Restrict editing**); locked files open **Remove password**. AES-256 |
| Watermark | Live preview from the production engine pinned above the controls; presets (CONFIDENTIAL, DRAFT, COPY, For KYC use only) and optional date; Tiled or Single; diagonal or horizontal; size and opacity sliders; Grey / Red / Blue / Teal; all pages or first page. Stamps follow page rotation, single stamps always fit the page, and tiles run in even rows along the stamp angle |
| PDF to images | Pick pages, JPG or PNG, and **Sharing** (1240 px) or **Print** (2480 px, 300 dpi A4) size; images save to `Pictures/Scanly` and can be shared all at once or a few at a time |
| Sign | Place signatures, initials, dates, text, and checkboxes on PDFs from the phone or Scanly library; move, resize, recolour, duplicate, or delete marks on any page; save or share a new signed PDF |

### Open PDFs from other apps

- Scanly appears as **Open in Scanly** for PDFs opened (`ACTION_VIEW`) or shared (`ACTION_SEND`) from Files, mail, chat, and cloud apps
- The PDF is copied into the app cache (`cache/incoming_pdf/`, newest few kept) and opens in the Reader; the original is never touched
- Images shared from Photos, Files, chat and other apps (one or several, up to 50) open a sheet: **New document**, or pick a document to add them to as pages. They go through the same import as the in-app photo picker
- Waits for onboarding to finish, like widget and shortcut launches

## Sign documents

- Create reusable signatures or initials by drawing on the signature pad or importing a photo and extracting the ink; transparent PNGs are supported
- Manage saved signatures on the device and reuse them in PDF or scan signing
- Tap a saved mark to preview it in any ink, share it or save it to `Pictures/Scanly` as a transparent PNG, make it **Used first** in the sign editor, open **Sign a PDF**, or delete it
- Sign a PDF as a separate output; the source PDF is not overwritten
- Sign a Scanly document in place. Marks are composited into its page image and remain editable from the Sign screen; crop, filter, and retake edits preserve them
- Mark types are signature image, initials image, text, date, and checkbox; choose navy, black, blue, or red ink

## Document detail

- View all pages as portrait paper tiles with a visible page number
- **Tap** a tile to review the page; edit / retake / share / delete stay on the review chrome
- **Reorder** pages by long-press and drag when more than one page exists
- **Delete** individual pages from review
- **Rename** document (does not affect first-page thumbnail — v1.0.9 fix)
- **Split into documents** (⋮): tap the gaps between pages to cut; each part becomes a new document in the same folder with copies of its page images, text and signature layers. **Keep the original** (on by default) or send it to Recently deleted
- **PDF tools** (⋮ › PDF tools sheet) offers Compress, Merge with other PDFs, Split into PDFs, Password protect, Add watermark, and Save pages as images. Compact rows pair short descriptions with the same 2.5D illustrations as the Tools tab. Each tool opens with this document already picked.
- **Tags** (⋮ › Edit tags, or the tag row once any tag exists): pick or create tags in a sheet
- **Assign to group** or remove from group (with inline new-folder creation)
- Add more pages via scan session or gallery import
- Open page preview for full-screen review
- The expanded document workspace keeps the page strip, review canvas, and Details together when space allows. **Pages** and **Text** share the current page. Find in the text reader searches the document, with controls for the previous and next match. Medium layouts open Details from the document toolbar.
- **NEEDS_REVIEW** indicator when corner detection fails
- **Export and share:**
  - **Export PDF** previews the scan and lets you set searchable text (on by default), an open password, footer page numbers, orientation, page size, and margins
  - **Match page margins** lines up the text on similar pages in the PDF (off by default)
  - **ID cards** can be exported as **Large copy** (front and back enlarged on one sheet, the default), **ID copy** (real card size: a sheet cut to the card with Auto fit, or several cards from the top of a paper size) or **Separate pages**. The preview shows the finished sheet
  - **Book pages** can go **Two side by side** (the default), **Two stacked**, or on separate pages
  - **Other documents** get the same layouts under **Page size**: the ID card ones with exactly two pages, the book ones with two or more. The sheet draws each paper size to scale, common sizes first
  - **Continue** opens **Save or share**. **Save PDF** writes to the folder shown on the tile. **Share PDF** opens the Android share sheet
  - **Save images ZIP** exports JPEGs in an archive, and **Share pages** sends the images directly

## Page preview

- Swipeable full-page review within a document — only the image moves; chrome stays fixed
- While the top bar and action dock show, the page fits between them so they never cover it; tap the page to hide them and see it full screen
- Page title follows the selected page
- Pinch or double-tap to zoom into the tapped spot; double-tap again or the fit-to-screen icon returns to the fitted page. Swiping past the edge of a zoomed page goes to the next one. Zoom level hidden at 1.0×
- **Actions:** Share (this page as an image, or the whole document as a PDF), Edit, Sign, Retake, Delete (with confirmation)
- Navigate to page editor from any page

## Page editor

- **Live result preview** — shows the perspective-cropped page with the current filter and adjustments
- **Crop screen** (`crop/page/{pageId}`) — **AI Detect**, **Left** / **Right** rotation, four-point handles, **Reset**, apply on Done
- **Filter picker** (full-screen) — large live preview of each preset on the cropped page; optional apply-to-all-pages
- **Filter engine** — a paper-aware lighting model removes uneven shading while keeping photos, logos and colour ink; colour looks stay recognizably the capture, scan looks (Grayscale, B&W, Faded Text) read as clean paper; the same look appears at chip, preview and saved-JPEG sizes
- **Filter presets** (10):
  - Original, Auto (picks Screen, Magic Color, Natural, Faded Text or Grayscale for the page)
  - Magic Color, Natural, Grayscale, B&W, Whiteboard, Faded Text
  - Vivid — punchy color for posters, covers, photos
  - Screen — photos of monitors, laptops and phones: removes moiré, glare haze and screen color cast; keeps dark mode dark
  - Pages saved with the earlier presets (Enhanced Color, Shadow Reduction, Clean, Soft B&W, Receipt) are remapped to the closest new preset when the app upgrades
- **Filter adjust** (full-screen) — **Intensity** (0–150 %, default 100 %) first, then brightness, contrast, saturation, sharpness; hold **Compare** for filter-only; scrollbar beside sliders
- **Straighten text** — levels tilted print on new pages (Settings toggle, on by default; per page in Adjust)
- **Remove show-through** — fades print from the back of thin pages (per page in Adjust, off by default)
- **Retake** — opens camera session in replacement mode
- **Delete page** from the editor
- Non-destructive: edits reprocess from the raw capture; raw files are never overwritten

## Document groups (collections)

- Optional folders for organizing related documents
- Create, rename, delete groups; new folders start with a suggested name, with clear and **Suggest name** formats
- Move documents between groups or leave ungrouped
- **Group detail screen** — view all documents in a group, manage membership, create documents in group
- **Add documents to folder** sheet — create a new document in the folder, or multi-select documents not yet in a folder; each row shows the cover thumbnail, page count, and edited date and time so similarly named scans are easy to tell apart
- **Group export:**
  - Single merged PDF (all pages across all group documents)
  - Zipped PDF set (one PDF per document)
  - Choose either format, set the PDF options, then save to the configured export folder or share through Android

## Tags

- Any number of tags per document, alongside its folder; names are unique ignoring case
- Search › Filters › Tags (match any or all of the chosen tags, or find untagged documents); queries match tag names, and `-word` exclusions apply to tags
- **Settings › Tags** (`settings/tags`): create, rename, delete with live document counts; deleting a tag keeps its documents
- Tags survive Recently deleted, are copied by Split into documents, and are cleared by Clear all data

## Naming templates

- **Settings › Naming templates** (`settings/naming`): saved patterns with placeholders `{date}`, `{time}`, `{datetime}`, `{iso}`, `{year}`, `{month}`, `{day}`, `{weekday}`, `{n}` (counts up to keep names unique), live preview and validation
- One template can be the default for new documents and the Scan shortcut; otherwise the built-in "Scan <date time>" is used
- **Suggest name** cycles the default, then the built-in formats, then the other templates
- Kept by Clear all data

## Settings

Main **Settings** hub keeps a short list; details open as sub-screens:

| Hub | Sub-screen | Highlights |
| --- | --- | --- |
| Appearance | `settings/appearance` | Theme (System/Light/Dark), pure black AMOLED option |
| Pip, your helper | `settings/pip` | Turn Pip off, or choose Home tips, camera coaching, export cheers, and animation separately |
| Language | `settings/language` | Choose one of 25 app languages or System default, then tap Apply to save and switch |
| Storage | `settings/storage` | Usage, export path, clear temporary exports, clean empty items, clear all |
| Document detection | `settings/detection` | Automatic or manual models, document gate, model benchmark |
| Widgets | `settings/widgets` | Preview and add each of the six widgets |
| Help & FAQ | `settings/faq` | 27 topics with 55 answers; search, category filter, links to the tools |
| About | `settings/about` | Version, updates, support links, privacy/terms/licenses |

- **Rate Scanly** — a dismissible Settings card and permanent row open the same Google Play rating; a Home reminder may appear after a completed export, share, or PDF tool and is limited to once every 30 days

### Help & FAQ

- A section for every tool, plus topics such as editing pages, search, export, privacy and troubleshooting; translated into all 25 languages
- Search matches titles, questions and answers in the app's language, ignoring case and Latin accents
- Tool sections have a button that opens the tool; **Send feedback** is at the end of the list
- Opens at a tool's section when you hold that tool

### Storage (`settings/storage`)

- **Storage usage** — documents, export cache, and database
- **Save location** — exports default to `Downloads/Scanly`; custom base folder via SAF folder picker
- **Temporary exports** — clear generated export files without removing the document library
- **Library cleanup** — remove empty documents / empty folders
- **Clear all data** — destructive wipe of library and caches (with confirmation)

Library backup and restore were removed in v1.0.18.

## Onboarding

- **Welcome screen** — the first screen on a fresh install: Scanly logo, a one-line summary and the app language. **Phone language** is selected by default; picking one of the 25 languages switches the app at once. Search matches a language's own name, its name in the current language or its English name. Phones use one column; landscape phones, foldables and tablets show the summary beside the list
- Three-page introduction (Capture, Find, Finish) with teal, mint and peach document artwork, a scan beam and a search-word reveal; Back from the first page returns to the welcome screen
- **Camera step** — on a fresh install, **Get started** leads to a short step that asks for the camera with context; skipped when the camera is already allowed, and **Maybe later** always continues
- Completion flag persisted in DataStore
- Automatic update checks deferred until onboarding is complete

## App updates

- Dual distribution channels via build type (`githubRelease` / `playStoreRelease`)
- Checks the build's fixed update channel on app start (after onboarding)
- **6-hour cooldown** between automatic update dialog appearances
- **GitHub builds** — compare `versionName` with latest GitHub release; open release page
- **Play Store builds** — Google Play in-app updates (flexible or immediate); restart snackbar after flexible download
- Update messaging reflects the installed channel (not always "Google Play")
- Shows GitHub release notes when available

## Home-screen widgets and quick actions

- **Actions (4×1, resizable)** — Scan, Import, QR and Library; changes between a bar, columns and a grid as it is resized
- **Favourite tools (4×1, resizable)** — the same three tools as Home, plus **All tools**
- **Recent documents (4×3, resizable)** — the latest documents with first page, name, page count and date; shows one to six rows depending on its height. Tap a row to open the document. It shows names and first pages on the home screen, and stays off the lock screen on Android 16 and later
- **Scan (1×1)**, **ID card (1×1)** and **QR (1×1)** — a brand circle that opens the camera, the camera in ID card mode, or the QR tool
- **Device theming** — pill/glyph colors follow system light/dark mode
- **Reliable first paint** — layouts avoid RemoteViews layer-list icons so content is visible immediately after placement
- **Language** — widget text follows Scanly's language
- **Add from Settings → Widgets** — a preview and an **Add** button per widget, when the launcher supports `requestPinAppWidget`
- **Launcher quick actions** — long-press the app icon for Scan, QR, Import, and Library
- All entry points use explicit `MainActivity` launch actions (`in.c1ph3rj.scanly.action.*`) and are held until onboarding completes. Tools open on top of the current screen, so Back returns to it

## Pip, the helper

Scanly's pixel mascot (`feature/pip/`) gives short, optional guidance:

- One line on first run, on every empty screen (Home, Library, folders, documents, search, QR history, help, page text), on the camera permission screen, and in the export sheet; tap Pip for a hello
- **Camera coaching** — reacts to detection: searching, edges found, hold steady (with progress), captured, too dark, blurry, lens covered
- **Daily Home tip** — one closable tip per day
- **Settings → Pip, your helper** — master switch (screens fall back to plain text) plus tips, camera coaching, export cheers, and animation; Pip stays still when system animations are off
- Preferences live in DataStore (`pip_enabled`, `pip_home_tips`, `pip_camera_coaching`, `pip_celebrations`, `pip_motion`, `pip_tip_dismissed_epoch_day`)

## Shared UI components

Reusable building blocks in `feature/components/`:

- Document and group cards with paper-shaped covers, compact metadata, and overflow / long-press actions
- FAB menus for create/scan actions
- Export and share bottom sheets
- Consistent chrome via `core/ui/ScanlyChrome`
- `ShimmerBlock` / `rememberShimmerProgress` — loading placeholders that share one sweep
- `PipEmptyState` — empty states with Pip's line, title, description, and action
- Generated covers for documents without a scanned page: a dark brand-teal field with tilted sheets crossed by a scan beam and the title set large; each document keeps a colour (teal, midnight, ember, or lime) picked from its title

## What Scanly does not do

- Cloud synchronization, automatic scheduled backup, or library backup files (removed in v1.0.18)
- Cloud OCR — text recognition runs only on the device
- Batch cloud upload
- In-app APK installation (GitHub builds open the release page)
- Account or authentication system

## Related docs

- [user-guide.md](user-guide.md) — step-by-step user workflows
- [../architecture/screens.md](../architecture/screens.md) — screen and ViewModel mapping
- [../processing/](../processing/) — how capture and processing work
