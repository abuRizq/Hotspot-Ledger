package com.hotspotledger.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.X
import com.hotspotledger.app.R
import com.hotspotledger.app.data.isoDateToEpochMillis
import com.hotspotledger.app.data.isoToDmy
import androidx.compose.ui.graphics.vector.ImageVector
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.PillShape
import java.time.Instant
import java.time.ZoneOffset
import com.hotspotledger.app.ui.theme.LocalLedgerAccents

/**
 * The standard text field. Built on [OutlinedTextField] so it inherits Material's focus
 * handling, error styling and — crucially — the supporting-text slot the old hand-rolled
 * `BasicTextField` never had, which is why the previous app could not show a validation
 * message anywhere.
 */
@Composable
fun LedgerTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Column(modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            singleLine = singleLine,
            trailingIcon = trailingIcon,
            enabled = enabled,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Numeric variant — decimal keypad, and it accepts a leading "-". */
@Composable
fun LedgerNumberField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    placeholder: String? = null,
) = LedgerTextField(
    value = value,
    onValueChange = onValueChange,
    label = label,
    modifier = modifier,
    placeholder = placeholder,
    error = error,
    keyboardType = KeyboardType.Number,
)

/**
 * The search box that drops out of the app bar.
 *
 * Distinct from [LedgerTextField] in having no label: the panel only exists while you are
 * searching, so a floating «بحث» caption above the box would name what is already obvious
 * and cost a line of a panel that is measured in them.
 *
 * The clear button is the reason this is a component rather than a call site. Search is a
 * filter with no chip of its own — nothing outside this box says the list is narrowed — so
 * emptying it has to be one tap from inside it.
 */
@Composable
fun LedgerSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        leadingIcon = {
            Icon(
                imageVector = Lucide.Search,
                // The placeholder already says what the box is for; announcing the glyph
                // as well would make TalkBack read the field's purpose twice.
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = {
            if (value.isNotEmpty()) {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(
                        imageVector = Lucide.X,
                        contentDescription = stringResource(R.string.cd_clear_search),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * The one chip.
 *
 * The design system has a single chip class and it is fully rounded — `--radius-pill`.
 * Material's is `shapes.small`, so every chip in the app was rendering at the 10dp card
 * radius instead, and there is no theme slot to correct that in: `shapes.small` is also the
 * text fields' and the buttons' radius, so moving it would round those to capsules too.
 *
 * Hence a component rather than a token. Fourteen call sites each passing `shape =
 * PillShape` is fourteen chances for the fifteenth to forget, which is the same reason
 * [LedgerTextButton] exists.
 *
 * Everything else already resolves correctly through the colour scheme: a selected chip
 * fills with ink and knocks its label out of it (`secondaryContainer`), an unselected one is
 * transparent behind a hairline (`outline`) with muted lettering. The label takes the chip's
 * own type slot — do not hand it a smaller one, since a chip that letters itself differently
 * from its neighbours is the thing this is here to prevent.
 *
 * @param leadingIconDescription usually null: a glyph beside a label that already says the
 *   same thing is decoration, and naming it makes a screen reader say it twice.
 */
@Composable
fun LedgerFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    leadingIconDescription: String? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = leadingIconDescription,
                    modifier = Modifier.size(FilterChipDefaults.IconSize),
                )
            }
        },
        shape = PillShape,
    )
}

/**
 * A dropdown keyed by **identity**, not display text.
 *
 * The old `SelectField` passed the selected *name* back to the caller, so two packages
 * sharing a name were indistinguishable and the wrong row could be picked. Here the caller
 * receives the item itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> LedgerSelectField(
    selected: T?,
    options: List<T>,
    label: String,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = selected?.let(itemLabel) ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = MaterialTheme.shapes.small,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(androidx.compose.material3.MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                val isSelected = option == selected
                DropdownMenuItem(
                    text = { Text(itemLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    },
                    trailingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = null,
                                tint = LocalLedgerAccents.current.brandText,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

/**
 * A text field with inline suggestions — counterparties, vendors, asset categories.
 * Suggestions are substring matches over values already in the ledger, which is how the
 * app avoids a typo silently creating a second party.
 */
@Composable
fun SuggestTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    suggestions: List<String>,
    modifier: Modifier = Modifier,
    error: String? = null,
    maxSuggestions: Int = 8,
) {
    val spacing = LocalSpacing.current
    val matches = remember(value, suggestions) {
        if (value.isBlank()) {
            emptyList()
        } else {
            suggestions.filter { it.contains(value, ignoreCase = true) && it != value }
                .take(maxSuggestions)
        }
    }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
        LedgerTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            error = error,
        )
        if (matches.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                matches.forEach { suggestion ->
                    LedgerFilterChip(
                        selected = false,
                        onClick = { onValueChange(suggestion) },
                        label = suggestion,
                    )
                }
            }
        }
    }
}

/**
 * An ISO (`yyyy-MM-dd`) date field backed by the Material date picker.
 *
 * The old app shipped free-text date entry with no parsing and no picker — listed as a
 * known gap in the README — so an unparseable string could be written straight to the DB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDateField(
    isoValue: String,
    onIsoChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    var showPicker by remember { mutableStateOf(false) }

    Box(modifier) {
        OutlinedTextField(
            value = if (isoValue.isBlank()) "" else isoToDmy(isoValue),
            onValueChange = {},
            readOnly = true,
            enabled = false,
            label = { Text(label) },
            isError = error != null,
            supportingText = error?.let { { Text(it) } },
            trailingIcon = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        imageVector = Lucide.Calendar,
                        contentDescription = stringResource(R.string.field_date),
                    )
                }
            },
            shape = MaterialTheme.shapes.small,
            colors = disabledLooksEnabled(),
            modifier = Modifier.fillMaxWidth(),
        )
        // The field itself is a button: tapping anywhere opens the picker.
        Box(
            Modifier
                .matchParentSize()
                .padding(end = 48.dp)
                .clickable { showPicker = true },
        )
    }

    if (showPicker) {
        val initialMillis = remember(isoValue) {
            isoDateToEpochMillis(isoValue).takeIf { it > 0L }
                ?: System.currentTimeMillis()
        }
        val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                LedgerTextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val iso = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toString()
                        onIsoChange(iso)
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                LedgerTextButton(onClick = { showPicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

/** Keeps a read-only field looking active rather than greyed out. */
@Composable
private fun disabledLooksEnabled() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    disabledTextColor = MaterialTheme.colorScheme.onSurface,
    disabledBorderColor = MaterialTheme.colorScheme.outline,
    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
)

