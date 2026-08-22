package com.hotspotledger.app.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.ui.components.LedgerDateField
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerNumberField
import com.hotspotledger.app.ui.components.LedgerSelectField
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.components.SuggestTextField
import com.hotspotledger.app.ui.forms.Field
import com.hotspotledger.app.ui.forms.FieldError
import com.hotspotledger.app.ui.forms.LedgerForm
import com.hotspotledger.app.ui.forms.forField
import com.hotspotledger.app.ui.theme.LocalSpacing

/**
 * The shell every editing sheet shares: a title, a scrolling body, and a save button that
 * stays disabled until the form validates.
 *
 * The old sheet had no validation at all — a blank amount became 0.0 and a blank name became
 * a hardcoded Arabic default, so an empty form wrote a real row for zero money in silence.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerFormSheet(
    title: String,
    form: LedgerForm,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    content: @Composable (errors: List<FieldError>) -> Unit,
) {
    val spacing = LocalSpacing.current
    val errors = form.validate()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        // The sheet is the card surface, not a tonal container: it is the same white plane
        // as a card, lifted. The scrim is 44% ink — Material's stock 32% leaves the page
        // behind it competing with the form.
        containerColor = MaterialTheme.colorScheme.surface,
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.44f),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding(),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = spacing.gutter, vertical = spacing.sm),
            )

            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = spacing.gutter),
                verticalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                content(errors)
            }

            Button(
                onClick = onSave,
                enabled = errors.isEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(spacing.gutter),
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

/** A row of mutually exclusive choices — transaction type, debt direction, payment state. */
@Composable
fun ChoiceRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        SectionLabel(label)
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            options.forEach { (key, text) ->
                LedgerFilterChip(
                    selected = key == selected,
                    onClick = { onSelect(key) },
                    label = text,
                )
            }
        }
    }
}

/** Payment method picker, shown only when a movement is actually paid. */
@Composable
fun MethodPicker(
    state: LedgerState,
    selectedId: String?,
    onSelect: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = state.methods.firstOrNull { it.id == selectedId }
    LedgerSelectField(
        selected = selected,
        options = state.methods,
        label = stringResource(R.string.field_payment_method_optional),
        itemLabel = { it.name },
        onSelect = { onSelect(it.id) },
        modifier = modifier,
    )
}

/** Convenience wrappers so each sheet body reads as a list of fields. */
@Composable
fun FormTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    field: String,
    errors: List<FieldError>,
    modifier: Modifier = Modifier,
) {
    val error = errors.forField(field)
    LedgerTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        error = error?.let { stringResource(it.messageRes) },
        modifier = modifier,
    )
}

@Composable
fun FormNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    field: String,
    errors: List<FieldError>,
    modifier: Modifier = Modifier,
) {
    val error = errors.forField(field)
    LedgerNumberField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        error = error?.let { err ->
            err.arg?.let { stringResource(err.messageRes, it) }
                ?: stringResource(err.messageRes)
        },
        modifier = modifier,
    )
}

@Composable
fun FormDateField(
    value: String,
    onValueChange: (String) -> Unit,
    errors: List<FieldError>,
    modifier: Modifier = Modifier,
) {
    val error = errors.forField(Field.DATE)
    LedgerDateField(
        isoValue = value,
        onIsoChange = onValueChange,
        label = stringResource(R.string.field_date),
        error = error?.let { stringResource(it.messageRes) },
        modifier = modifier,
    )
}

@Composable
fun FormSuggestField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    field: String,
    errors: List<FieldError>,
    modifier: Modifier = Modifier,
) {
    val error = errors.forField(field)
    SuggestTextField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        suggestions = suggestions,
        error = error?.let { stringResource(it.messageRes) },
        modifier = modifier,
    )
}

/** Reveals dependent fields with the same motion the rest of the sheet uses. */
@Composable
fun Reveal(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible = visible) { content() }
}
