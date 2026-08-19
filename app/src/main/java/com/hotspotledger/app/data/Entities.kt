package com.hotspotledger.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "packages")
data class PackageEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val providerPct: Double,
    val networkId: String? = null,
)

@Serializable
@Entity(tableName = "networks")
data class NetworkEntity(
    @PrimaryKey val id: String,
    val name: String,
)

@Serializable
@Entity(tableName = "resellers")
data class ResellerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val pct: Double,
)

/** Per-package commission override for a reseller (e.g. r.overrides = {p3: 18} in the prototype). */
@Serializable
@Entity(tableName = "reseller_overrides", primaryKeys = ["resellerId", "packageId"])
data class ResellerOverrideEntity(
    val resellerId: String,
    val packageId: String,
    val pct: Double,
)

@Serializable
@Entity(tableName = "partners")
data class PartnerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pct: Double,
    val active: Boolean = true,
    val networkScope: String = "all", // "all" | "specific"
    val profitBasis: String = "post_distributor", // "gross" | "post_provider" | "post_distributor" | "post_expenses"
)

/** Which networks a "specific"-scoped partner is linked to — mirrors ResellerOverrideEntity's shape. */
@Serializable
@Entity(tableName = "partner_networks", primaryKeys = ["partnerId", "networkId"])
data class PartnerNetworkEntity(
    val partnerId: String,
    val networkId: String,
)

@Serializable
@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String, // "cash" | "electronic"
)

@Serializable
@Entity(tableName = "virtual_accounts")
data class VirtualAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val balance: Double,
)

@Serializable
@Entity(tableName = "card_transactions")
data class CardTransactionEntity(
    @PrimaryKey val id: String,
    val date: String, // yyyy-MM-dd
    val type: String, // "receive" | "resell" | "direct" | "return"
    val packageId: String,
    val qty: Int,
    val resellerId: String?,
    val note: String,
    val methodId: String? = null, // set only for a "resell" paid in advance
    val linkedDebtId: String? = null, // set only for a "resell" taken on credit
)

@Serializable
@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val date: String,
    val category: String, // "network" | "personal"
    val desc: String,
    val amount: Double,
    val counterparty: String,
    val methodId: String?,
)

@Serializable
@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val date: String,
    val vendor: String,
    val desc: String,
    val amount: Double,
    val methodId: String?,
    val linkedDebtId: String? = null, // set only when the purchase was taken on credit
)

@Serializable
@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val date: String,
    val qty: Int,
    val price: Double,
    val purchaseId: String? = null, // set when created automatically from a Purchase
    val vendor: String? = null,
)

/** A (possibly partial) sale of an asset's quantity — event-sourced like DebtEntity, not a status flag on AssetEntity. */
@Serializable
@Entity(tableName = "asset_sales")
data class AssetSaleEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val date: String,
    val qty: Int,
    val salePrice: Double, // total for the sold qty, not per-unit
    val buyer: String,
    val methodId: String?, // null => sold on credit
    val linkedDebtId: String? = null,
)

@Serializable
@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey val id: String,
    val date: String,
    val direction: String, // "to_us" | "by_us"
    val action: String, // "increase" | "settle"
    val counterparty: String,
    val amount: Double,
    val methodId: String?,
    val note: String,
)

@Serializable
@Entity(tableName = "bank_transactions")
data class BankTransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val desc: String,
    val amount: Double,
    val direction: String, // "in" | "out"
    val dup: Boolean,
    val counterparty: String,
)

@Serializable
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val currency: String,
)
