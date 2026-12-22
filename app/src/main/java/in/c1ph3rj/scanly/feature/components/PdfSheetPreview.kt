package `in`.c1ph3rj.scanly.feature.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import `in`.c1ph3rj.scanly.core.common.runCatchingCancellable
import `in`.c1ph3rj.scanly.data.export.PdfSheet
import `in`.c1ph3rj.scanly.data.export.PdfSheetPlanner
import `in`.c1ph3rj.scanly.data.export.toExportPageSource
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageNumber
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** An exact size that may be larger than the slot, still placed from the slot's top left corner. */
private fun Modifier.requiredSizeAtTopLeft(width: Dp, height: Dp): Modifier =
    wrapContentSize(AbsoluteAlignment.TopLeft, unbounded = true).requiredSize(width, height)

/** What the export of some pages will contain, from the same plan the export uses. */
internal class PdfSheetsPreview(
    val sheetCount: Int,
    /** The first sheet when it combines several images (cards, book spread) or matches margins; else null. */
    val firstSheet: PdfSheet.Combined?,
    /** Image path to the page's last change, so edited pages are not drawn from a stale cache. */
    val revisions: Map<String, Long>,
)

/** Null until the images' sizes have been read, or when one cannot be read. */
@Composable
internal fun rememberPdfSheetsPreview(pages: List<ScanPage>, options: PdfExportOptions): State<PdfSheetsPreview?> {
    // The password does not change the layout; leave it out so typing one does not plan again.
    val layout = options.copy(password = null)
    return produceState<PdfSheetsPreview?>(initialValue = null, pages, layout) {
        value = withContext(Dispatchers.IO) {
            runCatchingCancellable {
                val sheets = PdfSheetPlanner.plan(pages.mapNotNull(ScanPage::toExportPageSource), layout, imageSize = ::imageSize)
                PdfSheetsPreview(
                    sheetCount = sheets.size,
                    firstSheet = sheets.firstOrNull() as? PdfSheet.Combined,
                    revisions = pages.mapNotNull { page ->
                        page.toExportPageSource()?.let { it.imagePath to page.updatedAtMillis }
                    }.toMap(),
                )
            }.getOrNull()
        }
    }
}

private fun imageSize(path: String): Pair<Int, Int> {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    check(bounds.outWidth > 0 && bounds.outHeight > 0) { "Unreadable image." }
    return bounds.outWidth to bounds.outHeight
}

/** Draws [sheet] to scale inside the given space: white paper with each image where it prints. */
@Composable
internal fun CombinedSheetPreview(
    sheet: PdfSheet.Combined,
    revisions: Map<String, Long>,
    pageNumber: PdfPageNumber,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val placement = sheet.placement
        val pointScale = min(maxWidth / placement.pageWidthPoints, maxHeight / placement.pageHeightPoints)
        Box(
            Modifier
                .size(pointScale * placement.pageWidthPoints, pointScale * placement.pageHeightPoints)
                .background(Color.White),
        ) {
            sheet.imagePaths.forEachIndexed { index, path ->
                val slot = placement.cards[index]
                val image = sheet.imageRect(index)
                val match = sheet.matches[index]
                Box(
                    Modifier
                        .absoluteOffset(pointScale * slot.left, pointScale * slot.top)
                        .size(pointScale * slot.width, pointScale * slot.height)
                        .then(if (match != null) Modifier.clipToBounds().background(Color(match.paperColor)) else Modifier),
                ) {
                    CachedThumbnail(
                        thumbnailPath = path,
                        title = "",
                        contentRevision = revisions[path] ?: 0L,
                        modifier = Modifier
                            .absoluteOffset(pointScale * (image.left - slot.left), pointScale * (image.top - slot.top))
                            .requiredSizeAtTopLeft(pointScale * image.width, pointScale * image.height),
                        shape = RectangleShape,
                        contentScale = ContentScale.FillBounds,
                        placeholderIcon = null,
                        containerColor = Color.LightGray,
                    )
                }
            }
            val corner = when (pageNumber) {
                PdfPageNumber.NONE -> null
                PdfPageNumber.BOTTOM_LEFT -> AbsoluteAlignment.BottomLeft
                PdfPageNumber.BOTTOM_CENTER -> Alignment.BottomCenter
                PdfPageNumber.BOTTOM_RIGHT -> AbsoluteAlignment.BottomRight
            }
            if (corner != null) {
                val size = with(LocalDensity.current) { 6.dp.toSp() }
                Text(
                    "1",
                    modifier = Modifier.align(corner).absolutePadding(left = 5.dp, right = 5.dp),
                    color = Color.DarkGray,
                    fontSize = size,
                    lineHeight = size,
                )
            }
        }
    }
}
