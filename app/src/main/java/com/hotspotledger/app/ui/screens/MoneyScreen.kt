package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hotspotledger.app.R
import com.hotspotledger.app.data.AssetRow
import com.hotspotledger.app.data.DebtRow
import com.hotspotledger.app.data.ExpenseRow
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.PurchaseRow
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.DateText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.StatTile
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.toTone
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerTextButton

enum class MoneyTab(val titleRes: Int) {
    Expenses(R.string.title_expenses),
    Purchases(R.string.title_purchases),
    Assets(R.string.title_assets),
    Debts(R.string.title_debts),
}

/**
 * Money: expenses, purchases, assets and debts.
 *
 * Four tabs rather than the previous six — payment methods and virtual accounts are
 * low-frequency configuration and have moved to More, which is where they belong.
 */
@Composable
fun MoneyScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onEditExpense: (ExpenseRow) -> Unit,
    onDeleteExpense: (String) -> Unit,
    onEditPurchase: (PurchaseRow) -> Unit,
    onDeletePurchase: (String) -> Unit,
    onEditAsset: (AssetRow) -> Unit,
    onDeleteAsset: (String) -> Unit,
    onSellAsset: (AssetRow) -> Unit,
    onOpenAssetSales: () -> Unit,
    onSettleDebt: (DebtRow, String) -> Unit,
    onOpenDebt: (DebtRow, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxWidth().padding(top = contentPadding.calculateTopPadding())) {
        PrimaryScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = spacing.sm) {
            MoneyTab.entries.forEachIndexed { index, tab ->
                Tab(
                    selected = index == selectedTab,
                    onClick = { selectedTab = index },
                    text = { Text(stringResource(tab.titleRes)) },
                )
            }
        }

        val listPadding = PaddingValues(
            start = spacing.gutter,
            end = spacing.gutter,
            top = spacing.md,
            bottom = contentPadding.calculateBottomPadding() + spacing.xxl,
        )

        when (MoneyTab.entries[selectedTab]) {
            MoneyTab.Expenses -> ExpensesTab(
                state = state,
                listPadding = listPadding,
                onEdit = onEditExpense,
                onDelete = onDeleteExpense,
            )

            MoneyTab.Purchases -> if (state.purchaseRows.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_purchases_title),
                    body = stringResource(R.string.empty_purchases_body),
                )
            } else {
                LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    items(state.purchaseRows, key = { it.id }) { row ->
                        SimpleMoneyRow(
                            title = row.desc,
                            subtitle = row.vendor,
                            date = row.date,
                            amount = row.amount,
                            currency = state.currency,
                            tone = MoneyTone.Cost,
                            onEdit = { onEditPurchase(row) },
                            onDelete = { onDeletePurchase(row.id) },
                        )
                    }
                }
            }

            MoneyTab.Assets -> AssetsTab(
                state = state,
                listPadding = listPadding,
                onEdit = onEditAsset,
                onDelete = onDeleteAsset,
                onSell = onSellAsset,
                onOpenSales = onOpenAssetSales,
            )

            MoneyTab.Debts -> DebtsTab(
                state = state,
                listPadding = listPadding,
                onSettle = onSettleDebt,
                onOpen = onOpenDebt,
            )
        }
    }
}

@Composable
private fun ExpensesTab(
    state: LedgerState,
    listPadding: PaddingValues,
    onEdit: (ExpenseRow) -> Unit,
    onDelete: (String) -> Unit,
) {
    val spacing = LocalSpacing.current
    if (state.expenseRows.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_expenses_title),
            body = stringResource(R.string.empty_expenses_body),
        )
        return
    }
    LazyColumn(
        contentPadding = listPadding,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item(key = "totals") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.label_network_expenses),
                    tone = MoneyTone.Cost,
                    modifier = Modifier.weight(1f),
                ) { AmountText(state.networkExpenseTotal, state.currency, tone = MoneyTone.Cost) }
                StatTile(
                    label = stringResource(R.string.label_personal_expenses),
                    tone = MoneyTone.Neutral,
                    modifier = Modifier.weight(1f),
                ) { AmountText(state.personalExpenseTotal, state.currency, tone = MoneyTone.Neutral) }
            }
        }
        items(state.expenseRows, key = { it.id }) { row ->
            SimpleMoneyRow(
                title = row.desc,
                subtitle = if (row.counterparty.isBlank()) {
                    row.categoryLabel
                } else {
                    "${row.categoryLabel} · ${row.counterparty}"
                },
                date = row.date,
                amount = row.amount,
                currency = state.currency,
                tone = MoneyTone.Cost,
                onEdit = { onEdit(row) },
                onDelete = { onDelete(row.id) },
            )
        }
    }
}

