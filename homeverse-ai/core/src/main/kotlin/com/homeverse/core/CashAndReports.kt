package com.homeverse.core

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

// ───────────────────────── Allocation validation ─────────────────────────

/**
 * An ATM withdrawal is cash in hand, not an expense. Before it is confirmed the user divides it
 * into category earmarks plus an explicit "unallocated" part; the pieces must add up exactly.
 */
object AllocationValidator {
    data class Result(
        val allocatedMinor: Long,
        val unallocatedMinor: Long,
        /** total − (allocated + unallocated). Zero means ready to confirm. */
        val remainingMinor: Long,
        val ok: Boolean,
        val error: String?,
    )

    fun check(totalMinor: Long, categoryAmounts: Map<Long, Long>, unallocatedMinor: Long): Result {
        val negative = categoryAmounts.values.any { it < 0 } || unallocatedMinor < 0
        val allocated = categoryAmounts.values.sum()
        val remaining = totalMinor - allocated - unallocatedMinor
        val err = when {
            totalMinor <= 0 -> "Withdrawal amount must be greater than zero"
            negative -> "Amounts cannot be negative"
            remaining > 0 -> "${Money.format(remaining)} still to allocate"
            remaining < 0 -> "Over-allocated by ${Money.format(-remaining)}"
            else -> null
        }
        return Result(allocated, unallocatedMinor, remaining, err == null, err)
    }
}

// ───────────────────────── Cash ledger ─────────────────────────

data class AllocationRow(val categoryId: Long, val amountMinor: Long)
data class CashSpendRow(val categoryId: Long, val amountMinor: Long)

data class CategoryCash(
    val categoryId: Long,
    val allocatedMinor: Long,
    val spentMinor: Long,
) {
    /** Negative = spent more than was earmarked for this category. */
    val leftMinor: Long get() = allocatedMinor - spentMinor
}

data class CashSummary(
    val withdrawnMinor: Long,
    val allocatedMinor: Long,
    val spentMinor: Long,
    /** Cash still in hand = withdrawn − spent. May be negative if cash spends exceed tracked withdrawals. */
    val remainingMinor: Long,
    /** Cash not earmarked and not yet used by over-budget category spends (never negative). */
    val unallocatedMinor: Long,
    val perCategory: Map<Long, CategoryCash>,
)

/**
 * Derived, never stored: every figure is recomputed from confirmed rows, so deleting or editing a
 * record can never leave stale "remaining cash" behind, and an ATM withdrawal is never counted as
 * spending (only the later CASH_SPEND records are) — so nothing is counted twice.
 */
object CashLedger {
    fun summarize(
        withdrawalAmounts: List<Long>,
        allocations: List<AllocationRow>,
        cashSpends: List<CashSpendRow>,
    ): CashSummary {
        val withdrawn = withdrawalAmounts.sum()
        val allocByCat = allocations.groupBy { it.categoryId }.mapValues { (_, v) -> v.sumOf { it.amountMinor } }
        val spentByCat = cashSpends.groupBy { it.categoryId }.mapValues { (_, v) -> v.sumOf { it.amountMinor } }
        val cats = (allocByCat.keys + spentByCat.keys)
        val per = cats.associateWith { CategoryCash(it, allocByCat[it] ?: 0L, spentByCat[it] ?: 0L) }
        val allocated = allocByCat.values.sum()
        val spent = spentByCat.values.sum()
        val overflow = per.values.sumOf { maxOf(0L, it.spentMinor - it.allocatedMinor) }
        return CashSummary(
            withdrawnMinor = withdrawn,
            allocatedMinor = allocated,
            spentMinor = spent,
            remainingMinor = withdrawn - spent,
            unallocatedMinor = maxOf(0L, withdrawn - allocated - overflow),
            perCategory = per,
        )
    }
}

// ───────────────────────── Monthly reports ─────────────────────────

enum class ExpenseKind { ONLINE, CASH }

/** A confirmed expense (online payment or cash spend). ATM withdrawals are NOT expenses. */
data class ExpenseRow(val amountMinor: Long, val categoryId: Long, val kind: ExpenseKind, val dateMillis: Long)
data class WithdrawalRow(val amountMinor: Long, val dateMillis: Long)

data class CategoryTotal(val categoryId: Long, val totalMinor: Long, val count: Int)
data class DayTotal(val day: LocalDate, val totalMinor: Long)

data class MonthReport(
    val month: YearMonth,
    val totalExpensesMinor: Long,
    val onlineMinor: Long,
    val cashSpentMinor: Long,
    val atmWithdrawnMinor: Long,
    val atmCount: Int,
    val onlineCount: Int,
    val cashSpendCount: Int,
    val categories: List<CategoryTotal>,
    val daily: List<DayTotal>,
)

object ReportEngine {
    fun monthOf(millis: Long, zone: ZoneId): YearMonth = YearMonth.from(Instant.ofEpochMilli(millis).atZone(zone))

    fun monthReport(
        month: YearMonth,
        expenses: List<ExpenseRow>,
        withdrawals: List<WithdrawalRow>,
        zone: ZoneId = ZoneId.systemDefault(),
    ): MonthReport {
        val inMonth = expenses.filter { monthOf(it.dateMillis, zone) == month }
        val wInMonth = withdrawals.filter { monthOf(it.dateMillis, zone) == month }

        val byCat = inMonth.groupBy { it.categoryId }
            .map { (id, rows) -> CategoryTotal(id, rows.sumOf { it.amountMinor }, rows.size) }
            .sortedByDescending { it.totalMinor }

        val byDay = inMonth.groupBy { Instant.ofEpochMilli(it.dateMillis).atZone(zone).toLocalDate() }
            .mapValues { (_, rows) -> rows.sumOf { it.amountMinor } }
        val daily = (1..month.lengthOfMonth()).map { d ->
            val date = month.atDay(d)
            DayTotal(date, byDay[date] ?: 0L)
        }

        val online = inMonth.filter { it.kind == ExpenseKind.ONLINE }
        val cash = inMonth.filter { it.kind == ExpenseKind.CASH }
        return MonthReport(
            month = month,
            totalExpensesMinor = inMonth.sumOf { it.amountMinor },
            onlineMinor = online.sumOf { it.amountMinor },
            cashSpentMinor = cash.sumOf { it.amountMinor },
            atmWithdrawnMinor = wInMonth.sumOf { it.amountMinor },
            atmCount = wInMonth.size,
            onlineCount = online.size,
            cashSpendCount = cash.size,
            categories = byCat,
            daily = daily,
        )
    }
}
