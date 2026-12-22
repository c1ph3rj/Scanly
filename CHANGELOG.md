# Changelog

All notable user-facing changes to Scanly are documented here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project uses semantic-style version names.

## [Unreleased]

### Added

- **AI tools (beta)** — a new button in the page editor, next to **Filters**. Three small AI models (about 9 MB) run on the phone, and nothing leaves the device:
  - **Clean up** — **AI No shadow** removes shadows and uneven light and keeps the colours, **AI Clean** also turns the paper white and the ink dark, and **AI B&W** gives black text on white even under strong shadows.
  - **Flatten page** — straightens a curved or folded page. A page that already fills the image, such as a PDF page or a screenshot, and ID cards don't offer it.
  - **AI sharpen** — fixes blurry or out-of-focus text. A sharp page is left unchanged, because sharpening it would only make it worse.
  - **Works with any filter** — the filter you pick is drawn on top, so AI Clean and Vivid can be used together. **Filters** shows which AI tools are below it, and **Change** opens them.
  - **All pages at once** — one switch gives every page the same AI tools; each page keeps its own filter.
  - **New pages** — turn on **Use AI tools on new pages** in **Settings › Document detection** (off by default) to remove shadows and flatten curved pages as they are scanned. Photos and screens keep their colours.
- **Straighten text** — tilted printed text on new pages is levelled when they are saved. The page grows a little so nothing is cut off, and the new corners get the page's own paper color. Pages without clear lines of print (photos, most handwriting) and ID cards are left alone. Turn it off for new pages in **Settings › Document detection**, or change it for one page in **Adjust**. Pages you already have don't change unless you turn it on for them.
- **Remove show-through** — a switch in **Adjust** that fades print from the back of a thin page. Highlighter, shaded cells and photos stay. It is off by default, because very faint pencil can fade too.
- **Match page margins** — a switch on the **Export PDF** screen that gives similar pages the same shape and lines up their text, so the margins don't jump from page to page. Only the PDF changes.

### Changed

- The screen stays awake while the scan camera is visible, including between pages.
- **Faster editor** — the editor, **AI tools**, **Filters** and **Adjust** share the page they show, so moving between them no longer makes it again.
- **Original** in Filters is now called **No filter**.
- **Tidier document menu** — the ⋮ menu on a document is grouped into sharing, page tools, and name and tags, with **Delete document** on its own at the end. **Share page** is no longer repeated there; it stays with the page's own buttons.
- **Smoother tabs** — switching between Home, Library, Tools and Settings no longer rebuilds the screen each time. Each tab stays as you left it and fades in straight away.
- **New bottom bar** — larger labels and a soft highlight behind the active icon make tabs easier to read. The central Scan / Import button stays in place as pages scroll behind the floating bar.
- **Simpler detection models** — the **Accurate** document-corner model is gone, which makes the app about 5 MB smaller. If you had chosen it, Scanly now uses **High**. Lite, Standard and High are unchanged.
- **ML Kit is downloaded when needed** — the backup text reader no longer ships inside the app, which makes the app smaller. Google Play services download it once, and pages are still read on the phone. A page that needs ML Kit before it has arrived says so and is read by itself afterwards; **Settings › Text recognition** shows the download and can start it again. Phones without Google Play services read pages with Indra OCR only.

### Fixed

- **Pip's tip on Home in landscape** — after rotating the phone, the tip appeared below the Scan, Import and Folder cards and pointed at one of them. It now stays next to Pip.

### Technical

- Room schema **17**: `scan_pages.aiCleanup` and `scan_pages.aiFlatten` (`MIGRATION_16_17`). `PageEngine` has a `cleanUp` phase between `prepare` and `draw`, so every filter works on the cleaned page. The former AI values of `PageFilterPreset` never shipped; the migration turns them into a cleanup with no filter.
- One page engine (`core/engine/`) now makes every page. `PageEngine` runs the same ordered steps for saving and the editor preview, `PageLocator` finds the page for the camera and for saved photos, and `DocumentEngine` replaces `PageImageProcessor`. See `docs/architecture/page-engine.md`.
- ML Kit text recognition is now the unbundled `play-services-mlkit-text-recognition` 19.0.1, with `play-services-base` 18.5.0 for `ModuleInstallClient`; barcode scanning stays bundled. Pages waiting for it are stored with the new `OcrFallbackReason.ML_KIT_NOT_READY` (no schema change) and queued once by `MlKitWaitingPages`.
- Room schema **16**: `scan_pages.straightenText` and `scan_pages.removeShowThrough` (`MIGRATION_15_16`, both default off for existing pages).
- `PageSkew` (moved out of `IndraImageOps`, which still uses the same estimate) adds a stricter check before a saved page is turned: 0.3–10°, at least three rows of print, a clear peak, and top and bottom halves that agree. The page engine runs `PageStraightener` and `ShowThroughRemover` for both saving and editor previews.
- `PageMarginMatcher` places pages from `PageContentFinder`'s text boxes; `PdfSheetPlanner` uses it for the export and its preview, and the searchable text follows the moved image.
- AI looks: `RestorationLooks` draws them with per-row and per-column values worked out once and a table for `exp`; `PageRestorer.flatten` and its model input do the same. Every look, strength and thumbnail of a page is drawn from one run of the map model (`PreparedPage.restorationMaps`), outside the model lock. `EditorPreviewCache` keeps the last two clean pages and the last three looks of each. Against the old code at most 0.03% of pixels differ, by rounding.
- Room schema **15**: `scan_pages.filterAiSharpen` (`MIGRATION_14_15`, default off).
- `core/ml/restore/`: `PageRestorer` (LiteRT, CPU, 4 threads) with models in `assets/models/restore/` (`doc_map`, `doc_warp`, `doc_sharp`); `PageRestoration` serializes access, falls back when the models are missing or fail, and frees them in `onTrimMemory`. `PageSharpness` measures blur without the models.
- Order when saving and in editor previews: crop, flatten, straighten, show-through removal, AI sharpen (blurry pages only), AI cleanup, filter, adjustments.
- Scanly's looks against the AI looks, rendered by the app on 146 real phone photos and read with OCR (two halves): AI No shadow alone +3.0% / -1.4% against Auto, Flatten + Auto +3.5% / +0.9%, Flatten + AI No shadow +6.2% / +3.5%; AI B&W against Scanly's B&W +35.8% / +35.9%.
- `BookPageFlattening` straightens the page with 3% of its surroundings kept before flattening; the model then crops to the page. On 120 real photos this read +7.8% / +11.8% more text than the plain crop (two halves), against +2.3% / +9.6% for the tight crop.
- The models come from the separate docres-mobile project. Measured there against DocRes on real phone photos (readable text): Flatten +8%, B&W +62%, Sharpen +16% on blurry photos, Shadow and Clean level. On a Snapdragon 865: looks about 0.3 s, Flatten 1.5 s and Sharpen 5 s for a 1280 px page.
- Removed the YOLO-pose corner model (`document_corners_float16.tflite`, stored as `legacy`) and its decoder. `legacy`, missing and unknown values read as High. When the selected corner model fails, High is tried next, or Standard if High was the one selected.

## [1.0.26] - 2026-12-19

**Stable public release.** Replaces 1.0.25.

### Added

- **ID card and book layouts for any document** — when you export an ordinary document with two pages, **Page size** now also offers the ID card layouts (**Large copy** and **ID copy**). With two or more pages it offers the book layouts (**Two side by side** and **Two stacked**). Documents scanned in ID card or Book mode keep their own row on the export screen.

### Changed

- **Roomier Page size** — the small list is now a full sheet with paper sizes drawn to scale, and everyday sizes such as A4 and Letter come first.

### Technical

- Version `1.0.26` (version code `26`). Room schema stays at **14**.
- `PdfPageSizeSheet.kt` replaces the page size dialog. `PdfExportOptions.arrangePagesAs` makes `PdfSheetPlanner` treat ordinary pages as one card or one book; `pageArrangements` decides what is offered. Folder exports don't offer it.

## [1.0.25] - 2026-12-18

**Stable public release.** 1.0.23 and 1.0.24 stayed in internal testing, so this is the first public version since 1.0.22, and it includes everything listed under 1.0.24 and 1.0.23 below. The changes made in 1.0.25 itself:

### Changed

- **Bigger tools on Home** — the three tools on Home are now the same size as the Scan, Import and Folder cards above them, with the same rounded corners and spacing, and each tool's picture fills the top of its tile as on the Tools screen. On tablets and with large text they grow to match as well.
- **Smooth folders in the Library** — **See all** now opens the folder grid with an animation: each folder on the shelf moves to its place in the grid while the section grows, and Back moves them home again as the documents slide back in.

### Fixed

- Going back from all folders to the Library no longer flashes "No documents" for a moment before the documents reappear.

### Technical

- Version `1.0.25` (version code `25`). Room schema stays at **14**.
- `HomeTools.kt`: tiles are at least 120dp tall (80dp as rows), use `shapes.extraLarge` and 12dp gaps, the art panel is 68dp tall across the tile, and titles use `titleSmall`. `homeToolsLayout` picks the same layouts as before.
- Library: the folder shelf and grid are one `LibraryFoldersSection` item (`SharedTransitionLayout` + `AnimatedContent`, 380 ms emphasized decelerate). The sorted Library content no longer depends on the All/Folders switch, so switching never re-sorts.
- The folder tiles move with `sharedBounds` and `scaleToBounds`, not `sharedElement`, which re-measured each tile at its in-between size on every frame (text layout during a switch fell from 132 ms to 23 ms in a trace). `LibraryFolderArt` places its layers with a layout modifier instead of `BoxWithConstraints`, so a folder tile no longer runs a subcomposition.

## [1.0.24] - 2026-12-16

Fixes and improvements on top of 1.0.23, which stayed in internal testing. Internal testing only; released publicly as part of 1.0.25. Coming from 1.0.22, you also get everything listed under 1.0.23.

### Added

- **Upright ID cards** — in ID card mode the camera guide starts in landscape and turns by itself when it sees an upright card. A **Card direction** button sets **Landscape** or **Portrait** by hand, or goes back to **Automatic**. The back of a card starts the way its front was.
- **Your tools on Home** — Home shows three tools and **View all tools** below your recent documents. They start as Scan ID card, Read PDF and Merge; a tool you keep using takes one of the places, and gives it back when you stop. Usage is counted on this phone only, and **Clear all data** resets it.
- **Hold a tool for help** — press and hold any tool on Home, in Tools or in a document's PDF tools to open its section in Help & FAQ.
- **New widgets** — **Favourite tools** (the same three tools as Home), **Recent documents** (opens a document with one tap) and a 1x1 **ID card** widget. **Settings › Widgets** previews each one. Recent documents shows names and first pages on your home screen, and stays off the lock screen on Android 16 and later.

### Changed

