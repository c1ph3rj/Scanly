# User Guide

How end users interact with Scanly. This describes app behavior, not implementation.

## First launch

1. App opens on the **welcome screen**: the Scanly logo, a short summary and the app language. **Phone language** is selected; tap any of the 25 languages to switch the whole app straight away, or search for one by name (for example "Tamil" or "தமிழ்"). Tap **Continue**.
2. Three illustrated **introduction** pages follow: **Capture**, **Find**, and **Finish**. Swipe, tap **Continue**, or use the page dots. **Skip** takes you to the last page; Back returns to the previous one, and Back on the first page returns to the welcome screen.
3. Tap **Scan my first page** on the last page. If the camera is not allowed yet, a bottom sheet offers **Enable camera** or **Not now**. Only Enable camera opens Android's permission prompt. Not now continues without camera access; closing the sheet returns to the last page. If camera access is blocked, the sheet offers **Open Settings**. The sheet is skipped when the camera is already allowed.
4. You land on **Home**. On later launches, onboarding is skipped. To change the language later, open **Settings › Language**, select a language or **System default**, then tap **Apply**.

While Home loads your library, shimmering placeholders stand in for folders and documents.

## Scanning a new document

### From Home

Home quick actions are **Scan**, **Import**, and **Folder**. Only **Scan** opens the camera.

1. Tap **Scan**. A suggested name is already filled in. Keep it, tap the clear icon to type your own, or tap **Suggest name** to cycle formats, then the camera session opens.
2. If you skipped the camera step in onboarding, Android asks for camera access now. If you deny, Scanly stays on an in-app prompt (an empty viewfinder with Pip) so you can allow it again. If you block camera permanently, Scanly spells out how to allow it in **Settings** — it does not jump to Settings on first open.
3. Point the camera at a **physical** document. Scanly filters out many phone screens and non-document rectangles before drawing edges.
4. Live overlay shows detected page edges and quality hints. For open books, frame a single dominant page when possible.
5. Tap the shutter ring (or leave **AUTO** on to capture when the page is steady). Pip's line at the bottom of the preview coaches you — edges found, hold steady, too dark, blurry, lens covered — and shows the countdown.
6. Capture additional pages, or tap **Done** to open the document.
7. App navigates to **document detail** with all captured pages.

**Import** opens the gallery picker (up to 50 images; see below). **Folder** opens folder creation with a suggested name.

Home shows **New folder**, up to three recent folders (plus **View all** when there are more), and the four most recently updated documents. Tap a row to open it, or **See all** to browse the full Library. Below them are three **Tools**, in tiles as large as the Scan, Import and Folder cards, that change to the ones you use most; **View all tools** opens the Tools tab, and holding a tool opens its help. Recent files and folders use the same presentation as Library. A closable Pip tip may appear under the greeting once a day.

### ID cards and books

Use the switcher above the shutter (beside the preview in landscape), or **Scan ID card** / **Scan book** in **Tools**.

- **ID card**: place the front of the card inside the frame, then flip it for the back. Tap **Front only** if you don't need the back. If a lamp reflects on the card, tilt it slightly.
- **Upright cards**: the frame starts in landscape and turns by itself when it sees an upright card. Use the **Card direction** button at the top to choose **Landscape** or **Portrait** yourself, or **Automatic** to let Scanly decide. Cards that are squarer or longer than a bank card work too.
- **Book**: frame one page of the open book. When it is saved, turn the page and Scanly captures the next one.

The document remembers its mode, so pages you add later start in the same one.

### From Library

Same scan flow — create a new document from the Library FAB menu.

Library opens in a document grid. Use the grid/list controls beside **Last modified** to change layout, and tap the sort label for other ordering options. **All** includes documents in folders; a folder chip filters to its members. **Folders** opens folder management. On a phone, your folders sit on a shelf above the documents: **See all** turns the shelf into a grid of every folder right there, each folder sliding into place, and Back returns to the shelf. Tap the magnifying glass for a separate search screen that always includes both documents and folders. Search matches names, including documents inside folders; returning to Library keeps its filters independent of the search query.

The list layout joins compact rows on one shared card background with internal dividers, full-page thumbnails, filenames, page counts, and relative dates such as **Today**. Grid items do not display document tags. The overflow action stays within each card, and tapping a grid tile highlights only that tile's rounded bounds.

## Importing from gallery

### Start a new document

1. On **Home**, choose **Import from gallery** in the FAB menu.
2. Select up to 50 images in the file picker.
3. Each image is processed through the same pipeline as a camera capture.
4. Land on **document detail** with imported pages.

