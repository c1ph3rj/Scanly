package `in`.c1ph3rj.scanly.data.export

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.LoadParams
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import `in`.c1ph3rj.scanly.core.common.DefaultScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.data.local.db.ScanlyDatabase
import `in`.c1ph3rj.scanly.data.local.db.entity.DocumentEntity
import `in`.c1ph3rj.scanly.data.local.db.entity.PageTextEntity
import `in`.c1ph3rj.scanly.data.local.db.entity.ScanPageEntity
import `in`.c1ph3rj.scanly.data.text.PageTextLayoutCodec
import `in`.c1ph3rj.scanly.domain.model.PageTextBlock
import `in`.c1ph3rj.scanly.domain.model.PageTextLine
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.BookExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.TextBox
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File

/**
 * Exports a document through the real export repository (Android's PDF writer plus the PDFBox
 * text layer) and reads the PDFs back: rendering must not change, and PDFium (Android 15+) and
 * PDFBox must find the text where the words are. Uses an in-memory database and a cache folder;
 * copies of the PDFs are left in the app's external files folder (`searchable-pdf-samples`).
 */
class SearchablePdfExportDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val workDirectory = File(context.cacheDir, "searchable-pdf-test")
    private lateinit var database: ScanlyDatabase
    private lateinit var repository: DefaultDocumentExportRepository

    @Before
    fun setUp() {
        workDirectory.deleteRecursively()
        workDirectory.mkdirs()
        database = Room.inMemoryDatabaseBuilder(context, ScanlyDatabase::class.java).build()
        repository = DefaultDocumentExportRepository(
            context = context,
            documentDao = database.documentDao(),
            documentGroupDao = database.documentGroupDao(),
            scanPageDao = database.scanPageDao(),
            pageTextDao = database.pageTextDao(),
            dispatchers = DefaultScanlyDispatchers(),
        )
        PDFBoxResourceLoader.init(context)
        runBlocking { insertDocument() }
    }

    @After
    fun tearDown() {
        database.close()
        workDirectory.deleteRecursively()
    }

    @Test
    fun enlargedCardFillsA4FrontAboveBack() = runBlocking {
        val dao = database.scanPageDao()
        val pages = dao.getPages(DOCUMENT_ID)
        dao.updateAll(pages.mapIndexed { index, page ->
            val side = if (index == 0) IdCardSide.FRONT else IdCardSide.BACK
            val image = Bitmap.createBitmap(856, 540, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(image)
            canvas.drawColor(if (index == 0) Color.rgb(25, 72, 109) else Color.rgb(15, 103, 90))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            paint.textSize = 28f
            canvas.drawText("SCANLY    /    LAYOUT SAMPLE", 56f, 76f, paint)
            paint.textSize = 100f
            canvas.drawText(side.name, 56f, 302f, paint)
            paint.textSize = 32f
            canvas.drawText("856 × 540 px", 56f, 474f, paint)
            val file = File(workDirectory, "sample-$side.jpg")
            file.outputStream().use { image.compress(Bitmap.CompressFormat.JPEG, 95, it) }
            image.recycle()
            page.copy(
                processedImagePath = file.absolutePath,
                scanMode = ScanMode.ID_CARD.storageValue,
                idCardPairId = "sample", idCardSide = side.storageValue,
            )
        })
        val file = export("large-card.pdf", PdfExportOptions(
            idCardLayout = IdCardExportLayout.LARGE_COPY, searchableText = false,
        ))
        val rendered = render(file, 0)
        try {
            assertEquals(1190, rendered.width)
            assertEquals(1684, rendered.height)
            // Near the right margin, outside the old physical-size print area.
            val front = rendered.getPixel(1100, 400)
            val back = rendered.getPixel(1100, 1200)
            assertTrue(Color.blue(front) > Color.green(front))
            assertTrue(Color.green(back) > Color.blue(back))
            assertEquals(Color.WHITE, rendered.getPixel(600, 842))
        } finally {
            rendered.recycle()
        }
    }

    @Test
    fun combinedSheetsKeepBothTextLayers() = runBlocking {
        val dao = database.scanPageDao()
        val pages = dao.getPages(DOCUMENT_ID)
        for (mode in listOf(ScanMode.ID_CARD, ScanMode.BOOK)) {
            dao.updateAll(pages.mapIndexed { i, page ->
                page.copy(
                    scanMode = mode.storageValue,
                    idCardPairId = "pair".takeIf { mode == ScanMode.ID_CARD },
                    idCardSide = (if (i == 0) IdCardSide.FRONT else IdCardSide.BACK).storageValue
                        .takeIf { mode == ScanMode.ID_CARD },
                )
            })
            val file = export("combined-$mode.pdf", PdfExportOptions(
                idCardLayout = IdCardExportLayout.LARGE_COPY,
                bookLayout = BookExportLayout.SIDE_BY_SIDE,
            ))
            PDDocument.load(file).use { document ->
                assertEquals(1, document.numberOfPages)
                val text = PDFTextStripper().getText(document)
                assertTrue(text.contains("Total"))
                assertTrue(text.contains("Corrected words"))
            }
        }
    }

    @Test
    fun searchableTextIsInvisibleAndFoundWhereTheWordsAre() = runBlocking {
        val plain = export("plain.pdf", PdfExportOptions(searchableText = false))
        val searchable = export("searchable.pdf", PdfExportOptions(searchableText = true))

        // Nothing visible changes.
        for (page in 0 until 2) {
            assertTrue("page $page renders the same", render(plain, page).sameAs(render(searchable, page)))
        }

        // PDFBox reads the corrected text of page 2 and every script of page 1.
        val text = PDDocument.load(searchable).use { PDFTextStripper().getText(it) }
        Log.i(TAG, "PDFBox text:\n$text")
        LINES.forEach { (line, _) -> assertTrue("PDFBox finds \"$line\"", text.contains(line)) }
        assertTrue(text.contains("Corrected words"))
        assertFalse(text.contains("Corectd"))
        assertEquals("", PDDocument.load(plain).use { PDFTextStripper().getText(it) }.trim())

        assumeTrue("PdfRenderer reads text on Android 15+", Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)
        checkWithPdfium(searchable = searchable, plain = plain)
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun checkWithPdfium(searchable: File, plain: File) {
        openPdfium(searchable).use { renderer ->
            renderer.openPage(0).use { page ->
                val pageText = page.textContents.joinToString("\n") { it.text }
                Log.i(TAG, "PDFium text (${page.width}x${page.height} pt):\n$pageText")
                LINES.forEach { (line, _) -> assertTrue("PDFium finds \"$line\"", pageText.contains(line)) }

                // The match sits over the drawn word: "Total" starts the second line.
                val match = page.searchText("Total").single().bounds.first()
                val expected = pointsOf(LINES[1].second, page.width, page.height)
                Log.i(TAG, "\"Total\" at $match, line box $expected")
                assertTrue("match $match inside line $expected", expected.contains(match.centerX(), match.centerY()))
                // Full-height boxes, so a selection highlights the whole line, not a hairline.
                assertEquals(expected.left, match.left, 2f)
                assertEquals(expected.top, match.top, 2f)
                assertEquals(expected.bottom, match.bottom, 2f)
            }
        }
        openPdfium(plain).use { renderer ->
            renderer.openPage(0).use { page -> assertTrue(page.textContents.all { it.text.isBlank() }) }
        }
    }

    @Test
    fun passwordProtectedPdfKeepsItsText() = runBlocking {
        val locked = export("searchable-locked.pdf", PdfExportOptions(password = "scanly-test", searchableText = true))

        val text = PDDocument.load(locked, "scanly-test").use { document ->
            assertTrue(document.isEncrypted)
            PDFTextStripper().getText(document)
        }
        assertTrue(text, text.contains("Invoice 2026"))

        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM)
        checkLockedWithPdfium(locked)
    }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun checkLockedWithPdfium(locked: File) {
        openPdfium(locked, password = "scanly-test").use { renderer ->
            renderer.openPage(0).use { page ->
                assertTrue(page.textContents.joinToString { it.text }.contains("Invoice 2026"))
            }
        }
    }

    private suspend fun export(name: String, options: PdfExportOptions): File {
        val artifact = when (val result = repository.exportPdf(DOCUMENT_ID, options)) {
            is ScanlyResult.Success -> result.value
            is ScanlyResult.Failure -> throw AssertionError(result.error.message, result.error.cause)
        }
        val copy = File(workDirectory, name)
        File(artifact.filePath).copyTo(copy, overwrite = true)
        context.getExternalFilesDir("searchable-pdf-samples")?.let { samples ->
            copy.copyTo(File(samples, name), overwrite = true)
        }
        return copy
    }

    private suspend fun insertDocument() {
        val now = System.currentTimeMillis()
        database.documentDao().insert(
            DocumentEntity(
                id = DOCUMENT_ID,
                title = "Searchable test",
                pageCount = 2,
                coverThumbnailPath = null,
                preferredFilterPreset = null,
                rootDirectoryPath = workDirectory.absolutePath,
                createdAtMillis = now,
                updatedAtMillis = now,
            ),
        )
        val first = scan("page_1.jpg", LINES)
        val second = scan("page_2.jpg", listOf("Corrected words" to SECOND_PAGE_LINE))
        listOf(first, second).forEachIndexed { index, image ->
            database.scanPageDao().insert(page("page-$index", index, image.absolutePath, updatedAt = now))
        }
        database.pageTextDao().insert(text("page-0", LINES, userText = null, updatedAt = now))
        // The user fixed an OCR mistake on page 2; the PDF should carry their words.
        database.pageTextDao().insert(
            text("page-1", listOf("Corectd words" to SECOND_PAGE_LINE), userText = "Corrected words", updatedAt = now),
        )
    }

    /** A white page with each line's text drawn in its box, like a scanned document. */
    private fun scan(name: String, lines: List<Pair<String, TextBox>>): File {
        val bitmap = Bitmap.createBitmap(IMAGE_WIDTH, IMAGE_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        lines.forEach { (text, box) ->
            val height = box.height * IMAGE_HEIGHT
            paint.textSize = height * 0.8f
            canvas.drawText(text, box.left * IMAGE_WIDTH, box.bottom * IMAGE_HEIGHT - height * 0.2f, paint)
        }
        val file = File(workDirectory, name)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        bitmap.recycle()
        return file
    }

    private fun page(id: String, index: Int, path: String, updatedAt: Long) = ScanPageEntity(
        id = id,
        documentId = DOCUMENT_ID,
        pageIndex = index,
        rawImagePath = path,
        processedImagePath = path,
        thumbnailPath = null,
        rotationDegrees = 0,
        cropTopLeftX = null,
        cropTopLeftY = null,
        cropTopRightX = null,
        cropTopRightY = null,
        cropBottomRightX = null,
        cropBottomRightY = null,
        cropBottomLeftX = null,
        cropBottomLeftY = null,
        filterPreset = "original",
        processingState = "ready",
        createdAtMillis = updatedAt,
        updatedAtMillis = updatedAt,
    )

    private fun text(pageId: String, lines: List<Pair<String, TextBox>>, userText: String?, updatedAt: Long): PageTextEntity {
        val recognized = lines.joinToString("\n") { it.first }
        return PageTextEntity(
            pageId = pageId,
            documentId = DOCUMENT_ID,
            recognizedText = recognized,
            userText = userText,
            searchText = userText ?: recognized,
            blocksJson = PageTextLayoutCodec.encode(
                listOf(
                    PageTextBlock(
                        text = recognized,
                        box = TextBox(0.05f, 0.05f, 0.95f, 0.95f),
                        lines = lines.map { (line, box) -> PageTextLine(line, box) },
                    ),
                ),
            ),
            imageWidth = IMAGE_WIDTH,
            imageHeight = IMAGE_HEIGHT,
            sourceUpdatedAtMillis = updatedAt,
            recognizedAtMillis = updatedAt,
            kind = null,
        )
    }

    private fun render(file: File, pageIndex: Int): Bitmap =
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                renderer.openPage(pageIndex).use { page ->
                    Bitmap.createBitmap(page.width * 2, page.height * 2, Bitmap.Config.ARGB_8888).also { bitmap ->
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    }
                }
            }
        }

    @RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
    private fun openPdfium(file: File, password: String? = null): PdfRenderer {
        val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        return if (password == null) {
            PdfRenderer(descriptor)
        } else {
            PdfRenderer(descriptor, LoadParams.Builder().setPassword(password).build())
        }
    }

    /** A normalized box on the page image in page points (Auto fit: the image fills the page). */
    private fun pointsOf(box: TextBox, pageWidth: Int, pageHeight: Int): RectF {
        val scale = minOf(pageWidth.toFloat() / IMAGE_WIDTH, pageHeight.toFloat() / IMAGE_HEIGHT)
        val left = (pageWidth - IMAGE_WIDTH * scale) / 2f
        val top = (pageHeight - IMAGE_HEIGHT * scale) / 2f
        return RectF(
            left + box.left * IMAGE_WIDTH * scale,
            top + box.top * IMAGE_HEIGHT * scale,
            left + box.right * IMAGE_WIDTH * scale,
            top + box.bottom * IMAGE_HEIGHT * scale,
        )
    }

    private companion object {
        const val TAG = "SearchablePdfTest"
        const val DOCUMENT_ID = "searchable-doc"
        const val IMAGE_WIDTH = 1_200
        const val IMAGE_HEIGHT = 1_600

        val LINES = listOf(
            "Invoice 2026" to TextBox(0.10f, 0.10f, 0.55f, 0.14f),
            "Total due 1,250.00" to TextBox(0.10f, 0.20f, 0.70f, 0.24f),
            "नमस्ते दुनिया" to TextBox(0.10f, 0.30f, 0.50f, 0.34f),
            "你好，世界" to TextBox(0.10f, 0.40f, 0.40f, 0.44f),
        )
        val SECOND_PAGE_LINE = TextBox(0.10f, 0.50f, 0.60f, 0.54f)
    }
}
