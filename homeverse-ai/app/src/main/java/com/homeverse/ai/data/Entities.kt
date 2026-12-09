package com.homeverse.ai.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object Status {
    const val PENDING = "PENDING"       // detected, waiting for the user; never counted in any total
    const val CONFIRMED = "CONFIRMED"
    const val DISMISSED = "DISMISSED"   // user said "not an expense"; kept only so it is not asked again
}

object TxType {
    const val ONLINE_PAYMENT = "ONLINE_PAYMENT"
    const val CASH_SPEND = "CASH_SPEND"
}

object Origin { const val AUTO = "AUTO"; const val MANUAL = "MANUAL" }

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val iconKey: String,
    val colorHex: Long,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "transactions", indices = [Index("fingerprint"), Index("reference"), Index("categoryId"), Index("date"), Index("status")])
data class TransactionEntity(
    @PrimaryKey val id: String,
    val amountMinor: Long,
    val categoryId: Long?,
    val type: String,
    val paymentMethod: String,
    val sourceApp: String,
    val merchant: String?,
    val description: String,
    val note: String,
    val date: Long,
    val reference: String?,
    val fingerprint: String?,
    val status: String,
    val origin: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "cash_withdrawals", indices = [Index("fingerprint"), Index("reference"), Index("status")])
data class CashWithdrawalEntity(
    @PrimaryKey val id: String,
    val amountMinor: Long,
    val date: Long,
    val source: String,
    val reference: String?,
    val fingerprint: String?,
    val note: String,
    val status: String,
    val origin: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Earmark of withdrawn cash for a category. Not an expense by itself. */
@Entity(tableName = "cash_allocations", indices = [Index("withdrawalId"), Index("categoryId")])
data class CashAllocationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val withdrawalId: String,
    val categoryId: Long,
    val amountMinor: Long,
)

/** Remembers "this merchant → this category" so the next popup pre-selects it. */
@Entity(tableName = "merchant_rules", indices = [Index(value = ["merchantKey"], unique = true)])
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val merchantKey: String,
    val categoryId: Long,
)
