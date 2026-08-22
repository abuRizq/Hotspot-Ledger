package com.hotspotledger.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.composables.icons.lucide.ArrowDownUp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Inbox
import com.composables.icons.lucide.ListFilter
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pencil
import com.composables.icons.lucide.Search
import com.composables.icons.lucide.Trash2
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.RegisterDay
import com.hotspotledger.app.data.RegisterQuery
import com.hotspotledger.app.data.RegisterResult
import com.hotspotledger.app.data.RegisterRow
import com.hotspotledger.app.data.RegisterSort
import com.hotspotledger.app.data.TxSource
import com.hotspotledger.app.data.dayLabel
import com.hotspotledger.app.data.groupRegisterByDay
import com.hotspotledger.app.data.isEditable
import com.hotspotledger.app.data.todayIso
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.DateText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.LedgerDivider
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerSearchField
import com.hotspotledger.app.ui.components.LedgerTextButton
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.LoadingState
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.i18n.label
import com.hotspotledger.app.ui.i18n.presetDateRanges
import com.hotspotledger.app.ui.i18n.registerRowIcon
import com.hotspotledger.app.ui.i18n.title
import com.hotspotledger.app.ui.theme.LedgerMotion
import com.hotspotledger.app.ui.theme.LocalLedgerAccents
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.MoneyToneDefaults
import com.hotspotledger.app.ui.theme.toTone

/**
 * The unified activity register, read day by day.
 *
 * The screen's shape follows from one observation: a ledger is not consulted a row at a
 * time. The question is "how did today go", and a flat column of movements answers it only
 * by mental arithmetic. So rows are banded into days, each day carries its own net, and a
 * day you are done with folds away.
 *
 * Everything that narrows the list — search, sources, period — now lives behind an app-bar
 * toggle rather than occupying the top third of the screen permanently. Filters are read
 * rarely and the register is read constantly, so the register gets the room.
 *
 * The behaviour worth keeping from the old screen is kept exactly: source-qualified row
 * keys, a total sort order that cannot reshuffle between recompositions, a two-mode empty
 * state, and filtering that runs in the ViewModel rather than on the main thread.
 */

// ---------------------------------------------------------------------------
// The collapsible panels
// ---------------------------------------------------------------------------

/**
 * Which of the app bar's two panels are open.
 *
 * Hoisted into a holder because the buttons live in the scaffold's app bar while the panels
 * they open are drawn by the screen underneath it — two places in the tree that have to
 * agree, and no common ancestor below the navigation graph.
 */
@Stable
class ActivityPanels internal constructor(searchOpen: Boolean, filtersOpen: Boolean) {

    var searchOpen by mutableStateOf(searchOpen)
        private set

    var filtersOpen by mutableStateOf(filtersOpen)
        private set

    fun toggleSearch() {
        searchOpen = !searchOpen
    }

    fun toggleFilters() {
        filtersOpen = !filtersOpen
    }

    internal companion object {
        val Saver: Saver<ActivityPanels, *> = listSaver(
            save = { listOf(it.searchOpen, it.filtersOpen) },
            restore = { ActivityPanels(it[0], it[1]) },
        )
    }
}

@Composable
fun rememberActivityPanels(): ActivityPanels =
    rememberSaveable(saver = ActivityPanels.Saver) { ActivityPanels(false, false) }

/**
 * The app bar's trailing controls.
 *
 * Both toggles light up in the brand's text plum while their panel is open, and the filter
 * one stays lit while any facet is set — because a closed panel is a filter with nothing on
 * screen saying it is on. Search needs no such treatment: closing that panel clears the
 * term outright rather than hiding it, which is the only honest way to collapse a filter
 * that has no chip of its own.
 */
@Composable
fun ActivityBarActions(
    panels: ActivityPanels,
    query: RegisterQuery,
    onQueryChange: (RegisterQuery) -> Unit,
) {
    val accents = LocalLedgerAccents.current

    IconButton(
        onClick = {
            if (panels.searchOpen && query.search.isNotEmpty()) {
                onQueryChange(query.copy(search = ""))
            }
            panels.toggleSearch()
        },
    ) {
        Icon(
            imageVector = Lucide.Search,
            contentDescription = stringResource(R.string.cd_search),
            tint = if (panels.searchOpen) accents.brandText else LocalContentColor.current,
        )
    }

    IconButton(onClick = panels::toggleFilters) {
        Icon(
            imageVector = Lucide.ListFilter,
            contentDescription = stringResource(R.string.cd_filter),
            tint = if (panels.filtersOpen || query.hasFacetFilters) {
                accents.brandText
            } else {
                LocalContentColor.current
            },
        )
    }
}

