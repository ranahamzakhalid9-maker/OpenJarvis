package com.homeverse.ai.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.homeverse.ai.HomeverseApp
import com.homeverse.ai.data.*
import com.homeverse.core.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId

enum class HistoryKind(val label: String) { ONLINE("Online"), CASH("Cash spend"), ATM("ATM withdrawal") }

data class HistoryItem(
    val key: String,
    val kind: HistoryKind,
    val amountMinor: Long,
    val categoryId: Long?,
    val title: String,
    val subtitle: String,
    val date: Long,
    val tx: TransactionEntity? = null,
    val withdrawal: CashWithdrawalEntity? = null,
    val allocationText: String = "",
)

data class UiState(
    val month: YearMonth = YearMonth.now(),
    val categories: List<CategoryEntity> = emptyList(),
    val report: MonthReport = ReportEngine.monthReport(YearMonth.now(), emptyList(), emptyList()),
    val cash: CashSummary = CashLedger.summarize(emptyList(), emptyList(), emptyList()),
    val history: List<HistoryItem> = emptyList(),   // all months, newest first
    val pending: List<PendingItem> = emptyList(),
    val loaded: Boolean = false,
) {
    val byId: Map<Long, CategoryEntity> get() = categories.associateBy { it.id }
    val monthHistory: List<HistoryItem>
        get() = history.filter { ReportEngine.monthOf(it.date, ZoneId.systemDefault()) == month }
}

private data class Raw(
    val cats: List<CategoryEntity>, val tx: List<TransactionEntity>, val wd: List<CashWithdrawalEntity>,
    val al: List<CashAllocationEntity>, val pending: List<PendingItem>,
)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val hv = app as HomeverseApp
    val repo = hv.repo
    val prefs = hv.prefs
    val processor = hv.processor

    private val _month = MutableStateFlow(YearMonth.now())

    private val raw = combine(repo.categories, repo.confirmedTx, repo.confirmedWithdrawals, repo.allocations, repo.pending) { c, t, w, a, p ->
        Raw(c, t, w, a, p)
    }

    val state: StateFlow<UiState> = combine(raw, _month) { r, month ->
        val zone = ZoneId.systemDefault()
        val catName = r.cats.associate { it.id to it.name }
        val expenses = r.tx.filter { it.categoryId != null }.map {
            ExpenseRow(it.amountMinor, it.categoryId!!, if (it.type == TxType.CASH_SPEND) ExpenseKind.CASH else ExpenseKind.ONLINE, it.date)
        }
        val report = ReportEngine.monthReport(month, expenses, r.wd.map { WithdrawalRow(it.amountMinor, it.date) }, zone)
        val cash = CashLedger.summarize(
            r.wd.map { it.amountMinor },
            r.al.map { AllocationRow(it.categoryId, it.amountMinor) },
            r.tx.filter { it.type == TxType.CASH_SPEND && it.categoryId != null }.map { CashSpendRow(it.categoryId!!, it.amountMinor) },
        )
        val allocByW = r.al.groupBy { it.withdrawalId }
        val history = (r.tx.map {
            HistoryItem("t${it.id}", if (it.type == TxType.CASH_SPEND) HistoryKind.CASH else HistoryKind.ONLINE, it.amountMinor, it.categoryId,
                it.description.ifBlank { it.merchant ?: "Expense" },
                listOfNotNull(it.categoryId?.let(catName::get), it.paymentMethod, it.sourceApp.takeIf { s -> s != "Manual" }).joinToString(" · "),
                it.date, tx = it)
        } + r.wd.map { w ->
            val parts = allocByW[w.id].orEmpty().joinToString(", ") { "${catName[it.categoryId] ?: "?"} ${Money.formatPlain(it.amountMinor)}" }
            HistoryItem("w${w.id}", HistoryKind.ATM, w.amountMinor, null, "Cash withdrawal", "${w.source}${if (parts.isNotEmpty()) " · $parts" else ""}", w.date, withdrawal = w, allocationText = parts)
        }).sortedByDescending { it.date }
        UiState(month, r.cats, report, cash, history, r.pending, loaded = true)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    fun shiftMonth(delta: Long) { _month.value = _month.value.plusMonths(delta) }
    fun setMonth(m: YearMonth) { _month.value = m }

    fun launch(block: suspend () -> Unit) { viewModelScope.launch { block() } }
}
