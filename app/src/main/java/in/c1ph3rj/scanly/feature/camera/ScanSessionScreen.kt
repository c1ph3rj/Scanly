package `in`.c1ph3rj.scanly.feature.camera

import androidx.compose.material.icons.outlined.Description
import android.Manifest
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraControl
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.UseCaseGroup
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.heightIn
import `in`.c1ph3rj.scanly.core.ml.CardOrientation
import `in`.c1ph3rj.scanly.domain.model.IdCardSide
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.feature.components.ScanModeSelector
import `in`.c1ph3rj.scanly.feature.components.ScanModeSelectorLayout
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import `in`.c1ph3rj.scanly.core.ui.ChromeIconButton
import `in`.c1ph3rj.scanly.core.ui.rememberWindowSizeInfo
import `in`.c1ph3rj.scanly.core.ml.DetectionFrame
import `in`.c1ph3rj.scanly.core.ml.ScanGuide
import `in`.c1ph3rj.scanly.domain.model.PageCaptureDraft
import `in`.c1ph3rj.scanly.domain.model.ScanPage
import `in`.c1ph3rj.scanly.feature.components.PagePreview
import `in`.c1ph3rj.scanly.feature.pip.LocalPipPreferences
import `in`.c1ph3rj.scanly.core.ui.PreviewDisplaySize
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import java.io.File
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import `in`.c1ph3rj.scanly.R
import androidx.compose.ui.res.stringResource
import `in`.c1ph3rj.scanly.core.common.appString

object ScanSessionDestination {
    const val documentIdArgument = "documentId"
    const val replacePageIdArgument = "replacePageId"
    const val routePattern = "camera/session/{$documentIdArgument}?$replacePageIdArgument={$replacePageIdArgument}"

    fun route(
        documentId: String,
        replacePageId: String? = null,
    ): String = buildString {
        append("camera/session/")
        append(documentId)
        if (replacePageId != null) {
            append("?")
            append(replacePageIdArgument)
            append("=")
            append(replacePageId)
        }
    }
}

@Composable
fun ScanSessionRoute(
    onNavigateUp: () -> Unit,
    onOpenDocument: (String) -> Unit,
    onReplacementCompleted: (String) -> Unit,
    viewModel: ScanSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = CameraPermissionSupport.findActivity(context)
    var cameraPermissionStatus by remember(context) {
        mutableStateOf(CameraPermissionSupport.resolveStatus(activity, context))
    }
    var hasAutoRequestedPermission by rememberSaveable { mutableStateOf(false) }
    val hasCameraPermission = cameraPermissionStatus == CameraPermissionStatus.Granted
    val isCameraPermissionPermanentlyDenied =
        cameraPermissionStatus == CameraPermissionStatus.PermanentlyDenied
    var torchEnabled by rememberSaveable { mutableStateOf(false) }
    var torchAvailable by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var cameraControl by remember { mutableStateOf<CameraControl?>(null) }
    val handleNavigateUp = { if (!uiState.captureInProgress) onNavigateUp() }
    val currentNavigateUp by rememberUpdatedState(handleNavigateUp)
    BackHandler(enabled = uiState.captureInProgress) {
        // Let CameraX capture and page finalization finish before leaving this route.
    }

    fun refreshCameraPermissionStatus() {
        cameraPermissionStatus = CameraPermissionSupport.resolveStatus(activity, context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        CameraPermissionSupport.markRequested(context)
        cameraPermissionStatus = CameraPermissionSupport.resolveStatus(activity, context)
    }

    LaunchedEffect(cameraPermissionStatus) {
        // Ask the system first on entry; Settings is offered only once a prompt result proved the
        // dialog no longer appears (an expired one-time grant must not jump straight to Settings).
        if (
            CameraPermissionSupport.shouldRequestSystemPermission(cameraPermissionStatus) &&
            !hasAutoRequestedPermission
        ) {
            hasAutoRequestedPermission = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    DisposableEffect(lifecycleOwner, context, activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshCameraPermissionStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel, imageCapture, previewView, hasCameraPermission) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is ScanSessionEvent.PerformCapture -> {
                    val currentImageCapture = imageCapture
                    val currentPreviewView = previewView
                    if (!hasCameraPermission || currentImageCapture == null || currentPreviewView == null) {
                        viewModel.onCaptureFailed(appString(R.string.scan_session_camera_is_not_ready_yet))
                    } else {
                        capturePage(
                            draft = event.draft,
                            imageCapture = currentImageCapture,
                            previewView = currentPreviewView,
                            mainExecutor = mainExecutor,
                            onSaved = { viewModel.onCaptureSaved(event.draft) },
                            onFailure = { message -> viewModel.onCaptureFailed(message) },
                        )
                    }
                }

                is ScanSessionEvent.ShowMessage -> snackbarHostState.showSnackbar(event.message)
                is ScanSessionEvent.ReplacementCompleted -> onReplacementCompleted(event.pageId)
                ScanSessionEvent.NavigateUp -> currentNavigateUp()
            }
        }
    }

    ScanSessionScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        hasCameraPermission = hasCameraPermission,
        isCameraPermissionPermanentlyDenied = isCameraPermissionPermanentlyDenied,
        onRequestCameraPermission = {
            if (CameraPermissionSupport.shouldOpenSettings(cameraPermissionStatus)) {
                CameraPermissionSupport.openAppSettings(context)
            } else if (CameraPermissionSupport.shouldRequestSystemPermission(cameraPermissionStatus)) {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            }
        },
        onNavigateUp = handleNavigateUp,
        onOpenDocument = {
            if (!uiState.captureInProgress) uiState.document?.id?.let(onOpenDocument)
        },
        onCapture = viewModel::requestCapture,
        onAutoCaptureEnabledChange = viewModel::onAutoCaptureEnabledChanged,
        onGridEnabledChange = viewModel::onGridEnabledChanged,
        onScanModeChange = viewModel::onScanModeChanged,
        onSkipIdCardBack = viewModel::onSkipIdCardBack,
        onCardOrientationModeChange = viewModel::onCardOrientationModeChanged,
        onPreviewFrame = viewModel::onPreviewFrame,
        torchEnabled = torchEnabled,
        torchAvailable = torchAvailable,
        onTorchToggle = {
            val updatedState = !torchEnabled
            torchEnabled = updatedState
            cameraControl?.enableTorch(updatedState)
        },
        onTapToFocus = { tapOffset ->
            val currentPreviewView = previewView
            val currentCameraControl = cameraControl
            if (currentPreviewView == null || currentCameraControl == null) {
                false
            } else {
                runCatching {
                    val meteringPoint = currentPreviewView.meteringPointFactory.createPoint(
                        tapOffset.x,
                        tapOffset.y,
                    )
                    val focusAction = FocusMeteringAction.Builder(
                        meteringPoint,
                        FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
                    )
                        .setAutoCancelDuration(TapFocusAutoCancelSeconds, TimeUnit.SECONDS)
                        .build()
                    currentCameraControl.startFocusAndMetering(focusAction)
                }.isSuccess
            }
        },
        onCameraReady = { captureUseCase, cameraPreview, boundCamera ->
            imageCapture = captureUseCase
            previewView = cameraPreview
            cameraControl = boundCamera.cameraControl
            torchAvailable = boundCamera.cameraInfo.hasFlashUnit()
            if (torchAvailable) {
                cameraControl?.enableTorch(torchEnabled)
            } else {
                torchEnabled = false
            }
        },
    )
}

