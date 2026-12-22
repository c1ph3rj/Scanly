# Export and Share

How Scanly generates PDFs and image archives for documents and groups.

## Overview

`DefaultDocumentExportRepository` (`data/export/`) handles all export and share operations. ViewModels call export use cases; use cases delegate to the repository.

## Export types

### Single document

| Type | Use case | Output |
| --- | --- | --- |
| PDF | `ExportDocumentPdfUseCase` | Single PDF in export cache |
| Image archive | `ExportDocumentImageArchiveUseCase` | ZIP of processed JPEGs |
| Share PDF | `PrepareDocumentPdfShareUseCase` | `ShareArtifact` with FileProvider URI |
| Share images | `PrepareDocumentImageShareUseCase` | `ShareArtifact` with FileProvider URI |

### Group

| Type | Use case | Output |
| --- | --- | --- |
| Merged PDF | `ExportGroupPdfUseCase` | One PDF with all pages from all group documents |
| Zipped PDFs | `ExportGroupZippedPdfsUseCase` | ZIP with one PDF per document |
| Share merged PDF | `PrepareGroupPdfShareUseCase` | Share artifact |
| Share zipped PDFs | `PrepareGroupZippedPdfsShareUseCase` | Share artifact |

## PDF generation

Uses Android `PdfDocument` for page rendering. When the PDF is searchable or password-protected, the page images are written to a temporary file that PdfBox-Android finishes: it adds the searchable text layer, then encrypts with AES and a 256-bit encryption key. The temporary file is deleted immediately afterwards.

### Options (`PdfExportOptions`)

