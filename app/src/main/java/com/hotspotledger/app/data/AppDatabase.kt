package com.hotspotledger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PackageEntity::class,
        ResellerEntity::class,
        ResellerOverrideEntity::class,
        PartnerEntity::class,
        PartnerNetworkEntity::class,
        NetworkEntity::class,
        PaymentMethodEntity::class,
        VirtualAccountEntity::class,
        CardTransactionEntity::class,
        ExpenseEntity::class,
        PurchaseEntity::class,
        AssetEntity::class,
        AssetSaleEntity::class,
        DebtEntity::class,
        BankTransactionEntity::class,
        SettingsEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun packageDao(): PackageDao
    abstract fun resellerDao(): ResellerDao
    abstract fun partnerDao(): PartnerDao
    abstract fun networkDao(): NetworkDao
    abstract fun paymentMethodDao(): PaymentMethodDao
    abstract fun virtualAccountDao(): VirtualAccountDao
    abstract fun cardTransactionDao(): CardTransactionDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun purchaseDao(): PurchaseDao
    abstract fun assetDao(): AssetDao
    abstract fun assetSaleDao(): AssetSaleDao
    abstract fun debtDao(): DebtDao
    abstract fun bankTransactionDao(): BankTransactionDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hotspot_ledger.db",
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