- **Help & FAQ** is rebuilt: one section per tool and topic, up-to-date answers for every current flow, search, an **Open** button for each tool, and a link to send feedback. It is now translated into all 25 languages; before, it was in English only.
- **ID copy** no longer leaves two small cards in the middle of an A4 page. With **Auto fit** the page is cut to the card. On paper sizes, cards print at their real size from the top of the sheet, front and back side by side when they fit, with several cards on one sheet. The export screen previews the sheet.
- The **Actions** widget can be resized and changes its layout to fit.
- Help & FAQ has the same search bar as Home.
- Tools and Help & FAQ open and scroll more smoothly, and sections of Help & FAQ open and close with a lighter animation. Android now prepares the most used screens ahead of time when Scanly is installed or updated.
- Selected tags and filter chips use the app's accent colour.
- Older translations were corrected, above all in Russian, Ukrainian, Korean, Malayalam and Kannada.

### Fixed

- PDF reader: in page-by-page view, double tap zooms smoothly into the spot you tapped and back out. A zoomed page stays zoomed when the bars hide, and swiping past its edge turns the page. Page previews zoom the same way.
- ID cards that are squarer, longer or larger than a bank card are found and cropped along their own edges, and exports keep their proportions.
- Press highlights fill the exact shape of buttons, rows and cards, instead of showing square corners or stopping short.
- Widgets: a tap is no longer lost when Scanly had been closed in the background, reopening Scanly from recent apps doesn't repeat an old scan or share, shortcuts no longer close an editor with unsaved changes, and repeated taps on Scan don't create empty documents. Widget text follows Scanly's language.
- Long tab and tool names, such as "Settings" in Malayalam, no longer break in the middle of a word.
- Translations: the **Clear** button in Storage and search said "Deselect" in several languages, **Open** on a scanned link said "No security", and the **Legal** paper size was translated as a word.
- Help & FAQ: clearing a search or switching category goes back to the top of the list.

### Technical

- Version `1.0.24` (version code `24`). Room schema stays at **14**. The Gradle wrapper is 9.9.4.
- ID cards: `CardOrientationTracker` turns the guide after 4 contrary detections over at least 500 ms. Card shapes from 1.14 to 2.10 are accepted, with ID-1 only as a tie-breaker. `PdfSheetPlanner` decides the sheets for both the export and its preview. `IdCardDetectionDeviceTest` measures detection with the real models on generated cards: 217 of 224 live frames with the Accurate model.
- Help & FAQ moved to `feature/help/`. Topics are in `HelpCatalog`, text is in `strings_help.xml`, and `assets/settings/faqs.json` is gone. The route takes an optional `toolId`.
- Tool use is counted in one place (`ToolOpenTracking`) and kept in the `tool_usage` DataStore; `FavoriteToolsPolicy` picks the three tools.
- Widgets are drawn by `ScanlyWidgetUpdater`. New launch actions `TOOLS`, `TOOL` and `DOCUMENT`; `ScanlyLaunchRequest` checks their arguments.
- Tool artwork is decoded at the size it is shown at, as plain bitmaps. A baseline profile now ships in `app/src/main/baselineProfiles/`.
- A Maestro UI test suite in `.maestro/`: 39 flows over onboarding, documents, tools, settings, screen sizes and offline use. `run.ps1` backs up Scanly's data, restores it and checks every file.

## [1.0.23] - 2026-12-15

Internal testing only; 1.0.24 replaced it, and its changes were released publicly in 1.0.25.

### Added

- **Indra OCR v1.2.0 is the default text recognition engine** — when the build ships the Indra models, new pages are read with Indra OCR (Datalab Indra v1.2.0, LiteRT FP16) and ML Kit is the fallback for any page Indra can't read, takes too long on, or stops on. People who picked an engine in **Settings › Text recognition** keep their choice; builds without the Indra models keep ML Kit as the default. Pages read before the update keep their text until **Re-read existing pages**.
- **Scan modes: Document, ID card and Book** — a switcher in the camera (a pill above the shutter in portrait, a rail beside the preview in landscape) picks what you are scanning. Each document remembers its mode, so adding pages later opens the camera in the same mode. Retakes always use the page's own mode.
- **ID card mode** — a card-shaped guide (85.6 × 54 mm, ID-1) darkens everything around it. Detection accepts smaller cards held near the centre, and auto-capture holds for a shorter time. After the front is saved the camera asks for the back, and the two sides are linked as one card. **Front only** ends a card without its back. If you leave mid-card, scanning resumes at the back. A glare warning ("tilt it slightly") holds auto-capture when a lamp's hot spot sits on the card. ID pages default to the Natural colour filter and are labelled "Front" / "Back" in the page grid.
- **ID copy PDF layout** — for documents with ID card pages, the PDF options offer **ID copy**: front and back stacked on one page at real card size, ready to print. Auto fit pages print on A4. **Separate pages** keeps one page per side. Image exports are unchanged.
- **Book mode** — one page per capture. It is tuned for open books: a "Frame one page" hint, and the gutter trim to the dominant page now also applies to the saved photo, so the page stays trimmed after saving. Curved page edges are tolerated. After each capture the camera waits for the page to turn and reads "Page saved. Turn the page", for hands-free page-by-page scanning. Book pages default to the Magic colour filter.
- **Share images into Scanly** — select one or several images in Photos, Files, a chat app or any app that shares images, and choose Scanly. A sheet asks where they go: **New document**, or a document in your library to add them to as pages. They go through the same import as the in-app photo picker (detection, Auto filter, up to 50 images at a time), then the document opens.
- **Tags** — label documents with any number of tags alongside their folder (a receipt can be both *Travel* and *Reimbursable*). **Edit tags** in the ⋮ menu picks or creates tags; once any tag exists, documents also show their tags under the folder and date. Search › Filters supports matching any or all selected tags. Typing a tag's name finds its documents, and `-word` exclusions apply to tags too. **Settings › Tags** creates, renames and deletes tags; deleting a tag keeps its documents. Split documents keep their tags.
- **Naming templates** — **Settings › Naming templates** saves reusable name patterns such as `Receipt {date}` or `{iso} Invoice {n}` (tokens: date, time, date and time, ISO date, year, month, day, weekday, and a counter that keeps names unique), with a live preview. Templates join the built-in formats in **Suggest name**, and one can be made the default for new documents, the Scan shortcut, and imported or shared images. With no templates, names are suggested exactly as before. **Clear all data** keeps templates, like other settings.
- **Tools › Scan** adds **Scan ID card** and **Scan book**, which open the camera in that mode. Each has its own illustration and a caption that wraps in narrow layouts.
- Search filters now show the current date, folder, tags, type and sort order together. Choose documents with any or all selected tags, find untagged documents, or sort the library without entering a search. Longer folder and tag lists are searchable.
- **Searchable PDFs** — PDF options have a **Searchable text** switch (on by default). The text read from each page is laid invisibly over its image, so the PDF can be searched, and its words selected and copied, in any PDF app, while the pages look exactly the same. It works for every language Scanly reads, uses your corrections from the Text screen, and is kept in password-protected PDFs and in folder exports (merged PDF or ZIP). Pages whose text hasn't been read yet are read first, on this phone ("Reading page 2 of 5…"); that step can be cancelled. Turn the switch off for image-only PDFs.
- **Library on tablets and large screens** — in landscape, use the sidebar to browse folders, unfiled scans, and document types; tap a document to open it. Drag the divider to resize the sidebar, or hide it from the toolbar. Select multiple scans to review their order and merge them into a PDF. A folder's menu adds documents to it or exports it. Small tablets held upright (7" to 11") keep the phone's Library and bottom bar, with wider cards so full titles show.
- **One document workspace on every tablet** — the page fills the screen beside a page strip (a filmstrip along the bottom when held upright), with **Pages | Text**, one page counter, and labelled **Edit, Retake, Sign, Share, Delete** buttons under the page. **Export & share** is always a button in the top bar. **Details** (folder, tags, dates, rename, split, delete) docks beside the page on wide screens and opens as a side sheet elsewhere. Find text across the document and step through matches in Text. Library Search starts in the folder or document type you were browsing and previews the selected page match before opening it.
- **Tablet page editor** — **Edit** opens the editor straight away. The page takes most of the screen, and every tool sits in one panel next to it (a dock under the page when held upright): pick a filter or adjust brightness, contrast and more in place (hold Compare to see the page without adjustments), or open Crop, Rotate and Sign, retake or delete the page.
- **Share** on an open page asks what to send: **This page** as an image, or the **Whole document** as a PDF. Single-page documents share straight away.
- **Larger ID card and book PDFs** — ID cards have a new **Large copy** layout: front and back enlarged to fill one sheet, now the default for documents with ID cards. **ID copy** (real card size) and **Separate pages** are still there. Documents with book pages can put two pages on a sheet, **Two side by side** (the default) or **Two stacked**.
- ID card and Book modes look for the card or page inside the camera guide, and Book mode shows a dashed page guide. The glare warning now checks the card itself, so bright paper behind a card no longer holds back auto-capture. Pip and the status line name the side or page to scan next.

### Changed

- The document ⋮ menu groups Compress, Merge, Split into PDFs, Password protect, Add watermark and Save pages as images in one **PDF tools** sheet. Compact rows pair short descriptions with the same 2.5D illustrations as the Tools tab. Each tool works on a copy of the scan.
- On tablet-sized windows with room for the navigation rail, tap Library from a document, folder, Search, or extracted text to return to Library. Small tablets held upright use the bottom bar, like phones.
- Welcome and the introduction use a centred column on tablets held upright and switch to side-by-side panes in landscape. The welcome language list on tablets uses two columns when space allows.
- Onboarding keeps language search stable when the keyboard opens, fits more of each introduction on short windows, and centers the optional camera prompt in landscape. Home and Settings show their main actions earlier in short windows, Library labels can wrap, and tool cards and PDF and QR actions adapt to larger text.
- Icons across scanning, editing, the library and PDF tools better identify their actions. Photo import uses an add-photo icon on the Home screen, widgets and launcher shortcuts, and removing a document from a folder has its own icon.
- Document and folder PDF exports now open a full-page setup with a scan preview and illustrated page controls. Continue to **Save or share** to check the file name and save folder or open Android sharing.
- Scanly does less work during startup, when browsing large libraries, while scanning and when adjusting page filters. Editor previews reuse the decoded and cropped page as controls change.
- Automatic document detection reuses device calibration across launches and recalibrates after an app or system update.
- Filter previews and thumbnails show a shimmer while they render, and the main preview fades in when ready. Moving a slider keeps the current preview on screen until the updated one is ready.
- The filter list stays in place when the selected preset is already visible.
- The side navigation on foldables, tablets and desktop windows no longer shows the Scanly logo; the Scan button now leads the rail.

### Fixed

