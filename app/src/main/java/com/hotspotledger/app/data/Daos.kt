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
}

@Dao
interface ResellerDao {
    @Query("SELECT * FROM resellers")
    fun observeAll(): Flow<List<ResellerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ResellerEntity)

    @Query("SELECT * FROM reseller_overrides")
    fun observeAllOverrides(): Flow<List<ResellerOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOverride(item: ResellerOverrideEntity)
}

@Dao
interface PartnerDao {
    @Query("SELECT * FROM partners")
    fun observeAll(): Flow<List<PartnerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PartnerEntity)
}

@Dao
interface PaymentMethodDao {
    @Query("SELECT * FROM payment_methods")
    fun observeAll(): Flow<List<PaymentMethodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PaymentMethodEntity)
}

@Dao
interface VirtualAccountDao {
    @Query("SELECT * FROM virtual_accounts")
    fun observeAll(): Flow<List<VirtualAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: VirtualAccountEntity)

    @Update
    suspend fun update(item: VirtualAccountEntity)
}

@Dao
interface CardTransactionDao {
    @Query("SELECT * FROM card_transactions ORDER BY date DESC")
    fun observeAll(): Flow<List<CardTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CardTransactionEntity)

    @Query("DELETE FROM card_transactions WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY date DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: ExpenseEntity)
}

@Dao
interface PurchaseDao {
    @Query("SELECT * FROM purchases ORDER BY date DESC")
    fun observeAll(): Flow<List<PurchaseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PurchaseEntity)
}

@Dao
interface AssetDao {
    @Query("SELECT * FROM assets")
    fun observeAll(): Flow<List<AssetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AssetEntity)
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts")
    fun observeAll(): Flow<List<DebtEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: DebtEntity)
}

@Dao
interface BankTransactionDao {
    @Query("SELECT * FROM bank_transactions")
    fun observeAll(): Flow<List<BankTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: BankTransactionEntity)

    @Query("UPDATE bank_transactions SET counterparty = :counterparty WHERE id = :id")
    suspend fun updateCounterparty(id: String, counterparty: String)
}

@Dao
interface SettingsDao {
    @Query("SELECT * FROM settings WHERE id = 0")
    fun observe(): Flow<SettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SettingsEntity)
}
