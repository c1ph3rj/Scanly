# Testing

Test coverage and how to run tests in Scanly **v1.0.26**.

For edge-to-edge changes, check Welcome, Settings › Language, and the full-screen image and PDF previews with gesture and three-button navigation. Include a landscape display cutout and verify that controls stay inside the safe area. Check older Android for transparent system bars and Android 15 or later for the enforced layout.

## Running tests

```powershell
# Unit tests (no device required)
./gradlew.bat testDebugUnitTest

# Instrumented tests (device/emulator required)
./gradlew.bat connectedDebugAndroidTest

# Lint
./gradlew.bat lintDebug

# Maestro UI flows (device/emulator required, needs Maestro)
.maestro/run.ps1
```

## Unit tests (`app/src/test/`)

**163 JVM test source files** (150 test classes; the rest are in-memory fakes and helpers) cover core logic:

| Area | Test files |
| --- | --- |
| ML / geometry | `DocumentCornerQuadTest`, `DocumentQuadPolicyTest`, `DocumentGatePolicyTest`, `CornerRegressionDecoderTest`, `BookPageQuadAnalyzerTest`, `AutomaticDocumentModelSelectionPolicyTest`, `PerspectiveQuadMathTest`, `CropQuadEditorTest` |
| Page engine | `PagePipelineTest` (step order, failures, cancellation, who releases which image), `PageRecipeTest`, `PagePhotosTest` |
| Processing | `AdaptivePageFilterTuningTest`, `PageFilterPresetTest`, `PageFilterAdjustmentsTest` |
| Camera | `CaptureStabilityTrackerTest`, `DocumentGateStabilityTrackerTest`, `StableCornerSelectorTest`, `CaptureFrameQualityAnalyzerTest`, `CameraOverlayMapperTest`, `CameraPermissionSupportTest`, `ScanSessionScreenTest` |
| UI / layout | `AdaptiveLayoutTest`, `PreviewImageSizerTest`, `ZoomableImageStateTest`, `ToolArtDecodeWidthTest`, `OnboardingLayoutModeTest`, `WelcomeLanguageMatchTest` (welcome-screen language search) |
| Formatting | `StorageFormatterTest`, `DocumentPresentationFormatterTest`, `DocumentPreviewPathResolverTest` |
| Domain models | `DocumentCornerModelTest`, `ExportDestinationTest`, `PageFilterPresetTest`, `PdfExportOptionsTest` |
| Feature logic | `LibraryUiStateTest`, `DocumentDetailSelectionResolverTest`, `PageImagePreviewSelectionResolverTest`, `SuggestDocumentTitleUseCaseTest`, `DocumentSplitPartsTest`, `ScanlyLaunchActionTest`, `LibraryCardPresentationTest`, `DocumentPageTilePresentationTest` |
| Page text search | `LibrarySearchRankerTest`, `NameMatcherTest`, `RecentSearchesTest`, `SearchQueryTest`, `SnippetParserTest`, `SpellingSuggesterTest`, `DocumentKindClassifierTest`, `TextReflowTest` |
| Signing | `InkStrokeBuilderTest`, `SignGeometryTest`, `SignMarkCodecTest`, `SignEditorControllerTest`, `SignOverlayGeometryTest` |
| Flow / use case | `DocumentLibraryFlowTest`, `ScanSessionAndPageEditFlowTest`, `ExportAndClearDataFlowTest`, `ToolsSettingsAndLaunchActionFlowTest` |
| Updates | `AppUpdateDialogCooldownTest`, `ReleaseMarkdownParserTest`, `AppVersionComparatorTest`, `GitHubAppUpdateRepositoryTest`, `PlayInAppUpdatePolicyTest` |
| Export | `PdfPageLayoutResolverTest`, `IdCardCopyLayoutTest` |
| ID cards | `CardEdgeFinderTest`, `CardShapesDetectionTest` (generated cards of many shapes), orientation tracking |
| Help & FAQ | `HelpCatalogTest` (every tool has a topic, quoted labels exist), `HelpSearchTest` |
| Favourite tools and widgets | `FavoriteToolsPolicyTest`, `ToolOpenedByTest`, `HomeToolsLayoutTest`, `WidgetLayoutsTest`, `ScanlyLaunchRequestTest` |
| Tools presentation | `PdfReaderPresentationTest`, `PdfToolPresentationTest`, `QrToolPresentationTest`, `PdfSplitPlanTest` (split range parsing, every-N and extract plans) |
| Navigation | `PdfToolSourceArgumentTest` (PDF tool `source` argument encode/decode) |

### Placement convention

Mirror the source package:

```
app/src/test/java/in/c1ph3rj/scanly/{matching/package}/YourTest.kt
```

## Instrumented tests (`app/src/androidTest/`)

