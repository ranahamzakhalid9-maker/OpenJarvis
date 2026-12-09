package com.homeverse.ai.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TransactionEntity::class, CategoryEntity::class, CashWithdrawalEntity::class,
        CashAllocationEntity::class, MerchantRuleEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categories(): CategoryDao
    abstract fun transactions(): TransactionDao
    abstract fun withdrawals(): WithdrawalDao
    abstract fun allocations(): AllocationDao
    abstract fun merchantRules(): MerchantRuleDao

    companion object {
        fun create(ctx: Context): AppDatabase =
            Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "homeverse.db").build()
    }
}
