package `in`.c1ph3rj.scanly.feature.components

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R

/**
 * Share from a single page: that page as an image, or the whole document as one PDF. Only worth
 * showing when the document has more than one page; otherwise both are the same page.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharePageSheet(
    pageNumber: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onSharePage: () -> Unit,
    onShareDocument: () -> Unit,
) {
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = { MaterialTheme.colorScheme.surface },
    ) {
        ScanlySheetContent {
            Text(
                text = stringResource(R.string.document_detail_share_2),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
            )
            ExportActionRow(
                icon = Icons.Outlined.Image,
                title = stringResource(R.string.share_sheet_this_page),
                description = stringResource(
                    R.string.common_two_parts,
                    stringResource(R.string.document_detail_page_of, pageNumber, pageCount),
                    "JPG",
                ),
                enabled = true,
                onClick = onSharePage,
            )
            ExportActionRow(
                title = stringResource(R.string.share_sheet_whole_document),
                description = stringResource(
                    R.string.common_two_parts,
                    pluralStringResource(R.plurals.common_pages, pageCount, pageCount),
                    "PDF",
                ),
                enabled = true,
                onClick = onShareDocument,
            ) { tint -> ExportFileIcon(isArchive = false, modifier = Modifier.size(24.dp), tint = tint) }
        }
    }
}