@Composable
fun ScanSessionScreen(
    uiState: ScanSessionUiState,
    snackbarHostState: SnackbarHostState,
    hasCameraPermission: Boolean,
    isCameraPermissionPermanentlyDenied: Boolean,
    onRequestCameraPermission: () -> Unit,
    onNavigateUp: () -> Unit,
    onOpenDocument: () -> Unit,
    onCapture: () -> Unit,
    onAutoCaptureEnabledChange: (Boolean) -> Unit,
    onGridEnabledChange: (Boolean) -> Unit,
    onPreviewFrame: (() -> DetectionFrame?) -> Boolean,
    onScanModeChange: (ScanMode) -> Unit = {},
    onSkipIdCardBack: () -> Unit = {},
    onCardOrientationModeChange: (CardOrientationMode) -> Unit = {},
    torchEnabled: Boolean,
    torchAvailable: Boolean,
    onTorchToggle: () -> Unit,
    onTapToFocus: (Offset) -> Boolean,
    onCameraReady: (ImageCapture, PreviewView, Camera) -> Unit,
) {
    val windowSizeInfo = rememberWindowSizeInfo()
    val previewAspectRatio = cameraPreviewAspectRatio(windowSizeInfo.isLandscape)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Black,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            // In portrait the capture dock (and mode chips) sit at the bottom; keep messages above them.
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = if (windowSizeInfo.isLandscape) 0.dp else CameraSnackbarPortraitLift),
            )
        },
    ) { innerPadding ->
        if (uiState.missingDocument) {
            CameraStateCard(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(20.dp),
                title = stringResource(R.string.scan_session_document_missing),
                body = stringResource(R.string.scan_session_open_a_valid_document_first),
                actionLabel = stringResource(R.string.zoomable_image_back),
                onAction = onNavigateUp,
            )
        } else if (!hasCameraPermission) {
            CameraPermissionPrompt(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                isPermanentlyDenied = isCameraPermissionPermanentlyDenied,
                onAllowCamera = onRequestCameraPermission,
                onNavigateUp = onNavigateUp,
            )
        } else {
            CameraCaptureLayout(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                uiState = uiState,
                previewAspectRatio = previewAspectRatio,
                isLandscape = windowSizeInfo.isLandscape,
                onNavigateUp = onNavigateUp,
                onCapture = onCapture,
                onOpenDocument = onOpenDocument,
                autoCaptureEnabled = uiState.liveDetection.autoCaptureEnabled,
                onAutoCaptureToggle = {
                    onAutoCaptureEnabledChange(!uiState.liveDetection.autoCaptureEnabled)
                },
                gridEnabled = uiState.liveDetection.isGridEnabled,
                onGridToggle = {
                    onGridEnabledChange(!uiState.liveDetection.isGridEnabled)
                },
                torchEnabled = torchEnabled,
                torchAvailable = torchAvailable,
                onTorchToggle = onTorchToggle,
                onCameraReady = onCameraReady,
                onPreviewFrame = onPreviewFrame,
                onTapToFocus = onTapToFocus,
                onScanModeChange = onScanModeChange,
                onSkipIdCardBack = onSkipIdCardBack,
                onCardOrientationModeChange = onCardOrientationModeChange,
            )
        }
    }
}

