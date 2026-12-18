package `in`.c1ph3rj.scanly

import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import `in`.c1ph3rj.scanly.core.common.AppLocaleProvider
import `in`.c1ph3rj.scanly.feature.camera.CameraPermissionSupport
import `in`.c1ph3rj.scanly.feature.tools.pdf.IncomingPdf
import `in`.c1ph3rj.scanly.navigation.ToolsPdfReaderDestination
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import `in`.c1ph3rj.scanly.feature.pip.LocalPipPreferences
import `in`.c1ph3rj.scanly.core.ui.ImageImportSupport
import `in`.c1ph3rj.scanly.domain.model.ThemeMode
import `in`.c1ph3rj.scanly.feature.camera.ScanSessionDestination
import `in`.c1ph3rj.scanly.feature.components.ScanlyImportProgressOverlay
import `in`.c1ph3rj.scanly.feature.document.DocumentDestination
import `in`.c1ph3rj.scanly.feature.launch.IncomingImages
import `in`.c1ph3rj.scanly.feature.launch.SharedImagesSheet
import `in`.c1ph3rj.scanly.feature.launch.LaunchActionEvent
import `in`.c1ph3rj.scanly.feature.launch.LaunchActionViewModel
import `in`.c1ph3rj.scanly.feature.onboarding.OnboardingFlow
import `in`.c1ph3rj.scanly.feature.onboarding.OnboardingStatus
import `in`.c1ph3rj.scanly.feature.onboarding.OnboardingViewModel
import `in`.c1ph3rj.scanly.feature.update.AppUpdateCheckTrigger
import `in`.c1ph3rj.scanly.feature.update.AppUpdateDialog
import `in`.c1ph3rj.scanly.feature.update.AppUpdateEvent
import `in`.c1ph3rj.scanly.feature.update.AppUpdateViewModel
import `in`.c1ph3rj.scanly.feature.update.FlexibleUpdateSnackbarHost
import `in`.c1ph3rj.scanly.navigation.ScanlyNavHost
import `in`.c1ph3rj.scanly.navigation.openTabFromOutside
import `in`.c1ph3rj.scanly.ui.theme.ScanlyTheme
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.yield

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    // Keeps an intent that arrives before the UI collects, as when a widget tap brings back a
    // process that was killed in the background: onNewIntent then runs before the first frame.
    private val externalIntents = Channel<Intent>(
        capacity = 4,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 15 enforces edge-to-edge for our target SDK. Older versions opt in
        // here and get transparent bars from the versioned activity theme.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        window.updateSystemBarIcons(darkBackground = systemDark)
        // Reopening Scanly from Recents delivers the original intent again. A widget tap, a shared
        // image or an opened PDF was already handled then and must not run a second time.
        val launchIntent = intent?.takeIf { it.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY == 0 }
        val newIntents = externalIntents.receiveAsFlow()
        setContent {
            AppLocaleProvider {
                ScanlyApp(
                    coldStartIntent = launchIntent,
                    externalIntents = newIntents,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        externalIntents.trySend(intent)
    }
}

private fun Window.updateSystemBarIcons(darkBackground: Boolean) {
    val controller = WindowCompat.getInsetsController(this, decorView)
    controller.isAppearanceLightStatusBars = !darkBackground
    controller.isAppearanceLightNavigationBars = !darkBackground
}

@Composable
private fun ScanlyApp(
    coldStartIntent: Intent?,
    externalIntents: Flow<Intent>,
) {
    val appSettingsViewModel: AppSettingsViewModel = hiltViewModel()
    val appUpdateViewModel: AppUpdateViewModel = hiltViewModel()
    val onboardingViewModel: OnboardingViewModel = hiltViewModel()
    val launchActionViewModel: LaunchActionViewModel = hiltViewModel()
    val themeMode by appSettingsViewModel.themeMode.collectAsStateWithLifecycle()
    val pureBlackEnabled by appSettingsViewModel.pureBlackEnabled.collectAsStateWithLifecycle()
    val pipPreferences by appSettingsViewModel.pipPreferences.collectAsStateWithLifecycle()
    val updateUiState by appUpdateViewModel.uiState.collectAsStateWithLifecycle()
    val onboardingUiState by onboardingViewModel.uiState.collectAsStateWithLifecycle()
    val launchImportProgress by launchActionViewModel.importProgress.collectAsStateWithLifecycle()
    val sharedImages by launchActionViewModel.sharedImages.collectAsStateWithLifecycle()
    val shareTargets by launchActionViewModel.shareTargets.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val isDarkTheme = themeMode.resolveDarkTheme(systemDark)
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current
    val resources = androidx.compose.ui.platform.LocalResources.current
    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = CameraPermissionSupport.findActivity(context) as ComponentActivity
    val flexibleUpdateSnackbarHostState = remember { SnackbarHostState() }
    val playUpdateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        appUpdateViewModel.onPlayUpdateFlowResult(result.resultCode)
    }
    val importImagesLauncher = rememberLauncherForActivityResult(
        contract = ImageImportSupport.pickImagesContract(),
    ) { uris ->
        launchActionViewModel.importImagesAsDocument(uris)
    }

    var pendingPdfUri by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var coldStartPdfHandled by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var startFirstScan by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(launchActionViewModel, coldStartIntent) {
        launchActionViewModel.onColdStartIntent(coldStartIntent)
        if (!coldStartPdfHandled) {
            coldStartPdfHandled = true
            IncomingPdf.uriFrom(coldStartIntent)?.let { pendingPdfUri = it.toString() }
            launchActionViewModel.onSharedImages(IncomingImages.urisFrom(coldStartIntent, context.packageName))
        }
    }

    LaunchedEffect(launchActionViewModel, externalIntents) {
        externalIntents.collect { intent ->
            launchActionViewModel.onNewIntent(intent)
            IncomingPdf.uriFrom(intent)?.let { pendingPdfUri = it.toString() }
            launchActionViewModel.onSharedImages(IncomingImages.urisFrom(intent, context.packageName))
        }
    }

    // "Open with Scanly": copy the PDF and open it in the reader once the app is past onboarding.
    LaunchedEffect(pendingPdfUri, onboardingUiState.status) {
        val uri = pendingPdfUri ?: return@LaunchedEffect
        if (onboardingUiState.status != OnboardingStatus.COMPLETE) return@LaunchedEffect
        val copied = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            IncomingPdf.copyToCache(context, android.net.Uri.parse(uri))
        }
        pendingPdfUri = null
        if (copied == null) {
            android.widget.Toast.makeText(
                context,
                resources.getString(R.string.default_pdf_toolkit_repository_could_not_open_this_pdf),
                android.widget.Toast.LENGTH_LONG,
            ).show()
            return@LaunchedEffect
        }
        // The nav graph is set when the NavHost first composes; wait for it.
        androidx.compose.runtime.snapshotFlow { navController.currentBackStackEntry }.first { it != null }
        navController.navigate(ToolsPdfReaderDestination.route(copied.first, copied.second))
    }

    LaunchedEffect(appUpdateViewModel) {
        appUpdateViewModel.events.collect { event ->
            when (event) {
                is AppUpdateEvent.ShowMessage -> {
                    android.widget.Toast.makeText(
                        context,
                        event.message,
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }

                is AppUpdateEvent.OpenUri -> {
                    try {
                        uriHandler.openUri(event.uri)
                    } catch (_: android.content.ActivityNotFoundException) {
                        android.widget.Toast.makeText(
                            context,
                            resources.getString(R.string.qr_actions_no_app_can_open_this),
                            android.widget.Toast.LENGTH_LONG,
                        ).show()
                    }
                }

                is AppUpdateEvent.LaunchPlayUpdate -> {
                    appUpdateViewModel.launchPlayUpdate(
                        activity = activity,
                        launcher = playUpdateLauncher,
                        updateType = event.updateType,
                    )
                }

                AppUpdateEvent.ResumePlayUpdate -> {
                    appUpdateViewModel.resumePlayUpdate(
                        activity = activity,
                        launcher = playUpdateLauncher,
                    )
                }
            }
        }
    }

    DisposableEffect(lifecycleOwner, appUpdateViewModel, onboardingUiState.status) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    if (onboardingUiState.status == OnboardingStatus.COMPLETE) {
                        appUpdateViewModel.checkForUpdates(AppUpdateCheckTrigger.Automatic)
                    }
                }

                Lifecycle.Event.ON_RESUME -> {
                    if (onboardingUiState.status == OnboardingStatus.COMPLETE) {
                        appUpdateViewModel.resumePlayUpdateIfNeeded()
                    }
                }

                else -> Unit
            }
        }
        if (onboardingUiState.status == OnboardingStatus.COMPLETE) {
            lifecycleOwner.lifecycle.addObserver(observer)
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(activity, isDarkTheme) {
        activity.window.updateSystemBarIcons(darkBackground = isDarkTheme)
        onDispose {}
    }

    CompositionLocalProvider(LocalPipPreferences provides pipPreferences) {
        ScanlyTheme(
            darkTheme = isDarkTheme,
            pureBlack = pureBlackEnabled,
        ) {
            Scaffold(
                // Lets UiAutomator (baseline profile generation, benchmarks) find composables
                // by their test tags.
                modifier = Modifier.semantics { testTagsAsResourceId = true },
                snackbarHost = {
                    FlexibleUpdateSnackbarHost(
                        hostState = flexibleUpdateSnackbarHostState,
                        visible = updateUiState.flexibleUpdateDownloaded,
                        promptToken = updateUiState.flexibleUpdatePromptToken,
                        onRestartNow = appUpdateViewModel::completeFlexibleUpdate,
                        modifier = Modifier.padding(16.dp),
                    )
                },
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                ),
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                        .background(MaterialTheme.colorScheme.background),
                ) {
                    AnimatedContent(
                        targetState = onboardingUiState.status,
                        transitionSpec = {
                            fadeIn(tween(durationMillis = 320)) togetherWith
                                fadeOut(tween(durationMillis = 220))
                        },
                        label = "first_run_content",
                    ) { onboardingStatus ->
                        when (onboardingStatus) {
                            OnboardingStatus.LOADING -> Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background),
                            )

                            OnboardingStatus.REQUIRED -> OnboardingFlow(
                                uiState = onboardingUiState,
                                onComplete = {
                                    startFirstScan = false
                                    onboardingViewModel.completeOnboarding()
                                },
                                onStartScan = {
                                    startFirstScan = pendingPdfUri == null &&
                                        !launchActionViewModel.hasIncomingShare()
                                    onboardingViewModel.completeOnboarding()
                                },
                                onDismissError = onboardingViewModel::dismissError,
                            )

                            OnboardingStatus.COMPLETE -> {
                                ScanlyNavHost(
                                    navController = navController,
                                    appUpdateUiState = updateUiState,
                                    onCheckForUpdates = {
                                        appUpdateViewModel.checkForUpdates(AppUpdateCheckTrigger.Manual)
                                    },
                                    onScan = launchActionViewModel::requestScan,
                                    onImport = launchActionViewModel::requestImport,
                                )
                                // Start redirects only after NavHost is composed so Scan/Import
                                // skip the in-app name dialog and go straight to camera / picker.
                                LaunchedEffect(launchActionViewModel, navController) {
                                    launch {
                                        launchActionViewModel.events.collect { event ->
                                            handleLaunchActionEvent(
                                                event = event,
                                                navController = navController,
                                                onRequestImport = {
                                                    importImagesLauncher.launch(
                                                        ImageImportSupport.createPickRequest(),
                                                    )
                                                },
                                                onShowMessage = { message ->
                                                    android.widget.Toast.makeText(
                                                        context,
                                                        message,
                                                        android.widget.Toast.LENGTH_LONG,
                                                    ).show()
                                                },
                                            )
                                        }
                                    }
                                    launch {
                                        navController.currentBackStackEntryFlow.collect { entry ->
                                            launchActionViewModel.onScanSessionShown(
                                                entry.arguments
                                                    ?.getString(ScanSessionDestination.documentIdArgument)
                                                    ?.takeIf {
                                                        entry.destination.route == ScanSessionDestination.routePattern
                                                    },
                                            )
                                        }
                                    }
                                    yield()
                                    if (startFirstScan) {
                                        startFirstScan = false
                                        // Explicit incoming files/shortcut destinations retain priority.
                                        if (pendingPdfUri == null) launchActionViewModel.requestOnboardingScan()
                                    }
                                    launchActionViewModel.onAppReady()
                                }
                            }
                        }
                    }

                    if (onboardingUiState.status == OnboardingStatus.COMPLETE) {
                        updateUiState.dialogCheckResult?.let { checkResult ->
                            AppUpdateDialog(
                                checkResult = checkResult,
                                onDismiss = appUpdateViewModel::dismissUpdateDialog,
                                onUpdate = appUpdateViewModel::startUpdate,
                            )
                        }
                    }

                    // Images shared from another app: pick New document or a document to add pages to.
                    val pendingShare = sharedImages
                    if (
                        pendingShare != null &&
                        onboardingUiState.status == OnboardingStatus.COMPLETE &&
                        !launchImportProgress.active
                    ) {
                        SharedImagesSheet(
                            imageCount = pendingShare.imagePaths.size,
                            documents = shareTargets,
                            onNewDocument = { launchActionViewModel.importSharedImages(null) },
                            onAddToDocument = { document ->
                                launchActionViewModel.importSharedImages(document.id)
                            },
                            onDismiss = launchActionViewModel::dismissSharedImages,
                        )
                    }

                    if (launchImportProgress.active) {
                        ScanlyImportProgressOverlay(
                            current = launchImportProgress.current,
                            total = launchImportProgress.total,
                            stageLabel = launchImportProgress.stageLabel,
                        )
                    }
                }
            }
        }
    }
}

