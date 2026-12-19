package `in`.c1ph3rj.scanly.feature.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.domain.model.BookExportLayout
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize
import `in`.c1ph3rj.scanly.domain.model.ScanMode

/** Everyday sizes first, so most choices need no scrolling; the rest keep their usual order. */
private val PageSizeChoices = listOf(
    PdfPageSize.FIT, PdfPageSize.A4, PdfPageSize.US_LETTER,
    PdfPageSize.LEGAL, PdfPageSize.A5, PdfPageSize.A3,
).let { common -> common + (PdfPageSize.entries - common.toSet()) }

private val LargestSidePoints = PdfPageSize.entries.maxOf { it.portraitHeightPoints ?: 0 }
private val PaperArtSize = 52.dp
private val LayoutIconSize = 36.dp

/** One way to put an ordinary document's pages on sheets. */
private sealed interface PageLayoutChoice {
    data object Separate : PageLayoutChoice
    data class Card(val layout: IdCardExportLayout) : PageLayoutChoice
    data class Book(val layout: BookExportLayout) : PageLayoutChoice
}

/**
 * Paper size, plus the ID card and book layouts for documents that have no row of their own for
 * them. Choices apply at once and the sheet stays open, because layout and size go together.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfPageSizeSheet(
    options: PdfExportOptions,
    pageArrangements: List<ScanMode>,
    hasIdCardPages: Boolean,
    onOptionsChanged: (PdfExportOptions) -> Unit,
    onDismiss: () -> Unit,
) {
    val arrangement = options.arrangePagesAs.takeIf { it in pageArrangements }
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = { MaterialTheme.colorScheme.surface },
    ) {
        ScanlySheetContent {
            Text(
                stringResource(R.string.export_share_page_size),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Column(
                Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (pageArrangements.isNotEmpty()) {
                    SectionLabel(stringResource(R.string.pdf_export_page_layout))
                    PageLayoutChoices(options, arrangement, pageArrangements, onOptionsChanged)
                    SectionLabel(stringResource(R.string.pdf_export_paper_size), Modifier.padding(top = 8.dp))
                }
                val idCopy = options.idCardLayout == IdCardExportLayout.ID_COPY &&
                    (hasIdCardPages || arrangement == ScanMode.ID_CARD)
                TileGrid(PageSizeChoices) { size, modifier ->
                    val description = when {
                        size != PdfPageSize.FIT -> size.dimensionsLabelRes
                        idCopy -> R.string.id_card_copy_auto_fit_detail
                        // Two pages on one sheet have no scan to match, so Auto fit prints on A4.
                        arrangement != null -> R.string.pdf_page_size_a4
                        else -> size.dimensionsLabelRes
                    }
                    val selected = size == options.pageSize
                    ExportChoiceTile(selected, { onOptionsChanged(options.copy(pageSize = size)) }, modifier) {
                        PaperArt(size, selected)
                        TileText(stringResource(size.labelRes), stringResource(description), selected)
                    }
                }
            }
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = MaterialTheme.shapes.large,
            ) {
                Text(stringResource(R.string.camera_capture_chrome_done), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun PageLayoutChoices(
    options: PdfExportOptions,
    arrangement: ScanMode?,
    pageArrangements: List<ScanMode>,
    onOptionsChanged: (PdfExportOptions) -> Unit,
) {
    val choices = buildList {
        add(PageLayoutChoice.Separate)
        if (ScanMode.ID_CARD in pageArrangements) {
            add(PageLayoutChoice.Card(IdCardExportLayout.LARGE_COPY))
            add(PageLayoutChoice.Card(IdCardExportLayout.ID_COPY))
        }
        if (ScanMode.BOOK in pageArrangements) {
            add(PageLayoutChoice.Book(BookExportLayout.SIDE_BY_SIDE))
            add(PageLayoutChoice.Book(BookExportLayout.STACKED))
        }
    }
    val current = when (arrangement) {
        ScanMode.ID_CARD -> PageLayoutChoice.Card(options.idCardLayout)
        ScanMode.BOOK -> PageLayoutChoice.Book(options.bookLayout)
        else -> PageLayoutChoice.Separate
    }
    TileGrid(choices) { choice, modifier ->
        val selected = choice == current
        ExportChoiceTile(
            selected = selected,
            onClick = {
                onOptionsChanged(
                    when (choice) {
                        PageLayoutChoice.Separate -> options.copy(arrangePagesAs = ScanMode.DOCUMENT)
                        is PageLayoutChoice.Card ->
                            options.copy(arrangePagesAs = ScanMode.ID_CARD, idCardLayout = choice.layout)
                        is PageLayoutChoice.Book ->
                            options.copy(arrangePagesAs = ScanMode.BOOK, bookLayout = choice.layout)
                    },
                )
            },
            modifier = modifier,
        ) {
            when (choice) {
                PageLayoutChoice.Separate -> {
                    IdCardLayoutIcon(IdCardExportLayout.SEPARATE_PAGES, iconSize = LayoutIconSize)
                    TileText(stringResource(R.string.id_card_export_separate_pages), null, selected)
                }
                is PageLayoutChoice.Card -> {
                    IdCardLayoutIcon(choice.layout, options.pageSize, LayoutIconSize)
                    TileText(stringResource(choice.layout.labelRes), stringResource(R.string.scan_mode_id_card), selected)
                }
                is PageLayoutChoice.Book -> {
                    BookLayoutIcon(choice.layout, LayoutIconSize)
                    TileText(stringResource(choice.layout.labelRes), stringResource(R.string.scan_mode_book), selected)
                }
            }
        }
    }
}

@Composable
private fun TileText(title: String, detail: String?, selected: Boolean) {
    Text(
        title,
        style = MaterialTheme.typography.labelLarge,
        textAlign = TextAlign.Center,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
    if (detail != null) {
        Text(
            detail,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Equal tiles in as many columns as the width and text size allow. */
@Composable
private fun <T> TileGrid(choices: List<T>, tile: @Composable (choice: T, modifier: Modifier) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = when {
            maxWidth < 310.dp || LocalDensity.current.fontScale >= 1.45f -> 2
            maxWidth < 520.dp -> 3
            else -> 5
        }
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            choices.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { tile(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** The paper drawn to scale, so sizes can be compared at a glance. */
@Composable
private fun PaperArt(size: PdfPageSize, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val outline = if (selected) colors.primary else colors.onSurfaceVariant
    val paper = colors.surface
    Box(Modifier.size(PaperArtSize), contentAlignment = Alignment.Center) {
        val width = size.portraitWidthPoints
        val height = size.portraitHeightPoints
        if (width == null || height == null) {
            Icon(painterResource(R.drawable.ic_export_page_size), null, Modifier.size(LayoutIconSize), tint = outline)
        } else {
            Canvas(Modifier.size(PaperArtSize)) {
                val stroke = 1.5.dp.toPx()
                val scale = (this.size.height - stroke) / LargestSidePoints
                val sheet = Size(width * scale, height * scale)
                val origin = Offset((this.size.width - sheet.width) / 2, (this.size.height - sheet.height) / 2)
                drawRect(paper, origin, sheet)
                drawRect(outline, origin, sheet, style = Stroke(stroke))
            }
        }
    }
}
