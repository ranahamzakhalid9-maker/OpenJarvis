package com.homeverse.ai.data

import androidx.room.withTransaction
import com.homeverse.core.AllocationValidator
import com.homeverse.core.Dedupe
import com.homeverse.core.KnownTx
import com.homeverse.core.ParsedTransaction
import com.homeverse.core.TxKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

/** A detection waiting for the user's confirmation. */
data class PendingItem(
    val id: String,
    val kind: TxKind,
    val amountMinor: Long,
    val source: String,
    val merchant: String?,
    val reference: String?,
    val date: Long,
)

sealed class DetectResult {
    data class Created(val item: PendingItem) : DetectResult()
    object Duplicate : DetectResult()
}

class Repository(private val db: AppDatabase) {
    private val cats = db.categories()
    private val txs = db.transactions()
    private val wds = db.withdrawals()
    private val allocs = db.allocations()
    private val rules = db.merchantRules()
    private val detectLock = Mutex()

    val categories: Flow<List<CategoryEntity>> = cats.observeAll()
    val confirmedTx: Flow<List<TransactionEntity>> = txs.observeConfirmed()
    val confirmedWithdrawals: Flow<List<CashWithdrawalEntity>> = wds.observeConfirmed()
    val allocations: Flow<List<CashAllocationEntity>> = allocs.observeConfirmed()

    val pending: Flow<List<PendingItem>> = combine(txs.observePending(), wds.observePending()) { t, w ->
        (t.map { PendingItem(it.id, TxKind.ONLINE_PAYMENT, it.amountMinor, it.sourceApp, it.merchant, it.reference, it.date) } +
            w.map { PendingItem(it.id, TxKind.ATM_WITHDRAWAL, it.amountMinor, it.source, null, it.reference, it.date) })
            .sortedBy { it.date }
    }

    // ───────── Categories ─────────

    suspend fun ensureDefaults() {
        if (cats.defaultCategory() == null) {
            cats.insert(CategoryEntity(name = "Other", iconKey = "more", colorHex = 0xFF8A94B8, isDefault = true))
        }
    }

    /** Returns an error message, or null on success. */
    suspend fun saveCategory(id: Long, name: String, iconKey: String, colorHex: Long): String? {
        val n = name.trim()
        if (n.isEmpty()) return "Enter a category name"
        if (cats.countByName(n, id) > 0) return "A category named \"$n\" already exists"
        if (id == 0L) cats.insert(CategoryEntity(name = n, iconKey = iconKey, colorHex = colorHex))
        else cats.byId(id)?.let { cats.update(it.copy(name = if (it.isDefault) it.name else n, iconKey = iconKey, colorHex = colorHex)) }
        return null
    }

    /** How many confirmed records would be affected by deleting this category. */
    suspend fun usageCount(categoryId: Long): Int = txs.countInCategory(categoryId) + allocs.countInCategory(categoryId)

    /** Deletes a category, moving everything in it to [moveToId] first so no record is ever orphaned. "Other" cannot be deleted. */
    suspend fun deleteCategory(id: Long, moveToId: Long) {
        val c = cats.byId(id) ?: return
        if (c.isDefault || id == moveToId) return
        db.withTransaction {
            txs.reassign(id, moveToId); allocs.reassign(id, moveToId); rules.reassign(id, moveToId)
            cats.delete(id)
        }
    }

    suspend fun defaultCategoryId(): Long = cats.defaultCategory()!!.id

    suspend fun suggestedCategory(merchant: String?): Long? =
        merchant?.takeIf { it.isNotBlank() }?.let { rules.byKey(it.trim().lowercase())?.categoryId }

    // ───────── Detection ─────────

