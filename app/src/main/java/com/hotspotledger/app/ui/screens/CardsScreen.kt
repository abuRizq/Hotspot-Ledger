package com.hotspotledger.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.Lucide
import com.hotspotledger.app.R
import com.hotspotledger.app.data.LedgerState
import com.hotspotledger.app.data.NetworkEntity
import com.hotspotledger.app.data.PackageRow
import com.hotspotledger.app.data.ResellerEntity
import com.hotspotledger.app.ui.components.AmountText
import com.hotspotledger.app.ui.components.EmptyState
import com.hotspotledger.app.ui.components.LedgerCard
import com.hotspotledger.app.ui.components.MonoText
import com.hotspotledger.app.ui.components.PercentText
import com.hotspotledger.app.ui.components.RowActions
import com.hotspotledger.app.ui.components.StatTile
import com.hotspotledger.app.ui.theme.LocalSpacing
import com.hotspotledger.app.ui.theme.MoneyTone

enum class CardsTab(val titleRes: Int) {
    Packages(R.string.title_packages),
    Resellers(R.string.title_resellers),
    Networks(R.string.title_networks),
}

/**
 * Cards: packages and their stock, resellers, and networks.
 *
 * The segmented control lives here, in the screen, rather than being split between the app
 * chrome and the screen body — the old Money/Debts screen rendered a second, differently
 * styled segment row inside its content, directly beneath the chrome's own.
 */
@Composable
fun CardsScreen(
    state: LedgerState,
    contentPadding: PaddingValues,
    onOpenReseller: (String) -> Unit,
    onEditPackage: (PackageRow) -> Unit,
    onDeletePackage: (String) -> Unit,
    onEditReseller: (ResellerEntity) -> Unit,
    onDeleteReseller: (String) -> Unit,
    onEditNetwork: (NetworkEntity) -> Unit,
    onDeleteNetwork: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalSpacing.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier.fillMaxWidth().padding(top = contentPadding.calculateTopPadding())) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            CardsTab.entries.forEachIndexed { index, tab ->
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

        when (CardsTab.entries[selectedTab]) {
            CardsTab.Packages -> if (state.pkgRows.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_packages_title),
                    body = stringResource(R.string.empty_packages_body),
                )
            } else {
                LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    items(state.pkgRows, key = { it.id }) { pkg ->
                        PackageCard(
                            pkg = pkg,
                            currency = state.currency,
                            onEdit = { onEditPackage(pkg) },
                            onDelete = { onDeletePackage(pkg.id) },
                        )
                    }
                }
            }

            CardsTab.Resellers -> if (state.resellers.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_resellers_title),
                    body = stringResource(R.string.empty_resellers_body),
                )
            } else {
                LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    items(state.resellers, key = { it.id }) { reseller ->
                        LedgerCard(onClick = { onOpenReseller(reseller.id) }) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                    Text(reseller.name, style = MaterialTheme.typography.bodyLarge)
                                    if (reseller.phone.isNotBlank()) {
                                        MonoText(
                                            reseller.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PercentText(reseller.pct)
                                    RowActions(
                                        itemLabel = reseller.name,
                                        onDelete = { onDeleteReseller(reseller.id) },
                                        onEdit = { onEditReseller(reseller) },
                                    )
                                    Icon(
                                        // Drill-in points the way the reader travels: in an
                                        // RTL layout that is leftward.
                                        imageVector = Lucide.ChevronLeft,
                                        contentDescription = stringResource(
                                            R.string.cd_open_item,
                                            reseller.name,
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            CardsTab.Networks -> if (state.networks.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.empty_networks_title),
                    body = stringResource(R.string.empty_networks_body),
                )
            } else {
                // Package counts are derived once for the whole list rather than rescanning
                // `state.packages` inside every row on every recomposition.
                val countsByNetwork = remember(state.packages) {
                    state.packages.groupingBy { it.networkId }.eachCount()
                }
                LazyColumn(
                    contentPadding = listPadding,
                    verticalArrangement = Arrangement.spacedBy(spacing.sm),
                ) {
                    items(state.networks, key = { it.id }) { network ->
                        LedgerCard {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                                    Text(network.name, style = MaterialTheme.typography.bodyLarge)
                                    val count = countsByNetwork[network.id] ?: 0
                                    Text(
                                        pluralStringResource(R.plurals.unit_packages, count, count),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                RowActions(
                                    itemLabel = network.name,
                                    onDelete = { onDeleteNetwork(network.id) },
                                    onEdit = { onEditNetwork(network) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PackageCard(
    pkg: PackageRow,
    currency: String,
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
            Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                Text(pkg.name, style = MaterialTheme.typography.bodyLarge)
                if (pkg.networkName.isNotBlank()) {
                    Text(
                        pkg.networkName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
                    AmountText(pkg.price, currency, style = MaterialTheme.typography.bodySmall)
                    Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    PercentText(pkg.providerPct, style = MaterialTheme.typography.bodySmall)
                }
            }
            RowActions(itemLabel = pkg.name, onDelete = onDelete, onEdit = onEdit)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = spacing.md),
            horizontalArrangement = Arrangement.spacedBy(spacing.xs),
        ) {
            StatTile(
                label = stringResource(R.string.label_received),
                tone = MoneyTone.Info,
                modifier = Modifier.weight(1f),
            ) { Text("${pkg.received}", style = MaterialTheme.typography.titleMedium) }
            StatTile(
                label = stringResource(R.string.label_distributed),
                tone = MoneyTone.Revenue,
                modifier = Modifier.weight(1f),
            ) { Text("${pkg.distributed}", style = MaterialTheme.typography.titleMedium) }
            StatTile(
                label = stringResource(R.string.label_remaining),
                // Negative stock means more cards were handed out than were ever received,
                // which is a bookkeeping error worth flagging loudly.
                tone = if (pkg.remainingNegative) MoneyTone.Cost else MoneyTone.Neutral,
                modifier = Modifier.weight(1f),
            ) { Text("${pkg.remaining}", style = MaterialTheme.typography.titleMedium) }
        }
    }
}
