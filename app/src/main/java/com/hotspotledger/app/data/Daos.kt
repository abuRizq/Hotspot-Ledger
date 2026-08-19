package com.hotspotledger.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PackageDao {
    @Query("SELECT * FROM packages")
    fun observeAll(): Flow<List<PackageEntity>>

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
    @Query("SELECT * FROM resellers")
    fun observeAll(): Flow<List<ResellerEntity>>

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
    @Query("SELECT * FROM partners")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PartnerEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PartnerEntity>)

    @Query("DELETE FROM partners WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM partners")
    suspend fun deleteAll()

    @Query("SELECT * FROM partner_networks")
    fun observeAllNetworkLinks(): Flow<List<PartnerNetworkEntity>>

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
    @Query("SELECT * FROM virtual_accounts")
    fun observeAll(): Flow<List<VirtualAccountEntity>>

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
    @Query("SELECT * FROM card_transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<CardTransactionEntity>>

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
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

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
    @Query("SELECT * FROM purchases ORDER BY date DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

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
    @Query("SELECT * FROM assets")
    fun observeAll(): Flow<List<AssetEntity>>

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
    @Query("SELECT * FROM asset_sales ORDER BY date DESC")
    fun observeAll(): Flow<List<AssetSaleEntity>>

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
    @Query("SELECT * FROM debts")
    fun observeAll(): Flow<List<DebtEntity>>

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
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 0")
    fun observe(): Flow<SettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SettingsEntity)

    @Query("DELETE FROM settings")
    suspend fun deleteAll()
}
