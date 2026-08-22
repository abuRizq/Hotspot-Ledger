package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.VirtualAccountEntity
import com.hotspotledger.app.data.report.ReportPeriod
import com.hotspotledger.app.data.report.computeCardTx
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.DateText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.MonoText
import com.hotspotledger.app.ui.components.PercentText
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.components.StatTile
import com.hotspotledger.app.ui.components.SummaryRow
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone

/**
 * Reseller detail.
 *
 * The old version showed the default commission and the per-package overrides and nothing
 * else — it knew nothing about how much that reseller actually moved. Volume, revenue
 * contributed and the outstanding balance are all derivable from data already in memory.
 */
@Composable
fun ResellerDetailScreen(
    state: LedgerState,
    resellerId: String,
    contentPadding: PaddingValues,
    onAddOverride: () -> Unit,
    onDeleteOverride: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val reseller = state.resellers.firstOrNull { it.id == resellerId }
    val overrides = state.resellerOverrides[resellerId].orEmpty()

    // Per-reseller totals, derived through the same engine that produces every other figure
    // so the commission overrides are honoured rather than re-approximated here.
    val stats = remember(state, resellerId) {
        val computation = computeCardTx(
            cardTx = state.rawCardTx.filter { it.resellerId == resellerId },
            packages = state.packages,
            resellers = state.resellers,
            overrides = state.overrideEntities(),
            period = ReportPeriod.AllTime,
        )
        computation.aggregate
    }
    val outstanding = remember(state, reseller?.name) {
        reseller?.name?.let { name ->
            state.debtRowsToUs.firstOrNull { it.counterparty == name }?.balance ?: 0.0
        } ?: 0.0
    }

    if (reseller == null) {
        EmptyState(
            title = stringResource(R.string.error_title),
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
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        item(key = "summary") {
            LedgerCard {
                SummaryRow(stringResource(R.string.field_default_commission_pct)) {
                    PercentText(reseller.pct, style = MaterialTheme.typography.titleMedium)
                }
                if (reseller.phone.isNotBlank()) {
                    SummaryRow(
                        stringResource(R.string.field_phone),
                        Modifier.padding(top = spacing.sm),
                    ) { MonoText(reseller.phone) }
                }
            }
        }

        item(key = "stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                StatTile(
                    label = stringResource(R.string.label_distributed),
                    tone = MoneyTone.Info,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        "${stats.totalDistQty}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                StatTile(
                    label = stringResource(R.string.label_total_revenue),
                    tone = MoneyTone.Revenue,
                    modifier = Modifier.weight(1f),
                ) { AmountText(stats.totalRevenue, state.currency, tone = MoneyTone.Revenue) }
                StatTile(
                    label = stringResource(R.string.label_owed_to_us),
                    tone = if (outstanding > 0) MoneyTone.Cost else MoneyTone.Neutral,
                    modifier = Modifier.weight(1f),
                ) { AmountText(outstanding, state.currency, tone = MoneyTone.Auto) }
            }
        }

        item(key = "overrides-header") {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionLabel(stringResource(R.string.field_commission_pct))
                OutlinedButton(onClick = onAddOverride) {
                    Text(stringResource(R.string.action_add))
                }
            }
        }

        if (overrides.isEmpty()) {
            item(key = "no-overrides") {
                Text(
                    stringResource(R.string.empty_overrides),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(spacing.md),
                )
            }
        } else {
            items(overrides, key = { it.packageId }) { override ->
                LedgerCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(override.packageName, style = MaterialTheme.typography.bodyLarge)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PercentText(override.pct)
                            RowActions(
                                itemLabel = override.packageName,
                                onDelete = { onDeleteOverride(override.packageId) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountDetailScreen(
    account: VirtualAccountEntity,
    currency: String,
    contentPadding: PaddingValues,
    onAllocate: () -> Unit,
    onReturn: () -> Unit,
    onTransfer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = spacing.gutter,
                end = spacing.gutter,
                top = contentPadding.calculateTopPadding() + spacing.md,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing.md),
    ) {
        LedgerCard {
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(spacing.sm),
            ) {
                SectionLabel(account.name)
                AmountText(
                    account.balance,
                    currency,
                    tone = MoneyTone.Neutral,
                    style = MaterialTheme.typography.displaySmall,
                )
                if (account.note.isNotBlank()) {
                    Text(
                        account.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
            Button(onClick = onAllocate, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.va_allocate))
            }
            OutlinedButton(onClick = onReturn, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.va_return))
            }
            OutlinedButton(onClick = onTransfer, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.va_transfer))
            }
        }
    }
}

/**
 * Per-debt drill-down for one counterparty.
 *
 * The old debts screen showed only the folded per-counterparty balance, so the individual
 * increases and settlements behind a number were invisible.
 */
@Composable
fun DebtDetailScreen(
    state: LedgerState,
    counterparty: String,
    direction: String,
    contentPadding: PaddingValues,
    onSettle: () -> Unit,
    onEditDebt: (String) -> Unit,
    onDeleteDebt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    val entries = remember(state, counterparty, direction) {
        state.rawDebts
            .filter { it.counterparty == counterparty && it.direction == direction }
            .sortedByDescending { it.date }
    }
    val balance = remember(entries) {
        entries.sumOf { if (it.action == "increase") it.amount else -it.amount }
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
        item(key = "header") {
            LedgerCard {
                SummaryRow(stringResource(R.string.label_debt_balance), emphasised = true) {
                    AmountText(
                        balance,
                        state.currency,
                        tone = MoneyTone.Auto,
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                Button(
                    onClick = onSettle,
                    modifier = Modifier.fillMaxWidth().padding(top = spacing.md),
                ) { Text(stringResource(R.string.action_settle)) }
            }
        }

        if (entries.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = stringResource(R.string.empty_debts_title),
                    body = stringResource(R.string.empty_debts_body),
                )
            }
        } else {
            items(entries, key = { it.id }) { debt ->
                LedgerCard {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Text(
                                stringResource(
                                    if (debt.action == "increase") {
                                        R.string.debt_increase
                                    } else {
                                        R.string.debt_settle
                                    },
                                ),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (debt.note.isNotBlank()) {
                                Text(
                                    debt.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            DateText(debt.date)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            AmountText(
                                debt.amount,
                                state.currency,
                                tone = if (debt.action == "increase") {
                                    MoneyTone.Cost
                                } else {
                                    MoneyTone.Revenue
                                },
                                style = MaterialTheme.typography.titleMedium,
                            )
                            RowActions(
                                itemLabel = counterparty,
                                onDelete = { onDeleteDebt(debt.id) },
                                onEdit = { onEditDebt(debt.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}
