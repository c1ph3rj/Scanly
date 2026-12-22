package `in`.c1ph3rj.scanly.domain.model

import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.core.common.appString
import androidx.annotation.StringRes

enum class PdfPageOrientation(
    @param:StringRes val labelRes: Int,
) {
    AUTO(R.string.filter_customize_auto),
    PORTRAIT(R.string.pdf_page_orientation_portrait),
    LANDSCAPE(R.string.pdf_page_orientation_landscape),
    ;

    val label: String get() = appString(labelRes)
}

enum class PdfPageSize(
    @param:StringRes val labelRes: Int,
    @param:StringRes val dimensionsLabelRes: Int,
    internal val portraitWidthPoints: Int?,
    internal val portraitHeightPoints: Int?,
) {
    FIT(R.string.pdf_page_size_auto_fit, R.string.pdf_page_size_match_each_scan, null, null),
    A3(R.string.pdf_page_size_a3, R.string.pdf_page_size_29_7_42_0_cm, 842, 1_191),
    A4(R.string.pdf_page_size_a4, R.string.pdf_page_size_21_0_29_7_cm, 595, 842),
    A5(R.string.pdf_page_size_a5, R.string.pdf_page_size_14_8_21_0_cm, 420, 595),
    B4(R.string.pdf_page_size_b4, R.string.pdf_page_size_25_0_35_3_cm, 709, 1_001),
    B5(R.string.pdf_page_size_b5, R.string.pdf_page_size_17_6_25_0_cm, 499, 709),
    US_LETTER(R.string.pdf_page_size_letter, R.string.pdf_page_size_21_6_27_9_cm, 612, 792),
    TABLOID(R.string.pdf_page_size_tabloid, R.string.pdf_page_size_27_9_43_2_cm, 792, 1_224),
    LEGAL(R.string.pdf_page_size_legal, R.string.pdf_page_size_21_6_35_6_cm, 612, 1_008),
    EXECUTIVE(R.string.pdf_page_size_executive, R.string.pdf_page_size_18_4_26_7_cm, 522, 756),
    POSTCARD(R.string.pdf_page_size_postcard, R.string.pdf_page_size_10_0_14_8_cm, 283, 420),
    AMERICAN_FOOLSCAP(R.string.pdf_page_size_american_foolscap, R.string.pdf_page_size_21_6_33_0_cm, 612, 936),
    EUROPEAN_FOOLSCAP(R.string.pdf_page_size_european_foolscap, R.string.pdf_page_size_22_9_33_0_cm, 649, 936),
    ;

    val dimensionsLabel: String get() = appString(dimensionsLabelRes)


    val label: String get() = appString(labelRes)
}

enum class PdfPageMargin(
    @param:StringRes val labelRes: Int,
) {
    NONE(R.string.pdf_page_margin_no_margin),
    SMALL(R.string.pdf_watermark_small),
    LARGE(R.string.pdf_page_margin_big),
    ;

    val label: String get() = appString(labelRes)
}

enum class PdfPageNumber(
    @param:StringRes val labelRes: Int,
) {
    NONE(R.string.model_benchmark_none),
    BOTTOM_LEFT(R.string.page_crop_left),
    BOTTOM_CENTER(R.string.pdf_page_number_center),
    BOTTOM_RIGHT(R.string.page_crop_right),
    ;

    val label: String get() = appString(labelRes)
}

/** How the two sides of a scanned ID card go into a PDF. */
enum class IdCardExportLayout(
    @param:StringRes val labelRes: Int,
    @param:StringRes val descriptionRes: Int,
) {
    LARGE_COPY(R.string.id_large_copy, R.string.id_large_copy_detail),

    /** Each side on its own page, like any other scan. */
    SEPARATE_PAGES(R.string.id_card_export_separate_pages, R.string.id_card_export_separate_pages_description),

    /** Cards at their real size: one card per sheet cut to fit, or several on a paper size. */
    ID_COPY(R.string.id_card_export_id_copy, R.string.id_card_copy_real_size_detail),
}

enum class BookExportLayout(@param:StringRes val labelRes: Int) {
    SIDE_BY_SIDE(R.string.book_side_by_side),
    STACKED(R.string.book_stacked),
    SEPARATE_PAGES(R.string.id_card_export_separate_pages),
}

