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
    val settings: SettingsEntity?,
)

val backupJson = Json {
    prettyPrint = true
    ignoreUnknownKeys = true
}
