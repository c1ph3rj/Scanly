package `in`.c1ph3rj.scanly.feature.tools

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.TitleSuggestionOption
import `in`.c1ph3rj.scanly.feature.components.DocumentTitleDialog

/** Names a new scan before the camera opens in [scanMode]. Shared by the Tools tab and Home. */
@Composable
internal fun ScanTitleDialog(
    scanMode: ScanMode,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    onSuggestTitle: suspend (TitleSuggestionOption) -> String,
    suggestionOptions: List<TitleSuggestionOption>,
    confirmLabel: String = stringResource(R.string.home_scan),
) {
    DocumentTitleDialog(
        title = when (scanMode) {
            ScanMode.DOCUMENT -> stringResource(R.string.home_new_scan)
            ScanMode.ID_CARD -> stringResource(R.string.tools_catalog_scan_id_card)
            ScanMode.BOOK -> stringResource(R.string.tools_catalog_scan_book)
        },
        initialValue = "",
        confirmLabel = confirmLabel,
        onDismiss = onDismiss,
        onConfirm = onConfirm,
        onSuggestTitle = onSuggestTitle,
        suggestionOptions = suggestionOptions,
        autoFillSuggestedName = true,
    )
}