@Composable
private fun AssetsTab(
    state: LedgerState,
    listPadding: PaddingValues,
    onEdit: (AssetRow) -> Unit,
    onDelete: (String) -> Unit,
    onSell: (AssetRow) -> Unit,
    onOpenSales: () -> Unit,
) {
    val spacing = LocalSpacing.current
    if (state.assetRows.isEmpty()) {
        EmptyState(
            title = stringResource(R.string.empty_assets_title),
            body = stringResource(R.string.empty_assets_body),
        )
        return
    }
    LazyColumn(
        contentPadding = listPadding,
        verticalArrangement = Arrangement.spacedBy(spacing.sm),
    ) {
        item(key = "total") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatTile(
                    label = stringResource(R.string.label_assets_value),
                    tone = MoneyTone.Neutral,
                    modifier = Modifier.weight(1f),
                ) { AmountText(state.assetsTotal, state.currency, tone = MoneyTone.Neutral) }
                // Sales history had no screen at all before: you could sell an asset but
                // never see what it sold for or to whom.
                LedgerTextButton(onClick = onOpenSales) {
                    Text(stringResource(R.string.title_asset_sales))
                }
            }
        }
        items(state.assetRows, key = { it.id }) { row ->
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                        Text(row.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${row.category} · ${row.qty} × ${row.price.toLong()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        AmountText(
                            row.total,
                            state.currency,
                            tone = MoneyTone.Neutral,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (row.qty > 0) {
                                LedgerTextButton(onClick = { onSell(row) }) {
                                    Text(stringResource(R.string.action_sell))
                                }
                            }
                            RowActions(
                                itemLabel = row.name,
                                onDelete = { onDelete(row.id) },
                                onEdit = { onEdit(row) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DebtsTab(
    state: LedgerState,
    listPadding: PaddingValues,
    onSettle: (DebtRow, String) -> Unit,
    onOpen: (DebtRow, String) -> Unit,
) {
    val spacing = LocalSpacing.current
    var direction by rememberSaveable { mutableIntStateOf(0) }
    val toUs = direction == 0
    val rows = if (toUs) state.debtRowsToUs else state.debtRowsByUs

    Column {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = spacing.gutter, vertical = spacing.sm),
            horizontalArrangement = Arrangement.spacedBy(spacing.sm),
        ) {
            LedgerFilterChip(
                selected = toUs,
                onClick = { direction = 0 },
                label = stringResource(R.string.debt_to_us),
            )
            LedgerFilterChip(
                selected = !toUs,
                onClick = { direction = 1 },
                label = stringResource(R.string.debt_by_us),
            )
        }

        if (rows.isEmpty()) {
            EmptyState(
                title = stringResource(R.string.empty_debts_title),
                body = stringResource(R.string.empty_debts_body),
            )
        } else {
            LazyColumn(
                contentPadding = listPadding,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                items(rows, key = { it.counterparty }) { row ->
                    val dir = if (toUs) "to_us" else "by_us"
                    LedgerCard(onClick = { onOpen(row, dir) }) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(row.counterparty, style = MaterialTheme.typography.bodyLarge)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AmountText(
                                    row.balance,
                                    state.currency,
                                    tone = row.color.toTone(),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                // Settling from the row itself: the old debts list was the
                                // only list in the app with no actions at all.
                                LedgerTextButton(onClick = { onSettle(row, dir) }) {
                                    Text(stringResource(R.string.action_settle))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The shared shape of an expense/purchase row. */
@Composable
private fun SimpleMoneyRow(
    title: String,
    subtitle: String,
    date: String,
    amount: Double,
    currency: String,
    tone: MoneyTone,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val spacing = LocalSpacing.current
    LedgerCard {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(spacing.xs),
            ) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle.isNotBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                DateText(date)
            }
            Column(horizontalAlignment = Alignment.End) {
                AmountText(
                    amount,
                    currency,
                    tone = tone,
                    style = MaterialTheme.typography.titleMedium,
                )
                RowActions(itemLabel = title, onDelete = onDelete, onEdit = onEdit)
            }
        }
    }
}
