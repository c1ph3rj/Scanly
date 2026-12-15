package `in`.c1ph3rj.scanly.data.export

import `in`.c1ph3rj.scanly.data.local.db.entity.ScanPageEntity
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.AccessPermission
import com.tom_roush.pdfbox.pdmodel.encryption.StandardProtectionPolicy
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.qualifiers.ApplicationContext
import `in`.c1ph3rj.scanly.core.common.DocumentPresentationFormatter
import `in`.c1ph3rj.scanly.core.common.ScanlyDispatchers
import `in`.c1ph3rj.scanly.core.common.ScanlyError
import `in`.c1ph3rj.scanly.core.common.ScanlyResult
import `in`.c1ph3rj.scanly.data.local.db.dao.DocumentDao
import `in`.c1ph3rj.scanly.data.local.db.dao.DocumentGroupDao
import `in`.c1ph3rj.scanly.data.local.db.dao.PageTextDao
import `in`.c1ph3rj.scanly.data.local.db.dao.ScanPageDao
import `in`.c1ph3rj.scanly.data.text.PageTextLayoutCodec
import `in`.c1ph3rj.scanly.domain.model.ExportArtifact
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageNumber
import `in`.c1ph3rj.scanly.domain.model.ShareArtifact
import `in`.c1ph3rj.scanly.domain.model.validationError
import `in`.c1ph3rj.scanly.domain.repository.DocumentExportRepository
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.min
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString

@Singleton
class DefaultDocumentExportRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val documentDao: DocumentDao,
    private val documentGroupDao: DocumentGroupDao,
    private val scanPageDao: ScanPageDao,
    private val pageTextDao: PageTextDao,
    private val dispatchers: ScanlyDispatchers,
) : DocumentExportRepository {

    // ─── Single-document exports ────────────────────────────────────────────────

    override suspend fun exportPdf(
        documentId: String,
        options: PdfExportOptions,
    ): ScanlyResult<ExportArtifact> =
        withContext(dispatchers.io) {
            runCatching {
                val exportInput = loadExportInput(documentId, withText = options.searchableText)
                val exportDirectory = ensureFreshExportDirectory(documentId)
                val fileName = "${exportInput.fileStem}.pdf"
                val outputFile = File(exportDirectory, fileName)
                writePdf(outputFile, exportInput.pages, options)
                ExportArtifact(
                    filePath = outputFile.absolutePath,
                    fileName = fileName,
                    mimeType = pdfMimeType,
                )
            }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_export_pdf))
        }

    override suspend fun preparePdfShare(
        documentId: String,
        options: PdfExportOptions,
    ): ScanlyResult<ShareArtifact> = withContext(dispatchers.io) {
        runCatching {
            val exportInput = loadExportInput(documentId, withText = options.searchableText)
            val exportDirectory = ensureFreshExportDirectory(documentId)
            val outputFile = File(exportDirectory, "${exportInput.fileStem}.pdf")
            writePdf(outputFile, exportInput.pages, options)
            ShareArtifact(
                mimeType = pdfMimeType,
                title = exportInput.documentTitle,
                filePaths = listOf(outputFile.absolutePath),
            )
        }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_prepare_pdf_share))
    }

    override suspend fun exportImageArchive(documentId: String): ScanlyResult<ExportArtifact> =
        withContext(dispatchers.io) {
            runCatching {
                val exportInput = loadExportInput(documentId)
                val exportDirectory = ensureFreshExportDirectory(documentId)
                val fileName = "${exportInput.fileStem}_images.zip"
                val outputFile = File(exportDirectory, fileName)
                writeImageArchive(
                    outputFile = outputFile,
                    fileStem = exportInput.fileStem,
                    pageImagePaths = exportInput.pageImagePaths,
                )
                ExportArtifact(
                    filePath = outputFile.absolutePath,
                    fileName = fileName,
                    mimeType = zipMimeType,
                )
            }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_export_images))
        }

    override suspend fun prepareImageShare(documentId: String): ScanlyResult<ShareArtifact> =
        withContext(dispatchers.io) {
            runCatching {
                val exportInput = loadExportInput(documentId)
                ShareArtifact(
                    mimeType = imageMimeType,
                    title = exportInput.documentTitle,
                    filePaths = exportInput.pageImagePaths,
                )
            }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_prepare_images_for))
        }

    // ─── Group exports ──────────────────────────────────────────────────────────

    override suspend fun exportGroupAsSinglePdf(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (current: Int, total: Int) -> Unit,
    ): ScanlyResult<ExportArtifact> = withContext(dispatchers.io) {
        runCatching {
            val output = buildGroupSinglePdf(groupId, options, onProgress)
            ExportArtifact(
                filePath = output.file.absolutePath,
                fileName = output.file.name,
                mimeType = pdfMimeType,
            )
        }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_export_group_as_2))
    }

    override suspend fun exportGroupAsZippedPdfs(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (currentDoc: Int, totalDocs: Int) -> Unit,
    ): ScanlyResult<ExportArtifact> = withContext(dispatchers.io) {
        runCatching {
            val output = buildGroupZippedPdfs(groupId, options, onProgress)
            ExportArtifact(
                filePath = output.file.absolutePath,
                fileName = output.file.name,
                mimeType = zipMimeType,
            )
        }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_export_group_as))
    }

    override suspend fun prepareGroupSinglePdfShare(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (current: Int, total: Int) -> Unit,
    ): ScanlyResult<ShareArtifact> = withContext(dispatchers.io) {
        runCatching {
            val output = buildGroupSinglePdf(groupId, options, onProgress)
            ShareArtifact(
                mimeType = pdfMimeType,
                title = output.title,
                filePaths = listOf(output.file.absolutePath),
            )
        }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_prepare_group_pdf))
    }

    override suspend fun prepareGroupZippedPdfsShare(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (currentDoc: Int, totalDocs: Int) -> Unit,
    ): ScanlyResult<ShareArtifact> = withContext(dispatchers.io) {
        runCatching {
            val output = buildGroupZippedPdfs(groupId, options, onProgress)
            ShareArtifact(
                mimeType = zipMimeType,
                title = output.title,
                filePaths = listOf(output.file.absolutePath),
            )
        }.toScanlyResult(appString(R.string.default_document_export_repository_could_not_prepare_group_zip))
    }

    private suspend fun buildGroupSinglePdf(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (current: Int, total: Int) -> Unit,
    ): GroupExportOutput {
        val group = documentGroupDao.getGroup(groupId) ?: error(appString(R.string.error_group_not_found))
        val documents = documentDao.getDocumentsByGroup(groupId)
        if (documents.isEmpty()) error(appString(R.string.error_no_documents_in_group))

        // Collect all page image paths across all documents in title order
        val allPagePaths = documents.flatMap { doc ->
            val pages = scanPageDao.getPages(doc.id)
            val texts = if (options.searchableText) searchableTexts(doc.id, pages) else emptyMap()
            pages.map { page ->
                page.toExportSource(texts) ?: error(appString(R.string.error_could_not_read_the_page_image))
            }
        }
        if (allPagePaths.isEmpty()) error(appString(R.string.error_no_pages_available_to_export))

        val exportDir = ensureFreshGroupExportDirectory(groupId)
        val fileStem = DocumentPresentationFormatter.safeFileStem(group.title)
        val outputFile = File(exportDir, "$fileStem.pdf")

        writePdfWithProgress(outputFile, allPagePaths, options, onProgress)

        return GroupExportOutput(file = outputFile, title = group.title)
    }

    private suspend fun buildGroupZippedPdfs(
        groupId: String,
        options: PdfExportOptions,
        onProgress: (currentDoc: Int, totalDocs: Int) -> Unit,
    ): GroupExportOutput {
        val group = documentGroupDao.getGroup(groupId) ?: error(appString(R.string.error_group_not_found))
        val documents = documentDao.getDocumentsByGroup(groupId)
        if (documents.isEmpty()) error(appString(R.string.error_no_documents_in_group))

        val exportDir = ensureFreshGroupExportDirectory(groupId)
        val groupFileStem = DocumentPresentationFormatter.safeFileStem(group.title)
        val zipFile = File(exportDir, "${groupFileStem}_documents.zip")
        val tempPdfFiles = mutableListOf<File>()
        // File stems drop case and punctuation (and non-Latin titles become "untitled"), so two
        // documents can share one; a duplicate ZIP entry would fail the whole export.
        val usedStems = mutableSetOf<String>()
        var bundledDocuments = 0

        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zipOut ->
                documents.forEachIndexed { index, doc ->
                    onProgress(index + 1, documents.size)
                    val pages = scanPageDao.getPages(doc.id)
                    val texts = if (options.searchableText) searchableTexts(doc.id, pages) else emptyMap()
                    val pageSources = pages.mapNotNull { page -> page.toExportSource(texts) }
                    if (pageSources.isEmpty()) return@forEachIndexed

                    val docFileStem = uniqueStem(DocumentPresentationFormatter.safeFileStem(doc.title), usedStems)
                    val tempPdf = File(exportDir, "$docFileStem.pdf")
                    tempPdfFiles.add(tempPdf)
                    writePdf(tempPdf, pageSources, options)

                    zipOut.putNextEntry(ZipEntry("$docFileStem.pdf"))
                    tempPdf.inputStream().use { it.copyTo(zipOut) }
                    zipOut.closeEntry()
                    bundledDocuments++
                }
            }
        } finally {
            tempPdfFiles.forEach { it.delete() }
        }

        if (bundledDocuments == 0) error(appString(R.string.error_no_pages_available_to_export))

        return GroupExportOutput(file = zipFile, title = group.title)
    }

    // ─── Private helpers ────────────────────────────────────────────────────────

    /** Returns [stem], or `stem_2`, `stem_3`, … when it is already in [used]; records the result. */
    private fun uniqueStem(stem: String, used: MutableSet<String>): String {
        var candidate = stem
        var suffix = 2
        while (!used.add(candidate)) {
            candidate = "${stem}_$suffix"
            suffix++
        }
        return candidate
    }

    private suspend fun loadExportInput(documentId: String, withText: Boolean = false): ExportInput {
        val document = documentDao.getDocument(documentId) ?: error(appString(R.string.error_document_not_found))
        val pages = scanPageDao.getPages(documentId)
        val texts = if (withText) searchableTexts(documentId, pages) else emptyMap()
        val pageSources = pages.map { page ->
            page.toExportSource(texts) ?: error(appString(R.string.error_could_not_read_the_page_image))
        }
        if (pageSources.isEmpty()) error(appString(R.string.error_no_pages_available_to_export))
        return ExportInput(
            documentTitle = document.title,
            fileStem = DocumentPresentationFormatter.safeFileStem(document.title),
            pages = pageSources,
        )
    }

    /**
     * Text for a searchable PDF, by page id. Only text read from the page as it is now counts:
     * after a crop or rotation the old boxes would sit in the wrong place. Callers read stale
     * pages first (see `ReadTextForSearchablePdfUseCase`), so normally every page is current.
     */
    private suspend fun searchableTexts(
        documentId: String,
        pages: List<ScanPageEntity>,
    ): Map<String, SearchablePageText> {
        val pageVersions = pages.associate { page -> page.id to page.updatedAtMillis }
        return pageTextDao.getDocumentTexts(documentId)
            .filter { row -> pageVersions[row.pageId] == row.sourceUpdatedAtMillis }
            .mapNotNull { row ->
                SearchableTextPlanner.plan(
                    blocks = PageTextLayoutCodec.decode(row.blocksJson),
                    userText = row.userText,
                    imageWidth = row.imageWidth,
                    imageHeight = row.imageHeight,
                )?.let { text -> row.pageId to text }
            }
            .toMap()
    }

    private fun ScanPageEntity.toExportSource(texts: Map<String, SearchablePageText> = emptyMap()): ExportPageSource? {
        val path = processedImagePath ?: rawImagePath ?: return null
        val isIdCard = ScanMode.fromStorage(scanMode) == ScanMode.ID_CARD
        return ExportPageSource(
            imagePath = path,
            idCardPairId = idCardPairId?.takeIf { isIdCard },
            idCardSide = IdCardSide.fromStorage(idCardSide)?.takeIf { isIdCard },
            text = texts[id],
            bookDocumentId = documentId.takeIf { ScanMode.fromStorage(scanMode) == ScanMode.BOOK },
        )
    }

    private fun ensureFreshExportDirectory(documentId: String): File =
        ensureDirectory("exports/$documentId")

    private fun ensureFreshGroupExportDirectory(groupId: String): File =
        ensureDirectory("exports/group_$groupId")

    private fun ensureDirectory(relativePath: String): File {
        val directory = File(context.cacheDir, relativePath)
        if (directory.exists()) directory.deleteRecursively()
        if (!directory.mkdirs()) error(appString(R.string.error_could_not_create_export_directory))
        return directory
    }

    private fun writePdf(
        outputFile: File,
        pages: List<ExportPageSource>,
        options: PdfExportOptions,
    ) = writePdfWithProgress(outputFile, pages, options, onProgress = null)

    private fun writePdfWithProgress(
        outputFile: File,
        pages: List<ExportPageSource>,
        options: PdfExportOptions,
        onProgress: ((current: Int, total: Int) -> Unit)?,
    ) {
        options.validationError()?.let(::error)
        val sheets = PdfSheetPlanner.plan(pages, options.idCardLayout, options.bookLayout)
        // Keyed by image: sheets only carry paths, and a path is one page's image.
        val textByImage = if (options.searchableText) {
            pages.mapNotNull { page -> page.text?.let { page.imagePath to it } }.toMap()
        } else {
            emptyMap()
        }
        val password = options.password
        if (password == null && textByImage.isEmpty()) {
            writeImagePdf(outputFile, sheets, options, textByImage, onProgress)
            return
        }

        val plainPdf = File(
            checkNotNull(outputFile.parentFile),
            ".${outputFile.nameWithoutExtension}-${UUID.randomUUID()}.tmp.pdf",
        )
        try {
            val textLayers = writeImagePdf(plainPdf, sheets, options, textByImage, onProgress)
            finishPdf(plainPdf, outputFile, textLayers, password)
        } finally {
            plainPdf.delete()
        }
    }

    /**
     * Draws every sheet into [outputFile] with Android's PDF writer and returns, per page, where
     * its text goes (empty for pages without text). The text itself is added by [finishPdf].
     */
    private fun writeImagePdf(
        outputFile: File,
        sheets: List<PdfSheet>,
        options: PdfExportOptions,
        textByImage: Map<String, SearchablePageText>,
        onProgress: ((current: Int, total: Int) -> Unit)?,
    ): List<List<PlacedTextLine>> {
        val pdfDocument = PdfDocument()
        val backgroundPaint = Paint().apply { color = Color.WHITE }
        val textLayers = mutableListOf<List<PlacedTextLine>>()

        try {
            sheets.forEachIndexed { index, sheet ->
                val imagePath = when (sheet) {
                    is PdfSheet.Single -> sheet.imagePath
                    is PdfSheet.Combined -> {
                        textLayers.add(
                            writeCombinedSheet(pdfDocument, sheet.imagePaths, sheet is PdfSheet.Book, index + 1, options, backgroundPaint, textByImage),
                        )
                        onProgress?.invoke(index + 1, sheets.size)
                        return@forEachIndexed
                    }
                }
                val bitmap = decodeBitmapForExport(imagePath)
                    ?: error(appString(R.string.error_could_not_read_the_page_image))
                val pageLayout = PdfPageLayoutResolver.resolve(bitmap.width, bitmap.height, options)
                val pageInfo = PdfDocument.PageInfo.Builder(
                    pageLayout.pageWidthPoints,
                    pageLayout.pageHeightPoints,
                    index + 1,
                ).create()
                val page = pdfDocument.startPage(pageInfo)
                try {
                    val canvas = page.canvas
                    canvas.drawRect(
                        0f,
                        0f,
                        pageLayout.pageWidthPoints.toFloat(),
                        pageLayout.pageHeightPoints.toFloat(),
                        backgroundPaint,
                    )
                    val destRect = fitRect(
                        sourceWidth = bitmap.width.toFloat(),
                        sourceHeight = bitmap.height.toFloat(),
                        targetWidth = pageLayout.contentWidthPoints.toFloat(),
                        targetHeight = pageLayout.contentHeightPoints.toFloat(),
                    ).apply {
                        offset(
                            pageLayout.marginPoints.toFloat(),
                            pageLayout.marginPoints.toFloat(),
                        )
                    }
                    canvas.drawBitmap(bitmap, null, destRect, null)
                    drawPageNumber(
                        canvas = canvas,
                        pageNumber = index + 1,
                        placement = options.pageNumber,
                        pageLayout = pageLayout,
                    )
                    textLayers.add(
                        textByImage[imagePath]?.let { text ->
                            SearchableTextPlanner.place(
                                lines = text.linesFor(bitmap.width.toFloat() / bitmap.height),
                                target = PointRect(destRect.left, destRect.top, destRect.width(), destRect.height()),
                            )
                        }.orEmpty(),
                    )
                } finally {
                    pdfDocument.finishPage(page)
                    bitmap.recycle()
                }
                onProgress?.invoke(index + 1, sheets.size)
            }

            outputFile.outputStream().use { pdfDocument.writeTo(it) }
        } finally {
            pdfDocument.close()
        }
        return textLayers
    }

    /**
     * One sheet of card sides or consecutive book pages.
     * @return where each side's text goes on the page.
     */
    private fun writeCombinedSheet(
        pdfDocument: PdfDocument,
        paths: List<String>,
        book: Boolean,
        pageNumber: Int,
        options: PdfExportOptions,
        backgroundPaint: Paint,
        textByImage: Map<String, SearchablePageText>,
    ): List<PlacedTextLine> {
        val sizes = paths.map { path ->
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error(appString(R.string.error_could_not_read_the_page_image))
            }
            bounds.outWidth to bounds.outHeight
        }
        val margins = PdfPageLayoutResolver.resolve(1, 1, options)
        val placement = if (book || options.idCardLayout == IdCardExportLayout.LARGE_COPY) {
            PairedScanLayout.place(sizes, options, book)
        } else IdCardCopyLayout.place(
            imageSizes = sizes,
            options = options,
            marginPoints = margins.marginPoints,
            footerPoints = margins.footerPoints,
        )
        val pageInfo = PdfDocument.PageInfo.Builder(
            placement.pageWidthPoints,
            placement.pageHeightPoints,
            pageNumber,
        ).create()
        val page = pdfDocument.startPage(pageInfo)
        try {
            val canvas = page.canvas
            canvas.drawRect(
                0f,
                0f,
                placement.pageWidthPoints.toFloat(),
                placement.pageHeightPoints.toFloat(),
                backgroundPaint,
            )
            val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
            // Decode one scan at a time, even for full-resolution book pages.
            paths.zip(placement.cards).forEach { (path, slot) ->
                val bitmap = decodeBitmapForExport(path)
                    ?: error(appString(R.string.error_could_not_read_the_page_image))
                try {
                    canvas.drawBitmap(
                        bitmap, null, RectF(slot.left, slot.top, slot.left + slot.width, slot.top + slot.height),
                        bitmapPaint,
                    )
                } finally {
                    bitmap.recycle()
                }
            }
            drawPageNumber(
                canvas = canvas,
                pageNumber = pageNumber,
                placement = options.pageNumber,
                pageLayout = PdfPageLayout(
                    pageWidthPoints = placement.pageWidthPoints,
                    pageHeightPoints = placement.pageHeightPoints,
                    marginPoints = margins.marginPoints,
                    footerPoints = margins.footerPoints,
                ),
            )
        } finally {
            pdfDocument.finishPage(page)
        }
        return paths.indices.flatMap { side ->
            val text = textByImage[paths[side]] ?: return@flatMap emptyList()
            val (width, height) = sizes[side]
            SearchableTextPlanner.place(
                lines = text.linesFor(width.toFloat() / height),
                target = placement.cards[side],
            )
        }
    }

    private fun drawPageNumber(
        canvas: android.graphics.Canvas,
        pageNumber: Int,
        placement: PdfPageNumber,
        pageLayout: PdfPageLayout,
    ) {
        if (placement == PdfPageNumber.NONE) return

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = PageNumberTextSizePoints
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
            textAlign = when (placement) {
                PdfPageNumber.BOTTOM_LEFT -> Paint.Align.LEFT
                PdfPageNumber.BOTTOM_CENTER -> Paint.Align.CENTER
                PdfPageNumber.BOTTOM_RIGHT -> Paint.Align.RIGHT
                PdfPageNumber.NONE -> Paint.Align.LEFT
            }
        }
        val horizontalInset = maxOf(pageLayout.marginPoints, PageNumberHorizontalInsetPoints).toFloat()
        val x = when (placement) {
            PdfPageNumber.BOTTOM_LEFT -> horizontalInset
            PdfPageNumber.BOTTOM_CENTER -> pageLayout.pageWidthPoints / 2f
            PdfPageNumber.BOTTOM_RIGHT -> pageLayout.pageWidthPoints - horizontalInset
            PdfPageNumber.NONE -> return
        }
        val baseline = pageLayout.pageHeightPoints - pageLayout.marginPoints - PageNumberBaselineInsetPoints
        canvas.drawText(pageNumber.toString(), x, baseline, paint)
    }

    /**
     * Turns the image-only [plainPdf] into [outputFile]: adds the invisible text of
     * [textLayers] (one entry per page) and, with a [password], encrypts it. A text layer that
     * cannot be written never costs the user the export: the PDF is saved without it instead.
     */
    private fun finishPdf(
        plainPdf: File,
        outputFile: File,
        textLayers: List<List<PlacedTextLine>>,
        password: String?,
    ) {
        if (outputFile.exists() && !outputFile.delete()) {
            error(appString(R.string.error_could_not_replace_existing_pdf))
        }
        val hasText = textLayers.any { it.isNotEmpty() }
        if (password == null && !hasText) {
            plainPdf.copyTo(outputFile)
            return
        }
        PDFBoxResourceLoader.init(context.applicationContext)
        if (hasText) {
            try {
                savePdf(plainPdf, outputFile, textLayers, password)
                return
            } catch (exception: Exception) {
                Log.w(TAG, "Could not add the searchable text layer; saving the PDF without it", exception)
                outputFile.delete()
            }
        }
        savePdf(plainPdf, outputFile, textLayers = emptyList(), password = password)
    }

    private fun savePdf(
        plainPdf: File,
        outputFile: File,
        textLayers: List<List<PlacedTextLine>>,
        password: String?,
    ) {
        PDDocument.load(plainPdf, MemoryUsageSetting.setupMixed(PdfScratchMemoryBytes)).use { document ->
            if (textLayers.isNotEmpty()) {
                val textLayerWriter = PdfTextLayerWriter(document)
                textLayers.forEachIndexed { pageIndex, lines ->
                    if (lines.isNotEmpty() && pageIndex < document.numberOfPages) {
                        textLayerWriter.addTextLayer(document.getPage(pageIndex), lines)
                    }
                }
            }
            if (password != null) {
                val policy = StandardProtectionPolicy(
                    UUID.randomUUID().toString(),
                    password,
                    AccessPermission(),
                ).apply {
                    encryptionKeyLength = PdfEncryptionKeyLengthBits
                    setPreferAES(true)
                }
                document.protect(policy)
            }
            document.save(outputFile)
        }
    }

    private fun writeImageArchive(
        outputFile: File,
        fileStem: String,
        pageImagePaths: List<String>,
    ) {
        ZipOutputStream(FileOutputStream(outputFile)).use { zipOut ->
            pageImagePaths.forEachIndexed { index, imagePath ->
                val sourceFile = File(imagePath)
                if (!sourceFile.exists()) return@forEachIndexed
                zipOut.putNextEntry(ZipEntry("${fileStem}_p${index + 1}.jpg"))
                sourceFile.inputStream().use { it.copyTo(zipOut) }
                zipOut.closeEntry()
            }
        }
    }

    private fun decodeBitmapForExport(path: String): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        return BitmapFactory.decodeFile(
            path,
            BitmapFactory.Options().apply {
                inSampleSize = calculateSampleSize(bounds.outWidth, bounds.outHeight, maxExportBitmapDimension)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            },
        )
    }

    private fun calculateSampleSize(width: Int, height: Int, maxDimension: Int): Int {
        var sampleSize = 1
        var w = width
        var h = height
        while (w > maxDimension || h > maxDimension) {
            w /= 2; h /= 2; sampleSize *= 2
        }
        return sampleSize.coerceAtLeast(1)
    }

    private fun fitRect(
        sourceWidth: Float,
        sourceHeight: Float,
        targetWidth: Float,
        targetHeight: Float,
    ): RectF {
        val scale = min(targetWidth / sourceWidth, targetHeight / sourceHeight)
        val scaledWidth = sourceWidth * scale
        val scaledHeight = sourceHeight * scale
        val left = (targetWidth - scaledWidth) / 2f
        val top = (targetHeight - scaledHeight) / 2f
        return RectF(left, top, left + scaledWidth, top + scaledHeight)
    }

    private fun <T> Result<T>.toScanlyResult(fallbackMessage: String): ScanlyResult<T> =
        fold(
            onSuccess = { ScanlyResult.Success(it) },
            onFailure = {
                ScanlyResult.Failure(ScanlyError(message = it.message ?: fallbackMessage, cause = it))
            },
        )

    private data class ExportInput(
        val documentTitle: String,
        val fileStem: String,
        val pages: List<ExportPageSource>,
    ) {
        val pageImagePaths: List<String> get() = pages.map { it.imagePath }
    }

    private data class GroupExportOutput(
        val file: File,
        val title: String,
    )

    private companion object {
        const val TAG = "DocumentExport"
        const val maxExportBitmapDimension = 2400

        /** PDFBox keeps this much of a re-saved PDF in memory and spills the rest to a temp file. */
        const val PdfScratchMemoryBytes = 16L * 1024 * 1024
        const val pdfMimeType = "application/pdf"
        const val zipMimeType = "application/zip"
        const val imageMimeType = "image/jpeg"
        const val PageNumberTextSizePoints = 11f
        const val PageNumberHorizontalInsetPoints = 18
        const val PageNumberBaselineInsetPoints = 8f
        const val PdfEncryptionKeyLengthBits = 256
    }
}