### Add pages to an existing document

1. Open **document detail**.
2. Choose import from gallery.
3. New pages are appended to the document.

## Reviewing and editing pages

### Page preview

1. From **document detail**, tap a page tile (portrait paper preview with a page number).
2. **Page preview** opens — swipe between pages.
3. Pinch or double-tap to zoom in on that spot. Double-tap again, or use the fit-to-screen action, to reset the image. Swipe past the edge of a zoomed page to go to the next one.
4. The zoom level appears only while the page is enlarged.
5. Tap edit to open the **page editor**.
6. Tap **Share** to send **This page** as an image or the **Whole document** as a PDF. Documents with one page share straight away.

### Page editor

1. Tap **Filters** for a full-screen picker with a large live preview of each preset on the cropped page, then Done. Color looks stay close to the photo you captured; scan looks (Grayscale, B&W, Faded Text) still whiten paper. Retake or delete from the editor toolbar as needed.
   - **Vivid** — punchy color for posters, covers, photos.
   - **Screen** — photos of monitors, laptops and phones: removes moiré, glare haze and screen color cast; keeps dark mode dark.
2. Tap **Adjust** (next to Filters) to change the **Intensity** of the filter (0–150 %; 100 % is the default look, 0 only evens out lighting) and fine-tune brightness, contrast, saturation, and sharpness on a live cropped preview. Use reset in the adjust screen to clear customizations.
   - **Straighten text** levels tilted print. New pages start with it on; pages without clear lines of print stay as they are.
   - **Remove show-through** fades print from the back of a thin page. Check pages with very faint pencil, which can fade too.
3. Tap **Crop** to open the crop screen. Use **AI Detect** to find the document automatically, rotate with **Left** / **Right**, drag the four corner handles, use **Reset** to restore the starting crop, then **Done** to apply crop and rotation.
4. Back on the editor, tap the check mark to save filter and adjustment changes — processed image and thumbnail regenerate from the raw capture.
5. **Retake** — opens camera in replacement mode; after capture, returns directly to the editor.

### Reorder and delete

From **document detail**:

- Long-press and drag a page tile to reorder when the document has more than one page.
- Open a page to review it; edit, retake, share, and delete live on that review chrome — not as buttons on every tile.
- Rename or delete the document from the header overflow. The current name is filled in; tap clear to type a new one.

### Split a document into several

From the header overflow, choose **Split into documents**. Tap the gap between two pages to cut there (tap again to remove the cut), or use **Every page** / **Clear**. The colours and the "You'll get" list show which pages land in each new document. **Create** makes one document per part in the same folder, named after the original with (1), (2)…; page text, signatures and edits come along. Turn off **Keep the original** to move the original to Recently deleted afterwards.

The same overflow also opens the PDF tools — Compress, Merge, Split into PDFs, Password, Watermark and Save pages as images — with this document already chosen.

## Organizing with groups

### Create a folder

1. Open **Library** → Folders filter, or use create action on Home/Library.
2. Create a new folder. A suggested name is filled in by default. Keep it, tap clear to type your own, or tap **Suggest name** to cycle date-based formats. Duplicates are avoided automatically.

### Add documents to a group

- From **document detail** → assign to a group.
- From **group detail** → **Add documents**. Create a new document inside the folder, or tick documents that are not in a folder yet and tap **Add** (the button counts your selection, e.g. "Add 2 documents"). Each row shows the document's cover page, page count, and when it was last edited (for example "7 pages · Today, 3:35 pm"), so similar names are easy to tell apart. **Select all** / **Clear** toggles every row.

### Browse a group

1. Tap a group on Home, Library, or Folders tab.
2. **Group detail** shows all member documents.
3. Rename, delete the group, or remove documents from it.

### Ungrouped documents

Documents without a `groupId` appear alongside foldered documents in Library's **All** view. A folder chip shows only documents assigned to that folder.

## Tagging documents

Tags work alongside folders: a document lives in one folder at most, but can carry any number of tags. A receipt can be both *Travel* and *Reimbursable*.

1. Open a document and tap ⋮ › **Edit tags**. Once you have made a tag, documents also show their tags under the folder and date; tap them to edit.
2. Tap tags to turn them on or off, or type a name and tap **Create** to make a new one. A name you already have (in any case) picks that tag.
3. Tap **Done**.