// ---------------------------------------------------------------------------
// The screen
// ---------------------------------------------------------------------------

@Composable
fun ActivityScreen(
    state: LedgerState,
    result: RegisterResult?,
    query: RegisterQuery,
    panels: ActivityPanels,
    contentPadding: PaddingValues,
    onQueryChange: (RegisterQuery) -> Unit,
    onClearFilters: () -> Unit,
    onEditRow: (RegisterRow) -> Unit,
    onDeleteRow: (RegisterRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSort by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }

    // Which row's actions are open. Not saveable: a sheet is a transient overlay, and
    // restoring one over a list that may have been rebuilt would point it at a stale row.
    var actionRow by remember { mutableStateOf<RegisterRow?>(null) }

    Column(modifier.fillMaxSize().padding(top = contentPadding.calculateTopPadding())) {
        SearchPanel(
            visible = panels.searchOpen,
            value = query.search,
            onValueChange = { onQueryChange(query.copy(search = it)) },
        )

        FilterPanel(
            visible = panels.filtersOpen,
            query = query,
            onQueryChange = onQueryChange,
            onOpenSort = { showSort = true },
            onOpenAdvanced = { showAdvanced = true },
            onClearFilters = onClearFilters,
        )

        when {
            result == null -> LoadingState()

            // No strip over an empty list: a count of nothing and a net of zero only repeat
            // what the empty state is about to say at greater length.
            result.rows.isEmpty() -> EmptyResult(
                filtered = query.hasActiveFilters,
                onClearFilters = onClearFilters,
                contentPadding = contentPadding,
            )

            else -> {
                SummaryStrip(result = result, currency = state.currency)
                ActivityList(
                    result = result,
                    currency = state.currency,
                    sort = query.sort,
                    contentPadding = contentPadding,
                    onRowClick = { actionRow = it },
                )
            }
        }
    }

    actionRow?.let { row ->
        RowActionSheet(
            row = row,
            currency = state.currency,
            onEdit = if (row.source.isEditable) {
                { onEditRow(row); actionRow = null }
            } else {
                null
            },
            onDelete = { onDeleteRow(row); actionRow = null },
            onDismiss = { actionRow = null },
        )
    }

    if (showSort) {
        SortSheet(
            selected = query.sort,
            onSelect = { onQueryChange(query.copy(sort = it)); showSort = false },
            onDismiss = { showSort = false },
        )
    }

    if (showAdvanced) {
        AdvancedFilterSheet(
            state = state,
            query = query,
            onQueryChange = onQueryChange,
            onDismiss = { showAdvanced = false },
        )
    }
}

// ---------------------------------------------------------------------------
// Panels
// ---------------------------------------------------------------------------

@Composable
private fun SearchPanel(
    visible: Boolean,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val spacing = LocalSpacing.current
    val focusRequester = remember { FocusRequester() }

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(LedgerMotion.base(), Alignment.Top) + fadeIn(LedgerMotion.base()),
        exit = shrinkVertically(LedgerMotion.base(), Alignment.Top) + fadeOut(LedgerMotion.base()),
    ) {
        Column {
            Surface(color = MaterialTheme.colorScheme.surface) {
                LedgerSearchField(
                    value = value,
                    onValueChange = onValueChange,
                    placeholder = stringResource(R.string.register_search_hint),
                    modifier = Modifier
                        .padding(horizontal = spacing.gutter, vertical = spacing.md)
                        .focusRequester(focusRequester),
                )
            }
            LedgerDivider()
        }

        // Opening the panel is already the decision to type, so the field takes focus with
        // it. The frame wait is because the requester's node is attached during the layout
        // pass this effect races; the guard is because losing the keyboard is a far smaller
        // failure than crashing the screen.
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
}