| File | Coverage |
| --- | --- |
| `ScanlyDeviceUiTest.kt` | Real `MainActivity`: onboarding → Home, Library / Tools / Settings chrome, QR generate preview |
| `AppLocaleDeviceTest.kt` | Locale resources, immediate switching on Welcome, pending and applied choices in Settings, System default and saved language after activity recreation |
| `ScanlyDeviceUiRobot.kt` | Shared Compose/UiAutomator helpers for the device UI suite |
| `WelcomeScreenTest.kt` | Welcome screen: logo and phone-language default, language pick and search, one- and two-pane layouts at phone, small-phone, landscape and tablet sizes, flow order and Back |
| `OnboardingScreenTest.kt` | Compose UI test for onboarding screen |
| `OpenCvPageFilterProcessorTest.kt` | Device-side OpenCV filter engine checks (flatten, color marks, preview/save parity) |
| `PageEngineTest.kt` | The page engine on generated photos: the editor's phase-by-phase preview equals the saved page pixel for pixel, bitmap ownership, Auto, AI fallback, thumbnails |
| `PageCleanupTest.kt` | Straighten, show-through removal and text box finding on generated pages |
| `ExampleInstrumentedTest.kt` | Package name smoke test |
| `LibraryRedesignTest.kt` | Library screen layout and key actions |
| `ScanModeMigrationTest.kt`, `TagsAndNamingTemplatesMigrationTest.kt`, `PageTextMigrationTest.kt` | Room migrations for scan modes, tags and naming templates, and page text |
| `SearchablePdfExportDeviceTest.kt` | Searchable PDF export |
| `GuidedCaptureDeviceTest.kt` | Card and book detection inside the camera guide |
| `IdCardDetectionDeviceTest.kt` | ID card detection with the real models on generated cards, and the guide turning. Needs the git-ignored models and takes over 30 minutes |

`connectedDebugAndroidTest` can uninstall the app afterwards, which deletes the library on that device. On a device whose library matters, install both APKs with `adb install -r` and start single classes with `adb shell am instrument`.

Device UI tests use Android Test Orchestrator and clear app data between cases. Full run/install instructions: [running-and-testing.md](running-and-testing.md).

## Maestro UI tests (`.maestro/`)

39 flows drive the installed debug app from the outside, the way a person does, including the system photo and file pickers:

| Area | Flows |
| --- | --- |
| Onboarding, navigation, help and settings | 01, 02, 11, 12, 33, 34, 35 |
| Documents, page editor, folders, tags and the library | 03, 04, 07, 08, 24, 26, 27, 28, 29, 31, 32 |
| Text recognition and search | 05, 20, 22 |
| Export | 06, 30 |
| PDF tools, QR and signatures | 09, 10, 14 to 19, 21, 23 |
| Camera, retake, ID card and book scanning | 13, 25, 36 |
| Files from other apps, screen sizes, offline | 37, 38, 39 |

Run them with `.maestro/run.ps1`, not plain `maestro test`: the script makes new test documents, copies Scanly's data aside, restores it and checks every file. It only runs on a debug build. The emulator's camera shows a made-up scene, so edge detection and auto-capture still need a phone. Setup, options and the full list are in [../../.maestro/README.md](../../.maestro/README.md).

## JVM flow tests (`domain/usecase/`)

These call shipped use cases with in-memory fakes (no device):

| File | Coverage |
| --- | --- |
| `DocumentLibraryFlowTest` | Document/group lifecycle, library visibility, page reorder/delete |
| `ScanSessionAndPageEditFlowTest` | Scan add vs retake routes, import cap, crop/filter/adjust |
| `ExportAndClearDataFlowTest` | PDF/ZIP export, export-cache cleanup, clear-all-data |
| `ToolsSettingsAndLaunchActionFlowTest` | QR, PDF toolkit, prefs/onboarding, launch-action redirects |

## Coverage gaps

Still not covered by unit or instrumented tests on-device or with real I/O (prioritized). The Maestro flows exercise parts of 2, 3 and 5 through the UI: exported files are saved and reopened, a page's words are read and found by search, and the theme survives a restart.

1. **Persistence integration** — repository round-trips
2. **Export end-to-end** — ZIP bytes from the real exporter and save-to-destination
3. **Page-text recognition integration** — ML Kit recognition, its download through Google Play services, and background indexing on representative scans
4. **Capture instrumented** — Camera session on device (gate + multi-model path)
5. **Settings DataStore** — preference round-trips against real DataStore (JVM tests cover use-case persistence against an in-memory settings store)

## What to test when contributing

| Change type | Minimum verification |
| --- | --- |
| Geometry / processing math | Unit test |
| ML policy (gate, quad, book, auto-select) | Unit test for pure policy helpers |
| ViewModel state logic | Unit test for resolvers/state |
| New use case | Unit test if non-trivial |
| UI layout | Screenshot or instrumented test for critical flows |
| Shell navigation / onboarding | `ScanlyDeviceUiTest` on a connected device, or `.maestro/run.ps1 -Tags smoke` |
| A flow a Maestro test covers | Run that flow, and update it if the screen changed |
| Room migration | Manual test on device with old schema data |
| User-facing feature | Update docs + manual device verification |

## Related docs

- [running-and-testing.md](running-and-testing.md) — install the app, emulator/adb, JVM and device UI suites
- [../../.maestro/README.md](../../.maestro/README.md) — Maestro UI tests
- [setup.md](setup.md) — build commands
- [conventions.md](conventions.md) — code placement rules
- [../../CONTRIBUTING.md](../../CONTRIBUTING.md) — contribution expectations