In **Library › Search**, open **Filters** and pick one or more tags and choose whether documents must carry any or all of them, or look for untagged documents. Typing a tag's name also finds its documents, and `-travel` leaves out documents tagged Travel.

Manage tags in **Settings › Tags**: create, rename, or delete them. Deleting a tag removes it from documents but keeps the documents. Documents in Recently deleted keep their tags if you restore them, and splitting a document copies its tags to each part.

## Naming templates

Scanly suggests names like "Scan 21-Nov-2026 10:49 am". To use your own pattern, open **Settings › Naming templates** and tap **Add**:

- Type a pattern and tap a placeholder to insert it: `{date}`, `{time}`, `{datetime}`, `{iso}` (2026-11-21), `{year}`, `{month}`, `{day}`, `{weekday}`, and `{n}`, a number that counts up so names stay unique. Example: `Receipt {iso} {n}`.
- The preview shows what a name would look like today.
- Pick a template as the **Default name** to use it for new documents, the Scan shortcut, and imported or shared images, or keep the built-in.

Templates also join the built-in formats when you tap **Suggest name** while naming a new document. **Clear all data** keeps your templates.

## Exporting and sharing

The PDF tools for a document (Compress, Merge with other PDFs, Split into PDFs, Password protect, Add watermark, Save pages as images) are under ⋮ › **PDF tools**. Each makes a new file from a copy; the scan itself never changes.

### Single document

From **document detail**:

| Action | Result |
| --- | --- |
| Export PDF | Generates a PDF and saves it to the configured export folder |
| Export images | ZIP archive of processed JPEGs |
| Share PDF / images | Opens Android share sheet with FileProvider URI |

Before saving or sharing a PDF, choose:

- searchable text (on by default): the page text is added invisibly, so the PDF can be searched and its words selected and copied in any PDF app; pages not read yet are read first
- optional password protection (enter and confirm a 4–64 character open password)
- no page number, or a number at the lower left, bottom center, or lower right
- auto orientation per scanned page, portrait, or landscape
- auto fit, A3, A4, A5, B4, B5, Letter, Tabloid, Legal, Executive, Postcard, American foolscap, or European foolscap
- no, small, or large margins
- **Match page margins** to line up the text on similar pages; your saved pages stay as they are
- for ID cards: **Large copy** (front and back enlarged on one sheet), **ID copy** (real card size), or **Separate pages**. With **Auto fit**, ID copy cuts the page to the card; on a paper size such as A4, cards start at the top and several share a sheet
- for book pages: **Two side by side**, **Two stacked**, or separate pages
- for other documents, the same layouts are under **Page size**: ID card layouts when there are exactly two pages, book layouts when there are two or more

When password protection is enabled, send the password to the recipient separately from the PDF.

### Group export

From **group detail**:

| Action | Result |
| --- | --- |
| Merged PDF | One PDF containing all pages from all documents in the group |
| Zipped PDFs | ZIP containing one PDF per document |

Merged and zipped group PDFs use the same advanced PDF options. In a merged PDF, page numbering runs continuously across the group. In a ZIP, numbering restarts at 1 in each document.

Saved exports go to `Downloads/Scanly` by default. Change the base folder from **Settings → Storage**. Scanly creates unique filenames rather than replacing an existing export.

## Library search and sort

1. Open **Library**.
2. Documents and folders show a page-shaped cover, title, and compact metadata (page count and date, or document/page counts for folders).
3. Tap a card to open it. Rename, move, delete, or remove-from-folder are on the card’s overflow menu or a long-press menu — not as always-visible icon rows.
4. Type in the search field to find documents and groups by title or words on scanned pages.
5. In the dedicated search screen, choose **Everywhere**, **Names**, or **Text in pages** and optionally filter by document type.
6. Tap a page-text excerpt to open extracted text at that page. Results show a matching excerpt and page number.
7. Change sort order (name or date, ascending or descending) in the Library.

### Read and correct extracted text

1. Open a page-text search result, or choose **Extract text** from a document or page action.
2. Use **Text** to read and select recognized text, or **On page** to see text regions over the scan.
3. Copy or share a page or all pages. Edit recognition when needed; corrections are kept and used in later searches.

Page text is recognized on your phone with Indra OCR, or ML Kit when Indra can't read a page. Existing pages are indexed in the background after upgrade; search indicates when indexing is still in progress.

## Sign documents

### Sign a PDF

1. Open **Tools → PDF → Sign** and choose a PDF from the phone or the Scanly library.
2. Add a saved signature or initials, text, today's date, or a checkbox. Move or resize marks, choose an ink colour, and repeat on other pages as needed.
3. Review the signed PDF, set its output name, then **Save to phone** or **Share**. The source PDF is not changed.