@Composable
private fun FilterPanel(
    visible: Boolean,
    query: RegisterQuery,
    onQueryChange: (RegisterQuery) -> Unit,
    onOpenSort: () -> Unit,
    onOpenAdvanced: () -> Unit,
    onClearFilters: () -> Unit,
) {
    val spacing = LocalSpacing.current

    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(LedgerMotion.base(), Alignment.Top) + fadeIn(LedgerMotion.base()),
        exit = shrinkVertically(LedgerMotion.base(), Alignment.Top) + fadeOut(LedgerMotion.base()),
    ) {
        Column {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = spacing.md),
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    SectionLabel(
                        text = stringResource(R.string.register_sources),
                        modifier = Modifier.padding(horizontal = spacing.gutter),
                    )
                    // "All" clears rather than selects, so an empty set never means
                    // "match nothing".
                    ChipRow {
                        LedgerFilterChip(
                            selected = query.sources.isEmpty(),
                            onClick = { onQueryChange(query.copy(sources = emptySet())) },
                            label = stringResource(R.string.register_all_sources),
                        )
                        TxSource.entries.forEach { source ->
                            val selected = source in query.sources
                            LedgerFilterChip(
                                selected = selected,
                                onClick = {
                                    val next = query.sources.toMutableSet()
                                    if (selected) next.remove(source) else next.add(source)
                                    onQueryChange(query.copy(sources = next))
                                },
                                label = source.label(),
                            )
                        }
                    }

                    SectionLabel(
                        text = stringResource(R.string.register_period),
                        modifier = Modifier.padding(horizontal = spacing.gutter),
                    )
                    ChipRow {
                        presetDateRanges.forEach { range ->
                            LedgerFilterChip(
                                selected = query.dateRange == range,
                                onClick = { onQueryChange(query.copy(dateRange = range)) },
                                label = range.label(),
                            )
                        }
                    }

                    // Sort and the bounded filters have no chip row of their own — a
                    // category set and an amount range do not fit on one line — so they
                    // keep their sheets and are reached from here. The sort chip wears the
                    // current order as its label, since that is the only place it shows.
                    ChipRow {
                        LedgerFilterChip(
                            selected = false,
                            onClick = onOpenSort,
                            label = query.sort.label(),
                            leadingIcon = Lucide.ArrowDownUp,
                            leadingIconDescription = stringResource(R.string.cd_sort),
                        )
                        LedgerFilterChip(
                            selected = query.hasAdvancedFilters,
                            onClick = onOpenAdvanced,
                            label = stringResource(R.string.register_advanced),
                            leadingIcon = Lucide.ListFilter,
                        )
                        if (query.hasActiveFilters) {
                            LedgerTextButton(onClick = onClearFilters) {
                                Text(stringResource(R.string.action_clear_filters))
                            }
                        }
                    }
                }
            }
            LedgerDivider()
        }
    }
}

/** A horizontally scrolling strip of chips, with the gutter inside the scroll. */
@Composable
private fun ChipRow(content: @Composable RowScope.() -> Unit) {
    val spacing = LocalSpacing.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * How many rows are in view and what they come to.
 *
 * Sits above the list rather than inside it so it survives the scroll: the net of what you
 * have filtered to is the reason to filter at all, and it is no use only at the top.
 */
@Composable
private fun SummaryStrip(result: RegisterResult, currency: String) {
    val spacing = LocalSpacing.current
    Column {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.gutter, vertical = spacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = pluralStringResource(R.plurals.register_count, result.count, result.count),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AmountText(
                    amount = result.net,
                    currency = currency,
                    tone = MoneyTone.Auto,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    signed = true,
                )
            }
        }
        LedgerDivider()
    }
}

