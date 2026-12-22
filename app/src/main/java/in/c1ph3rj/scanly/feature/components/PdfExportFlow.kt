package `in`.c1ph3rj.scanly.feature.components

import `in`.c1ph3rj.scanly.ui.ScanlyIcons
import androidx.compose.material.icons.outlined.Share
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.outlined.CropLandscape
import androidx.compose.material.icons.outlined.CropPortrait
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.BookExportLayout
import `in`.c1ph3rj.scanly.domain.model.PdfExportOptions
import `in`.c1ph3rj.scanly.domain.model.PdfPageMargin
import `in`.c1ph3rj.scanly.domain.model.PdfPageNumber
import `in`.c1ph3rj.scanly.domain.model.PdfPageOrientation
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize
import `in`.c1ph3rj.scanly.domain.model.ScanMode
import `in`.c1ph3rj.scanly.domain.model.validationError

private val LayoutWidth = 560.dp
private val PageInset = 16.dp

private val PdfOptionsSaver = listSaver(
    save = { options: PdfExportOptions ->
        listOf(
            options.orientation.name, options.pageSize.name, options.margin.name,
            options.pageNumber.name, options.idCardLayout.name, options.searchableText,
            options.password != null, options.bookLayout.name, options.arrangePagesAs.name,
            options.matchMargins,
        )
    },
    restore = { values ->
        PdfExportOptions(
            orientation = PdfPageOrientation.valueOf(values[0] as String),
            pageSize = PdfPageSize.valueOf(values[1] as String),
            margin = PdfPageMargin.valueOf(values[2] as String),
            pageNumber = PdfPageNumber.valueOf(values[3] as String),
            idCardLayout = IdCardExportLayout.valueOf(values[4] as String),
            searchableText = values[5] as Boolean,
            bookLayout = (values.getOrNull(7) as? String)?.let(BookExportLayout::valueOf)
                ?: BookExportLayout.SEPARATE_PAGES,
            arrangePagesAs = (values.getOrNull(8) as? String)?.let(ScanMode::valueOf) ?: ScanMode.DOCUMENT,
            matchMargins = values.getOrNull(9) as? Boolean ?: false,
            // Ask for the password again after recreation without disabling protection.
            password = if (values[6] as Boolean) "" else null,
        )
    },
)

@Composable
internal fun rememberPdfExportOptions(hasIdCardPages: Boolean = false, hasBookPages: Boolean = false): MutableState<PdfExportOptions> {
    val options = rememberSaveable(stateSaver = PdfOptionsSaver) {
        mutableStateOf(PdfExportOptions())
    }
    // The page list loads asynchronously. Keep the user's selection if it was restored.
    val hasAppliedIdDefault = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hasIdCardPages) {
        if (hasIdCardPages && !hasAppliedIdDefault.value) {
            options.value = options.value.copy(idCardLayout = IdCardExportLayout.LARGE_COPY)
            hasAppliedIdDefault.value = true
        }
    }
    val hasAppliedBookDefault = rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(hasBookPages) {
        if (hasBookPages && !hasAppliedBookDefault.value) {
            options.value = options.value.copy(bookLayout = BookExportLayout.SIDE_BY_SIDE)
            hasAppliedBookDefault.value = true
        }
    }
    return options
}

