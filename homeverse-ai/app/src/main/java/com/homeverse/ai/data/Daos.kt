package com.homeverse.ai.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault ASC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CategoryEntity>>
    @Query("SELECT * FROM categories WHERE isDefault = 1 LIMIT 1")
    suspend fun defaultCategory(): CategoryEntity?
    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun byId(id: Long): CategoryEntity?
    @Query("SELECT COUNT(*) FROM categories WHERE name = :name COLLATE NOCASE AND id != :exceptId")
    suspend fun countByName(name: String, exceptId: Long): Int
    @Insert suspend fun insert(c: CategoryEntity): Long
    @Update suspend fun update(c: CategoryEntity)
    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun delete(id: Long)
}

@Dao
interface TransactionDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(t: TransactionEntity)
    @Update suspend fun update(t: TransactionEntity)
    @Query("SELECT * FROM transactions WHERE id = :id") suspend fun byId(id: String): TransactionEntity?
    @Query("DELETE FROM transactions WHERE id = :id") suspend fun delete(id: String)

    @Query("SELECT * FROM transactions WHERE status = 'CONFIRMED' ORDER BY date DESC")
    fun observeConfirmed(): Flow<List<TransactionEntity>>
    @Query("SELECT * FROM transactions WHERE status = 'PENDING' ORDER BY date ASC")
    fun observePending(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE (reference = :ref AND :ref IS NOT NULL) OR date >= :since")
    suspend fun candidatesForDedupe(ref: String?, since: Long): List<TransactionEntity>

    @Query("SELECT COUNT(*) FROM transactions WHERE categoryId = :id AND status = 'CONFIRMED'")
    suspend fun countInCategory(id: Long): Int
    @Query("UPDATE transactions SET categoryId = :to WHERE categoryId = :from")
    suspend fun reassign(from: Long, to: Long)
}

@Dao
interface WithdrawalDao {
    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(w: CashWithdrawalEntity)
    @Update suspend fun update(w: CashWithdrawalEntity)
    @Query("SELECT * FROM cash_withdrawals WHERE id = :id") suspend fun byId(id: String): CashWithdrawalEntity?
    @Query("DELETE FROM cash_withdrawals WHERE id = :id") suspend fun delete(id: String)

    @Query("SELECT * FROM cash_withdrawals WHERE status = 'CONFIRMED' ORDER BY date DESC")
    fun observeConfirmed(): Flow<List<CashWithdrawalEntity>>
    @Query("SELECT * FROM cash_withdrawals WHERE status = 'PENDING' ORDER BY date ASC")
    fun observePending(): Flow<List<CashWithdrawalEntity>>

    @Query("SELECT * FROM cash_withdrawals WHERE (reference = :ref AND :ref IS NOT NULL) OR date >= :since")
    suspend fun candidatesForDedupe(ref: String?, since: Long): List<CashWithdrawalEntity>
}

@Dao
interface AllocationDao {
    @Insert suspend fun insertAll(rows: List<CashAllocationEntity>)
    @Query("DELETE FROM cash_allocations WHERE withdrawalId = :wid") suspend fun deleteForWithdrawal(wid: String)
    @Query("SELECT * FROM cash_allocations WHERE withdrawalId = :wid") suspend fun forWithdrawal(wid: String): List<CashAllocationEntity>

    @Query("SELECT a.* FROM cash_allocations a INNER JOIN cash_withdrawals w ON w.id = a.withdrawalId WHERE w.status = 'CONFIRMED'")
    fun observeConfirmed(): Flow<List<CashAllocationEntity>>

    @Query("SELECT COUNT(*) FROM cash_allocations WHERE categoryId = :id") suspend fun countInCategory(id: Long): Int
    @Query("UPDATE cash_allocations SET categoryId = :to WHERE categoryId = :from") suspend fun reassign(from: Long, to: Long)
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules WHERE merchantKey = :key LIMIT 1") suspend fun byKey(key: String): MerchantRuleEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun upsert(r: MerchantRuleEntity)
    @Query("UPDATE merchant_rules SET categoryId = :to WHERE categoryId = :from") suspend fun reassign(from: Long, to: Long)
}