### Sign a Scanly document

1. Open the document and choose **Sign document**.
2. Place and edit marks on its pages, then save. Marks appear in previews, thumbnails, and exports and remain editable if you reopen Sign.
3. Crop, filter, and retake edits preserve placed marks.

Create a reusable signature or initials by drawing on the signature pad, or import a photo and extract its ink. Saved signatures stay on this device.

## Settings

The main Settings list is a short hub. Open a row for the full controls.

### Appearance

1. Open **Settings → Appearance**.
2. Choose **System**, **Light**, or **Dark**. Applied immediately and persisted.
3. Optionally enable **Pure black** for true black surfaces in dark theme (helps battery on AMOLED displays).

### Pip, your helper

1. Open **Settings → Pip, your helper**.
2. Turn Pip off entirely (screens fall back to plain text), or keep Pip and choose **Home tips**, **camera coaching**, **export cheers**, and **animation** separately.
3. Pip stays still when system animations are turned off.

### Document detection

1. Open **Settings → Document detection**.
2. **Automatic model selection** is on by default: Scanly times Lite/Standard/High on this device and picks responsive live + accurate post models. Turn it off to choose **Live preview** and **Post-processing** models manually (Lite, Standard, High).
3. Keep **Physical-document gate** on to reject screens and non-documents before edge detection (recommended). Turn it off only for troubleshooting.
4. **Straighten text** levels tilted print on new pages. Turn it off to keep pages exactly as cropped.
5. Open **Model benchmark** to run your own photos through the gate and all corner models and review timings (local-only; nothing is uploaded).
6. Under **Text recognition (experimental)**, choose **Indra OCR** (default when the build includes its models; reads 100+ languages) or **ML Kit** (the fallback; fast and very accurate for Latin-script languages). Indra OCR is slower than ML Kit. If it can't read a page, ML Kit reads that page instead, and the page's text screen says so. Google Play services download ML Kit once; a page that needs it earlier waits and is read afterwards. ML Kit needs Google Play services. If Indra stops unexpectedly twice, it is **paused** and a warning appears; select Indra OCR again to retry. **Re-read existing pages** appears under the selector when other pages were read with a different engine; tap it and confirm to re-read them in the background (switching engines offers it once). Text you edited is kept. When a page's text screen offers **Read again**, it re-reads that page with the selected engine.

### Storage usage

Open **Settings → Storage** to view library, export-cache, and database usage, clear temporary exports, clean empty items, or clear all data.

### Save location

1. Open **Settings → Storage**.
2. Tap **Change folder** and grant Scanly persistent access to a base folder.
3. Exports are saved in the selected folder.
4. Tap **Reset default** to return to `Downloads/Scanly`.

Library backup and restore are not available in v1.0.18.

### Clear all data

1. Tap **Clear all data** in Settings.
2. Confirm the destructive action.
3. All documents, pages, groups, tags, files, export cache, images and PDFs shared in from other apps, and thumbnails are removed. Naming templates and other settings are kept.
4. **Cannot be undone.**

### Help & FAQ

Open **Settings → Help & FAQ**, or press and hold a tool on Home, in **Tools** or in a document's **PDF tools** to go straight to its help. Tap a topic to open it, search for a word, or pick a category. Tool topics have a button that opens the tool. If nothing fits, **Send feedback** is at the end of the list.

### Licenses

Open **Settings → About → Open-source licenses**.

### Send feedback and rate Scanly

Open **Settings → Send feedback** (or **About → Contact support**) to share a suggestion, report an issue or write anything else. Choose a type, optionally add a subject, and enter your message. **Add images** opens Android’s photo picker for screenshots or photos, which you can preview and remove individually. The picker allows only the remaining attachment slots, switching to single-image selection when one slot remains. If a device’s fallback picker cannot limit selection, Scanly keeps only enough selected images to stay within five. You can attach **up to 5 images, with 1 MB per prepared image and 5 MB total**. Scanly automatically resizes large images (up to 2048 pixels on the longest edge) and compresses copies on the phone. Small screenshots use lossless PNG when they fit; larger images use JPEG. Original images are preserved, orientation is applied, and location metadata is omitted. Source images over 40 MB or unreadable images are skipped with a message.