private enum class PdfLayoutPicker {
    ORIENTATION, PAGE_SIZE, MARGINS, ID_CARD, BOOK,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfExportFlow(
    fileName: String,
    detail: String,
    thumbnailPath: String?,
    thumbnailRevision: Long,
    destinationLabel: String?,
    options: PdfExportOptions,
    onOptionsChanged: (PdfExportOptions) -> Unit,
    onDismiss: () -> Unit,
    onSave: (PdfExportOptions) -> Unit,
    onShare: (PdfExportOptions) -> Unit,
    showIdCardLayout: Boolean = false,
    showBookLayout: Boolean = false,
    /** Off for documents with nothing to line up: a single page, or only ID cards. */
    showMatchMargins: Boolean = true,
    /** Card and book layouts offered with the page size, for documents without their own row. */
    pageArrangements: List<ScanMode> = emptyList(),
    isArchive: Boolean = false,
    sheets: PdfSheetsPreview? = null,
) {
    var showDestinations by remember { mutableStateOf(false) }
    var picker by rememberSaveable { mutableStateOf<PdfLayoutPicker?>(null) }
    var passwordConfirmation by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val passwordError = options.validationError()
    val confirmationError = when {
        options.password == null -> null
        passwordConfirmation.isEmpty() -> stringResource(R.string.export_share_confirm_the_password)
        passwordConfirmation != options.password -> stringResource(R.string.export_share_passwords_do_not_match)
        else -> null
    }
    BackHandler(onBack = onDismiss)
    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (isArchive) R.string.group_export_action_separate_pdfs_options
                            else R.string.pdf_export_title,
                        ),
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.zoomable_image_back))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Box(
                    Modifier.fillMaxWidth().navigationBarsPadding(),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            passwordVisible = false
                            showDestinations = true
                        },
                        enabled = passwordError == null && confirmationError == null,
                        modifier = Modifier.widthIn(max = LayoutWidth).fillMaxWidth()
                            .padding(horizontal = PageInset, vertical = 12.dp)
                            .heightIn(min = 48.dp),
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Text(stringResource(R.string.onboarding_continue), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        },
    ) { padding ->
        Box(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = LayoutWidth).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = PageInset, vertical = 8.dp),
            ) {
                PdfExportPreview(fileName, detail, thumbnailPath, thumbnailRevision, isArchive, sheets, options.pageNumber)
                ExportHeading(stringResource(R.string.pdf_export_page_layout))
                if (showBookLayout) {
                    PdfLayoutRow(
                        title = stringResource(R.string.scan_mode_book),
                        value = stringResource(options.bookLayout.labelRes),
                        icon = { BookLayoutIcon(options.bookLayout) },
                        onClick = { picker = PdfLayoutPicker.BOOK },
                    )
                }
                if (showIdCardLayout) {
                    val layout = options.idCardLayout
                    PdfLayoutRow(
                        title = stringResource(R.string.id_card_export_title),
                        value = stringResource(layout.labelRes),
                        icon = { IdCardLayoutIcon(layout, options.pageSize) },
                        onClick = { picker = PdfLayoutPicker.ID_CARD },
                    )
                }
                Text(
                    stringResource(R.string.export_share_page_numbers),
                    modifier = Modifier.padding(top = 8.dp, bottom = 8.dp),
                    style = MaterialTheme.typography.titleSmall,
                )
                PageNumberChoices(options.pageNumber) { selection ->
                    onOptionsChanged(options.copy(pageNumber = selection))
                }
                HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PdfLayoutRow(
                    title = stringResource(R.string.export_share_orientation),
                    value = stringResource(options.orientation.labelRes),
                    icon = { OrientationIcon(options.orientation) },
                    onClick = { picker = PdfLayoutPicker.ORIENTATION },
                )
                PdfLayoutRow(
                    title = stringResource(R.string.export_share_page_size),
                    value = listOfNotNull(
                        stringResource(options.pageSize.labelRes),
                        when (options.arrangePagesAs.takeIf { it in pageArrangements }) {
                            ScanMode.ID_CARD -> stringResource(options.idCardLayout.labelRes)
                            ScanMode.BOOK -> stringResource(options.bookLayout.labelRes)
                            else -> null
                        },
                    ).joinToString(" · "),
                    icon = { ExportLayoutIcon(R.drawable.ic_export_page_size) },
                    onClick = { picker = PdfLayoutPicker.PAGE_SIZE },
                )
                PdfLayoutRow(
                    title = stringResource(R.string.export_share_margins),
                    value = stringResource(options.margin.labelRes),
                    icon = { ExportLayoutIcon(R.drawable.ic_export_margins) },
                    onClick = { picker = PdfLayoutPicker.MARGINS },
                )
                if (showMatchMargins) {
                    PdfOptionToggle(
                        title = stringResource(R.string.pdf_match_margins_title),
                        summary = stringResource(R.string.pdf_match_margins_summary),
                        enabled = options.matchMargins,
                        icon = { ExportLayoutIcon(R.drawable.ic_export_margins) },
                        onToggle = { onOptionsChanged(options.copy(matchMargins = it)) },
                    )
                }
                ExportHeading(stringResource(R.string.pdf_export_text_and_security))
                PdfOptionToggle(
                    title = stringResource(R.string.export_share_searchable_text),
                    enabled = options.searchableText,
                    icon = { Icon(ScanlyIcons.RecognizeText, null, tint = MaterialTheme.colorScheme.primary) },
                    onToggle = { onOptionsChanged(options.copy(searchableText = it)) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                PdfOptionToggle(
                    title = stringResource(R.string.export_share_password_protection),
                    enabled = options.password != null,
                    icon = { Icon(Icons.Outlined.Lock, null, tint = MaterialTheme.colorScheme.primary) },
                    onToggle = { enabled ->
                        passwordVisible = false
                        passwordConfirmation = ""
                        onOptionsChanged(options.copy(password = if (enabled) "" else null))
                    },
                )
                options.password?.let { password ->
                    PdfPasswordFields(
                        password = password,
                        passwordConfirmation = passwordConfirmation,
                        passwordVisible = passwordVisible,
                        passwordError = passwordError,
                        confirmationError = confirmationError,
                        onPasswordChanged = { onOptionsChanged(options.copy(password = it)) },
                        onConfirmationChanged = { passwordConfirmation = it },
                        onPasswordVisibilityChanged = { passwordVisible = !passwordVisible },
                    )
                }
            }
        }
    }

    val closePicker = { picker = null }
    when (picker) {
        PdfLayoutPicker.ORIENTATION -> PdfExportChoiceDialog(
            title = stringResource(R.string.export_share_orientation),
            choices = PdfPageOrientation.entries,
            current = options.orientation,
            label = { stringResource(it.labelRes) },
            description = {
                if (it == PdfPageOrientation.AUTO)
                    stringResource(R.string.export_share_auto_follows_each_scanned_page) else null
            },
            icon = { OrientationIcon(it) },
            onDismiss = closePicker,
            onSelect = { onOptionsChanged(options.copy(orientation = it)) },
        )
        PdfLayoutPicker.PAGE_SIZE -> PdfPageSizeSheet(
            options = options,
            pageArrangements = pageArrangements,
            hasIdCardPages = showIdCardLayout,
            onOptionsChanged = onOptionsChanged,
            onDismiss = closePicker,
        )
        PdfLayoutPicker.MARGINS -> PdfExportChoiceDialog(
            title = stringResource(R.string.export_share_margins),
            choices = PdfPageMargin.entries,
            current = options.margin,
            label = { stringResource(it.labelRes) },
            icon = { MarginIcon(it) },
            onDismiss = closePicker,
            onSelect = { onOptionsChanged(options.copy(margin = it)) },
        )
        PdfLayoutPicker.BOOK -> PdfExportChoiceDialog(
            title = stringResource(R.string.scan_mode_book),
            choices = BookExportLayout.entries,
            current = options.bookLayout,
            label = { stringResource(it.labelRes) },
            icon = { BookLayoutIcon(it) },
            onDismiss = closePicker,
            onSelect = { onOptionsChanged(options.copy(bookLayout = it)) },
        )
        PdfLayoutPicker.ID_CARD -> PdfExportChoiceDialog(
            title = stringResource(R.string.id_card_export_title),
            choices = IdCardExportLayout.entries,
            current = options.idCardLayout,
            label = { stringResource(it.labelRes) },
            description = { stringResource(it.descriptionRes) },
            icon = { IdCardLayoutIcon(it, options.pageSize) },
            onDismiss = closePicker,
            onSelect = { onOptionsChanged(options.copy(idCardLayout = it)) },
        )
        null -> Unit
    }

    if (showDestinations) {
        PdfSaveOrShareSheet(
            fileName = fileName,
            detail = detail,
            destinationLabel = destinationLabel,
            isArchive = isArchive,
            onDismiss = { showDestinations = false },
            onSave = {
                showDestinations = false
                onSave(options)
            },
            onShare = {
                showDestinations = false
                onShare(options)
            },
        )
    }
}