@Composable
private fun CameraCaptureLayout(
    uiState: ScanSessionUiState,
    previewAspectRatio: Float,
    isLandscape: Boolean,
    onNavigateUp: () -> Unit,
    onCapture: () -> Unit,
    onOpenDocument: () -> Unit,
    autoCaptureEnabled: Boolean,
    onAutoCaptureToggle: () -> Unit,
    gridEnabled: Boolean,
    onGridToggle: () -> Unit,
    torchEnabled: Boolean,
    torchAvailable: Boolean,
    onTorchToggle: () -> Unit,
    onCameraReady: (ImageCapture, PreviewView, Camera) -> Unit,
    onPreviewFrame: (() -> DetectionFrame?) -> Boolean,
    onTapToFocus: (Offset) -> Boolean,
    onScanModeChange: (ScanMode) -> Unit,
    onSkipIdCardBack: () -> Unit,
    onCardOrientationModeChange: (CardOrientationMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The grid is only drawn for documents; with the ID card frame, its place in the controls goes
    // to the card direction.
    val cardOrientationControl: (@Composable () -> Unit)? = if (uiState.scanMode == ScanMode.ID_CARD) {
        {
            CardOrientationButton(
                guide = uiState.cardGuide,
                enabled = !uiState.captureInProgress,
                onModeSelected = onCardOrientationModeChange,
            )
        }
    } else {
        null
    }
    // A retake keeps the page's mode, so there is nothing to choose.
    val showModeSelector = !uiState.isReplacementMode
    if (isLandscape) {
        Row(
            modifier = modifier.background(Color.Black).fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CameraLeftRail(
                onNavigateUp = onNavigateUp,
                navigationEnabled = !uiState.captureInProgress,
                autoCaptureEnabled = autoCaptureEnabled,
                onAutoCaptureToggle = onAutoCaptureToggle,
                gridEnabled = gridEnabled,
                onGridToggle = onGridToggle,
                torchEnabled = torchEnabled,
                torchAvailable = torchAvailable,
                onTorchToggle = onTorchToggle,
                cardOrientationControl = cardOrientationControl,
                modifier = Modifier
                    .width(96.dp)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            )
            
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // Keep the preview (and the labels drawn on it) clear of the status bar and gesture handle.
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                CameraPreviewViewport(
                    modifier = Modifier.fillMaxSize(),
                    aspectRatio = previewAspectRatio,
                    liveDetection = uiState.liveDetection,
                    onCameraReady = onCameraReady,
                    onPreviewFrame = onPreviewFrame,
                    onTapToFocus = onTapToFocus,
                    scanMode = uiState.scanMode,
                    idCard = uiState.idCard,
                    cardOrientation = uiState.cardGuide.orientation,
                    cardActionsLocked = uiState.scanModeLocked,
                    onSkipIdCardBack = onSkipIdCardBack,
                )
            }

            if (showModeSelector) {
                ScanModeSelector(
                    selectedMode = uiState.scanMode,
                    onModeSelected = onScanModeChange,
                    enabled = !uiState.scanModeLocked,
                    dark = true,
                    layout = ScanModeSelectorLayout.VERTICAL,
                    modifier = Modifier
                        .width(136.dp)
                        .padding(start = 8.dp)
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            }

            CameraCaptureDock(
                uiState = uiState,
                onCapture = onCapture,
                onOpenDocument = onOpenDocument,
                compact = true,
                modifier = Modifier
                    .width(104.dp)
                    .fillMaxHeight()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            )
        }
    } else {
        Column(
            modifier = modifier.background(Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.78f)),
            ) {
                CameraTopBar(
                    onNavigateUp = onNavigateUp,
                    navigationEnabled = !uiState.captureInProgress,
                    autoCaptureEnabled = autoCaptureEnabled,
                    onAutoCaptureToggle = onAutoCaptureToggle,
                    gridEnabled = gridEnabled,
                    onGridToggle = onGridToggle,
                    torchEnabled = torchEnabled,
                    torchAvailable = torchAvailable,
                    onTorchToggle = onTorchToggle,
                    cardOrientationControl = cardOrientationControl,
                    modifier = Modifier
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }

            CameraPreviewViewport(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                aspectRatio = previewAspectRatio,
                liveDetection = uiState.liveDetection,
                onCameraReady = onCameraReady,
                onPreviewFrame = onPreviewFrame,
                onTapToFocus = onTapToFocus,
                scanMode = uiState.scanMode,
                idCard = uiState.idCard,
                cardOrientation = uiState.cardGuide.orientation,
                cardActionsLocked = uiState.scanModeLocked,
                onSkipIdCardBack = onSkipIdCardBack,
            )

            if (showModeSelector) {
                ScanModeSelector(
                    selectedMode = uiState.scanMode,
                    onModeSelected = onScanModeChange,
                    enabled = !uiState.scanModeLocked,
                    dark = true,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 4.dp, bottom = 6.dp),
                )
            }

            CameraCaptureDock(
                uiState = uiState,
                onCapture = onCapture,
                onOpenDocument = onOpenDocument,
                compact = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
                    .navigationBarsPadding()
            )
        }
    }
}

@Composable
private fun CameraLeftRail(
    onNavigateUp: () -> Unit,
    navigationEnabled: Boolean,
    autoCaptureEnabled: Boolean,
    onAutoCaptureToggle: () -> Unit,
    gridEnabled: Boolean,
    onGridToggle: () -> Unit,
    torchEnabled: Boolean,
    torchAvailable: Boolean,
    onTorchToggle: () -> Unit,
    cardOrientationControl: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CaptureControlStrip(
                horizontal = false,
                autoCaptureEnabled = autoCaptureEnabled,
                onAutoCaptureToggle = onAutoCaptureToggle,
                gridEnabled = gridEnabled,
                onGridToggle = onGridToggle,
                torchEnabled = torchEnabled,
                torchAvailable = torchAvailable,
                onTorchToggle = onTorchToggle,
                cardOrientationControl = cardOrientationControl,
            )
            ChromeIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.zoomable_image_back),
                onClick = onNavigateUp,
                enabled = navigationEnabled,
                containerColor = Color.Transparent,
                contentColor = Color.White,
            )
        }
    }
}

@Composable
private fun CameraCaptureDock(
    uiState: ScanSessionUiState,
    onCapture: () -> Unit,
    onOpenDocument: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = if (compact) 0f else 0.9f),
        shape = if (compact) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        if (compact) {
            LandscapeCaptureDockContent(
                uiState = uiState,
                onCapture = onCapture,
                onOpenDocument = onOpenDocument,
            )
        } else {
            PortraitCaptureDockContent(
                uiState = uiState,
                onCapture = onCapture,
                onOpenDocument = onOpenDocument,
            )
        }
    }
}