**Continue to email** opens a compatible email app with the recipient (`info@c1ph3rj.in`), subject, message and prepared attachments. Review and send it there. The draft includes the app and Android version. The size budget keeps attachments compact; your email provider can apply its own limits. Rotating the phone keeps your text and prepared attachments. After the email flow opens successfully and you return, Scanly asks **Did you send your feedback?** Choose **Yes, sent** to clear the form and close it, or **Not yet** to keep your draft. Dismissing the question also preserves the draft. The question is not shown after a failed launch. Scanly cannot detect email delivery and never marks feedback as sent automatically. If a cached image is unavailable, remove it and add it again. If no compatible email app is available, use **Copy text**, paste into webmail, and attach the images separately.

**Rate Scanly** opens Google Play with a hint to show reviews, with a browser fallback. Play controls the destination and whether you can write a review; the app cannot force its review dialog to appear or detect a submitted rating. A failed hand-off does not mark the app as rated.

### Check for updates

Manually checks the update channel built into the installed app. GitHub builds compare against the latest GitHub release and open its release page. Play Store builds use the Google Play in-app update flow.

## Home-screen widgets and quick actions

### Add a widget

1. Long-press an empty area on the Android home screen → **Widgets**.
2. Find **Scanly** and choose:
   - **Scanly actions** — Scan · Import · QR · Library
   - **Scanly Tools** — your three most used tools and **All tools**
   - **Scanly Recent documents** — your latest documents; tap one to open it
   - **Scanly Scan** — one-tap camera scan
   - **Scanly ID card** — the camera in ID card mode
   - **Scanly QR** — open the QR tool
3. Place the widget on the home screen. The first three can be resized.

**Settings → Widgets** shows a preview of each and can add them for you, if your launcher supports it. Recent documents shows names and first pages to anyone who can see your home screen.

### Launcher quick actions

Long-press the Scanly app icon to open shortcuts for **Scan**, **QR**, **Import**, and **Library**.

### What each action does

| Action | Result |
| --- | --- |
| Scan | Creates a document with a suggested title and opens the camera session |
| Import | Opens the file picker (up to 50 images) and creates an imported document |
| QR | Opens the QR tool in scan mode; Back returns to where you were |
| Library | Opens the Library tab |

If onboarding has not finished yet, the action waits until onboarding completes, then continues.

## Tools

Open the **Tools** tab for QR and offline PDF utilities. Pick a PDF from the device or the Scanly library.

| Tool | What you do |
| --- | --- |
| QR | **Scan** a code (copy or open a link) or **Create** one from a URL or message |
| Reader | Read a PDF with the full title, page n of m, page-by-page or continuous scroll, pinch or double-tap to zoom, and tap to hide the bars. The ⋮ menu shares the file, jumps to **All pages**, opens it in any PDF tool below (Back returns to the reader), or opens another PDF |
| Merge | Add two or more PDFs in listed order, then combine them |
| Split | Cut one PDF into several: custom page ranges, every N pages, or extract chosen pages |
| Compress | Choose High / Balanced / Smallest quality, then reduce file size |
| Password | **Protect** or **Remove** an open password |
| Watermark | Stamp text with layout, size, pages, orientation, and opacity |
| PDF to images | Choose pages, JPG or PNG, and **Sharing** (1240 px) or **Print** (2480 px, 300 dpi A4) size. Images save to Pictures/Scanly; share them all at once or a few at a time |
| Sign | Place signatures, initials, text, dates, and checkboxes on a PDF, then save or share it |

When a PDF is ready, preview it in Scanly, then save or share.

### Open PDFs from other apps

In Files, Gmail, Drive, WhatsApp, or any app that opens or shares PDFs, choose **Open in Scanly**. The PDF opens in Scanly's reader, where the ⋮ menu offers every PDF tool. Scanly works on a copy; the original file is never changed.

To turn photos you already have into pages, select one or more images in Photos, Files, WhatsApp or another app, tap **Share**, and choose **Scanly**. Pick **New document**, or a document from the list to add the images to it as pages. Up to 50 images are added at a time, cleaned up the same way as images imported from inside Scanly.

## Permissions

| Permission | When needed |
| --- | --- |
| Camera | Scanning documents and QR codes. Scanly asks the system first; Settings is only after a permanent block |
| Internet | Optional update check, and one download of ML Kit by Google Play services |

Camera is optional at the hardware level — the app installs on devices without a camera but scanning requires one.

## Related docs

- [features.md](features.md) — complete feature inventory
- [../architecture/navigation.md](../architecture/navigation.md) — route and flow diagrams
- [../processing/export.md](../processing/export.md) — export pipeline details