- Extracted text: leaving an unsaved edit asks before discarding it, and the edit is still there after the app was closed in the background.
- ID card scanning: "Front of card" / "Back of card" sits just above the card frame instead of over the preview, and the frame leaves room for Pip's coaching bubble, so nothing overlaps the card in landscape or on tablets. The corner brackets follow the frame's rounded corners, **Front only** reads as a button, and the landscape camera preview stays clear of the status bar and gesture handle.
- Camera: capture confirmations no longer cover the shutter and **Done**. While auto-capture is on, ID card and book captures are confirmed on the preview only, instead of in a second, repeated message.
- The page editor's and crop screen's tool buttons share the screen width, so **Retake** and **Reset** are no longer cut off on phones. Longer translated labels shrink or wrap to fit.
- The filter name badge on the Filters preview is gone (the title already shows it), and the Adjust badge stays readable over the black letterbox. "Apply filter to all pages" uses sentence case.
- Home, Library, Tools and Settings no longer scroll their content under the clock and status icons. The bottom bar's **Scan** label lines up with the other tabs, and the bar no longer rides up on top of the keyboard.
- A document's tags sit with its folder and date chips instead of a section gap below them.
- PDF export: switching on password protection no longer turns the empty password field red before anything is typed.
- PDF tools: the **Phone storage** card lines up with the search field, and **Add PDF to library** no longer says "No scans yet" when you have scans.
- An empty folder shows one **Add documents** button instead of two.
- About: when no update is available it says Scanly is up to date, instead of naming an older release as "latest".
- Page review: while the controls show, the page fits between the top bar and the action dock, so "Page 1 of 2" and the back button no longer sit on the page (foldables and tablets). Tap the page to hide them and see it full screen.
- Crop: corner handles stay whole when the page fills the preview; they were cut in half at the edges.
- Tools in phone landscape: the Scan a document card stacks its art over the title, so it no longer reads "Scan a docu…".
- Storage: the legend rows (Library files, Database & search index, Temporary exports) are evenly spaced.
- Sign: the page switcher matches the one on the Extracted text screen and reads "Page 1 of 2" to screen readers.
- Help & FAQ section headings match the Settings headings.
- Retaking an ID card page asks for that page's side, even when another card is waiting for its back.
- An ID card lying on a sheet of paper is cropped to the card instead of the whole sheet, and card corners are placed more precisely.
- Book mode no longer includes the strip of the facing page next to the page you are scanning.

### Technical

