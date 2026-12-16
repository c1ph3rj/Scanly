package `in`.c1ph3rj.scanly.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavHostController
import dagger.hilt.android.lifecycle.HiltViewModel
import `in`.c1ph3rj.scanly.domain.usecase.ObserveDocumentUseCase
import `in`.c1ph3rj.scanly.domain.usecase.RecordToolOpenUseCase
import `in`.c1ph3rj.scanly.feature.camera.ScanSessionDestination
import `in`.c1ph3rj.scanly.feature.tools.ToolActionId
import `in`.c1ph3rj.scanly.feature.tools.pdfTools
import `in`.c1ph3rj.scanly.feature.tools.scanMode
import `in`.c1ph3rj.scanly.feature.tools.utilityTools
import javax.inject.Inject
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

/**
 * The one place that counts tool use. It watches navigation instead of taps, so an open counts the
 * same from the Tools tab, Home, a document's PDF tools, the reader's menu or a widget.
 *
 * Each back stack entry is counted once: its saved state carries a mark, so coming back to a tool,
 * rotating, or restoring the app after process death adds nothing.
 */
@Composable
internal fun TrackToolOpens(
    navController: NavHostController,
    viewModel: ToolUsageViewModel = hiltViewModel(),
) {
    LaunchedEffect(navController, viewModel) {
        navController.currentBackStackEntryFlow.collect { entry ->
            // Already closed again: its saved state can no longer be read.
            if (entry.lifecycle.currentState == Lifecycle.State.DESTROYED) return@collect
            val savedState = entry.savedStateHandle
            if (savedState.get<Boolean>(KEY_TOOL_OPEN_SEEN) == true) return@collect
            savedState[KEY_TOOL_OPEN_SEEN] = true

            val route = entry.destination.route ?: return@collect
            if (route == ScanSessionDestination.routePattern) {
                val documentId = entry.arguments?.getString(ScanSessionDestination.documentIdArgument)
                val isRetake = entry.arguments?.getString(ScanSessionDestination.replacePageIdArgument) != null
                if (documentId != null && !isRetake) viewModel.onScanSessionOpened(documentId)
            } else {
                toolOpenedBy(
                    route = route,
                    previousRoute = navController.previousBackStackEntry?.destination?.route,
                    opensFile = !entry.arguments?.getString(ToolsPdfReaderDestination.filePathArgument).isNullOrBlank(),
                )?.let(viewModel::onToolOpened)
            }
        }
    }
}

/**
 * The tool that a screen with [route] (a route pattern) belongs to, or null when showing it isn't
 * using that tool: the reader previewing a file another screen handed it ([opensFile]), and the
 * saved signatures opened from within a signing screen.
 */
internal fun toolOpenedBy(route: String, previousRoute: String?, opensFile: Boolean): ToolActionId? {
    val id = (pdfTools + utilityTools).firstOrNull { it.route == route.substringBefore('?') }?.id
    return when (id) {
        ToolActionId.PdfReader -> id.takeUnless { opensFile }
        ToolActionId.Signatures -> id.takeUnless {
            previousRoute?.substringBefore('?') in
                setOf(ToolsPdfSignDestination.route, DocumentSignDestination.routePattern.substringBefore('?'))
        }
        else -> id
    }
}

private const val KEY_TOOL_OPEN_SEEN = "tool_open_seen"

@HiltViewModel
internal class ToolUsageViewModel @Inject constructor(
    private val recordToolOpen: RecordToolOpenUseCase,
    private val observeDocument: ObserveDocumentUseCase,
) : ViewModel() {

    fun onToolOpened(id: ToolActionId) {
        viewModelScope.launch { recordToolOpen(id.name) }
    }

    /** A camera session on an empty document is a new scan; its mode says which tool started it. */
    fun onScanSessionOpened(documentId: String) {
        viewModelScope.launch {
            val document = observeDocument(documentId).firstOrNull() ?: return@launch
            if (document.pageCount > 0) return@launch
            ToolActionId.entries.firstOrNull { it.scanMode == document.preferredScanMode }
                ?.let { recordToolOpen(it.name) }
        }
    }
}