| Option | Values |
| --- | --- |
| Searchable text | On (default) or off; see [Searchable text layer](#searchable-text-layer) |
| Password | Off, or a validated 4–64 character open password |
| Page number | None, lower left, bottom center, lower right |
| Page size | Auto fit, A3, A4, A5, B4, B5, Letter, Tabloid, Legal, Executive, Postcard, American foolscap, European foolscap |
| Orientation | Auto per page, portrait, landscape |
| Margins | None, small, large |
| ID card layout | Large copy, ID copy (real card size), separate pages; see [ID card and book sheets](#id-card-and-book-sheets) |
| Book layout | Two side by side, two stacked, separate pages |
| Match page margins | Off (default) or on; see [Matching margins](#matching-margins) |

For documents scanned in the ordinary mode, the page size sheet offers these layouts too (`PdfExportOptions.arrangePagesAs`): ID card layouts for exactly two pages, book layouts for two or more. `pageArrangements` decides what is offered, and `PdfSheetPlanner` then treats the pages as one card or one book.

`defaultPdfExportOptions` picks Large copy for documents with ID card pages and Two side by side for documents with book pages.

Fixed paper sizes are encoded in PostScript points (72 points per inch), so exported PDFs retain real print dimensions. Auto fit uses each source image's aspect ratio with an A4-length long edge. When numbering is enabled, the renderer reserves a footer instead of drawing over the scan.

### ID card and book sheets

`PdfSheetPlanner` decides which pages share a sheet. The export and the preview on the **Export PDF** screen both use it, so they always agree.

- **Large copy** — the sides of one card, enlarged to fill a sheet (`PairedScanLayout`).
- **ID copy** — cards at their real printed size (`IdCardCopyLayout`):
  - *Auto fit*: one sheet per card, cut to its sides plus a margin of at least 18 pt.
  - *Paper sizes*: cards start at the top and fill the sheet row by row. Front and back go side by side when they fit, otherwise one above the other. The sides of a card are never split over two sheets. A4 takes four bank-size cards.
  - Only cards that follow each other share a sheet. A normal page between them starts a new one, so the page order stays.
  - A photo shows a card's shape but not its size. Each card is scaled until it covers an ID-1 card, in its own proportions, with a longest side of at most 125 mm.
- **Book pages** — two to a sheet, side by side or stacked.

### Matching margins

With `PdfExportOptions.matchMargins`, `PageMarginMatcher` lines up similar pages of the same document. Saved pages are not changed.

- `PageContentFinder` finds the text block on each saved page, without a detached page number, header or footer.
- Pages of nearly the same shape get one shared shape. Each page is shifted so its text meets the usual side and top margins, and resized by up to 8% when its text is nearly the usual width.
- Left and right book pages have their own side margins.
- A page moves by up to 9% of its width in each direction. One that differs more, such as a chapter opening lower down, keeps its own place. Ink is never pushed off the page.
- ID cards are left alone. Blank pages and photos are centred in the shared shape.
- Bare strips get the page's paper color, and the searchable text moves with the image.

### Page source

- Uses **processed** image paths from Room
- Falls back to **raw** if processed is unavailable
- Pages rendered in `pageIndex` order

### Searchable text layer

With **Searchable text** on, each page's recognized text (`page_texts`) is drawn over its image in render mode 3 (invisible), so PDF apps can search, select and copy it while the page looks the same.

1. `ReadTextForSearchablePdfUseCase` first reads pages with no up-to-date text (new pages, or pages edited since they were read) through `PageTextRepository.recognizeDocument` / `recognizeGroup`. The ViewModels show "Reading page X of Y…" and allow Cancel during this step. A page that can't be read is exported without text.
2. The repository uses only rows whose `sourceUpdatedAtMillis` matches the page's `updatedAtMillis`, so boxes always belong to the image being exported. If the drawn image's shape differs from the one that was read, the text is stacked down the page instead of over the words.
3. `SearchableTextPlanner` turns the stored lines (normalized boxes) into PDF lines. When the user corrected the text, a word diff against the recognized words keeps unchanged words on their lines and puts corrected or added words where the words they replace (or follow) were.
4. `PdfTextLayerWriter` appends one content stream per page (after wrapping the page's own content in `q … Q`): one `Tj` per line in `GlyphlessFont`, font size = line height, `Tz` stretching the line to its box width. Right-to-left runs are written in visual order, as PDF readers expect.

`GlyphlessFont` is a tiny embedded TrueType font (Type 0, Identity-H, CIDFontType2 with every CID mapped to one empty glyph, and an identity ToUnicode map), the approach OCR tools use: text in any script is stored exactly as recognized, without needing real glyphs. Writing the layer never fails an export; on error the PDF is saved without it.

### Group merged PDF

1. Load all documents in group (sorted by title).
2. For each document, load pages in index order.
3. Append all pages sequentially into one PDF.
4. Page numbers, when enabled, continue across document boundaries.

### Group zipped PDFs

1. Generate one PDF per document in the group.
2. Package all PDFs into a single ZIP.
3. Page numbers, when enabled, restart at 1 for each PDF.

## Image archive

ZIP containing processed JPEGs (raw fallback) for all pages in a document. One file per page, named by page index.

## Export cache paths

```
cache/exports/{documentId}/          # Document exports
cache/exports/group_{groupId}/       # Group exports
```

Cache is ephemeral — safe to delete without losing library data. Included in storage usage and cleared by clear-all-data.

## Save destination

Save actions copy generated artifacts directly to the configured base folder. The default uses `MediaStore.Downloads` with `Download/Scanly`; a custom folder uses its persisted Storage Access Framework tree. Filename collisions receive ` (n)` suffixes. Library backup and restore were removed in v1.0.18; the app no longer creates a `backup/` child.

## Share flow

1. Export repository writes file to cache.
2. Returns `ShareArtifact` or `ExportArtifact` with file path.
3. ViewModel creates `FileProvider` URI: `${applicationId}.fileprovider`
4. Android share sheet opens with `grantUriPermissions`.

FileProvider configured in `AndroidManifest.xml` with paths in `res/xml/file_paths.xml`.

## Progress reporting

Group export operations support progress callbacks consumed by `GroupDetailViewModel` for UI progress indicators during long exports. Searchable exports report text reading first (document detail shows it in the export overlay with Cancel; group detail in its progress bar).

## Domain models

| Model | Purpose |
| --- | --- |
| `PdfExportOptions` | PDF layout configuration, password and searchable text |
| `ExportArtifact` | Export result with file path |
| `ShareArtifact` | Share-ready result with URI metadata |

## Related docs

- [../data/file-storage.md](../data/file-storage.md) — export cache layout
- [../architecture/screens.md](../architecture/screens.md) — which ViewModels trigger export
- [../overview/user-guide.md](../overview/user-guide.md) — user-facing export steps
