package com.hotspotledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/*
 * `findById` on each DAO replaces the `observeAll().first().firstOrNull { it.id == id }`
 * idiom the repository used for point reads: that collected an entire table through a Flow
 * and scanned it in Kotlin to reach one row, on every write that needed to inspect an
 * existing record.
 */

/*
 * `getAll` is the one-shot, suspending counterpart to `observeAll`.
 *
 * Never collect an `observeAll()` Flow inside `withTransaction`: Room's transaction and query
 * executors draw on the same bounded pool, so a transaction thread blocking on a Flow
 * emission that needs another thread from that pool can deadlock. Bulk reads inside a
 * transaction -- and one-shot reads generally, such as the backup export -- use `getAll`.
 */

@Dao
interface PackageDao {
    @Query("SELECT * FROM packages WHERE id = :id")
    suspend fun findById(id: String): PackageEntity?

    @Query("SELECT * FROM packages")
    fun observeAll(): Flow<List<PackageEntity>>

    @Query("SELECT * FROM packages")
    suspend fun getAll(): List<PackageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PackageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PackageEntity>)

    @Query("DELETE FROM packages WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM packages")
    suspend fun deleteAll()
}

@Dao
interface ResellerDao {
    @Query("SELECT * FROM resellers WHERE id = :id")
    suspend fun findById(id: String): ResellerEntity?

    @Query("SELECT * FROM resellers")
    fun observeAll(): Flow<List<ResellerEntity>>

    @Query("SELECT * FROM resellers")
    suspend fun getAll(): List<ResellerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ResellerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ResellerEntity>)

    @Query("DELETE FROM resellers WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM resellers")
    suspend fun deleteAll()

    @Query("SELECT * FROM reseller_overrides")
    fun observeAllOverrides(): Flow<List<ResellerOverrideEntity>>

    @Query("SELECT * FROM reseller_overrides")
    suspend fun getAllOverrides(): List<ResellerOverrideEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverride(item: ResellerOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllOverrides(items: List<ResellerOverrideEntity>)

    @Query("DELETE FROM reseller_overrides WHERE resellerId = :resellerId")
    suspend fun deleteOverridesByReseller(resellerId: String)

    @Query("DELETE FROM reseller_overrides WHERE resellerId = :resellerId AND packageId = :packageId")
    suspend fun deleteOverride(resellerId: String, packageId: String)

    @Query("DELETE FROM reseller_overrides")
    suspend fun deleteAllOverrides()
}

@Dao
interface PartnerDao {
    @Query("SELECT * FROM partners WHERE id = :id")
    suspend fun findById(id: String): PartnerEntity?

    @Query("SELECT * FROM partners")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Query("SELECT * FROM partners")
    suspend fun getAll(): List<PartnerEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PartnerEntity>)

    // A dedicated UPDATE, not a REPLACE insert: REPLACE deletes and reinserts the row,
    // which hands it a new rowid and — since this query has no ORDER BY — silently
    // reshuffles the partner list every time the activate/deactivate chip is tapped.
    @Query("UPDATE partners SET active = :active WHERE id = :id")
    suspend fun setActive(id: String, active: Boolean)

    @Query("DELETE FROM partners WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM partners")
    suspend fun deleteAll()

    @Query("SELECT * FROM partner_networks")
    fun observeAllNetworkLinks(): Flow<List<PartnerNetworkEntity>>

    @Query("SELECT * FROM partner_networks")
    suspend fun getAllNetworkLinks(): List<PartnerNetworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNetworkLink(item: PartnerNetworkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllNetworkLinks(items: List<PartnerNetworkEntity>)

    @Query("DELETE FROM partner_networks WHERE partnerId = :partnerId")
    suspend fun deleteNetworkLinksByPartner(partnerId: String)

    @Query("DELETE FROM partner_networks")
    suspend fun deleteAllNetworkLinks()
}

@Dao
interface NetworkDao {
    @Query("SELECT * FROM networks")
    fun observeAll(): Flow<List<NetworkEntity>>

    @Query("SELECT * FROM networks")
    suspend fun getAll(): List<NetworkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NetworkEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NetworkEntity>)

    @Query("DELETE FROM networks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM networks")
    suspend fun deleteAll()
}

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods")
    fun observeAll(): Flow<List<PaymentMethodEntity>>

    @Query("SELECT * FROM payment_methods")
    suspend fun getAll(): List<PaymentMethodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PaymentMethodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PaymentMethodEntity>)

    @Query("DELETE FROM payment_methods WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM payment_methods")
    suspend fun deleteAll()
}