private fun handleLaunchActionEvent(
    event: LaunchActionEvent,
    navController: NavHostController,
    onRequestImport: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    when (event) {
        is LaunchActionEvent.OpenScanSession -> {
            navController.navigate(ScanSessionDestination.route(event.documentId))
        }

        is LaunchActionEvent.OpenDocument -> {
            // Pages shared into the open document just appear there; don't stack a second copy.
            val current = navController.currentBackStackEntry
            val alreadyOpen = current?.destination?.route == DocumentDestination.routePattern &&
                current.arguments?.getString(DocumentDestination.documentIdArgument) == event.documentId
            if (!alreadyOpen) navController.navigate(DocumentDestination.route(event.documentId))
        }

        is LaunchActionEvent.OpenTab -> navController.openTabFromOutside(event.route)

        // On top of what is open, so Back returns there, and only once for repeated taps.
        is LaunchActionEvent.OpenTool -> navController.navigate(event.route) { launchSingleTop = true }

        LaunchActionEvent.RequestImportPicker -> onRequestImport()

        is LaunchActionEvent.ShowMessage -> onShowMessage(event.message)
    }
}

private fun ThemeMode.resolveDarkTheme(systemDark: Boolean): Boolean = when (this) {
    ThemeMode.SYSTEM -> systemDark
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}
