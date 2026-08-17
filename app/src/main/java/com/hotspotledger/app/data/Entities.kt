package com.hotspotledger.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "packages")
data class PackageEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double,
    val providerPct: Double,
)

@Entity(tableName = "resellers")
data class ResellerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val pct: Double,
)

/** Per-package commission override for a reseller (e.g. r.overrides = {p3: 18} in the prototype). */
@Entity(tableName = "reseller_overrides", primaryKeys = ["resellerId", "packageId"])
data class ResellerOverrideEntity(
    val resellerId: String,
    val packageId: String,
    val pct: Double,
)

@Entity(tableName = "partners")
data class PartnerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val pct: Double,
)

@Entity(tableName = "payment_methods")
data class PaymentMethodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val kind: String, // "cash" | "electronic"
)

@Entity(tableName = "virtual_accounts")
data class VirtualAccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val note: String,
    val balance: Double,
)

@Entity(tableName = "card_transactions")
data class CardTransactionEntity(
    @PrimaryKey val id: String,
    val date: String, // yyyy-MM-dd
    val type: String, // "receive" | "resell" | "direct"
    val packageId: String,
    val qty: Int,
    val resellerId: String?,
    val note: String,
)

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

@Entity(tableName = "purchases")
data class PurchaseEntity(
    @PrimaryKey val id: String,
    val date: String,
    val vendor: String,
    val desc: String,
    val amount: Double,
    val methodId: String?,
)

@Entity(tableName = "assets")
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val date: String,
    val qty: Int,
    val price: Double,
)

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

@Entity(tableName = "settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 0,
    val currency: String,
)
