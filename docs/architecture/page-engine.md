# Page engine

Every page in Scanly (camera, import, retake, edit) is made by one engine in `core/engine/`. The editor's preview uses the same engine, so what you see is what is saved. What each step does to the image is described in [image-processing.md](../processing/image-processing.md).

## Flow

```text
 raw photo file
      │   PagePhotos.read          upright (EXIF + user turn), at most 2800 px
      ▼
 upright photo ──► PageLocator     page corners, is it a photo of a screen?
      │                 │
      │                 ▼
      │            PageRecipe      corners, look, adjustments, AI tools, scan mode
      ▼                 │
 ┌─ PageEngine ─────────┴──────────────────────────────────────────┐
 │ 1 prepare  PagePipeline runs PageSteps in order                 │
 │            cut out → straighten → show-through → sharpen        │
 │ 2 clean up AI models: no shadow, clean or B&W (when chosen)     │
 │ 3 draw     PageLooks: the filter, on top of the clean page      │
 │ 4 tone     brightness, contrast, saturation, sharpness          │
 └──────┬──────────────────────────────────────────────────────────┘
        ▼
 finished page ──► PagePhotos.writeJpeg ──► processed/ and thumbs/
```

## Layers

| Layer | Knows about | Job |
| --- | --- | --- |
| `DocumentEngine` (`domain/processing/`), `DefaultDocumentEngine` (`data/processing/`) | Files and settings | Takes a `PageJob`, reads the photo, builds the recipe from the job and the user's settings, writes the page and its thumbnail |
| `PageLocator` | Detection models | Finds the page's corners and recognizes photos of screens. Fast on live camera frames; accurate and repeatable on saved photos |
| `PageEngine` | Pixels only | Turns an upright photo and a `PageRecipe` into a page, in four phases: `prepare`, `cleanUp`, `draw`, `tone`. `render` runs all four |
| `PagePipeline`, `PageSteps` | One step at a time | `PageSteps.prepare` is the ordered list of steps. The pipeline runs it, owns the images and reports what each step did |
| `PageLooks` | Looks | Turns Auto into a concrete look and draws it with OpenCV |
| `PagePhotos` | Image files | Reads photos upright at the right size and writes pages without damaging the old file if a write fails |

## Rules

- **Same photo + same recipe = same page.** Anything that changes the pixels belongs in `PageRecipe`. That is why pages can be made again at any time, and why saving and the preview match. The preview works on a smaller copy of the photo, so it matches in look, not in size. The AI models may round a pixel's last bit differently from run to run.
- **The raw photo is never changed.** Every edit starts again from `raw/`.
- **Settings are passed in, never global.** Each page stores its AI tools (`PageFilterAdjustments.ai`). The setting only decides how `DefaultPageRepository` starts new pages. The engine never reads a setting itself.
- **One owner per bitmap.**
  - `prepare` and `render` take the photo over: they return it or recycle it, also when they fail. Don't touch it afterwards.
  - `draw` and `drawThumbnails` leave the prepared page alone, so it can be drawn again. `drawThumbnails` may return one bitmap for two looks: don't recycle them.
  - Pages and looks from `EditorPreviewCache` are shared between screens: never recycle them.
  - `tone` returns the bitmap it was given when there is nothing to change.
  - A step never changes or recycles its input. The pipeline does that when the step returns a new image.
- **Optional steps are skipped when they fail; required ones fail the page.** Only the crop is required. A failed step is logged and appears in `reports`. Cancelling is not a failure: it stops the work and releases the image.
- **The filter is drawn on the cleaned page.** Auto and every filter measure the page after the AI cleanup. `intensity` scales the filter; it scales the cleanup only when there is no filter. If the models cannot run, the page is saved without its cleanup and `RenderedPage.cleanup` says so.
- **The order of steps matters.** Text is levelled on the cropped page, show-through is judged on level paper, and sharpening is last so it never sharpens marks that are about to go.

## Who calls what

| Caller | Calls |
| --- | --- |
| Capture, import, retake (`DefaultPageRepository.finalizeCapture`) | `DocumentEngine.process` with `PageOutline.Find`. A page imported from a PDF is already flat, so it passes the full frame with `PageOutline.At` |
| Saving edits (`DefaultPageRepository.updatePageEdits`) | `DocumentEngine.process` with the page's corners (`PageOutline.At`), or `WholePhoto` when it has none |
| Editor and filter picker (`EditorImageSupport`) | `PageEngine.prepare`, `cleanUp`, `draw`, `tone`, `drawThumbnails` and `cleanUpThumbnails`. Each result is kept, so moving a slider redoes only its own phase and the ones after it. `EditorPreviewCache` shares the clean page between the editor, AI tools, Filters and Adjust, and is emptied when the editor closes or the app leaves the screen |
| Live camera (`ScanSessionViewModel`) | `PageLocator.classifyFrame` and `findInFrame` |
| Crop screen AI Detect (`DetectDocumentCornersUseCase`) | `DocumentEngine.findOutline` |

## How to add a step

1. Write the step in `PageSteps`. Return null to leave the page as it is.

```kotlin
/** Covers the thin strip of table that a loose crop leaves around a card. */
object CoverCardEdge : PageStep<Bitmap, PageRecipe> {
    override val name = "cover card edge"

    override fun appliesTo(recipe: PageRecipe) = recipe.scanMode == ScanMode.ID_CARD && recipe.outline != null

    override fun run(page: Bitmap, recipe: PageRecipe): Bitmap {
        val covered = page.copy(Bitmap.Config.ARGB_8888, true)
        val edge = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = page.width * 0.01f
            color = Color.WHITE
        }
        Canvas(covered).drawRect(0f, 0f, page.width.toFloat(), page.height.toFloat(), edge)
        return covered
    }
}
```

2. Put it where it belongs in the list. Saving and the preview both pick it up from there.

```kotlin
val prepare: List<PageStep<Bitmap, PageRecipe>> =
    listOf(CutOut, CoverCardEdge, Straighten, RemoveShowThrough, Sharpen)
```

3. If the user can switch it on or off, add the choice to `PageFilterAdjustments` (stored per page, so it needs a Room migration) or to `PageRecipe` (filled in by `DefaultDocumentEngine.recipeFor`). Then copy it in `cleanPageRecipe` in `EditorImageSupport.kt`: the editor makes a new clean page only when that recipe changes.
4. Update the order in `PageRecipeTest`, and add a recipe that uses the step to `PageEngineTest`, which checks that preview and saving still match.

A step that no page has to ask for, like this example, also changes existing pages the next time they are edited.

## Related docs

- [../processing/image-processing.md](../processing/image-processing.md) — what each step does, filters, Auto routing
- [../processing/capture-and-scan.md](../processing/capture-and-scan.md) — camera guidance and finalize
- [overview.md](overview.md) — layers and connection maps