@Composable
private fun EmptyResult(
    filtered: Boolean,
    onClearFilters: () -> Unit,
    contentPadding: PaddingValues,
) {
    val spacing = LocalSpacing.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(
                start = spacing.gutter,
                end = spacing.gutter,
                top = spacing.md,
                bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
            ),
    ) {
        LedgerCard(contentPadding = PaddingValues(0.dp)) {
            EmptyState(
                title = stringResource(
                    if (filtered) R.string.empty_no_match_title else R.string.empty_activity_title,
                ),
                body = stringResource(
                    if (filtered) R.string.empty_no_match_body else R.string.empty_activity_body,
                ),
                icon = Lucide.Inbox,
                actionLabel = if (filtered) stringResource(R.string.action_clear_filters) else null,
                onAction = if (filtered) onClearFilters else null,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// The list
// ---------------------------------------------------------------------------

@Composable
private fun ActivityList(
    result: RegisterResult,
    currency: String,
    sort: RegisterSort,
    contentPadding: PaddingValues,
    onRowClick: (RegisterRow) -> Unit,
) {
    val spacing = LocalSpacing.current

    // Day sections are only honest under a date sort. Under any other order the dates
    // interleave, and banding them would quietly re-sort the list the user just asked for —
    // see `groupRegisterByDay`.
    val grouped = sort == RegisterSort.DateDesc || sort == RegisterSort.DateAsc

    // Recomputed once per result rather than per composition, and only after the sort has
    // already been applied in the ViewModel.
    val days = remember(result, grouped) {
        if (grouped) groupRegisterByDay(result.rows) else emptyList()
    }

    val today = remember { todayIso() }

    // Collapsed rather than expanded, so a fresh list opens fully readable and only the
    // days you have deliberately folded stay folded.
    val collapsed = rememberSaveable(saver = CollapsedDaysSaver) { mutableStateListOf<String>() }

    LazyColumn(
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        if (grouped) {
            items(days, key = { it.date }) { day ->
                DaySection(
                    day = day,
                    currency = currency,
                    today = today,
                    expanded = day.date !in collapsed,
                    onToggle = {
                        if (!collapsed.remove(day.date)) collapsed.add(day.date)
                    },
                    onRowClick = onRowClick,
                )
            }
        } else {
            items(result.rows, key = { it.key }) { row ->
                LedgerCard(contentPadding = PaddingValues(0.dp)) {
                    ActivityRow(
                        row = row,
                        currency = currency,
                        // Without a day heading above it, each row has to date itself.
                        showDate = true,
                        onClick = { onRowClick(row) },
                    )
                }
            }
        }
    }
}

private val CollapsedDaysSaver: Saver<SnapshotStateList<String>, *> = listSaver(
    save = { it.toList() },
    restore = { it.toMutableStateList() },
)

@Composable
private fun DaySection(
    day: RegisterDay,
    currency: String,
    today: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onRowClick: (RegisterRow) -> Unit,
) {
    LedgerCard(contentPadding = PaddingValues(0.dp)) {
        DayHeader(
            day = day,
            currency = currency,
            today = today,
            expanded = expanded,
            onToggle = onToggle,
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(LedgerMotion.base(), Alignment.Top) +
                fadeIn(LedgerMotion.base()),
            exit = shrinkVertically(LedgerMotion.base(), Alignment.Top) +
                fadeOut(LedgerMotion.base()),
        ) {
            Column {
                day.rows.forEach { row ->
                    // Drawn before each row rather than after, so the run of hairlines
                    // separates the header from the first row and each row from the next,
                    // and none is left stranded above the card's bottom edge.
                    LedgerDivider()
                    ActivityRow(
                        row = row,
                        currency = currency,
                        showDate = false,
                        onClick = { onRowClick(row) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DayHeader(
    day: RegisterDay,
    currency: String,
    today: String,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val accents = LocalLedgerAccents.current
    val caret by animateFloatAsState(
        // Down when open; a quarter turn anticlockwise when shut, which points the chevron
        // at the inline start — the right, in this layout.
        targetValue = if (expanded) 0f else -90f,
        animationSpec = LedgerMotion.base(),
        label = "dayCaret",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(accents.surfaceRaised)
            .clickable(onClick = onToggle)
            .padding(horizontal = spacing.gutter, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        Icon(
            imageVector = Lucide.ChevronDown,
            contentDescription = stringResource(
                if (expanded) R.string.cd_collapse else R.string.cd_expand,
            ),
            tint = accents.textFaint,
            modifier = Modifier.size(16.dp).rotate(caret),
        )
        Text(
            text = dayLabel(day.date, today).title(),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = pluralStringResource(R.plurals.register_count, day.count, day.count),
            style = MaterialTheme.typography.labelMedium,
            color = accents.textFaint,
        )
        Spacer(Modifier.weight(1f))
        AmountText(
            amount = day.net,
            currency = currency,
            tone = MoneyTone.Auto,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            signed = true,
        )
    }
}

@Composable
private fun ActivityRow(
    row: RegisterRow,
    currency: String,
    showDate: Boolean,
    onClick: () -> Unit,
) {
    val spacing = LocalSpacing.current
    val tone = row.color.toTone()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.gutter, vertical = spacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        Icon(
            imageVector = registerRowIcon(row.source, row.amount),
            // The row's own words say what it is; the glyph only repeats them faster.
            contentDescription = null,
            tint = MoneyToneDefaults.content(tone, row.amount),
            modifier = Modifier.size(16.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = rowMeta(row),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            AmountText(
                amount = row.amount,
                currency = currency,
                tone = tone,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            if (showDate) {
                DateText(row.date, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/**
 * The row's second line: what it was for, and who it was with.
 *
 * Falls back to the source when a row has neither — an imported bank line, an asset sold to
 * nobody in particular. The register merges seven tables, so naming the one a row came from
 * is the least it can say, and it keeps every row two lines tall.
 */
@Composable
private fun rowMeta(row: RegisterRow): String {
    val parts = listOf(row.categoryLabel, row.counterparty).filter { it.isNotBlank() }
    return when (parts.size) {
        0 -> row.source.label()
        1 -> parts[0]
        else -> stringResource(R.string.dot_separator, parts[0], parts[1])
    }
}

// ---------------------------------------------------------------------------
// Sheets
// ---------------------------------------------------------------------------

/**
 * What can be done with one row.
 *
 * The design keeps a row to its glyph, its words and its figure, with no trailing controls;
 * edit and delete moved here rather than being dropped. It also fixes a quiet fault in the
 * old row, which showed an edit pencil on card, bank and asset-sale rows even though none
 * of those has a form to open — tapping it did nothing at all.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RowActionSheet(
    row: RegisterRow,
    currency: String,
    onEdit: (() -> Unit)?,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = LocalSpacing.current

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.fillMaxWidth().padding(bottom = spacing.xl)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = spacing.gutter, vertical = spacing.md),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = row.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    DateText(row.date)
                }
                AmountText(
                    amount = row.amount,
                    currency = currency,
                    tone = row.color.toTone(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            LedgerDivider()

            if (onEdit != null) {
                SheetAction(
                    icon = Lucide.Pencil,
                    label = stringResource(R.string.action_edit),
                    onClick = onEdit,
                )
            }
            // Immediate, paired with the undo snackbar. There is deliberately no
            // confirmation dialog anywhere in this app.
            SheetAction(
                icon = Lucide.Trash2,
                label = stringResource(R.string.action_delete),
                onClick = onDelete,
                tint = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun SheetAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
) {
    val spacing = LocalSpacing.current
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = spacing.gutter, vertical = spacing.md),
        horizontalArrangement = Arrangement.spacedBy(spacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = tint)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortSheet(
    selected: RegisterSort,
    onSelect: (RegisterSort) -> Unit,
    onDismiss: () -> Unit,
) {
    val spacing = LocalSpacing.current
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        Column(Modifier.fillMaxWidth().padding(bottom = spacing.xl)) {
            SectionLabel(
                text = stringResource(R.string.register_sort),
                modifier = Modifier.padding(horizontal = spacing.gutter, vertical = spacing.sm),
            )
            RegisterSort.entries.forEach { sort ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(sort) }
                        .padding(horizontal = spacing.gutter, vertical = spacing.md),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(sort.label(), style = MaterialTheme.typography.bodyLarge)
                    if (sort == selected) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = null,
                            tint = LocalLedgerAccents.current.brandText,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdvancedFilterSheet(
    state: LedgerState,
    query: RegisterQuery,
    onQueryChange: (RegisterQuery) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState()) {
        AdvancedFilterContent(
            state = state,
            query = query,
            onQueryChange = onQueryChange,
            onDone = onDismiss,
        )
    }
}

@Composable
private fun AdvancedFilterContent(
    state: LedgerState,
    query: RegisterQuery,
    onQueryChange: (RegisterQuery) -> Unit,
    onDone: () -> Unit,
) {
    val spacing = LocalSpacing.current
    // Bounds are held as raw text: deriving them from the parsed Double makes it impossible
    // to type a leading "-" or a trailing "." without the field fighting the user.
    var minText by rememberSaveable { mutableStateOf(query.amountMin?.toString() ?: "") }
    var maxText by rememberSaveable { mutableStateOf(query.amountMax?.toString() ?: "") }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = spacing.gutter)
            .padding(bottom = spacing.xl),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        SectionLabel(stringResource(R.string.filter_categories))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            state.categories.forEach { category ->
                val selected = category.id in query.categoryIds
                LedgerFilterChip(
                    selected = selected,
                    onClick = {
                        val next = query.categoryIds.toMutableSet()
                        if (selected) next.remove(category.id) else next.add(category.id)
                        onQueryChange(query.copy(categoryIds = next))
                    },
                    label = category.name,
                )
            }
        }

        SectionLabel(stringResource(R.string.filter_counterparties))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            state.counterpartyList.forEach { cp ->
                val selected = cp in query.counterparties
                LedgerFilterChip(
                    selected = selected,
                    onClick = {
                        val next = query.counterparties.toMutableSet()
                        if (selected) next.remove(cp) else next.add(cp)
                        onQueryChange(query.copy(counterparties = next))
                    },
                    label = cp,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            LedgerTextField(
                value = minText,
                onValueChange = {
                    minText = it
                    onQueryChange(query.copy(amountMin = it.toDoubleOrNull()))
                },
                label = stringResource(R.string.filter_amount_min),
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
            )
            LedgerTextField(
                value = maxText,
                onValueChange = {
                    maxText = it
                    onQueryChange(query.copy(amountMax = it.toDoubleOrNull()))
                },
                label = stringResource(R.string.filter_amount_max),
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
            )
        }

        LedgerTextButton(onClick = onDone, modifier = Modifier.align(Alignment.End)) {
            Text(stringResource(R.string.action_close))
        }
    }
}
