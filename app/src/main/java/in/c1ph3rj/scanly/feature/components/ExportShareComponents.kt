package `in`.c1ph3rj.scanly.feature.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import `in`.c1ph3rj.scanly.R
import `in`.c1ph3rj.scanly.domain.model.IdCardExportLayout
import `in`.c1ph3rj.scanly.domain.model.MaximumPdfPasswordLength
import `in`.c1ph3rj.scanly.domain.model.PdfPageSize

/** The file type badge for PDFs. Its colour identifies the file type. */
@Composable
internal fun PdfFileIcon(modifier: Modifier = Modifier) {
    Icon(painterResource(R.drawable.ic_export_pdf_file), null, modifier, tint = Color.Unspecified)
}

/**
 * A single tappable export/share action row used across the document and folder
 * export sheets. Optionally shows a supporting description line.
 */
@Composable
fun ExportActionRow(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    description: String? = null,
) {
    ExportActionRow(title, enabled, onClick, description) { tint ->
        Icon(icon, contentDescription = null, tint = tint)
    }
}

@Composable
internal fun ExportActionRow(
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    description: String? = null,
    leadingIcon: @Composable (Color) -> Unit,
) {
    val enabledTitleColor = MaterialTheme.colorScheme.onSurface
    val enabledDescriptionColor = MaterialTheme.colorScheme.onSurfaceVariant
    val disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leadingIcon(if (enabled) MaterialTheme.colorScheme.primary else disabledContentColor)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (enabled) enabledTitleColor else disabledContentColor,
                )
                if (description != null) {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (enabled) enabledDescriptionColor else disabledContentColor,
                    )
                }
            }
        }
    }
}

@Composable
internal fun IdCardLayoutIcon(
    layout: IdCardExportLayout,
    pageSize: PdfPageSize = PdfPageSize.FIT,
    iconSize: Dp = 24.dp,
) {
    when (layout) {
        IdCardExportLayout.SEPARATE_PAGES ->
            Icon(Icons.Outlined.ContentCopy, null, Modifier.size(iconSize), tint = MaterialTheme.colorScheme.primary)
        IdCardExportLayout.LARGE_COPY -> CombinedSheetIcon(horizontal = false, iconSize)
        IdCardExportLayout.ID_COPY -> IdCopyIcon(onPaper = pageSize != PdfPageSize.FIT, iconSize)
    }
}

/** Two small cards: next to each other at the top of a sheet of paper, or on a sheet cut to them. */
@Composable
private fun IdCopyIcon(onPaper: Boolean, iconSize: Dp) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(iconSize)) {
        val sheet = if (onPaper) Size(size.width * .72f, size.height * .94f) else Size(size.width * .60f, size.height * .74f)
        val origin = Offset((size.width - sheet.width) / 2, (size.height - sheet.height) / 2)
        drawRect(tint, origin, sheet, style = Stroke(1.5.dp.toPx()))
        val card = if (onPaper) Size(sheet.width * .33f, sheet.height * .17f) else Size(sheet.width * .66f, sheet.height * .30f)
        val inset = if (onPaper) Offset(sheet.width * .13f, sheet.height * .13f) else Offset(sheet.width * .17f, sheet.height * .15f)
        val step = if (onPaper) Offset(sheet.width * .41f, 0f) else Offset(0f, sheet.height * .40f)
        repeat(2) { drawRect(tint, origin + inset + step * it.toFloat(), card) }
    }
}

@Composable
internal fun CombinedSheetIcon(horizontal: Boolean, iconSize: Dp = 24.dp) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(iconSize)) {
        val width = if (horizontal) size.width * .94f else size.width * .72f
        val height = if (horizontal) size.height * .72f else size.height * .94f
        val origin = Offset((size.width - width) / 2, (size.height - height) / 2)
        drawRect(tint, origin, Size(width, height), style = Stroke(1.5.dp.toPx()))
        val slot = Size(if (horizontal) width / 2 else width, if (horizontal) height else height / 2)
        val image = Size(slot.width * .74f, slot.height * .68f)
        repeat(2) { index ->
            val offset = if (horizontal) Offset(slot.width * index, 0f) else Offset(0f, slot.height * index)
            drawRect(tint, origin + offset + Offset((slot.width - image.width) / 2, (slot.height - image.height) / 2), image)
        }
    }
}

@Composable
internal fun PdfPasswordFields(
    password: String,
    passwordConfirmation: String,
    passwordVisible: Boolean,
    passwordError: String?,
    confirmationError: String?,
    onPasswordChanged: (String) -> Unit,
    onConfirmationChanged: (String) -> Unit,
    onPasswordVisibilityChanged: () -> Unit,
) {
    // An empty field is "not filled in yet", not a mistake: keep the hint (and Continue disabled)
    // instead of turning the field red the moment password protection is switched on.
    val shownPasswordError = passwordError?.takeIf { password.isNotEmpty() }
    val shownConfirmationError = confirmationError?.takeIf { passwordConfirmation.isNotEmpty() }
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = password,
            onValueChange = { value ->
                onPasswordChanged(value.take(MaximumPdfPasswordLength))
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.export_share_pdf_password)) },
            singleLine = true,
            isError = shownPasswordError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = if (passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            trailingIcon = {
                IconButton(onClick = onPasswordVisibilityChanged) {
                    Icon(
                        imageVector = if (passwordVisible) {
                            Icons.Outlined.VisibilityOff
                        } else {
                            Icons.Outlined.Visibility
                        },
                        contentDescription = if (passwordVisible) stringResource(R.string.export_share_hide_password) else stringResource(R.string.export_share_show_password),
                    )
                }
            },
            supportingText = {
                Text(shownPasswordError ?: stringResource(R.string.export_share_4_64_characters_send_it))
            },
        )
        OutlinedTextField(
            value = passwordConfirmation,
            onValueChange = { value ->
                onConfirmationChanged(value.take(MaximumPdfPasswordLength))
            },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.export_share_confirm_password)) },
            singleLine = true,
            isError = shownConfirmationError != null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            visualTransformation = PasswordVisualTransformation(),
            supportingText = {
                // Empty: "Confirm the password" as a neutral prompt; red only once something is typed.
                Text(confirmationError ?: stringResource(R.string.export_share_passwords_match))
            },
        )
    }
}
