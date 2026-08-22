package com.hotspotledger.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

internal const val DB_NAME = "hotspot_ledger.db"

/**
 * The schema version on disk. Bump this only together with a [androidx.room.migration.Migration]
 * registered in [AppDatabase.get] and a committed schema JSON under `app/schemas/`.
 */
internal const val DB_VERSION = 6

/**
 * ## Migration policy for this database — additive only
 *
 * Add columns with `ALTER TABLE … ADD COLUMN`, either nullable or `NOT NULL DEFAULT`.
 * Never drop, never rename, never re-type an existing column. SQLite's `ADD COLUMN` does
 * not rewrite the table, so existing rows are physically untouched; every alternative
 * rebuilds the table and puts the owner's whole ledger through a copy step. Legacy columns
 * are retired by falling out of use, not by being dropped.
 *
 * `fallbackToDestructiveMigration()` must never be reinstated. It drops and recreates every
 * table on *any* version mismatch, which for this app means silently deleting the owner's
 * entire ledger with no error and no prompt. The narrowly scoped
 * `fallbackToDestructiveMigrationFrom(1, 2, 3)` below covers only the pre-baseline versions
 * that never had an exported schema to migrate from, and [backUpBeforeUpgrade] takes a
 * recoverable copy before even that path can run.
 */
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
        CategoryEntity::class,
        SettingsEntity::class,
    ],
    version = DB_VERSION,
    exportSchema = true,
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
    abstract fun categoryDao(): CategoryDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: build(context.applicationContext).also { instance = it }
            }

        private fun build(app: Context): AppDatabase {
            // Must happen before the builder opens the file, so the copy captures the
            // pre-migration state even if the migration that follows throws.
            backUpBeforeUpgrade(app)

            return Room.databaseBuilder(app, AppDatabase::class.java, DB_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .fallbackToDestructiveMigrationFrom(1, 2, 3)
                .addCallback(object : RoomDatabase.Callback() {
                    // Fires only when the file is first created. A fresh install is created
                    // directly at the current version, so no migration runs for it and the
                    // default categories would otherwise be missing.
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        seedDefaultCategories(db)
                    }
                })
                .build()
        }
    }
}
