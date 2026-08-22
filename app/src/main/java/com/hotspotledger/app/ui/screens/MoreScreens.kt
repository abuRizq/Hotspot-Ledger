package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.hotspotledger.app.R
import com.hotspotledger.app.data.CategoryEntity
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.PartnerRow
import com.hotspotledger.app.data.VirtualAccountEntity
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.DateText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerSelectField
import com.hotspotledger.app.ui.components.LedgerTextField
import com.hotspotledger.app.ui.components.PercentText
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.components.StatusPill
import com.hotspotledger.app.ui.components.StatTile
import com.hotspotledger.app.ui.components.SummaryRow
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.PillShape
import com.hotspotledger.app.ui.theme.toTone

/** One entry in the More menu. */
data class MoreMenuEntry(val titleRes: Int, val onClick: () -> Unit)

@Composable
fun MoreMenuScreen(
    entries: List<MoreMenuEntry>,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(entries, key = { it.titleRes }) { entry ->
            LedgerCard(onClick = entry.onClick) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(entry.titleRes),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Icon(
                        Lucide.ChevronLeft,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun PartnersScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onToggleActive: (PartnerRow) -> Unit,
    onEdit: (PartnerRow) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    if (state.partnerRows.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_partners_title),
            body = stringResource(R.string.empty_partners_body),
            modifier = modifier.padding(top = contentPadding.calculateTopPadding()),
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        if (state.partnerPctTotal > 100.0) {
            item(key = "warning") {
                StatTile(
                    label = stringResource(R.string.partner_pct_warning),
                    tone = MoneyTone.Warning,
                    modifier = Modifier.fillMaxWidth(),
                ) { PercentText(state.partnerPctTotal) }
            }
        }
        items(state.partnerRows, key = { it.id }) { partner ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(
                            partner.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (partner.active) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Text(
                            partner.networkLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        // The basis decides which line of the waterfall the percentage
                        // applies to, so it is spelled out rather than left implicit.
                        Text(
                            partner.profitBasisLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        PercentText(partner.pct)
                        RowActions(
                            itemLabel = partner.name,
                            onDelete = { onDelete(partner.id) },
                            onEdit = { onEdit(partner) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = spacing.sm),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LedgerFilterChip(
                        selected = partner.active,
                        onClick = { onToggleActive(partner) },
                        label = stringResource(
                            if (partner.active) {
                                R.string.partner_active
                            } else {
                                R.string.partner_inactive
                            },
                        ),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        SectionLabel(stringResource(R.string.label_total_earned))
                        AmountText(
                            partner.earned,
                            state.currency,
                            tone = MoneyTone.Revenue,
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The party statement.
 *
 * Arguably the most useful screen in the app, and previously buried three levels down behind
 * a flat dropdown of every counterparty with nothing on screen until one was chosen.
 */
@Composable
fun StatementScreen(
    state: LedgerState,
    selected: String?,
    contentPadding: PaddingValues,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val result = remember(state, selected) { state.statementFor(selected) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item(key = "picker") {
            LedgerSelectField(
                selected = selected,
                options = state.counterpartyList,
                label = stringResource(R.string.field_counterparty),
                itemLabel = { it },
                onSelect = onSelect,
                placeholder = stringResource(R.string.select_counterparty),
            )
        }

        if (selected.isNullOrBlank()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.empty_statement_title),
                    body = stringResource(R.string.empty_statement_body),
                )
            }
            return@LazyColumn
        }

        item(key = "totals") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.label_incoming),
                    tone = MoneyTone.Revenue,
                    modifier = Modifier.weight(1f),
                ) { AmountText(result.inTotal, state.currency, tone = MoneyTone.Revenue) }
                StatTile(
                    label = stringResource(R.string.label_outgoing),
                    tone = MoneyTone.Cost,
                    modifier = Modifier.weight(1f),
                ) { AmountText(result.outTotal, state.currency, tone = MoneyTone.Cost) }
                StatTile(
                    label = stringResource(R.string.label_debt_balance),
                    tone = MoneyTone.Neutral,
                    modifier = Modifier.weight(1f),
                ) { AmountText(result.debtBalance, state.currency, tone = MoneyTone.Auto) }
            }
        }

        items(result.rows, key = { "${it.sourceType}:${it.sourceId}" }) { row ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(row.label, style = MaterialTheme.typography.bodyLarge)
                        DateText(row.date)
                    }
                    AmountText(
                        row.amount,
                        state.currency,
                        tone = row.color.toTone(),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentMethodsScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onEdit: (String, String, String) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    if (state.pmRows.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_methods_title),
            body = stringResource(R.string.empty_methods_body),
            modifier = modifier.padding(top = contentPadding.calculateTopPadding()),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(state.pmRows, key = { it.id }) { row ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(row.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            row.kindLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        // Labelled "throughput", not "net": the figure adds inflows and
                        // outflows together, so calling it a balance would be wrong.
                        SectionLabel(stringResource(R.string.label_throughput))
                        AmountText(
                            row.net,
                            state.currency,
                            tone = MoneyTone.Neutral,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        RowActions(
                            itemLabel = row.name,
                            onDelete = { onDelete(row.id) },
                            onEdit = { onEdit(row.id, row.name, row.kindLabel) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VirtualAccountsScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onOpen: (String) -> Unit,
    onEdit: (VirtualAccountEntity) -> Unit,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item(key = "summary") {
            LedgerCard {
                SummaryRow(stringResource(R.string.label_overall_balance)) {
                    AmountText(state.overallBalance, state.currency, tone = MoneyTone.Auto)
                }
                SummaryRow(
                    stringResource(R.string.label_allocated),
                    Modifier.padding(top = spacing.sm),
                ) { AmountText(state.allocatedTotal, state.currency, tone = MoneyTone.Neutral) }
                SummaryRow(
                    stringResource(R.string.label_unallocated),
                    Modifier.padding(top = spacing.sm),
                    emphasised = true,
                ) { AmountText(state.unallocated, state.currency, tone = MoneyTone.Auto) }
            }
        }

        if (state.accounts.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.empty_accounts_title),
                    body = stringResource(R.string.empty_accounts_body),
                )
            }
        } else {
            items(state.accounts, key = { it.id }) { account ->
                LedgerCard(onClick = { onOpen(account.id) }) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Text(account.name, style = MaterialTheme.typography.bodyLarge)
                            if (account.note.isNotBlank()) {
                                Text(
                                    account.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AmountText(
                                account.balance,
                                state.currency,
                                tone = MoneyTone.Neutral,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            RowActions(
                                itemLabel = account.name,
                                onDelete = { onDelete(account.id) },
                                onEdit = { onEdit(account) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Category management.
 *
 * `addCategory`, `updateCategory`, `archiveCategory` and `unarchiveCategory` have existed in
 * the repository from the beginning with no caller anywhere in the UI, so until now there was
 * no way to create, rename or archive a category from inside the app at all.
 */
@Composable
fun CategoriesScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onEdit: (CategoryEntity) -> Unit,
    onArchive: (String) -> Unit,
    onUnarchive: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    if (state.categories.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_categories_title),
            body = stringResource(R.string.empty_categories_body),
            modifier = modifier.padding(top = contentPadding.calculateTopPadding()),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(state.categories, key = { it.id }) { category ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(category.name, style = MaterialTheme.typography.bodyLarge)
                            // The chip beside this row names an *action* ("أرشفة"), so on its
                            // own it told the user what would happen rather than what is —
                            // an archived category and a live one looked identical. The pill
                            // states the category's actual condition.
                            if (category.archived) {
                                StatusPill(
                                    text = stringResource(R.string.category_archived),
                                    tone = MoneyTone.Neutral,
                                )
                            }
                        }
                        Text(
                            category.kind,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Categories are archived, never deleted: rows already filed under
                        // one must keep resolving to a name.
                        AssistChip(
                            onClick = {
                                if (category.archived) onUnarchive(category.id)
                                else onArchive(category.id)
                            },
                            label = {
                                Text(
                                    stringResource(
                                        if (category.archived) {
                                            R.string.action_unarchive
                                        } else {
                                            R.string.action_archive
                                        },
                                    ),
                                )
                            },
                            // Stays an assist chip rather than becoming a LedgerFilterChip:
                            // this names an action, not a state, and a filter chip would
                            // announce itself to a screen reader as "not selected".
                            shape = PillShape,
                        )
                        RowActions(
                            itemLabel = category.name,
                            onDelete = { onArchive(category.id) },
                            onEdit = { onEdit(category) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AssetSalesScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onDelete: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    if (state.assetSaleRows.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_asset_sales_title),
            body = stringResource(R.string.empty_asset_sales_body),
            modifier = modifier.padding(top = contentPadding.calculateTopPadding()),
        )
        return
    }
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        items(state.assetSaleRows, key = { it.id }) { sale ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(sale.assetName, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${sale.buyer} · ${sale.qty}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DateText(sale.date)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        AmountText(
                            sale.salePrice,
                            state.currency,
                            tone = MoneyTone.Revenue,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        RowActions(
                            itemLabel = sale.assetName,
                            onDelete = { onDelete(sale.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onCurrencyChange: (String) -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    // Held locally and pushed on change; the old field wrote to Room on every keystroke.
    var currency by remember(state.currency) { mutableStateOf(state.currency) }

    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = contentPadding.calculateTopPadding() + spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        ),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "currency") {
            LedgerCard {
                SectionLabel(stringResource(R.string.settings_currency))
                LedgerTextField(
                    value = currency,
                    onValueChange = {
                        currency = it
                        if (it.isNotBlank()) onCurrencyChange(it)
                    },
                    label = stringResource(R.string.field_currency_symbol),
                    modifier = Modifier.padding(top = spacing.sm),
                )
            }
        }

        item(key = "backup") {
            LedgerCard {
                SectionLabel(stringResource(R.string.settings_backup))
                Text(
                    stringResource(R.string.settings_backup_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = spacing.sm),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    Button(onClick = onExport, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_export))
                    }
                    OutlinedButton(onClick = onImport, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_import))
                    }
                }
            }
        }

        item(key = "privacy") {
            LedgerCard {
                SectionLabel(stringResource(R.string.settings_privacy))
                Text(
                    stringResource(R.string.settings_privacy_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = spacing.sm),
                )
            }
        }
    }
}