@Dao
interface VirtualAccountDao {
    @Query("SELECT * FROM virtual_accounts WHERE id = :id")
    suspend fun findById(id: String): VirtualAccountEntity?

    @Query("SELECT * FROM virtual_accounts")
    fun observeAll(): Flow<List<VirtualAccountEntity>>

    @Query("SELECT * FROM virtual_accounts")
    suspend fun getAll(): List<VirtualAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VirtualAccountEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<VirtualAccountEntity>)

    @Update
    suspend fun update(item: VirtualAccountEntity)

    @Query("DELETE FROM virtual_accounts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM virtual_accounts")
    suspend fun deleteAll()
}

@Dao
interface CardTransactionDao {
    @Query("SELECT * FROM card_transactions WHERE id = :id")
    suspend fun findById(id: String): CardTransactionEntity?

    @Query("SELECT * FROM card_transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<CardTransactionEntity>>

    @Query("SELECT * FROM card_transactions ORDER BY date DESC")
    suspend fun getAll(): List<CardTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CardTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CardTransactionEntity>)

    @Query("DELETE FROM card_transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM card_transactions")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE id = :id")
    suspend fun findById(id: String): ExpenseEntity?

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY date DESC")
    suspend fun getAll(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ExpenseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<ExpenseEntity>)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases WHERE id = :id")
    suspend fun findById(id: String): PurchaseEntity?

    @Query("SELECT * FROM purchases ORDER BY date DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

    @Query("SELECT * FROM purchases ORDER BY date DESC")
    suspend fun getAll(): List<PurchaseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PurchaseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PurchaseEntity>)

    @Query("DELETE FROM purchases WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM purchases")
    suspend fun deleteAll()
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun findById(id: String): AssetEntity?

    /** The asset auto-created alongside a purchase, if it still exists. */
    @Query("SELECT * FROM assets WHERE purchaseId = :purchaseId LIMIT 1")
    suspend fun findByPurchaseId(purchaseId: String): AssetEntity?

    @Query("SELECT * FROM assets")
    fun observeAll(): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets")
    suspend fun getAll(): List<AssetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AssetEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AssetEntity>)

    @Query("DELETE FROM assets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM assets")
    suspend fun deleteAll()
}

@Dao
interface AssetSaleDao {
    @Query("SELECT * FROM asset_sales WHERE id = :id")
    suspend fun findById(id: String): AssetSaleEntity?

    /** Whether any of an asset's quantity has been sold — decides if a purchase edit may resize it. */
    @Query("SELECT EXISTS(SELECT 1 FROM asset_sales WHERE assetId = :assetId)")
    suspend fun existsForAsset(assetId: String): Boolean

    @Query("SELECT * FROM asset_sales ORDER BY date DESC")
    fun observeAll(): Flow<List<AssetSaleEntity>>

    @Query("SELECT * FROM asset_sales ORDER BY date DESC")
    suspend fun getAll(): List<AssetSaleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AssetSaleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AssetSaleEntity>)

    @Query("DELETE FROM asset_sales WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM asset_sales")
    suspend fun deleteAll()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun findById(id: String): DebtEntity?

    @Query("SELECT * FROM debts")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts")
    suspend fun getAll(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DebtEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<DebtEntity>)

    @Query("DELETE FROM debts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM debts")
    suspend fun deleteAll()
}

@Dao
interface BankTransactionDao {
    @Query("SELECT * FROM bank_transactions")
    fun observeAll(): Flow<List<BankTransactionEntity>>

    @Query("SELECT * FROM bank_transactions")
    suspend fun getAll(): List<BankTransactionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BankTransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<BankTransactionEntity>)

    @Query("UPDATE bank_transactions SET counterparty = :counterparty WHERE id = :id")
    suspend fun updateCounterparty(id: String, counterparty: String)

    @Query("DELETE FROM bank_transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM bank_transactions")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun findById(id: String): CategoryEntity?

    @Query("SELECT * FROM categories ORDER BY kind, sortOrder, name")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY kind, sortOrder, name")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CategoryEntity>)

    /**
     * Archives rather than deletes — historical rows keep pointing at their category, and a
     * ledger that silently re-labels last year's expenses is worse than one with a stale name.
     */
    @Query("UPDATE categories SET archived = 1 WHERE id = :id")
    suspend fun archive(id: String)

    @Query("UPDATE categories SET archived = 0 WHERE id = :id")
    suspend fun unarchive(id: String)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 0")
    fun observe(): Flow<SettingsEntity?>

    @Query("SELECT * FROM settings WHERE id = 0")
    suspend fun get(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SettingsEntity)

    @Query("DELETE FROM settings")
    suspend fun deleteAll()
}