data class PdfExportOptions(
    val orientation: PdfPageOrientation = PdfPageOrientation.AUTO,
    val pageSize: PdfPageSize = PdfPageSize.FIT,
    val margin: PdfPageMargin = PdfPageMargin.NONE,
    val pageNumber: PdfPageNumber = PdfPageNumber.NONE,
    /** Null disables protection; a non-null value is used as the PDF open password. */
    val password: String? = null,
    /** Only affects documents with ID card pages. */
    val idCardLayout: IdCardExportLayout = IdCardExportLayout.SEPARATE_PAGES,
    /**
     * Lays each page's recognized text invisibly over its image, so PDF apps can search, select
     * and copy it. Pages look the same either way. Pages without up-to-date text are read first.
     */
    val searchableText: Boolean = true,
    val bookLayout: BookExportLayout = BookExportLayout.SEPARATE_PAGES,
    /**
     * Lets a document scanned in the ordinary mode use [idCardLayout] or [bookLayout], as if its
     * pages were the sides of one card or the pages of a book. See [pageArrangements].
     */
    val arrangePagesAs: ScanMode = ScanMode.DOCUMENT,
    /**
     * Gives similar pages the same shape and lines up their text, so margins do not jump from page
     * to page. Only the PDF changes; the saved pages stay as they are. ID cards are left alone.
     */
    val matchMargins: Boolean = false,
)

/**
 * What [PdfExportOptions.arrangePagesAs] can be for these pages besides [ScanMode.DOCUMENT]: an ID
 * card takes exactly two pages, a book two or more. Empty when any page was scanned as a card or
 * book, because those pages already follow their own layout option.
 */
internal fun pageArrangements(pages: List<ScanPage>): List<ScanMode> =
    if (pages.any { it.scanMode != ScanMode.DOCUMENT }) emptyList() else pageArrangements(pages.size)

internal fun pageArrangements(ordinaryPageCount: Int): List<ScanMode> = when {
    ordinaryPageCount < 2 -> emptyList()
    ordinaryPageCount == 2 -> listOf(ScanMode.ID_CARD, ScanMode.BOOK)
    else -> listOf(ScanMode.BOOK)
}

fun PdfExportOptions.validationError(): String? = when {
    password == null -> null
    password.isBlank() -> appString(R.string.pdf_export_options_enter_a_pdf_password)
    password.length < MinimumPdfPasswordLength ->
        appString(R.string.pdf_export_options_use_at_least_characters, MinimumPdfPasswordLength)
    password.length > MaximumPdfPasswordLength ->
        appString(R.string.pdf_export_options_use_no_more_than_characters, MaximumPdfPasswordLength)
    else -> null
}

/** What the PDF export screen starts with for [pages]; also used to share a document in one tap. */
internal fun defaultPdfExportOptions(pages: List<ScanPage>): PdfExportOptions = PdfExportOptions(
    idCardLayout = if (pages.any { it.scanMode == ScanMode.ID_CARD }) {
        IdCardExportLayout.LARGE_COPY
    } else {
        IdCardExportLayout.SEPARATE_PAGES
    },
    bookLayout = if (pages.any { it.scanMode == ScanMode.BOOK }) BookExportLayout.SIDE_BY_SIDE else BookExportLayout.SEPARATE_PAGES,
)

const val MinimumPdfPasswordLength = 4
const val MaximumPdfPasswordLength = 64

/**
 * Sheets these pages take, without reading their images. ID copy on a paper size packs several
 * cards per sheet, which depends on the cards' shapes: this is then the most it can take.
 */
internal fun PdfExportOptions.sheetCount(pages: List<ScanPage>): Int {
    if (arrangePagesAs in pageArrangements(pages)) {
        val combined = if (arrangePagesAs == ScanMode.ID_CARD) {
            idCardLayout != IdCardExportLayout.SEPARATE_PAGES
        } else {
            bookLayout != BookExportLayout.SEPARATE_PAGES
        }
        return if (combined) (pages.size + 1) / 2 else pages.size
    }
    val cards = mutableSetOf<String>()
    var pendingBook = false
    return pages.count { page ->
        if (page.scanMode == ScanMode.BOOK && bookLayout != BookExportLayout.SEPARATE_PAGES) {
            pendingBook = !pendingBook
            pendingBook
        } else {
            pendingBook = false
            page.scanMode != ScanMode.ID_CARD || idCardLayout == IdCardExportLayout.SEPARATE_PAGES ||
                page.idCardPairId == null || cards.add(page.idCardPairId)
        }
    }
}