@Composable
private fun CameraPreviewViewport(
    modifier: Modifier = Modifier,
    aspectRatio: Float,
    liveDetection: LiveDetectionUiState,
    onCameraReady: (ImageCapture, PreviewView, Camera) -> Unit,
    onPreviewFrame: (() -> DetectionFrame?) -> Boolean,
    onTapToFocus: (Offset) -> Boolean,
    scanMode: ScanMode = ScanMode.DOCUMENT,
    idCard: IdCardCaptureState = IdCardCaptureState(),
    cardOrientation: CardOrientation = CardOrientation.LANDSCAPE,
    cardActionsLocked: Boolean = false,
    onSkipIdCardBack: () -> Unit = {},
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val previewSize = constrainedCameraPreviewSize(
            maxWidth = maxWidth.value,
            maxHeight = maxHeight.value,
            aspectRatio = aspectRatio,
        )

        Box(
            modifier = Modifier
                .width(previewSize.width.dp)
                .height(previewSize.height.dp)
                .clip(CameraPreviewShape),
        ) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                liveDetection = liveDetection,
                onCameraReady = onCameraReady,
                onPreviewFrame = onPreviewFrame,
                onTapToFocus = onTapToFocus,
            )
            ScanGridOverlay(
                // The card guide has its own frame; thirds lines would only clutter it.
                visible = liveDetection.isGridEnabled && scanMode == ScanMode.DOCUMENT,
                modifier = Modifier.fillMaxSize(),
            )
            if (scanMode == ScanMode.ID_CARD) {
                IdCardGuideOverlay(
                    side = idCard.nextSide,
                    orientation = cardOrientation,
                    canSkipBack = idCard.nextSide == IdCardSide.BACK && !cardActionsLocked,
                    onSkipBack = onSkipIdCardBack,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (scanMode == ScanMode.BOOK && !liveDetection.hasOverlay) {
                Canvas(Modifier.fillMaxSize()) {
                    val guide = ScanGuide.book(size.width / size.height)
                    val height = size.height * guide.height
                    val width = size.width * guide.width
                    val origin = Offset((size.width - width) / 2, (size.height - height) / 2)
                    drawRect(
                        Color.White.copy(alpha = 0.75f), origin, androidx.compose.ui.geometry.Size(width, height),
                        style = Stroke(2.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                            floatArrayOf(10.dp.toPx(), 6.dp.toPx()),
                        )),
                    )
                }
            }
            CameraPreviewFeedback(
                mode = scanMode,
                side = idCard.nextSide,
                liveDetection = liveDetection,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Darkens everything outside a centred card frame (ID-1 proportions, level or upright, turning with
 * an animation) and names the side to scan. Cards of other formats need not match it exactly.
 * Live ID detection only accepts cards near the frame centre, which is where this guide sits.
 */
@Composable
private fun IdCardGuideOverlay(
    side: IdCardSide,
    orientation: CardOrientation,
    canSkipBack: Boolean,
    onSkipBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        // The frame stays centred (live detection expects the card there) but never grows into the
        // bands above and below it, which hold the side label and Pip's coaching bubble.
        val maxGuideHeight = (maxHeight - IdCardGuideReservedBand * 2).coerceAtLeast(maxHeight * 0.4f)
        val ratio = ScanGuide.cardRatio(orientation)
        val targetWidth = minOf(
            maxWidth * ScanGuide.card(maxWidth / maxHeight, orientation).width,
            maxGuideHeight * ratio,
        )
        val guideWidth by animateDpAsState(targetWidth, tween(CardGuideTurnMillis), label = "card_guide_width")
        val guideHeight by animateDpAsState(targetWidth / ratio, tween(CardGuideTurnMillis), label = "card_guide_height")
        Canvas(modifier = Modifier.fillMaxSize()) {
            val guideWidthPx = guideWidth.toPx()
            val guideHeightPx = guideHeight.toPx()
            val left = (size.width - guideWidthPx) / 2f
            val top = (size.height - guideHeightPx) / 2f
            val guideRect = androidx.compose.ui.geometry.Rect(left, top, left + guideWidthPx, top + guideHeightPx)
            val cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx())
            val outsideMask = Path().apply {
                fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                addRect(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
                addRoundRect(androidx.compose.ui.geometry.RoundRect(guideRect, cornerRadius))
            }
            drawPath(path = outsideMask, color = Color.Black.copy(alpha = 0.52f))
            drawRoundRect(
                color = Color.White.copy(alpha = 0.7f),
                topLeft = guideRect.topLeft,
                size = guideRect.size,
                cornerRadius = cornerRadius,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            // Corner brackets follow the frame's rounded corners instead of poking out past them.
            val arm = 26.dp.toPx()
            val radius = cornerRadius.x
            val bracketStroke = Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val corners = listOf(
                guideRect.topLeft to Offset(1f, 1f),
                guideRect.topRight to Offset(-1f, 1f),
                guideRect.bottomRight to Offset(-1f, -1f),
                guideRect.bottomLeft to Offset(1f, -1f),
            )
            corners.forEach { (corner, d) ->
                val bracket = Path().apply {
                    moveTo(corner.x + arm * d.x, corner.y)
                    lineTo(corner.x + radius * d.x, corner.y)
                    quadraticTo(corner.x, corner.y, corner.x, corner.y + radius * d.y)
                    lineTo(corner.x, corner.y + arm * d.y)
                }
                drawPath(bracket, Color.White, style = bracketStroke)
            }
        }
        // Sits just above the frame so it reads as the frame's title, not as text over the card.
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    val gap = 10.dp.roundToPx()
                    val y = -(guideHeight.roundToPx() / 2 + gap + placeable.height / 2)
                    layout(placeable.width, placeable.height) { placeable.place(0, y) }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.6f),
            ) {
                Text(
                    text = when (side) {
                        IdCardSide.FRONT -> stringResource(R.string.scan_mode_id_front_of_card)
                        IdCardSide.BACK -> stringResource(R.string.scan_mode_id_back_of_card)
                    },
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
            if (canSkipBack) {
                Surface(
                    onClick = onSkipBack,
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.6f),
                    // Accent outline and text set the action apart from the side label next to it.
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.heightIn(min = 40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Text(
                            text = stringResource(R.string.scan_mode_id_skip_back),
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanGridOverlay(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) {
        return
    }

    Canvas(modifier = modifier) {
        val gridStrokeWidth = 1.dp.toPx()
        val thirdWidth = size.width / 3f
        val thirdHeight = size.height / 3f

        for (index in 1..2) {
            val x = thirdWidth * index
            drawLine(
                color = OverlayGrid,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = gridStrokeWidth,
            )
        }

        for (index in 1..2) {
            val y = thirdHeight * index
            drawLine(
                color = OverlayGrid,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = gridStrokeWidth,
            )
        }

        drawLine(
            color = OverlayGuide,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.5.dp.toPx(),
        )
    }
}

@Composable
private fun CameraPreviewFeedback(
    mode: ScanMode,
    side: IdCardSide,
    liveDetection: LiveDetectionUiState,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier,
    ) {
        if (LocalPipPreferences.current.showCameraCoaching) {
            PipCameraCoach(
                mode = mode,
                side = side,
                liveDetection = liveDetection,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            )
        } else {
            PreviewStatusHud(
                liveDetection = liveDetection,
                modifier = Modifier
                    .align(if (mode == ScanMode.ID_CARD) Alignment.BottomCenter else Alignment.TopCenter)
                    .padding(vertical = 16.dp),
            )
        }
    }
}

@Composable
private fun PortraitCaptureDockContent(
    uiState: ScanSessionUiState,
    onCapture: () -> Unit,
    onOpenDocument: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        RecentCaptureStack(
            pages = uiState.pages,
            enabled = !uiState.captureInProgress,
            onOpenDocument = onOpenDocument,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        CaptureButton(
            busy = uiState.captureInProgress,
            replacement = uiState.isReplacementMode,
            onClick = onCapture,
            modifier = Modifier.align(Alignment.Center),
        )
        CaptureDoneButton(
            pageCount = uiState.pages.size,
            visible = uiState.pages.isNotEmpty() && !uiState.isReplacementMode,
            enabled = !uiState.captureInProgress,
            onClick = onOpenDocument,
            compact = false,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

@Composable
private fun LandscapeCaptureDockContent(
    uiState: ScanSessionUiState,
    onCapture: () -> Unit,
    onOpenDocument: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        RecentCaptureStack(
            pages = uiState.pages,
            enabled = !uiState.captureInProgress,
            onOpenDocument = onOpenDocument,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        CaptureButton(
            busy = uiState.captureInProgress,
            replacement = uiState.isReplacementMode,
            onClick = onCapture,
            modifier = Modifier.align(Alignment.Center),
        )
        CaptureDoneButton(
            pageCount = uiState.pages.size,
            visible = uiState.pages.isNotEmpty() && !uiState.isReplacementMode,
            enabled = !uiState.captureInProgress,
            onClick = onOpenDocument,
            compact = true,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun RecentCaptureStack(
    pages: List<ScanPage>,
    enabled: Boolean,
    onOpenDocument: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val recentPages = remember(pages) {
        pages.sortedWith(
            compareByDescending<ScanPage> { page -> page.updatedAtMillis }
                .thenByDescending { page -> page.pageIndex },
        ).take(2)
    }
    Surface(
        onClick = onOpenDocument,
        enabled = enabled && recentPages.isNotEmpty(),
        modifier = modifier.size(width = 78.dp, height = 82.dp),
        color = Color.Transparent,
        shape = RoundedCornerShape(2.dp),
    ) {
        if (recentPages.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.48f),
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.scan_session_no_captures),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.58f),
                    maxLines = 1,
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                recentPages.asReversed().forEachIndexed { index, page ->
                    val isLatest = page.id == recentPages.first().id
                    Surface(
                        modifier = Modifier
                            .align(if (isLatest) Alignment.TopEnd else Alignment.BottomStart)
                            .width(54.dp)
                            .height(72.dp),
                        color = Color.Black,
                        shape = RoundedCornerShape(2.dp),
                        border = BorderStroke(
                            width = if (isLatest) 2.dp else 1.dp,
                            color = if (isLatest) Color.White else Color.White.copy(alpha = 0.45f),
                        ),
                        shadowElevation = if (index == recentPages.lastIndex) 4.dp else 0.dp,
                    ) {
                        PagePreview(
                            page = page,
                            displaySize = PreviewDisplaySize.COMPACT,
                            modifier = Modifier.fillMaxSize(),
                            minHeight = 72.dp,
                            aspectRatio = null,
                        )
                    }
                }
                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                ) {
                    Text(
                        text = pages.size.toString(),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CameraTopBar(
    onNavigateUp: () -> Unit,
    navigationEnabled: Boolean,
    autoCaptureEnabled: Boolean,
    onAutoCaptureToggle: () -> Unit,
    gridEnabled: Boolean,
    onGridToggle: () -> Unit,
    torchEnabled: Boolean,
    torchAvailable: Boolean,
    onTorchToggle: () -> Unit,
    cardOrientationControl: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ChromeIconButton(
            icon = Icons.Filled.Close,
            contentDescription = stringResource(R.string.scan_session_close_camera),
            onClick = onNavigateUp,
            enabled = navigationEnabled,
            containerColor = Color.Transparent,
            contentColor = Color.White,
        )
        CaptureControlStrip(
            horizontal = true,
            autoCaptureEnabled = autoCaptureEnabled,
            onAutoCaptureToggle = onAutoCaptureToggle,
            gridEnabled = gridEnabled,
            onGridToggle = onGridToggle,
            torchEnabled = torchEnabled,
            torchAvailable = torchAvailable,
            onTorchToggle = onTorchToggle,
            cardOrientationControl = cardOrientationControl,
        )
    }
}

@Composable
private fun CaptureControlStrip(
    horizontal: Boolean,
    autoCaptureEnabled: Boolean,
    onAutoCaptureToggle: () -> Unit,
    gridEnabled: Boolean,
    onGridToggle: () -> Unit,
    torchEnabled: Boolean,
    torchAvailable: Boolean,
    onTorchToggle: () -> Unit,
    cardOrientationControl: (@Composable () -> Unit)?,
) {
    val controls: @Composable () -> Unit = {
        TopControlButton(
            icon = if (torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
            label = if (torchEnabled) stringResource(R.string.scan_session_turn_flash_off) else stringResource(R.string.scan_session_turn_flash_on),
            active = torchEnabled,
            enabled = torchAvailable,
            onClick = onTorchToggle,
        )
        AutoCapturePill(
            enabled = autoCaptureEnabled,
            onClick = onAutoCaptureToggle,
        )
        if (cardOrientationControl != null) {
            cardOrientationControl()
        } else {
            TopControlButton(
                icon = Icons.Filled.Grid3x3,
                label = if (gridEnabled) stringResource(R.string.scan_session_hide_grid) else stringResource(R.string.scan_session_show_grid),
                active = gridEnabled,
                onClick = onGridToggle,
            )
        }
    }

    if (horizontal) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            controls()
        }
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            controls()
        }
    }
}

@Composable
private fun TopControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    // Over the camera, controls stay quiet: white glyphs, and a soft disc with a teal glyph when on.
    val containerColor = if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent
    val contentColor = when {
        !enabled -> Color.White.copy(alpha = 0.38f)
        active -> CameraAccent
        else -> Color.White
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(48.dp),
        color = containerColor,
        shape = CircleShape,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CaptureButton(
    busy: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    replacement: Boolean = false,
) {
    val colorScheme = MaterialTheme.colorScheme
    // The whole 86dp ring is the button; before, only the inner disc took taps.
    Surface(
        onClick = onClick,
        enabled = !busy,
        modifier = modifier
            .size(86.dp)
            .semantics { contentDescription = if (replacement) appString(R.string.scan_session_replace_page) else appString(R.string.scan_session_capture) },
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(3.dp, colorScheme.primary),
    ) {
        Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = when {
                    busy -> colorScheme.primary
                    replacement -> colorScheme.tertiary
                    else -> Color.White
                },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (busy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            color = if (replacement) colorScheme.onTertiary else colorScheme.onPrimary,
                            trackColor = Color.Black.copy(alpha = 0.16f),
                            strokeWidth = 3.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraStateCard(
    modifier: Modifier = Modifier,
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = MaterialTheme.shapes.extraLarge,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PipMissingDocumentNote()
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onAction) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}

@Composable
@Suppress("DEPRECATION")
private fun CameraPreview(
    modifier: Modifier = Modifier,
    liveDetection: LiveDetectionUiState,
    onCameraReady: (ImageCapture, PreviewView, Camera) -> Unit,
    onPreviewFrame: (() -> DetectionFrame?) -> Boolean,
    onTapToFocus: (Offset) -> Boolean,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var focusIndicatorOffset by remember { mutableStateOf<Offset?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(focusIndicatorOffset) {
        if (focusIndicatorOffset != null) {
            delay(TapFocusIndicatorDurationMillis)
            focusIndicatorOffset = null
        }
    }

    DisposableEffect(analysisExecutor) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    DisposableEffect(lifecycleOwner, previewView) {
        val currentPreviewView = previewView
        if (currentPreviewView == null) {
            onDispose { }
        } else {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            var disposed = false
            var previewRef: Preview? = null
            var imageCaptureRef: ImageCapture? = null
            var imageAnalysisRef: ImageAnalysis? = null

            /** Returns false when the view is not attached yet (no display / viewport) so it can retry. */
            fun bindCamera(cameraProvider: ProcessCameraProvider, view: PreviewView): Boolean {
                val rotation = view.display?.rotation ?: return false
                val viewPort = view.viewPort ?: return false
                val preview = Preview.Builder()
                    .setTargetRotation(rotation)
                    .build()
                    .also { useCase ->
                        useCase.surfaceProvider = view.surfaceProvider
                    }
                val imageCaptureResolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()
                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .setResolutionSelector(imageCaptureResolutionSelector)
                    .setJpegQuality(CaptureJpegQuality)
                    .build()
                    .apply {
                        targetRotation = rotation
                    }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .setTargetResolution(AnalysisResolution)
                    .build()
                    .apply {
                        targetRotation = rotation
                        var lastAcceptedFrameNanos = 0L
                        setAnalyzer(analysisExecutor) { imageProxy ->
                            try {
                                val nowNanos = System.nanoTime()
                                if (nowNanos - lastAcceptedFrameNanos >= AnalysisIntervalNanos) {
                                    val accepted = onPreviewFrame {
                                        imageProxy.toDetectionFrame()
                                    }
                                    if (accepted) {
                                        lastAcceptedFrameNanos = nowNanos
                                    }
                                }
                            } finally {
                                imageProxy.close()
                            }
                        }
                    }
                previewRef = preview
                imageCaptureRef = imageCapture
                imageAnalysisRef = imageAnalysis
                val useCaseGroup = UseCaseGroup.Builder()
                    .setViewPort(viewPort)
                    .addUseCase(preview)
                    .addUseCase(imageCapture)
                    .addUseCase(imageAnalysis)
                    .build()

                cameraProvider.unbindAll()
                val boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    useCaseGroup,
                )
                onCameraReady(imageCapture, view, boundCamera)
                return true
            }

            var bindAttempts = 0

            val listener = object : Runnable {
                override fun run() {
                    if (disposed) {
                        return
                    }
                    // Camera start-up throws on devices without a back camera, when another app holds
                    // the camera, or when the use-case combination is unsupported. Show an error
                    // instead of crashing; manual retry is leaving and reopening the screen.
                    try {
                        if (bindCamera(cameraProviderFuture.get(), currentPreviewView)) {
                            cameraError = null
                        } else if (++bindAttempts < MaxCameraBindAttempts) {
                            // doOnLayout fires once; retry shortly instead of leaving a black preview.
                            currentPreviewView.postDelayed(this, CameraBindRetryDelayMillis)
                        } else {
                            cameraError = appString(R.string.scan_session_camera_couldn_t_start_leave)
                        }
                    } catch (error: Exception) {
                        Log.w(CameraPreviewTag, "Could not start the camera.", error)
                        cameraError = appString(R.string.scan_session_camera_couldn_t_start_close)
                    }
                }
            }

            // The activity is not recreated on a 180-degree landscape flip, so use cases bound with
            // the old target rotation would keep delivering frames (and captures) with a stale one.
            val displayManager = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val displayListener = object : DisplayManager.DisplayListener {
                override fun onDisplayAdded(displayId: Int) = Unit

                override fun onDisplayRemoved(displayId: Int) = Unit

                override fun onDisplayChanged(displayId: Int) {
                    val display = currentPreviewView.display ?: return
                    if (display.displayId != displayId) return
                    val rotation = display.rotation
                    previewRef?.targetRotation = rotation
                    imageCaptureRef?.targetRotation = rotation
                    imageAnalysisRef?.targetRotation = rotation
                }
            }
            displayManager?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))

            currentPreviewView.doOnLayout {
                if (!disposed) {
                    cameraProviderFuture.addListener(listener, mainExecutor)
                }
            }
            onDispose {
                disposed = true
                displayManager?.unregisterDisplayListener(displayListener)
                currentPreviewView.removeCallbacks(listener)
                imageAnalysisRef?.clearAnalyzer()
                if (cameraProviderFuture.isDone) {
                    runCatching { cameraProviderFuture.get().unbindAll() }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .pointerInput(onTapToFocus) {
                detectTapGestures { offset: Offset ->
                    if (onTapToFocus(offset)) {
                        focusIndicatorOffset = offset
                    }
                }
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { androidContext ->
                PreviewView(androidContext).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    previewView = this
                }
            },
            update = { view ->
                previewView = view
            },
        )
        DocumentDetectionOverlay(
            liveDetection = liveDetection,
            modifier = Modifier.fillMaxSize(),
        )
        TapFocusIndicator(
            focusOffset = focusIndicatorOffset,
            modifier = Modifier.fillMaxSize(),
        )
        cameraError?.let { message ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TapFocusIndicator(
    focusOffset: Offset?,
    modifier: Modifier = Modifier,
) {
    if (focusOffset == null) {
        return
    }
    val accentColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        drawCircle(
            color = accentColor.copy(alpha = 0.16f),
            radius = 34.dp.toPx(),
            center = focusOffset,
        )
        drawCircle(
            color = accentColor,
            radius = 26.dp.toPx(),
            center = focusOffset,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.92f),
            radius = 4.dp.toPx(),
            center = focusOffset,
        )
    }
}

@Composable
private fun DocumentDetectionOverlay(
    liveDetection: LiveDetectionUiState,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!liveDetection.hasOverlay) {
                return@Canvas
            }

            val mappedPoints = liveDetection.overlayFrame
                ?.let { sourceFrame -> liveDetection.quad?.mapToPreview(sourceFrame) }
                ?.map { point ->
                    Offset(
                        x = point.x * size.width,
                        y = point.y * size.height,
                    )
                }
                .orEmpty()

            if (mappedPoints.size < 4) {
                return@Canvas
            }

            val topMidpoint = Offset(
                x = (mappedPoints[0].x + mappedPoints[1].x) / 2f,
                y = (mappedPoints[0].y + mappedPoints[1].y) / 2f,
            )
            val bottomMidpoint = Offset(
                x = (mappedPoints[2].x + mappedPoints[3].x) / 2f,
                y = (mappedPoints[2].y + mappedPoints[3].y) / 2f,
            )
            val center = Offset(
                x = (mappedPoints[0].x + mappedPoints[1].x + mappedPoints[2].x + mappedPoints[3].x) / 4f,
                y = (mappedPoints[0].y + mappedPoints[1].y + mappedPoints[2].y + mappedPoints[3].y) / 4f,
            )

            val polygonPath = Path().apply {
                moveTo(mappedPoints[0].x, mappedPoints[0].y)
                for (index in 1 until mappedPoints.size) {
                    lineTo(mappedPoints[index].x, mappedPoints[index].y)
                }
                close()
            }

            drawPath(
                path = polygonPath,
                color = OverlayFill,
            )
            drawPath(
                path = polygonPath,
                color = accentColor,
                style = Stroke(
                    width = 2.dp.toPx(),
                ),
            )
            drawLine(
                color = accentColor.copy(alpha = 0.7f),
                start = topMidpoint,
                end = bottomMidpoint,
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(
                color = OverlayGuide.copy(alpha = 0.9f),
                radius = 10.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.95f),
                radius = 3.5.dp.toPx(),
                center = center,
            )
        }

        if (
            liveDetection.autoCaptureEnabled &&
            liveDetection.countdownValue != null &&
            !LocalPipPreferences.current.showCameraCoaching
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 26.dp)
                    .size(width = 104.dp, height = 52.dp),
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = liveDetection.countdownValue.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        color = accentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewStatusHud(
    liveDetection: LiveDetectionUiState,
    modifier: Modifier = Modifier,
) {
    val accentColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.68f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (liveDetection.sceneIssue != null) {
                OverlayWarning.copy(alpha = 0.8f)
            } else {
                Color.White.copy(alpha = 0.12f)
            },
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Canvas(modifier = Modifier.size(10.dp)) {
                drawCircle(
                    color = if (liveDetection.sceneIssue != null) {
                        OverlayWarning
                    } else when (liveDetection.phase) {
                        AutoCapturePhase.COUNTDOWN,
                        AutoCapturePhase.CAPTURING -> accentColor
                        AutoCapturePhase.HOLD_STEADY -> OverlayGuide
                        AutoCapturePhase.OFF -> Color.White.copy(alpha = 0.7f)
                        else -> Color.White.copy(alpha = 0.45f)
                    },
                )
            }
            Text(
                text = liveDetection.statusMessage,
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun capturePage(
    draft: PageCaptureDraft,
    imageCapture: ImageCapture,
    previewView: PreviewView,
    mainExecutor: Executor,
    onSaved: () -> Unit,
    onFailure: (String) -> Unit,
) {
    previewView.display?.let { display -> imageCapture.targetRotation = display.rotation }
    val outputFile = File(draft.rawImagePath)
    outputFile.parentFile?.mkdirs()
    val outputOptions = ImageCapture.OutputFileOptions.Builder(outputFile).build()

    imageCapture.takePicture(
        outputOptions,
        mainExecutor,
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                onSaved()
            }

            override fun onError(exception: ImageCaptureException) {
                onFailure(exception.message ?: appString(R.string.scan_session_capture_failed))
            }
        },
    )
}

internal fun cameraPreviewAspectRatio(isLandscape: Boolean): Float = if (isLandscape) 4f / 3f else 3f / 4f

internal data class CameraPreviewSize(
    val width: Float,
    val height: Float,
)

internal fun constrainedCameraPreviewSize(
    maxWidth: Float,
    maxHeight: Float,
    aspectRatio: Float,
): CameraPreviewSize {
    if (maxWidth <= 0f || maxHeight <= 0f || aspectRatio <= 0f) {
        return CameraPreviewSize(width = 0f, height = 0f)
    }
    return if ((maxWidth / maxHeight) > aspectRatio) {
        CameraPreviewSize(
            width = maxHeight * aspectRatio,
            height = maxHeight,
        )
    } else {
        CameraPreviewSize(
            width = maxWidth,
            height = maxWidth / aspectRatio,
        )
    }
}

private fun ImageProxy.toDetectionFrame(): DetectionFrame? {
    val rgbaPlane = planes.firstOrNull() ?: return null
    if (rgbaPlane.pixelStride < 4) {
        return null
    }

    val packedBytes = ByteArray(width * height * RgbaPixelStride)
    val buffer = rgbaPlane.buffer.duplicate().apply { rewind() }
    val packedRowBytes = width * RgbaPixelStride
    val sourceRowBytes = (width - 1) * rgbaPlane.pixelStride + RgbaPixelStride
    if (rgbaPlane.rowStride < sourceRowBytes ||
        (height - 1L) * rgbaPlane.rowStride + sourceRowBytes > buffer.limit()
    ) return null

    if (rgbaPlane.pixelStride == RgbaPixelStride) {
        if (rgbaPlane.rowStride == packedRowBytes) {
            buffer.get(packedBytes)
        } else {
            for (row in 0 until height) {
                buffer.position(row * rgbaPlane.rowStride)
                buffer.get(packedBytes, row * packedRowBytes, packedRowBytes)
            }
        }
    } else {
        for (row in 0 until height) {
            for (column in 0 until width) {
                buffer.position(row * rgbaPlane.rowStride + column * rgbaPlane.pixelStride)
                buffer.get(packedBytes, row * packedRowBytes + column * RgbaPixelStride, RgbaPixelStride)
            }
        }
    }

    val crop = cropRect
    return DetectionFrame(
        width = width,
        height = height,
        rotationDegrees = imageInfo.rotationDegrees,
        bytes = packedBytes,
        cropLeft = crop.left,
        cropTop = crop.top,
        cropRight = crop.right,
        cropBottom = crop.bottom,
    )
}

private val OverlayFill = Color(0x2EFFFFFF)
private val OverlayGrid = Color(0x22FFFFFF)
private val OverlayGuide = Color(0xC2FFFFFF)

/** Space kept clear above and below the ID card frame for the side label and the coaching bubble. */
private val IdCardGuideReservedBand = 76.dp
private const val CardGuideTurnMillis = 320

/** Capture dock (144dp) plus the scan mode chips above it. */
private val CameraSnackbarPortraitLift = 204.dp
private val OverlayWarning = Color(0xFFFFC857)
private const val RgbaPixelStride = 4
private const val CameraPreviewTag = "ScanCameraPreview"
private const val MaxCameraBindAttempts = 10
private const val CameraBindRetryDelayMillis = 100L
private const val AnalysisFramesPerSecond = 8L
private const val AnalysisIntervalNanos = 1_000_000_000L / AnalysisFramesPerSecond
private const val TapFocusAutoCancelSeconds = 3L
private const val TapFocusIndicatorDurationMillis = 850L
private val AnalysisResolution = Size(640, 480)
private const val CaptureJpegQuality = 95
