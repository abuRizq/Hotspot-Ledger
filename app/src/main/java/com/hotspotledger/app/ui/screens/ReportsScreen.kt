package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.report.ReportPeriod
import com.hotspotledger.app.data.report.computeCardTx
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.LedgerFilterChip
import com.hotspotledger.app.ui.components.LedgerDivider
import com.hotspotledger.app.ui.components.PercentText
import com.hotspotledger.app.ui.components.SectionLabel
import com.hotspotledger.app.ui.components.SummaryRow
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone
import com.hotspotledger.app.ui.theme.toTone

/**
 * Detailed reports.
 *
 * This screen exists because `LedgerMath` already computed everything on it and then threw
 * most of it away: `revenueByNetwork`, `costByNetwork` and `grossRevenueByNetwork` were
 * recalculated on every ledger change and never reached `LedgerState`, so per-network
 * profit — the reason networks are a first-class entity and partners can be scoped to them —
 * was invisible in the app.
 */
@Composable
fun ReportsScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    var period by rememberSaveable { mutableStateOf(HomePeriod.ThisMonth) }

    val scoped = remember(state, period) { state.scopedTo(period) }
    val networkRows = remember(state, period) { state.networkProfitRows(period) }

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
        item(key = "period") {
            Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                HomePeriod.entries.forEach { p ->
                    LedgerFilterChip(
                        selected = p == period,
                        onClick = { period = p },
                        label = stringResource(p.labelRes),
                    )
                }
            }
        }

        item(key = "waterfall") {
            LedgerCard {
                SectionLabel(stringResource(R.string.label_breakdown))
                scoped.breakdown.forEach { step ->
                    LedgerDivider(Modifier.padding(vertical = spacing.sm))
                    SummaryRow(label = step.label, emphasised = step.bold) {
                        AmountText(
                            amount = step.amount,
                            currency = state.currency,
                            tone = step.color.toTone(),
                            style = if (step.bold) {
                                MaterialTheme.typography.titleMedium
                            } else {
                                MaterialTheme.typography.bodyMedium
                            },
                        )
                    }
                }
            }
        }

        item(key = "networks-header") {
            SectionLabel(stringResource(R.string.title_network_report))
        }

        if (networkRows.isEmpty()) {
            item(key = "networks-empty") {
                LedgerCard {
                    EmptyState(
                        title = stringResource(R.string.empty_reports_title),
                        body = stringResource(R.string.empty_reports_body),
                    )
                }
            }
        } else {
            items(networkRows.size, key = { networkRows[it].networkId }) { index ->
                val row = networkRows[index]
                LedgerCard {
                    Text(row.networkName, style = MaterialTheme.typography.titleSmall)
                    LedgerDivider(Modifier.padding(vertical = spacing.sm))
                    SummaryRow(stringResource(R.string.label_total_revenue)) {
                        AmountText(row.revenue, state.currency, tone = MoneyTone.Revenue)
                    }
                    SummaryRow(
                        stringResource(R.string.label_provider_cost),
                        Modifier.padding(top = spacing.sm),
                    ) { AmountText(row.cost, state.currency, tone = MoneyTone.Cost) }
                    SummaryRow(
                        stringResource(R.string.label_base_profit),
                        Modifier.padding(top = spacing.sm),
                        emphasised = true,
                    ) { AmountText(row.profit, state.currency, tone = MoneyTone.Auto) }
                }
            }
        }

        item(key = "partners-header") {
            SectionLabel(stringResource(R.string.title_partners))
        }

        items(state.partnerRows.size, key = { state.partnerRows[it].id }) { index ->
            val partner = state.partnerRows[index]
            LedgerCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(partner.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            partner.profitBasisLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            partner.networkLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                        PercentText(partner.pct)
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

data class NetworkProfitRow(
    val networkId: String,
    val networkName: String,
    val revenue: Double,
    val cost: Double,
) {
    val profit: Double get() = revenue - cost
}

/**
 * Per-network revenue and provider cost for a period.
 *
 * `CardAggregate` carries `revenueByNetwork` and `costByNetwork` already; nothing had ever
 * read them.
 */
fun LedgerState.networkProfitRows(period: HomePeriod): List<NetworkProfitRow> {
    val aggregate = computeCardTx(
        cardTx = rawCardTx,
        packages = packages,
        resellers = resellers,
        overrides = overrideEntities(),
        period = period.toReportPeriod(),
    ).aggregate

    return networks.map { network ->
        NetworkProfitRow(
            networkId = network.id,
            networkName = network.name,
            revenue = aggregate.revenueByNetwork[network.id] ?: 0.0,
            cost = aggregate.costByNetwork[network.id] ?: 0.0,
        )
    }
}