    /** Stores a detected transaction as PENDING (excluded from every total) unless it is a duplicate. */
    suspend fun registerDetection(p: ParsedTransaction): DetectResult = detectLock.withLock {
        val since = p.dateMillis - Dedupe.WINDOW_MILLIS
        val known = txs.candidatesForDedupe(p.reference, since).map { KnownTx(it.fingerprint, it.reference, it.date) } +
            wds.candidatesForDedupe(p.reference, since).map { KnownTx(it.fingerprint, it.reference, it.date) }
        if (Dedupe.isDuplicate(p, known)) return@withLock DetectResult.Duplicate

        val id = UUID.randomUUID().toString()
        if (p.kind == TxKind.ATM_WITHDRAWAL) {
            wds.insert(CashWithdrawalEntity(id, p.amountMinor, p.dateMillis, p.sourceApp, p.reference, p.fingerprint, "", Status.PENDING, Origin.AUTO))
        } else {
            txs.insert(TransactionEntity(id, p.amountMinor, null, TxType.ONLINE_PAYMENT, "Digital payment", p.sourceApp, p.merchant,
                p.merchant ?: "", "", p.dateMillis, p.reference, p.fingerprint, Status.PENDING, Origin.AUTO))
        }
        DetectResult.Created(PendingItem(id, p.kind, p.amountMinor, p.sourceApp, p.merchant, p.reference, p.dateMillis))
    }

    suspend fun confirmOnline(id: String, amountMinor: Long, categoryId: Long, merchant: String?, description: String, note: String) {
        val t = txs.byId(id) ?: return
        txs.update(t.copy(amountMinor = amountMinor, categoryId = categoryId, merchant = merchant?.takeIf { it.isNotBlank() },
            description = description.trim(), note = note.trim(), status = Status.CONFIRMED))
        merchant?.trim()?.takeIf { it.isNotEmpty() }?.let { rules.upsert(MerchantRuleEntity(merchantKey = it.lowercase(), categoryId = categoryId)) }
    }

    /** Returns an error if the allocation does not add up to the withdrawal. */
    suspend fun confirmWithdrawal(id: String, amountMinor: Long, byCategory: Map<Long, Long>, unallocatedMinor: Long, note: String): String? {
        val check = AllocationValidator.check(amountMinor, byCategory, unallocatedMinor)
        if (!check.ok) return check.error
        val w = wds.byId(id) ?: return "Withdrawal no longer exists"
        db.withTransaction {
            wds.update(w.copy(amountMinor = amountMinor, note = note.trim(), status = Status.CONFIRMED))
            allocs.deleteForWithdrawal(id)
            allocs.insertAll(byCategory.filterValues { it > 0 }.map { (c, a) -> CashAllocationEntity(withdrawalId = id, categoryId = c, amountMinor = a) })
        }
        return null
    }

    /** "Not an expense": keep the row as DISMISSED so the same notification is not asked about again. */
    suspend fun dismiss(item: PendingItem) {
        if (item.kind == TxKind.ATM_WITHDRAWAL) wds.byId(item.id)?.let { wds.update(it.copy(status = Status.DISMISSED)) }
        else txs.byId(item.id)?.let { txs.update(it.copy(status = Status.DISMISSED)) }
    }

    // ───────── Manual entry / edit / delete ─────────

    suspend fun addManualExpense(amountMinor: Long, categoryId: Long, date: Long, description: String, method: String, note: String) {
        val cash = method.equals("Cash", ignoreCase = true)
        txs.insert(TransactionEntity(UUID.randomUUID().toString(), amountMinor, categoryId,
            if (cash) TxType.CASH_SPEND else TxType.ONLINE_PAYMENT, method, "Manual", null,
            description.trim(), note.trim(), date, null, null, Status.CONFIRMED, Origin.MANUAL))
    }

    suspend fun addManualWithdrawal(amountMinor: Long, date: Long, byCategory: Map<Long, Long>, unallocatedMinor: Long, note: String): String? {
        val check = AllocationValidator.check(amountMinor, byCategory, unallocatedMinor)
        if (!check.ok) return check.error
        val id = UUID.randomUUID().toString()
        db.withTransaction {
            wds.insert(CashWithdrawalEntity(id, amountMinor, date, "Manual", null, null, note.trim(), Status.CONFIRMED, Origin.MANUAL))
            allocs.insertAll(byCategory.filterValues { it > 0 }.map { (c, a) -> CashAllocationEntity(withdrawalId = id, categoryId = c, amountMinor = a) })
        }
        return null
    }

    suspend fun updateTransaction(t: TransactionEntity) {
        val cash = t.paymentMethod.equals("Cash", ignoreCase = true)
        txs.update(t.copy(type = if (cash) TxType.CASH_SPEND else TxType.ONLINE_PAYMENT))
    }

    suspend fun deleteTransaction(id: String) = txs.delete(id)

    suspend fun deleteWithdrawal(id: String) = db.withTransaction { allocs.deleteForWithdrawal(id); wds.delete(id) }
}
