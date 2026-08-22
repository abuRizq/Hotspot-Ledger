package com.hotspotledger.app.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class BackupPayload(
    val schemaVersion: Int,
    val exportedAt: String,
    val packages: List<PackageEntity>,
    val resellers: List<ResellerEntity>,
    val resellerOverrides: List<ResellerOverrideEntity>,
    val partners: List<PartnerEntity>,
    val partnerNetworks: List<PartnerNetworkEntity> = emptyList(),
    val networks: List<NetworkEntity> = emptyList(),
    val paymentMethods: List<PaymentMethodEntity>,
    val virtualAccounts: List<VirtualAccountEntity>,
    val cardTransactions: List<CardTransactionEntity>,
    val expenses: List<ExpenseEntity>,
    val purchases: List<PurchaseEntity>,
    val assets: List<AssetEntity>,
    val assetSales: List<AssetSaleEntity>,
    val debts: List<DebtEntity>,
    val bankTransactions: List<BankTransactionEntity>,
    /** Defaulted so payloads written before v6 still decode. */
    val categories: List<CategoryEntity> = emptyList(),
    val settings: SettingsEntity?,
)

val backupJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}

/**
 * Raised when a payload was written by a newer build than the one restoring it.
 *
 * [backupJson] is deliberately lenient about unknown keys so that older payloads stay
 * restorable, but that same leniency would silently discard columns a newer build had added.
 * Refusing outright is the only honest option: a partial restore of a financial ledger is
 * worse than no restore at all.
 */
class BackupTooNewException(val payloadVersion: Int, val appVersion: Int) : Exception(
    "Backup schema v$payloadVersion is newer than this app's v$appVersion",
)