@Composable
private fun ExportHeading(text: String) {
    Text(
        text,
        modifier = Modifier.padding(top = 14.dp, bottom = 2.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun PdfExportPreview(
    fileName: String,
    detail: String,
    thumbnailPath: String?,
    thumbnailRevision: Long,
    isArchive: Boolean,
    sheets: PdfSheetsPreview?,
    pageNumber: PdfPageNumber,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (sheets?.firstSheet != null) {
                // Cards and book spreads: the first sheet as it will print, not just its first image.
                CombinedSheetPreview(sheets.firstSheet, sheets.revisions, pageNumber, Modifier.size(104.dp, 136.dp))
            } else {
                CachedThumbnail(
                    thumbnailPath = thumbnailPath,
                    title = fileName,
                    contentRevision = thumbnailRevision,
                    modifier = Modifier.size(80.dp, 104.dp),
                    shape = RoundedCornerShape(8.dp),
                    contentScale = ContentScale.Fit,
                    placeholderIcon = { ExportFileIcon(isArchive, Modifier.size(40.dp)) },
                    containerColor = MaterialTheme.colorScheme.surface,
                )
            }
            ExportFileLabel(fileName, detail, MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

@Composable
private fun ExportFileLabel(fileName: String, detail: String, detailColor: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = fileName,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = detailColor)
    }
}

@Composable
private fun PageNumberChoices(selected: PdfPageNumber, onSelect: (PdfPageNumber) -> Unit) {
    BoxWithConstraints {
        val columns = if (maxWidth < 310.dp || LocalDensity.current.fontScale >= 1.45f) 2 else 4
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PdfPageNumber.entries.chunked(columns).forEach { choices ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    choices.forEach { choice ->
                        PageNumberTile(
                            number = choice,
                            selected = choice == selected,
                            onClick = { onSelect(choice) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PageNumberTile(
    number: PdfPageNumber,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    ExportChoiceTile(selected, onClick, modifier) {
        PageNumberIcon(number, if (selected) colors.primary else colors.onSurfaceVariant)
        Text(
            stringResource(number.labelRes),
            style = MaterialTheme.typography.labelLarge,
            textAlign = TextAlign.Center,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}

/** A radio choice drawn as a card: picture on top, text below, a check when selected. */
@Composable
internal fun ExportChoiceTile(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerLow,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, if (selected) colors.primary else colors.outlineVariant),
    ) {
        Box(Modifier.selectable(selected, role = Role.RadioButton, onClick = onClick)) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                content = content,
            )
            if (selected) {
                Icon(
                    Icons.Filled.CheckCircle,
                    null,
                    Modifier.align(Alignment.TopEnd).padding(4.dp).size(16.dp),
                    tint = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun PageNumberIcon(number: PdfPageNumber, tint: Color) {
    Box(Modifier.size(32.dp, 38.dp)) {
        Icon(painterResource(R.drawable.ic_export_page), null, Modifier.fillMaxSize(), tint = tint)
        val footer = when (number) {
            PdfPageNumber.NONE -> null
            PdfPageNumber.BOTTOM_LEFT -> AbsoluteAlignment.BottomLeft
            PdfPageNumber.BOTTOM_CENTER -> Alignment.BottomCenter
            PdfPageNumber.BOTTOM_RIGHT -> AbsoluteAlignment.BottomRight
        }
        if (footer != null) {
            // Fixed-size numeral is part of the artwork. The accessible label is on the tile.
            CompositionLocalProvider(
                LocalDensity provides Density(LocalDensity.current.density),
            ) {
                Text(
                    "1",
                    modifier = Modifier.align(footer).padding(horizontal = 5.dp, vertical = 3.dp)
                        .semantics { hideFromAccessibility() },
                    color = tint,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun PdfLayoutRow(title: String, value: String, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().semantics { role = Role.Button },
        shape = MaterialTheme.shapes.medium,
        color = Color.Transparent,
    ) {
        Row(
            Modifier.heightIn(min = 54.dp).padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            icon()
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                null,
                Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

@Composable
private fun PdfOptionToggle(
    title: String,
    enabled: Boolean,
    icon: @Composable () -> Unit,
    summary: String? = null,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .clip(MaterialTheme.shapes.medium)
            .toggleable(enabled, role = Role.Switch, onValueChange = onToggle)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        icon()
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (summary != null) {
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun OrientationIcon(orientation: PdfPageOrientation) {
    val tint = MaterialTheme.colorScheme.primary
    when (orientation) {
        PdfPageOrientation.AUTO -> ExportLayoutIcon(R.drawable.ic_export_orientation)
        PdfPageOrientation.PORTRAIT -> Icon(Icons.Outlined.CropPortrait, null, tint = tint)
        PdfPageOrientation.LANDSCAPE -> Icon(Icons.Outlined.CropLandscape, null, tint = tint)
    }
}

@Composable
private fun ExportLayoutIcon(@DrawableRes drawable: Int) {
    Icon(painterResource(drawable), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
}

@Composable
private fun MarginIcon(margin: PdfPageMargin) {
    ExportLayoutIcon(
        when (margin) {
            PdfPageMargin.NONE -> R.drawable.ic_export_page
            PdfPageMargin.SMALL -> R.drawable.ic_export_margins
            PdfPageMargin.LARGE -> R.drawable.ic_export_large_margins
        },
    )
}

@Composable
private fun <T> PdfExportChoiceDialog(
    title: String,
    choices: List<T>,
    current: T,
    label: @Composable (T) -> String,
    icon: @Composable (T) -> Unit,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    description: @Composable (T) -> String? = { null },
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                choices.forEach { choice ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 50.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .selectable(choice == current, role = Role.RadioButton) {
                                onSelect(choice)
                                onDismiss()
                            }.padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        icon(choice)
                        Column(Modifier.weight(1f)) {
                            Text(label(choice), style = MaterialTheme.typography.bodyLarge)
                            description(choice)?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        RadioButton(selected = choice == current, onClick = null)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.export_share_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PdfSaveOrShareSheet(
    fileName: String,
    detail: String,
    destinationLabel: String?,
    isArchive: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    ScanlyModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = { MaterialTheme.colorScheme.surface },
    ) {
        ScanlySheetContent(modifier = Modifier.verticalScroll(rememberScrollState())) {
            Text(
                stringResource(R.string.pdf_export_save_or_share),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.shapes.medium)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExportFileIcon(isArchive, Modifier.size(36.dp))
                ExportFileLabel(fileName, detail, MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val saveLabel = stringResource(if (isArchive) R.string.group_detail_save_pdfs_as_zip else R.string.document_detail_save_pdf)
            val shareLabel = stringResource(if (isArchive) R.string.group_detail_share_pdfs_as_zip else R.string.document_detail_share_pdf)
            val shareDescription = stringResource(R.string.pdf_export_choose_an_app)
            BoxWithConstraints {
                if (maxWidth < 276.dp || LocalDensity.current.fontScale >= 1.6f) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportDestinationTile(saveLabel, destinationLabel, true, onSave, Modifier.fillMaxWidth())
                        ExportDestinationTile(shareLabel, shareDescription, false, onShare, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ExportDestinationTile(saveLabel, destinationLabel, true, onSave, Modifier.weight(1f).fillMaxHeight())
                        ExportDestinationTile(shareLabel, shareDescription, false, onShare, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportDestinationTile(
    title: String,
    description: String?,
    isSave: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { role = Role.Button },
        shape = MaterialTheme.shapes.large,
        color = if (isSave) colors.primaryContainer else colors.secondaryContainer,
        contentColor = if (isSave) colors.onPrimaryContainer else colors.onSecondaryContainer,
    ) {
        Column(
            Modifier.heightIn(min = 122.dp).padding(horizontal = 6.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterVertically),
        ) {
            if (isSave) {
                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Folder, null, Modifier.fillMaxSize(), tint = colors.primary)
                    Icon(Icons.Filled.ArrowDownward, null, Modifier.padding(top = 4.dp).size(18.dp), tint = colors.onPrimary)
                }
            } else {
                Icon(Icons.Outlined.Share, null, Modifier.size(38.dp), tint = colors.primary)
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            if (description != null) {
                Text(description, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
internal fun ExportFileIcon(isArchive: Boolean, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.primary) {
    if (isArchive) {
        Icon(Icons.Outlined.FolderZip, null, modifier, tint = tint)
    } else {
        PdfFileIcon(modifier)
    }
}

@Composable
internal fun BookLayoutIcon(layout: BookExportLayout, iconSize: Dp = 24.dp) {
    when (layout) {
        BookExportLayout.SIDE_BY_SIDE -> CombinedSheetIcon(horizontal = true, iconSize)
        BookExportLayout.STACKED -> CombinedSheetIcon(horizontal = false, iconSize)
        BookExportLayout.SEPARATE_PAGES -> IdCardLayoutIcon(IdCardExportLayout.SEPARATE_PAGES, iconSize = iconSize)
    }
}
