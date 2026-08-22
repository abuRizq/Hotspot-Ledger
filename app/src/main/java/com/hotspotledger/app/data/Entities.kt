package com.hotspotledger.app.data

import androidx.room.Entity
import androidx.room.Index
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


/*
 * ## Ordering columns
 *
 * `date` is `yyyy-MM-dd` — day granularity — so it cannot order two transactions recorded on
 * the same day. `createdAt` (epoch millis) supplies that tiebreak, which the register relies
 * on to keep a *total* order under every sort. `updatedAt` records the last edit.
 *
 * Rows that predate these columns are backfilled in MIGRATION_4_5 from their own `date`, so
 * they order correctly against each other by day even though the time of day is unknown.
 */
@Serializable
@Entity(tableName = "card_transactions", indices = [Index("date")])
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
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Serializable
@Entity(tableName = "expenses", indices = [Index("date"), Index("counterparty"), Index("categoryId")])
data class ExpenseEntity(
    @PrimaryKey val id: String,
    val date: String,
    val category: String, // "network" | "personal"
    val desc: String,
    val amount: Double,
    val counterparty: String,
    val methodId: String?,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    /**
     * Replaces [category], which stays populated in parallel. See the dual-write note on
     * [CategoryEntity]: the profit waterfall still reads [category], so neither may be
     * dropped until that has moved across and been verified against real data.
     */
    val categoryId: String? = null,
)

@Serializable
@Entity(tableName = "purchases", indices = [Index("date"), Index("vendor"), Index("categoryId")])
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val date: String,
    val vendor: String,
    val desc: String,
    val amount: Double,
    val methodId: String?,
    val linkedDebtId: String? = null, // set only when the purchase was taken on credit
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
    /** Mirrors the category of the asset this purchase created, so the register need not join. */
    val categoryId: String? = null,
)

@Serializable
@Entity(tableName = "assets", indices = [Index("categoryId")])
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val date: String,
    val qty: Int,
    val price: Double,
    val purchaseId: String? = null, // set when created automatically from a Purchase
    val vendor: String? = null,
    /** Replaces the free-text [category], which stays populated in parallel. */
    val categoryId: String? = null,
)

/** A (possibly partial) sale of an asset's quantity — event-sourced like DebtEntity, not a status flag on AssetEntity. */
@Serializable
@Entity(tableName = "asset_sales", indices = [Index("date"), Index("assetId")])
data class AssetSaleEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val date: String,
    val qty: Int,
    val salePrice: Double, // total for the sold qty, not per-unit
    val buyer: String,
    val methodId: String?, // null => sold on credit
    val linkedDebtId: String? = null,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Serializable
@Entity(tableName = "debts", indices = [Index("date"), Index("counterparty")])
data class DebtEntity(
    @PrimaryKey val id: String,
    val date: String,
    val direction: String, // "to_us" | "by_us"
    val action: String, // "increase" | "settle"
    val counterparty: String,
    val amount: Double,
    val methodId: String?,
    val note: String,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Serializable
@Entity(tableName = "bank_transactions", indices = [Index("date"), Index("counterparty")])
data class BankTransactionEntity(
    @PrimaryKey val id: String,
    val date: String,
    val desc: String,
    val amount: Double,
    val direction: String, // "in" | "out"
    val dup: Boolean,
    val counterparty: String,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

/**
 * A user-editable category, replacing the two hard-coded expense strings.
 *
 * ## Dual-write, and why the old columns are still here
 *
 * `expenses.category`, `assets.category` and this table's `categoryId` columns are written
 * together and read with `categoryId` preferred. The legacy strings are not dead weight yet:
 * `computeLedgerState` derives `networkExpenseTotal` from `category == "network"`, and that
 * figure feeds every partner's payout basis. Moving that read across is a separate change
 * that has to be verified against real data first — see the note in LedgerRepository.
 *
 * Categories are archived rather than deleted: deleting one would orphan the historical rows
 * that point at it.
 */
@Serializable
@Entity(tableName = "categories", indices = [Index("kind")])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String, // "expense" | "purchase" | "asset"
    /**
     * For expense categories, which side of the profit waterfall this rolls up to:
     * `"network"` or `"personal"`. Empty for other kinds.
     *
     * This is the legacy `expenses.category` value, moved onto the category itself. It is what
     * lets the owner invent any number of categories without touching the waterfall: an expense
     * still stores its bucket in `category`, so `networkExpenseTotal` — and every partner's
     * payout that depends on it — keeps computing from exactly the same input as before.
     */
    val bucket: String = "",
    val parentId: String? = null,
    val sortOrder: Int = 0,
    val archived: Boolean = false,
)

/** Seeded by MIGRATION_5_6 from the two values `expenses.category` used to hold. */
const val CATEGORY_NETWORK = "cat_network"
const val CATEGORY_PERSONAL = "cat_personal"

@Serializable
@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val currency: String,
)