- Version `1.0.23` (version code `23`). Room schema **13** (`MIGRATION_12_13`): `documents.preferredScanMode`, `scan_pages.scanMode`, `scan_pages.idCardPairId`, `scan_pages.idCardSide`. Existing documents and pages become `document`.
- Room schema **14** (`MIGRATION_13_14`): `tags` (unique case-insensitive `nameKey`), `document_tags` (cascades with documents and tags), `naming_templates`. New routes `settings/tags` and `settings/naming`.
- Image shares (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`, `image/*`) are parsed by `IncomingImages`, copied to `cache/incoming_images/{batch}/` by `StageSharedImagesUseCase` (so the import doesn't depend on the sender's grant), and imported through `ImportImagesUseCase` from `LaunchActionViewModel`. Only `content://` URIs from other apps are read; `file://` and Scanly's own providers are refused. Batches are deleted after import or dismissal, on **Clear all data**, and as leftovers on the next launch; they count toward Storage usage.
- Live detection rules are now per mode (`CaptureModeStrategy`): quad limits (`LiveQuadRules`), gate policy (`LiveGatePolicy`), gutter analysis (`BookAnalysis`), stability timings and glare checks. Document mode keeps the previous values exactly.
- Searchable PDFs: `PdfExportOptions.searchableText`. The export repository draws pages with `PdfDocument` as before, then PdfBox-Android adds a render-mode-3 (invisible) text layer per page (`PdfTextLayerWriter`) before any encryption. Text is written as UTF-16 code units in an embedded glyphless Type 0 font (`GlyphlessFont`: Identity-H, every code drawn with one empty glyph, identity ToUnicode), so no script needs real glyphs; each line is sized and stretched to its recognized box, right-to-left runs are written in visual order, and corrected text is aligned to the recognized lines with a word diff (`SearchableTextPlanner`). Only text read from the page's current image is used. `ReadTextForSearchablePdfUseCase` reads stale pages first (`PageTextRepository.recognizeGroup` and `PageTextDao.getPendingPagesForGroup` for folders). If the layer can't be written, the PDF is saved without it.

## [1.0.22] - 2026-11-20

### Changed

- Settings › Language now saves and switches the app language when you tap **Apply**. Leaving the screen discards the pending choice.

### Fixed

- Choosing a language on the welcome screen updates the screen and introduction immediately on Google Play installs, even offline.
- System bars follow the app theme, and full-screen image and PDF previews keep their controls clear of landscape cutouts. Android 15 and later use the platform's edge-to-edge layout.

### Technical

- Version `1.0.22` (version code `22`). Room schema stays at **12**.

## [1.0.21] - 2026-11-19

### Added

- **Welcome screen with language choice** — a fresh install now opens on a welcome screen: the Scanly logo, a one-line summary (Capture · Find · Finish, processed on your device) and the app language. **Phone language** is selected by default; picking any of the 25 languages switches the whole app at once, so the introduction that follows is already in that language. A search box finds a language by its own name, its name in the current language, or its English name. Phones show one column; landscape phones, foldables and tablets put the summary beside the language list. Back from the first introduction page returns here.
- **Preview a PDF inside a tool** — a **Preview** button (eye icon), placed with the chosen file (in its file card, or under the first-page picture in Compress), opens the file full screen, read-only, without leaving the tool: page by page with "Page 3 of 12" labels and a floating page counter. Closing it returns to exactly where you were; choices, typed ranges and selections are untouched. Available in **Split** (see the pages before choosing where to cut), **Compress** (also by tapping the first page), **Add password**, **PDF to JPG** and **Add to library**. In **Merge**, tap any file in the order list to preview it (an eye badge marks it). Password-protected files show a clear "unlock it first" message instead of an error.
- **Split into documents** — in a document's ⋮ menu, tap the gaps between pages to cut, then create one new document per part in the same folder (or the Library when the original has no folder), named "<title> (1)", "(2)"…. Page images, page text (still searchable) and signature layers are copied with each page. **Keep the original** is on by default; turned off, the original goes to Recently deleted, so it can be restored for 7 days.
- **PDF tools from a document** — a document's ⋮ menu now also offers Compress, Merge with other PDFs, Split into PDFs, Password protect, Add watermark and Save pages as images, each opening with that document already chosen (Back returns to the document).
- **Split PDF** — a new tool in **Tools › PDF** and in the PDF reader's ⋮ menu (**Split into parts**) cuts one PDF into smaller PDFs, three ways: **Custom** (type ranges like `1-3, 6-8` or edit range cards; pages left out of every range are struck through so nothing is dropped by accident; optionally merge all ranges into one PDF), **Every N pages** (one −/+ control with a preview of every part; the shorter last part is flagged) and **Extract** (tap, drag or type pages; save them as one PDF or one PDF per page, and optionally the remaining pages as one more). Each part is named after its pages and can be renamed, opened, saved (as separate PDFs or one ZIP) or shared. Password-protected PDFs unlock once; the parts are written without a password. The original file is never changed.
- **Feedback email return** asks whether you sent the email only after a successful email-flow launch and return. **Yes, sent** clears and closes the form; **Not yet** or dismissing the question keeps the draft. Scanly does not automatically mark feedback as sent or detect email delivery.
- **Send feedback** in Settings (also About → Contact support): choose Suggestion, Issue or Other, add a subject and message, and optionally attach up to **5 images**. Images are prepared on the phone at **1 MB each / 5 MB total**, using lossless PNG when it fits and resized JPEG copies otherwise. Originals are preserved. Previews, removal, prepared sizes, progress and error recovery sit in a cleaner form with a fixed **Continue to email** action. The email draft goes to `info@c1ph3rj.in` and includes the app and Android version. Text and prepared attachments survive rotation; **Copy text** is available for webmail. No location metadata is copied into prepared images.

### Changed

- **First-run introduction** — three pages, Capture, Find and Finish, use teal, mint and peach document artwork with fuller explanations. An artwork-scaled scan beam with a clipped light trail, a centred search-word reveal and eased entrances play once per page; disabled animations show the settled pictures. Longer descriptions scroll while navigation stays fixed, and layouts adapt to large text, landscape, tablets and dark/AMOLED themes. **Scan my first page** opens scanning after camera access is granted; **Not now** or denial continues to Home. Incoming PDF and shortcut destinations keep priority. Retired illustrations and unused onboarding translations have been removed.
- **Smoother screen changes** — opening a document, folder, tool or settings page no longer blinks to an empty background first: the new screen glides in from the side across the full width while the one you were on drifts away underneath it, and Back plays the same movement in reverse, so a back swipe drags the screen off under your finger. The movement is spring-driven — it settles without a hard stop and picks up from where it is if you go Back mid-way. The camera rises from the bottom and drops back down when closed. The bottom bar now moves with its tab instead of popping out and resizing the page, switching tabs is a short cross-fade instead of a hard cut, and Search opens with the same motion as every other screen.
- **Screens arrive ready** — document and folder covers appear at once when you return to a list instead of flashing a coloured placeholder first, a document opens complete rather than showing a brief spinner, and the Tools and Settings tabs open without a hitch (tool pictures load in the background; the model speed test and storage total in Settings start a moment after the screen is shown).
- **Tools artwork** — tactile 2.5D illustrations sit in rounded outlined icon areas with transparent interiors and more space around each icon. Merge shows two documents joining; Split shows one document becoming two. Transparent artwork keeps the same materials in light, dark and pure black themes.
- **Tools hub order** — PDF tools now sit in pairs that read as one idea per row: Add to library · Read PDF, Images to PDF · PDF to JPG, Merge · Split, Compress · Password, Sign · Watermark.
- **Tool illustrations** — every page drawn in the tool pictures now has true A4 proportions (no more stretched or squat pages), and **Add to library** shows a PDF going into a folder with a "+" badge.
- **Tools hub illustrations** — every tool tile now shows a small picture of what it does, in its own colour, instead of a plain grey icon: photos becoming a PDF, two pages joining for Merge, a page cut in two for Split, a page squeezed from both sides for Compress, a padlocked page for Password, a stamped page for Watermark, and so on. On phones and tablets the tiles are cards with the picture above the title, and the Scan card shows a page inside detection corners. Short (landscape phone) windows keep compact row tiles with a smaller picture. Pictures follow the light, dark and pure black themes.

### Fixed

- **Hindi onboarding label** — the Capture chapter read "कब्जा" ("seize"); it now reads "स्कैन करें" ("scan").
- **Translations** — every string in the 24 translated languages was reviewed for meaning; 861 corrections fix wrong word senses (for example "Crop" read as a harvest, "Torch" as a flame, "Resolution" as a formal decision, "Best match" as a sports match), text left in English, garbled "Saving…" and "Step 1 of 3" labels, and missing line breaks in the onboarding headlines. Russian, Ukrainian and Polish plural forms were kept as they were, and PDF watermark presets stay in Latin letters for scripts the PDF fonts cannot draw.
- **Auto-capture no longer takes the same page twice** — after a page is captured, Scanly waits until the page has actually moved or been taken away before capturing again. Previously, holding the phone still could save a duplicate a few seconds later.
- **Steadier outline and countdown** — one missed frame no longer makes the outline blink or restarts the "hold steady" countdown, and a brief dip in the physical-document check no longer drops the outline.
- **ID cards and other wide documents in the live camera** — the outline now appears for landscape cards held in a portrait phone; the shape check was measuring them as wider than they are.
- **"Image looks blurry" on clean pages** — blank or lightly printed pages are no longer reported as blurry (which blocked auto-capture); the check now looks at how sharp the edges are instead of how much is printed on the page.
- **Auto-capture with the Accurate model** — a detected page now counts down and captures instead of staying on "Point your camera at a document".
- **Tighter outline** — when the detected outline overshoots onto the desk, it is pulled back to the paper edge. Open books: the gutter between two pages is found wherever it falls, and a table line or picture border is no longer mistaken for one.
- **Cut-off pages** — a page that is partly outside the visible camera view no longer triggers auto-capture.
- **Imports** — a photo whose page reaches the image border is cropped normally, and a tiny or sliver-shaped detection is no longer used to crop an imported image.
- **Feedback image picker** now opens Android’s photo picker with only the remaining attachment slots available, switching to single-image selection when one slot remains. Scanly also enforces the five-image cap if a device’s fallback picker cannot limit selection.
- **Rate Scanly** now opens Google Play with a reviews-section hint and falls back to the browser, rather than using the quota-limited in-app review dialog from an explicit button. A failed hand-off shows an error and does not mark the app as rated. Opening the store no longer shows a message implying a review was submitted. Google Play controls the final screen and whether the account can write a review.

### Technical

- Version `1.0.21` (version code `21`). Room schema stays **12**; no migration.
- New routes `tools/pdf/split?source=` (`ToolsPdfSplitDestination`, `PdfSplitScreen` / `PdfSplitViewModel`, plans in `PdfSplitPlan`) and `document/{documentId}/split` (`DocumentSplitDestination`, `DocumentSplitScreen` / `DocumentSplitViewModel`). `PdfToolkitRepository` gains PDF splitting; `DocumentSplitRepository` / `SplitDocumentUseCase` copy page files, `page_texts` and `page_markups` into new documents and never edit the original.
- Tool tile pictures are drawn in Compose (`ToolIllustrations.kt`). Pure-JVM tests in `PdfSplitPlanTest` and `DocumentSplitPartsTest`.
- `OnboardingFlow` shows `WelcomeScreen` / `WelcomeRoute` first (`welcomeDone` is saved across recreation; Back from the first introduction page returns to it). The language list uses `AppLanguage` / `AppLocales`; a two-pane layout is used at 600 dp and wider or in short landscape windows. Tests: `WelcomeScreenTest` (device) and `WelcomeLanguageMatchTest` (JVM).
- New strings `welcome_greeting`, `welcome_tagline` and `welcome_no_language_match` in all 25 languages; onboarding artwork is now `onboarding_art_*.webp` (the `atelier_*.webp` files are gone).

## [1.0.20] - 2026-11-09

### Added

- **Scanly in 25 languages** — English, Spanish, Portuguese (Brazil), French, German, Indonesian, Italian, Turkish, Vietnamese, Polish, Dutch, Hindi, Tamil, Bengali, Telugu, Marathi, Kannada, Malayalam, Gujarati, Russian, Ukrainian, Japanese, Korean, Chinese (Simplified) and Thai. Scanly follows your phone's language, or pick one in **Settings › Preferences › Language** (each language is listed in its own name). On Android 13 and later the choice is also available in system Settings › Apps › Scanly › Language. Dates, months and sizes follow the chosen language. Stamped PDF dates and watermark presets stay in English for scripts the embedded PDF font can't draw.
- **Recently deleted** — deleted pages, documents and folders go to Recently deleted instead of being erased. An **Undo** snackbar appears right after every delete (also after deleting from inside a document or the page editor). Open it from **Settings › Recently deleted** (also under Settings › Storage) to restore items, delete them forever, or empty it. **Pages are kept for 2 days; documents and folders for 7 days**, then removed for good.
- **Deleting a folder** asks what to do with its documents: **Delete folder only** (the documents stay in your Library; restoring the folder puts them back in it, unless you have moved them since) or **Delete folder and documents** (both go to Recently deleted; restoring the folder brings them all back), or Cancel. Empty folders just ask to confirm. A document restored on its own while its folder is still deleted comes back outside the folder.
- **Deleting a page** moves it to Recently deleted; restoring puts it back at the position it was deleted from. Its text, signatures and edits come back with it.
- **Recently deleted rows** show a clear "N days left" pill (red on the last day) with Restore and Delete forever icon buttons. Tap or long-press a folder, document or page for a quick menu (Restore, Select, Delete forever); **Select** turns on multi-select, with Select all and a bottom bar to restore or permanently delete everything selected at once.
- **Add PDF to library** (Tools → PDF, and the PDF reader's ⋮ menu → Add to Scanly library) — turn a PDF from your phone into a Scanly document: pick pages, name it, and choose **Keep as is** (pages exactly like the PDF) or **Enhance** (Auto filter for scanned PDFs). Pages are added straight, without edge detection, and can then be cropped, filtered, signed, searched and exported like any scan. Password-protected PDFs are unlocked with their password. Your original file is never changed.
- **Image to text** (Tools → Utilities) — pick photos (up to 50) or one of your scans and read its text in the Extracted text screen: Text and On page views, copy, share and edit. Photos are saved as a new document, so their text is searchable later. Text is read on this phone.
- **My signatures** (Tools → Utilities) — opens Your signatures directly. Tap a saved signature or initials to preview it in navy, black, blue or red ink, **Share** it or **Save to phone** (Pictures/Scanly) as a transparent PNG, choose **Use first when signing** so the sign editor offers it first (marked "Used first"), jump to **Sign a PDF**, or delete it.
- **Search filters** — a **Filters** chip next to Everywhere / Names / Text opens a sheet to narrow search by **type**, **date modified** (today, last 7 or 30 days, this year, or a custom range), **folder** (or not in a folder), and to **sort** by best match, newest, oldest or name. Results update behind the sheet as you tap, and each active filter shows as a chip you can tap to remove. With no query typed, filters list every matching document.
- **Word suggestions while typing** — chips under the search box finish the word you're typing with words from your pages (and document and folder names), showing how many documents contain each. Tap one to fill it in.
- **Leave words out, or match either** — `lease -draft` hides pages and documents that mention draft (`-"old copy"` works for phrases), and `rent OR lease` finds either word. Lowercase "or" is still searched as a word.
- **Type in English to find Indic text** — typing an English spelling such as "chennai", "mumbai" or "bengaluru" finds the word written in Tamil, Hindi, Kannada, Telugu, Malayalam or Bengali on your pages, marked "Matched “சென்னை”". Spellings are matched loosely, so common variants work.
- **Indra OCR (experimental)** — a second on-device text engine, chosen in Settings → Text recognition (multi-script, slower than ML Kit). A page it can't read is read with ML Kit instead, and the Text screen shows a **Read with …** note for Indra reads and fallbacks. If Indra stops unexpectedly twice, it is paused with a warning until you select it again. **Re-read existing pages** under the engine selector re-reads pages the other engine read, in the background, and keeps your edits.

### Changed

- **A new first-run introduction** — three illustrated pages introduce scanning, on-device text search, and PDF sharing with Pip. Swipe, Continue, or Skip to move through them. Camera access is offered in an optional bottom sheet after Get started; Not now continues without it. Layouts adapt to small phones, tablets, landscape, split screen, large text, and dark/AMOLED themes.

- **Text recognition has its own page** (Settings › Intelligence › Text recognition), moved out of Document detection. It explains what page text is used for, keeps **ML Kit as the default**, lists the languages each engine reads (ML Kit: Latin script; Indra OCR: Latin, Cyrillic, Greek, Indian scripts, Chinese, Japanese, Korean, Arabic, Persian, Urdu, Hebrew, Thai and more), and credits **Datalab**, the creators of Indra OCR.

- **Tablets, foldables and landscape** — the navigation rail (now with labels) appears whenever the window is at least 600 dp wide, so phones in landscape, unfolded foldables and split screen get it instead of a bottom bar; on short windows it drops the logo and scrolls. **Home** splits into a launcher pane (greeting, search, actions) and a recents pane on wide windows, shows up to 8 recents on tablets, and uses wide action cards in tablet portrait. **Library** and folders size their cover grids to the space available (up to 6 columns), the folder shelf shows as many folders as fit, and list view goes two-column. **Settings** lays its groups out in two columns. **Tools** puts a large Scan card and the utilities beside the PDF toolkit grid on wide windows, and uses taller three-column cards in tablet portrait. Inside the tools, landscape windows show two panes like Watermark: **Compress** puts the first page beside the quality choices, **PDF to JPG** and **Add to library** put the pages beside their settings, and every result screen (Compress, Merge, Password, Watermark, Sign) shows the finished page beside its name and details. The **document** view shows pages beside the preview in any wide landscape window, with Edit, Retake, Text, Sign, Share and Delete in a toolbar above the page instead of over it. The **Sign** editor docks its tools beside the page in landscape so the page keeps full height. Tool, settings, search and text screens use one centred reading column on tablets, with their action bars kept to the same width.
- **Every screen fitted to large and short windows** — **onboarding** centres Pip and the copy on tall tablets, fits the whole intro beside Pip on a phone held sideways, and shows the camera step side by side in landscape. Bottom sheets open fully in landscape and on tablets instead of half-way with their actions cut off, and dialogs scroll when they don't fit. **Page preview** moves its actions to a side dock in phone landscape so they don't cover the page. **QR create** shows the code beside the form in landscape; **QR result** puts its three actions on one row on short windows. **Signature drawing**, tool results and Recently deleted's selection bar keep a centred column on tablets. Editor and crop tool rows are centred on tablets. On short windows the Library, Tools and Settings headers, tool titles, file pickers (the title and search scroll away) and tool action bars are compact, so content shows above the fold.
- **Import shows your gallery apps** — Import (Home, Tools, Add page, Image to text, shortcuts) now opens Android's image picker instead of the plain Files browser. You get your photos and albums straight away (Google Photos included where the phone supports it), and **Browse…** lists Gallery, Photos and My Files alongside Downloads and Drive. Still up to 50 images, no storage permission.
- **QR & barcode** — the Utilities QR tile and scanner now say "QR & barcode", since the scanner already reads EAN-13 product barcodes, Code 128, PDF417, Data Matrix and Aztec codes as well as QR codes.

- **Search finds close words when nothing matches exactly** — page-text search now tries the words you typed first (pages with the whole word rank above pages with words that only start with it). When a word appears nowhere in your pages, Search looks for similar words that do ("reciept" finds "receipt") and lists those documents last under **Close matches**, naming the words it used. Opening a close match highlights the similar word on the page.

- **Better search ranking** — pages are ranked by how relevant they are: a rare word counts more than a common one, a long page doesn't win just by being long, and pages with your words close together rank higher. Very common words no longer push the best pages out of the results.
- **Search sees past OCR misreads** — a page where OCR read "invoice" as "lnvoice", "model" as "rnodel", or a Hindi vowel sign slightly wrong now still turns up when you search the word, below exact matches and marked "Scanned as “lnvoice”". Close-word suggestions also account for these look-alikes.
- **Numbers, dates and split words match how you type them** — "1250" finds "1,250.00", "9840012345" finds "98 400 12345", "02/11/2026" finds "2 Nov 2026" (and other date formats), and "agreement" finds "agree-" broken across two lines. Existing pages are updated in the background; nothing is read again.

- **Privacy: no Google Drive backup** — Scanly now opts out of Android's automatic cloud backup, so scans, the library database and settings are never copied to Google Drive. Android 12+ phone-to-phone transfer still moves your library to a new phone.

### Technical

- Version `1.0.20` (version code `20`). Release builds explicitly disable debugging, including the `playStoreRelease` variant used for Google Play uploads.
- Room schema **8** adds `documents.deletedAtMillis` (`MIGRATION_7_8`); schema **9** adds `document_groups.deletedAtMillis`, `documents.deletedWithGroup`, and `scan_pages.deletedAtMillis` / `deletedFromIndex` (`MIGRATION_8_9`); schema **10** adds `documents.releasedFromGroupId` for "Delete folder only" (`MIGRATION_9_10`). Trashed items are filtered out of every library, folder, page, export, text and search query. A trashed page keeps its row at a negative `pageIndex` so live pages stay numbered 0..n-1. Expired items are purged on app start and when Recently deleted opens (`PurgeExpiredTrashUseCase`, retention in `TrashKind`).
- Room schema **12** adds `page_texts.derivedText` and `derivedVersion` (`MIGRATION_11_12`) and rebuilds `page_texts_fts` with `derivedText` as a second column (FTS4 can't add one). The rebuilt index declares the Indic vowel signs and viramas (U+0900–U+0DFF combining marks) as `tokenchars`: Android 13's SQLite 3.32 otherwise splits words at them (தமிழ்நாடு → தம ழ ந ட), unlike newer SQLite. `SearchTextDeriver` fills it with joined words, digit-only numbers, `d`yyyymmdd dates and `tr`-prefixed loose English-spelling keys (`LooseRomanization` over the platform ICU `Any-Latin` transliterator); `TextIndexWorker` re-derives rows below `SearchTextDeriver.VERSION` before reading pages, also NFC-normalizing older `searchText`. Snippets come from column 0 only; pages matched only through derived forms get a snippet built in Kotlin (`DerivedSnippet`). Vocabulary lookups read `page_texts_terms` with `col = 0`.
- Page-text search ranks in two steps: candidates with `matchinfo('pcnalx')` (BM25 in `Bm25`, derived column at half weight), then snippets and `offsets()` (proximity in `Proximity`) for the best 400. New match tiers `TRANSLITERATED` and `OCR_VARIANT` sit between prefix and close matches; OCR look-alike costs live in `OcrConfusions` / `OcrEditDistance`. Multi-alternative and excluded parts run as one sub-select per group (no enhanced FTS syntax needed). `com.ibm.icu:icu4j` is a test-only dependency for `RomanizationQualityTest` (94% recall on 88 place and name spellings when English-spelling search was turned on).
- Room schema **11** adds `page_texts.engine`, `requestedEngine` and `fallbackReason` (`MIGRATION_10_11`), recording which OCR engine read each page and why ML Kit stepped in; existing non-blank rows are marked as ML Kit reads. Indra's crash guard keeps its state in SharedPreferences (`indra_crash_guard`), not Room.
- `data_extraction_rules.xml` excludes every domain from `cloud-backup` and includes them for `device-transfer`; `backup_rules.xml` (Android 10–11) excludes everything.
- `PageRepository.finalizeCapture` takes an optional `FlatPageSetup` (full-frame crop, chosen filter, no detection); `PdfToolkitRepository.renderPageToJpeg` renders PDF pages for import. New route `tools/pdf/import?source=` and `library/trash`.
- Still-image corner detection (`DefaultPageImageProcessor.detectStillImageQuad`, used by capture finalize, gallery import and AI Detect) passes the model quad through `FlatPageQuadPolicy` on a 160 px `PixelGrid` (`Bitmap.toPixelGrid`). It returns `DocumentCornerQuad.FullFrame` when the frame ring is plain with at least two paper-white sides and either the area outside the quad holds ink or one side is a flat non-paper band. A textured ring (photos) or a coloured backdrop keeps the detector quad. Pure-JVM tests in `FlatPageQuadPolicyTest`.
- New route `tools/text` (`ImageTextRoute`) imports photos through `ImportImagesUseCase` and hands off to `PageTextDestination`; `PdfFilePickerScreen` takes optional device-row and copy labels. `SignatureRepository` gains `moveSignatureToFront` (bumps `updatedAtMillis`, no schema change), `exportSignatureImage` (tinted PNG in `cache/signature_share/`) and `saveSignatureToGallery`.

### Fixed

- **Language changes without a blank screen** — choosing a language updates the current screen in place, keeping its theme, navigation and scroll position instead of restarting the activity.

- **Translated controls stay readable** — Home actions, tool cards, empty-state buttons and navigation labels grow or wrap for longer languages. Page, document, image and retention counts use localized plural forms, and remaining app-shell and error fallback messages follow the selected language.

- **Searching Tamil, Hindi, Kannada, Telugu and other Indic text found nothing** — typed queries dropped viramas, pullis and anusvaras and split words at vowel signs, so they never matched the page text Indra OCR indexed. Queries are now folded exactly the way the index stores words: only a single accent on a Latin letter is dropped ("Résumé" still finds "resume"), and every other mark stays part of the word. This also fixes Cyrillic й, accented Greek and Vietnamese searches, and Korean in name search. Existing pages don't need to be re-read.
- **Tamil search highlights split characters in Extracted text** — highlighting now keeps vowel signs and pulli with their base letters, so `மி` stays joined. Search-result highlights use the same character boundaries; existing OCR text and search indexing are unchanged.
- **Back looped in PDF to JPG and Add to library** — pressing Back on the pages step opened the file picker, and Back there jumped to the pages step again, so the tool could not be left with Back. Back from the picker now leaves the tool (Change still returns to the pages step).
- **Width limits ignored on tablets** — Compress, PDF to JPG, Add to library, Image to text, Search and Extracted text stretched edge to edge on wide screens because their width cap came after a fill modifier. They now keep their centred column.
- **Imported flat pages were cropped wrongly** — importing an image that is already a full flat page (a PDF render, a screenshot, a clean scan with no background) could crop it to a stamp, cut off a coloured letterhead band, or drop a strip along an edge. Scanly now checks the edge of the image first: when it shows paper rather than a desk or background, and the detected outline cuts through page content, the page is kept whole. Photos of documents on a desk still crop as before, and so do receipts or cards scanned on a plain scanner lid. **AI Detect** on the crop screen follows the same rule.
- **Deleting a page from page review erased it permanently** — the Delete button on the page review screen skipped Recently deleted. It now moves the page there with an Undo snackbar, like deleting from the document or the page editor.
- **Page images could be overwritten** — new pages were named after their position (`page_003.jpg`), so after deleting or reordering pages a new capture could overwrite another page's image. New captures now always get an unused file name.
- **Crash on a damaged settings file** — an unreadable settings file no longer crashes Scanly on launch or capture; it falls back to defaults.
- **Crashes on phones without a browser or mail app** — opening a website, licence or GitHub release link now shows a message instead of crashing.
- **QR & barcode** — a huge UPI amount such as `1e1000000000` no longer crashes the app; scanning a QR code from a very large photo no longer runs out of memory; saved QR images are named by type (`qr-wifi-…`) instead of including the encoded content (which could put a Wi-Fi password in the file name); a code that can't be generated no longer leaves the previous code on screen.
- **Clear all data** now also removes PDFs opened from other apps, QR history and QR images, and shared signature copies.
- **Signing** — a signed page is now saved atomically, so running out of space or closing the app mid-save can't corrupt the page or burn a signature in permanently; a page's signatures are no longer lost after a crop or filter if their saved data can't be read; signatures keep their shape after rotating or cropping a page; reordering pages no longer re-renders every signed page; deleting a saved signature that is placed but not yet saved no longer leaves a document half signed.
- **PDF tools** — password-protected PDFs show "This PDF is password protected" instead of an "Incorrect password" error before you typed anything; Merge says which PDF is locked; very large PDFs use disk instead of running out of memory; Compress no longer produces a file larger than the original; double-tapping Export/Save can no longer start two runs that delete each other's output; temporary and decrypted copies are cleaned up after failures and when you leave a tool mid-open.
- **Reordering pages re-read every page's text** — moving or deleting a page no longer marks the whole document's text as out of date and re-runs text recognition on every page.
- **Retake kept the old page's edited text** — retaking a page now reads its text fresh.
- **Leaving the camera while a page was saving lost the photo** — the capture is now always finished and saved.
- **Apply filter to all pages** — if one page fails, the pages that succeeded are saved instead of being left half applied.
- **Editor cropped pages without a stored crop** — opening the page editor on a page with no detected corners and pressing Done no longer trims 8% off every edge.
- **Unsaved edits** — leaving the page editor or crop screen with unsaved changes now asks "Discard changes?".
- **Drag to reorder** didn't work in the tablet landscape layout, and on phones a reorder right after Undo could drop the page one slot off.
- **Stuck screens after rotating** — Done, Delete and other actions that finish while the screen rotates now still navigate; deleting the only page from the editor no longer lands on a dead "Page not found" screen.
- **Crop handles** can no longer be dragged into a crossed or dented shape that produced a garbled page.
- **Camera** — the live document outline and auto-capture now follow a 180° landscape flip; after a one-time camera grant expires, Scanly asks again instead of sending you to Settings; a save that keeps failing (e.g. storage full) no longer retriggers auto-capture every two seconds.
- **Import** — if some photos fail to save, the rest are still imported, and a failed import no longer leaves an empty "Imported" document behind.
- **Library** — deleting the last folder from the Folders view no longer shows "No documents yet"; fast double-taps no longer open a screen twice or create two documents or folders.
- **Recently deleted** — buttons no longer stay disabled while an earlier snackbar is showing.
- **Exports of non-Latin titles** keep their name (e.g. Tamil or Hindi) instead of becoming `scanly_document`.
- **Release notes** no longer show the word "null" when a release has no description.
- **Open in Scanly** accepts PDFs shared by content URI only (no raw `file://` paths).

## [1.0.18] - 2026-10-20

### Added

- **Sign documents** — a new **Sign** tool (Tools → PDF) places your signature, initials, today's date, text or a checkbox tick on any PDF from your phone or your Scanly library, then saves a signed copy to Downloads/Scanly or shares it. Marks can be dragged, resized from their corners, recoloured (navy, black, blue, red), duplicated or deleted, on any page.
- **Sign a scan in place** — document menu → **Sign document** stamps the marks into the scanned pages, so previews, thumbnails and every export include them. They stay editable: open Sign again to move or remove them, and they survive crop, filter and retake edits.
- **Your signatures** — draw a signature or initials on a smooth, pressure-aware pad, or upload a photo of your signature on paper (Scanly lifts the ink off the background; transparent PNGs work too). Saved signatures stay on this phone and can be managed from the editor.
- **Search inside your scans** — Scanly now reads the text on every page on this device (ML Kit Text Recognition v2, bundled model — nothing is uploaded) and library search finds documents by any word printed on their pages, not just by name. Name matches appear instantly as you type; page matches follow a moment later with highlighted excerpts and a "Page N" for each hit, and documents whose pages contain the words move above name-only matches.
- **Smarter search** — typed words match as prefixes ("lea" finds "lease"), case and accents are ignored, "quoted phrases" match exactly, names tolerate one typo, and when nothing matches Scanly suggests a correction built from words that really occur in your pages. Filter by Everywhere / Names / Text in pages, and by document type.
- **Document types** — invoices, receipts, contracts, statements, letters, certificates, ID documents, forms and résumés are recognised on-device from their text and shown in search results.
- **Extracted text** — a new screen (document menu → Extract text, the page review dock, or tapping a search excerpt) with a clean **Text** view for reading and selecting, an **On page** view that outlines text regions on the scan so you can copy just one part, swipeable pages, Copy page / Share / Edit, and "Copy all pages" / "Share all pages". Corrections you make are kept and used for search.
- **Add page tile** — every document's page grid ends with a dashed "Add page" slot that opens Scan / Import.
- **Search start page** — before you type, search shows your recent searches, one-tap **Browse by type** (e.g. all contracts) and short search tips.
- **Rate Scanly** — a small, dismissible "Enjoying Scanly?" card under the Settings header with five tappable stars (any star opens the same Google Play rating), a permanent Rate Scanly row under More, plus an occasional, easily dismissed nudge on Home shown only after you have just finished something (an export, share or PDF tool) and never more than once every 30 days.
- **PDF to JPG** (Tools → PDF) — pick a PDF, choose pages, JPG or PNG, and sharing (1240 px) or print (2480 px, 300 dpi A4) size. Images save to Pictures/Scanly and can be shared all at once or a few at a time.
- **Meet Pip** — Scanly's pixel mascot from the website now lives in the app as a friendly helper. Pip says one short line on first run, every empty screen (Home, Library, folders, documents, search, QR history, help, page text), the camera permission screen and the export sheet, then gets out of the way. Tap Pip for a hello.
- **Camera coaching** — the camera's guide line now has Pip in it, reacting to detection (searching, edges found, hold steady with a progress bar, captured, too dark, blurry, lens covered). The preview, edge overlay, grid and countdown are unchanged.
- **Daily tip on Home** — one short, closable tip a day about a real feature, under the greeting.
- **Settings › Pip, your helper** — turn Pip off entirely (screens fall back to plain text) or choose tips, camera coaching, export cheers and animation separately. Pip stays still when system animations are off.
- **Camera step in onboarding** — on a fresh install (or after clearing app data) "Get started" leads to a short step that asks for the camera with context. It is skipped when the camera is already allowed, and "Maybe later" always continues.
- **Done in the camera** — once a page is captured, a teal **Done** button opens the document.
- **Open PDFs from other apps** — choose **Open in Scanly** when opening or sharing a PDF from Files, Gmail, Drive, WhatsApp and similar apps. The PDF opens in Scanly's reader; Scanly works on a copy and never changes the original.
- **Reader → any PDF tool** — the reader's ⋮ menu now has Share, All pages, Sign, Compress, Merge with other PDFs, Password protect, Add watermark, Save pages as images and Open another PDF. Tools open with the current file already chosen, and Back returns to the reader.

### Changed

- **Help & FAQ** — rewritten with 46 answers across scanning, editing, search, signing, PDF tools, export, QR, widgets, privacy and troubleshooting, with search and category filters.
- **Folder previews** — Library and Home start with **New folder**, followed by up to three recent folders and a solid **View all** tile with a grid icon and arrow when more than three folders exist. The **See all** header link also opens the full folder list.
- **Pure black sheets** — bottom sheets (Add a document, Add page, Export & share, Move to folder…) now sit on a visibly raised dark grey in the pure-black theme instead of blending into the black screen.
- **Save location** — one clear row showing where exports go, with Change inline and Use default folder when a custom folder is set.
- **Storage** (formerly Storage & backup) — redesigned around what uses space, with one-tap clearing of temporary exports, the save location, tidy-up actions and a single Clear all data action.
- Text is indexed in the background as you scan, import, retake or edit pages; the search screen shows when some pages are still being read.
- **Home loading** — on launch, Home shows shimmering placeholders for recent folders and documents until they load, instead of briefly flashing "No documents yet".
- **Add documents to folder** — each document in the picker now shows its cover page, page count and when it was last edited (e.g. "7 pages · Today, 3:35 pm"), with the selection check on the right, so similarly named scans are easy to tell apart.
- **Camera layout** — rounded preview (same 3:4 ratio), Pip's coaching at the bottom of the preview with the countdown in its line, captures on the left, a labelled AUTO pill and quieter flash/grid buttons. The whole shutter ring is now tappable.
- **Recent searches** — redesigned pills: centred text, a 44dp height, and separate tap targets for searching again and removing.
- **Touch feedback** — settings switches, the "Apply filter to all pages" card and Pip's master switch now highlight their full shape when pressed.
- **Camera permission screen** — redesigned around an empty viewfinder with Pip; the blocked state spells out the trip to Settings.
- **Empty states** — the generated illustrations are replaced by Pip (and removed from the app).
- **New document covers** — documents without a scanned page yet get a redesigned generated cover: a dark brand-teal field, a stack of tilted sheets crossed by a scan beam, and the title set large at the bottom. Each document keeps its own colour (teal, midnight, ember or lime), picked from its title. Existing empty documents pick up the new cover when you rename them.

### Removed

- **Library backup & restore** (`.scanly` files), together with its foreground service and notification permission. Leftover backup workspace files are cleaned up automatically on upgrade.

### Technical

- Room schema **7** includes the page-text table and FTS4 index (`MIGRATION_5_6`) and adds saved signatures and per-page markups (`MIGRATION_6_7`). Existing pages are indexed in the background after upgrade.
- Pip preferences are stored in DataStore (`pip_enabled`, `pip_home_tips`, `pip_camera_coaching`, `pip_celebrations`, `pip_motion`, `pip_tip_dismissed_epoch_day`).
- PDF tool routes accept an optional `source` argument so a tool can start with a file already chosen; PDFs opened from other apps are copied to `cache/incoming_pdf/` (newest few kept).

### Fixed

- Privacy Policy and Terms pages: headings and buttons were nearly invisible in dark mode inside the app.
- **Back navigation** — PDF reader and compression pickers now return to their tool instead of reopening a previously selected file; explicit Change/Choose another actions in the reader, compression, and watermark tools return to the current step. Android Back now closes editor filter modes and stays in place during active capture, crop/filter saves, and PDF-tool processing.
- The Settings rating card now waits for its saved state before appearing, so it no longer flashes and disappears on open.

## [1.0.17] - 2026-10-14

### Added

- **Home search** — a search bar under the Home greeting opens library search; Home, Library and the search screen share one field style.
- **QR history** — scanned and created codes are kept on this phone with search, Scanned/Created filters and Clear history.
- **Typed QR results** — scans are shown by type (link with its full domain, UPI payee, Wi-Fi network, contact, email, phone, text) with one-tap actions; raw content is always available.
- **QR create types** — Link, Text, Wi-Fi, UPI and Contact codes, an optional caption printed under the code, and dark ink colours.
- **Watermark colours, presets and date** — Grey, Red, Blue or Teal ink; CONFIDENTIAL, DRAFT, COPY and "For KYC use only" presets; optional date stamp.
- **Restrict editing** — Password can lock a PDF so others can open and print it but not edit it or copy its text.

- **Library search screen** — search document and folder names across the entire library from a dedicated screen without category filters.

- **Professional filter engine** — page filters divide out uneven paper lighting using a paper-aware background model, so photos, logos, and colour ink are not flattened and the paper comes out even. Each look uses one tone curve; colour looks add vibrance and paper neutralization, and B&W uses an anti-aliased threshold with speck removal.
- **Eight filter presets** — Original, Auto, Magic Color, Natural, Grayscale, B&W, Whiteboard, and Faded Text. Auto picks Magic Color, Natural, Faded Text, or Grayscale for each page.
- **Intensity slider** — Adjust starts with an **Intensity** control (0–150 %, default 100 %). At 0 only the lighting is corrected; higher values give a stronger look. The setting is saved per page and included in `.scanly` backups.

### Changed

- **QR capture** — teal corners track the detected code before automatic capture; the analyzed camera frame freezes behind the result, and Scan again starts a fresh detection. Result details preserve the captured preview, and late history writes no longer restore dismissed results.
- **QR mode buttons** — the Scan | Create switch is replaced by one rounded button in the top bar: **Create** on the scanner and **Scan** on the creator. On the scanner, **From photo** moves to the bottom bar beside **History**, and all QR actions share the same pill shape.
- **QR result icons** — the found-code card's Open (icon matches the action), Copy, Share and Scan again buttons show icons.
- **Tools redesign** — Tools is grouped into Scan, PDF and Utilities; Images to PDF is in the PDF section, while the QR tile opens straight into scanning with Create as a tab. PDF tools use a consistent choose-file → options → done flow with a live result preview and a single-line, end-aligned file name editor that keeps the ending of long names visible, with a small gap before the fixed extension.
- **Light theme folders** — folder art uses a deeper teal on the light page so folders read as solid objects.
- **Light theme contrast** — cards and panels are white on a cool grey page with clearer borders and wells, so sections no longer blend into the background.

- **Library layout** — the Library opens on a search field, a scrollable **Folders** shelf (each tile is drawn as a folder with a tab, the latest page tucked inside, a second sheet when it holds several documents, and a name that wraps to two lines; plus a **New folder** tile; **See all** — on the Library or on Home's Recent folders — expands the shelf into a folder grid in place and hides documents; a back arrow beside **Folders** (or system back) returns to the full Library), and **Documents** grouped into Today, Yesterday, Previous 7 days, and month sections when sorted by date. Cards under a section show the time or day instead of repeating the section date. Grid covers fill the tile and crop from the top of the page; titles wrap to two lines so auto-generated names stay readable. Folder category chips and the header search/new-folder icons are removed; All includes documents inside folders.
- **Compact navigation bar** — a slimmer bar with outlined Home, Library, Tools, and Settings icons and a raised scanner button in the middle (also at the top of the tablet rail). The button asks **Scan with camera** or **Import from gallery** and opens that flow. The Library's floating **+** menu is removed; **New folder** stays on the Folders shelf, which now shows even when no folders exist.
- **Tools layout** — Tools uses a full-width Scan action and matching multi-column PDF and Utilities grids, with Images to PDF under PDF and short descriptions.
- **Search results** — folders and documents are listed under separate **Folders** and **Documents** headings; folder results show the folder illustration and a "Folder" label.
- **Folder screen** — documents inside a folder use the same rounded list rows and relative dates as the Library (preview cards on tablets).
- **Home recents** — Recent folders and Recent documents use the same folder tiles, segmented document rows, relative dates, and "See all" headers as the Library. Home shows only the four most recently updated documents; "See all" opens the full Library.
- **Library polish** — compact sort button and grid/list selector with 48 dp touch targets; list rows are rounded segments per section (larger outer corners, a small gap instead of dividers) with top-cropped page thumbnails; grid cards have an inset press highlight so the cover and text never touch its edge, and press ripples stay inside each control's visible shape. Search always spans both documents and folders and uses the same rounded field.

- **Capture and processing resolution** — camera captures use the highest-quality still at the sensor's maximum resolution, and processed pages are capped at 2800 px on the longest edge (up from 2400 px).
- **Legacy filters** — Enhanced Color, Shadow Reduction, Clean, Soft Black & White, and Receipt are remapped to Natural, Magic Color, Grayscale, and Faded Text for existing pages and documents.
- **Database** — schema 5 (`MIGRATION_4_5`) adds the page intensity column and remaps legacy presets. Upgrades run automatically.

### Fixed

- **PDF reader layout** — keep the first and last page clear of the title and bottom controls in both paged and continuous views.
- **Navigation bar** — removed the opaque strip above the bottom bar that cut across the scan button (most visible in dark mode); content now scrolls under the raised button.
- **Watermarks** — stamps now read upright and centred on rotated pages, single stamps always fit the page, tiles follow the stamp angle in even rows, symbols such as ₹ no longer make saving fail, and the live preview stays fast on long PDFs.

- **Adjust brightness and contrast** — contrast now pivots on mid-gray instead of black, and the adjustments only change RGB, so the alpha channel is no longer scaled (which could leave pages semi-transparent).

## [1.0.16] - 2026-09-16

### Added

- **Default names** — new document and folder dialogs open with a duplicate-safe suggested name already filled in and selected, so you can keep it and continue immediately.
- **Clear name** — a trailing clear control empties the field so you can type a custom title; **Suggest name** still cycles other date formats from there.

### Changed

- **Library and Home cards** — documents and folders use a page-shaped cover, title, and compact metadata (pages and date, or document/page counts). Rename, move, delete, and remove-from-folder live in one overflow or long-press menu instead of icon rows on every card.
- **Document pages** — page tiles look like paper: portrait previews with a visible page number. Tap still opens review; long-press and drag still reorder when there is more than one page. Edit, retake, share, and delete stay on the review chrome.
- **PDF reader** — reading chrome shows the full title, page n of m, page-by-page and continuous layouts, pinch-zoom in both, and tap to hide or show the bars.
- **Tools workspace** — QR, merge, compress, password, and watermark use a quieter document-studio layout: paper file identity, sentence-case options, numbered merge order, and a Protect/Remove control.
- **Document filters** — rebuilt as a professional reflectance engine so Color, Shadow Reduce, and Magic stay recognizably the captured page instead of looking over-processed or washed out.
- **Filter strength** — cleanup follows the page: already-good photos stay gentle; dim, faded, blurry, or shadowed pages get more lift; glare no longer pushes the look harder.
- **Filter previews** — picker chips, the live editor preview, and the saved JPEG share one analysis profile so the selected look matches the export.
- **Dependencies** — Gradle, Kotlin, Compose, AndroidX, Hilt, CameraX, Room, LiteRT, and OpenCV updated to current stable releases. AGP stays on 9.2.1.

### Fixed

- **Camera permission** — opening Scan or QR asks for camera access first. Settings is offered only after the permission is permanently blocked, with an in-app explanation. Returning from Settings refreshes QR permission, and Generate stays reachable in landscape while camera is blocked.
- **16 KB page size** — OpenCV 5.0.0.1 replaces the 4 KB-aligned `libc++_shared.so` from 5.0.0 so arm64 native libraries meet Google Play’s Android 15+ 16 KB page-size requirement.
- **Scan filters** — grayscale, receipt, and other document looks no longer pull original color back in after cleanup. Faded or blurry even-lit pages still receive cleanup instead of being treated as already good.
- **QR links** — Open link accepts the same trimmed, case-insensitive HTTP(S) values as the result card.

## [1.0.14] - 2026-07-24

### Added

- **Illustrated empty states** — Home, Library, empty folders, empty documents, PDF tools, and the detector benchmark now use a shared emerald-and-silver illustration system with clear next actions.
- **Multi-select add to folder** — from a folder, choose one or many existing documents at once (or still create a new document).

### Changed

- **Home visual hierarchy** — the greeting uses a compact two-line layout with an emerald keyword and intentional right-side breathing room, while Scan / Import / Folder retain clean outlined icon-and-label treatments.
- **Tools icon language** — capture, QR, and PDF utility cards use consistent outlined glyphs, while the dark-theme brand accent is brighter and clearer.
- **Folder detail wording** — folder menus, dialogs, and the add-document sheet use “folder” instead of “group”.

## [1.0.13] - 2026-07-18

Release-build stability update following **1.0.11**.

### Fixed

- **QR Scan and Create crash** — fixed a minified-release crash when opening either QR flow after camera permission or direct navigation.
- **QR startup lifecycle** — guarded ML Kit and CameraX initialization, scanner disposal, and release shrinking so QR startup failures do not terminate the app.
- **QR mode initialization** — Create QR no longer briefly initializes the Scan camera path before showing the requested mode.

## [1.0.11] - 2026-07-17

Editor and page-edit pipeline work on top of **1.0.10**, now released with Room schema **4**.

### Added

- **Home-screen widgets** — multi-action bar (Scan · Import · QR · Library) plus compact Scan and QR widgets that redirect into the matching in-app flows.
- **Add widgets from Settings** — Widgets section pins Actions / Scan / QR when the launcher supports it.
- **Library cleanup** — Settings can remove empty documents (no pages) and empty folders.
- **Launcher quick actions** — long-press Scanly icon for Scan, QR, Import, and Library shortcuts.
- **Dedicated crop screen** (`crop/page/{pageId}`) — **AI Detect**, **Left** / **Right**, four-point handles, **Reset**, **Done**.
- **Full-screen Filters** — large live cropped preview of each preset; apply-to-all-pages; replaces the old bottom sheet.
- **Full-screen Adjust** — brightness, contrast, saturation, sharpness; hold **Compare** for filter-only; scrollbar beside options.
- **Per-page filter adjustments** — Room columns + reprocess pipeline + `.scanly` archive fields (defaults for older backups).

### Changed

- **Document detection tightens oversize overlays** — live quads snap inward onto stronger page edges and prefer mid-size boxes, so pages on desks/keyboards are less often over-selected.
- **Settings redesigned as a hub** — main list shows Appearance, Storage & backup, Document detection, Widgets, Help, and About; dense controls live on sub-screens.
- **Home-screen widgets** — icons render immediately from `initialLayout` (no layer-list delay), follow the device light/dark theme, and rebind on place/restore/app open. 1×1 Scan/QR are icon-only (no card); the actions bar is a system-style capsule with a branded **Scan** chip plus Import / QR / Library icon wells.
- **Editor main preview** — shows the perspective-cropped page with selected filter and adjustments (not the uncropped cropper canvas).
- **Editor toolbar** — **Crop · Filters · Adjust · Retake · Delete** (rotation lives on the crop screen).
- **Editor landscape (tablet)** — Editor, Crop, Filters, and Adjust share a two-pane shell: large preview left, vertical tool rail / filter grid right.
- **QR workspace redesign** — immersive camera-first scanning, a single contextual waiting/result dock, live Create preview, stacked portrait layouts, and dedicated camera|actions / preview|form layouts in phone and tablet landscape.
- **Large-screen navigation motion** — tablet top-level chrome now transitions with its destination instead of resizing the active detail screen; forward and back navigation use short, subtle directional motion.
- **Large-screen editor tools** — Filters, Adjust, and Crop adapt for tablets and wide windows (two-pane landscape, content width caps, phone-landscape control height).
- **Filter picker controls** — the scope switch stays fixed; landscape uses a 2-column preset grid, phone portrait keeps the horizontal carousel.

## [1.0.10] - 2026-07-13

Compared to **1.0.9** (`master`): Tools workspace, multi-model detection, capture/filter quality, and large-screen polish.

### Added

- **Tools tab** — new bottom navigation page (Home · Library · Tools · Settings) with a grid of capture and PDF utilities.
- **Tools → Scan / Import** — start a camera scan or gallery import from the Tools hub (same limits and flows as Home).
- **QR Code tool** — scan QR/barcodes with the camera (copy/open) or generate a QR image from text/URL and save/share it.
- **PDF toolkit** — offline utilities that accept device PDFs or Scanly library documents:
  - **Reader** — page-by-page or continuous-scroll reading, pinch-zoom, and password unlock
  - **Merge** — combine multiple PDFs into one, then preview, save, share, or return directly to Tools from a focused completion view
  - **Compress** — re-encode pages at High / Balanced / Smallest with before/after sizes
  - **Password** — protect with an open password or remove an existing one
  - **Watermark** — export-accurate previewed stamps with page-relative sizing, dense tiled or large single layouts, Small/Medium/Large scale, first-page/all-page coverage, diagonal/horizontal orientation, and opacity control
- **Pure black (AMOLED) theme** — Settings → Look & feel can enable true black Material 3 surfaces in dark mode to reduce power draw on OLED displays.
- **Physical-document semantic gate** — a float16 MobileNetV3-Small model screens physical documents from digital screens and other rectangular objects before corner detection. Live preview requires two consecutive accepted frames; post-processing uses a stricter threshold.
- **Configurable document-detection models** — Settings can independently configure Lite, Standard, High, or Accurate for live preview and post-processing, or calibrate Lite/Standard/High on the current device and automatically choose the highest-accuracy options within separate latency budgets. Manual selectors lock while automatic selection is enabled; the semantic gate can be enabled or bypassed independently.
- **Model benchmark screen** — run selected local images through all four models with per-image timing/detection data and aggregate average, P50, P95, detection, and failure statistics.

### Changed

- **Automatic model selection on by default** — new installs and unset preferences enable on-device Lite/Standard/High calibration for live and post-processing models.
- **Document model labels** — the corner-model ladder is **Lite · Standard · High · Accurate**. Accurate is the former Legacy YOLO-pose model; High is the former Accurate 384 px regression model. Existing preferences keep the same underlying weights.
- **Tools large-screen layout** — Tools hub, QR, and PDF toolkit screens adapt to tablets and wide windows: multi-column grids, side-by-side capture/preview/controls, constrained primary actions, denser library pickers, and landscape-safe sheet heights so confirm actions stay visible.
- **Tools workspace** — rebuilt the Tools hub, QR workspace, and PDF toolkit screens into a consistent on-device workflow with visual Scanly-library PDF previews, grid/list source selection, clear working states, and explicit completed-file actions.
- **Gallery import processing** — imported images are normalized to JPEG and always run the post-processing corner pipeline with still-image quad readiness; book-page gutter analysis and model-disagreement nulling no longer drop good offline detections; raw detector fallback if the resolver still returns no quad.
- **Import progress UI** — Home, Tools, and Document detail show a blocking loader with live “Image X of Y · detecting document” status while gallery imports run.
- **Auto filter** — smarter preset selection (Clean paper / Soft B&W / Enhanced color / Shadow reduce) and the concrete filter Auto chose is persisted instead of the Auto label alone.
- **Document filters** — rebuilt the enhancement pipeline to flatten uneven paper lighting without mottled backgrounds or halos. Color filters neutralize paper casts while retaining logos and marks; Auto avoids aggressive text enhancement for low-detail pages and keeps long color documents out of Receipt mode.
- **Model benchmark** — results are grouped by image with a 2×2 preview grid per model; each preview draws the detected document polygon (or dims when none) alongside confidence, timing, and pipeline stats.
- **Safer camera overlay and faster rejection path** — corner inference is skipped when the semantic gate rejects a frame, and only convex, fully in-frame, plausible document quads can be drawn or auto-captured.
- **Stable best-quad selection** — geometrically ambiguous corner results are conditionally verified with the High model, ranked by confidence and shape quality, smoothed across frames, and blocked from replacing the visible outline until the new location is consistent (including worst-corner motion).
- **Book-page isolation** — live and post-processing detection samples visual edge support and continuous book gutters; off-centre gutters trim the adjacent page; centred two-page spreads suppress the outline.
- **Cleaner scan preview** — temporary model/latency/confidence diagnostics pill removed from the live camera; use Model benchmark for detailed measurements.
- **Settings Look & feel** — Appearance is titled Look & feel and groups theme mode with pure black.
- **PDF compress / password UX** — first-page previews, focused completion screens, and clearer protect/remove hierarchy matching other toolkit tools.

### Fixed

- **PDF reader** — Scanly library documents are copied to a stable reader file before rendering, preventing concurrent page loads from deleting the PDF mid-open.
- **PDF result previews** — Merge, Compress, Password, and Watermark results open in Scanly's built-in reader; returning restores the completed Save/Share view.
- **Watermark editor accuracy** — first-page proof uses the same stamping engine, font metrics, crop bounds, opacity, angle, and repeat positions as the export; rapid edits are debounced.
- **Watermark usability** — page-relative stamp sizing; dense tiled coverage or large single marks; defaults prefer tiled Medium diagonal coverage.
- **Watermark horizontal tiling** — horizontal orientation no longer overlaps; tile spacing adapts to angle.
- **PDF merge** — source documents stay open until the merged file is written (no closed-stream failures on library merges).
- **PDF compress** — page-by-page streaming avoids OOM; quality presets scale long-edge resolution correctly and preserve page geometry.
- **QR tool rotation** — switching to Generate no longer resets to Scan after configuration change.
- **PDF source picker in landscape** — library height scales with short windows and **Add selected** stays pinned and reachable.

## [1.0.9] - 2026-07-05

### Added

- **Configurable export storage** — Save actions now write directly to `Downloads/Scanly` by default, with a persisted custom base-folder option in Settings. Existing files are never overwritten.
- **Library backup and restore** — exact, compressed `.scanly` snapshots are stored under the destination's lowercase `backup` child. Backups are gated by a conservative free-space check and run through foreground WorkManager jobs. Restore validates and stages archives before offering Replace or Merge-as-copies behavior.
- **Storage & backup screen** — Settings now shows storage breakdowns, export and backup paths, required and available backup space, live operation progress, cancellation, and destructive data controls.
- **Suggested document names** — new scan and new document dialogs now include a **Suggest name** button with date-based formats. Suggestions avoid duplicate titles; manual creates also auto-suffix when a title is already taken.
- **Suggested folder names** — new folder dialogs and inline folder creation when moving documents use the same **Suggest name** flow, with folder-specific formats and duplicate-safe naming.
- **Dual release channels** — signed builds now expose `githubRelease` and `playStoreRelease` variants. The GitHub build checks GitHub Releases and opens the release page, while the Play Store build uses Google Play in-app updates.
- **Google Play in-app updates** — production installs now check Google Play for updates and can download and install them in-app. Flexible updates show a restart prompt after download; high-priority updates can launch the immediate Play Store flow automatically.
- **Advanced PDF export controls** — PDF save and share flows now support optional open-password protection, page numbers at the lower left/center/right, per-page auto orientation, and A3/A4/A5/B4/B5/Letter/Tabloid/Legal/Executive/Postcard/Foolscap paper sizes.

### Changed

- **Page preview actions** — the overflow menu now exposes Retake and Delete directly alongside Share and Edit. Delete keeps the existing confirmation and asset cleanup behavior, while retakes return to preview when launched there; both actions remain available in the page editor.
- **Storage & backup reliability** — local Storage Access Framework folders now fall back to mounted-volume capacity when their document provider omits free-space metadata. Providers that cannot report capacity remain usable and fail safely if a backup exhausts storage; the screen now explains that state, hides the transient backup workspace while it is empty, integrates the space refresh control, opens Restore in the backup folder, and rejects non-`.scanly` files before restore begins.
- **Export save flow** — document and group saves no longer open a file creator for every export; sharing remains unchanged.
- **Library filters** — replaced the underline-style Library tabs with three rounded filter pills whose selected and unselected states match Scanly's Material 3 surfaces.
- **Page preview zoom** — double-tapping a zoomed page now reliably returns it to the fitted scale without the pan gesture consuming the taps, the zoom level stays hidden at 1.0x, and the reset action uses a fit-to-screen icon.
- **Page preview navigation** — swiping between pages now moves only the page image while the preview controls stay fixed. The page title follows the selected page, and Share page/Edit page actions now live in a three-dot menu while Reset zoom remains directly accessible.
- **Top spacing** — fixed double status-bar inset across the app; the activity shell no longer pads the top, so each screen applies it once.
- **Settings layout** — the main settings screen is leaner: FAQs and open-source licenses moved to dedicated sub-screens, redundant version and URL subtitles removed, and storage shows a single total. Settings title now matches Library (`displaySmall`).
- Update messaging now reflects the selected distribution channel instead of always naming Google Play.
- Fixed-size PDF exports now use real print dimensions, while auto-fit keeps each scan's aspect ratio. Numbered exports reserve a footer so the page number does not cover document content.

### Changed

- Refined portrait and landscape document capture layouts and aligned camera/editor controls with the app theme.
- Improved capture feedback for lighting, blur, lens obstruction, and document framing.

### Fixed

- Retaking a page now returns directly to its editor after capture completes.
- Renaming a document no longer replaces its first-page preview thumbnail.

## [1.0.8.betaq] - 2026-06-27

### Changed

- Removed `REQUEST_INSTALL_PACKAGES` permission. The in-app update flow now redirects to the GitHub release page instead of downloading and installing the APK.

## [1.0.7] - 2026-06-27

### Changed

- The update dialog is now rate-limited to once every 6 hours after it is shown, instead of appearing on every app launch.

## [1.0.4] - 2026-06-15

### Added

- **Document groups (collections)** — create, rename, delete, and browse grouped documents from the new Library flow.
- **Group detail screen** — view all documents in a group, manage membership, and export or share group PDFs (single merged PDF or zipped PDF set).
- **Gallery import** — import up to 10 images at a time from the device photo picker on Home and in document detail to start or extend a document without scanning.
- **Storage usage panel** in Settings — shows on-device usage for documents, export cache, and the local database.
- **Clear all data** action in Settings — wipes library records, document files, export cache, and thumbnail cache after confirmation.
- **Shared UI building blocks** — reusable cards, thumbnails, FAB menus, and export/share sheets used across Home, Library, and document screens.
- **Thumbnail cache** and **preview image sizing** utilities for faster, more consistent list and detail rendering.

### Changed

- **Home screen** redesigned around recent documents, recent groups, quick scan/create actions, and a shortcut into the full Library.
- **Library screen** added as the primary place to search, organize, and manage documents and groups.
- **Document detail** refreshed with improved page review, import-from-gallery support, and updated export/share controls.
- **Settings screen** reorganized with refreshed appearance controls, project links, and the new storage/data section.
- **Material 3 theme** updated with revised color roles and surface styling across major screens.
- **Navigation** extended for Library, group detail, and streamlined flows between Home, scan session, and document review.
- **Export pipeline** refactored to support group-level PDF generation and sharing.

### Fixed

- More reliable preview/thumbnail loading when scrolling large libraries.
- Improved presentation formatting for document metadata shown in lists and detail headers.

### Technical

- Room database bumped to schema version `3` with migrations for document `groupId` and group tables.
- New domain/data layers for groups, app storage usage, and bulk data clearing.
- New use cases for group CRUD, group export/share, image import, storage inspection, and clear-all-data.
- Unit tests added for `StorageFormatter`, `PreviewImageSizer`, and document presentation formatting.

### Upgrade notes

- Upgrading from `1.0.0` keeps existing documents; they remain ungrouped until you move them into a collection.
- **Clear all data** is destructive and cannot be undone.

## [1.0.0] - initial release

### Added

- Offline-first document scanning with CameraX capture and page guidance.
- Page crop, rotate, and filter editing.
- Multi-page document review, reorder, delete, and add-more-pages flows.
- Local document library with Room persistence and app-private file storage.
- PDF export and image archive export/share.
- Settings with theme mode, FAQs, licenses, and support links.

[1.0.21]: https://github.com/c1ph3rj/Scanly/compare/v1.0.20...v1.0.21
[1.0.16]: https://github.com/c1ph3rj/Scanly/compare/v1.0.14...v1.0.16
[1.0.14]: https://github.com/c1ph3rj/Scanly/compare/v1.0.13...v1.0.14
[1.0.13]: https://github.com/c1ph3rj/Scanly/compare/v1.0.11...v1.0.13
[1.0.11]: https://github.com/c1ph3rj/Scanly/compare/v1.0.10...v1.0.11
[1.0.10]: https://github.com/c1ph3rj/Scanly/compare/v1.0.9...v1.0.10
[1.0.9]: https://github.com/c1ph3rj/Scanly/compare/v1.0.8.betaq...v1.0.9
[1.0.8.betaq]: https://github.com/c1ph3rj/Scanly/compare/v1.0.7...v1.0.8.betaq
[1.0.7]: https://github.com/c1ph3rj/Scanly/compare/v1.0.4...v1.0.7
[1.0.4]: https://github.com/c1ph3rj/Scanly/compare/v1.0.0...v1.0.4
[1.0.0]: https://github.com/c1ph3rj/Scanly/releases/tag/v1.0.0
