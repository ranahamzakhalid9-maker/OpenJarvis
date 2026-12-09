package com.homeverse.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeverse.ai.data.TransactionEntity
import com.homeverse.ai.ui.*
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money

val PAYMENT_METHODS = listOf("Cash", "Debit card", "Easypaisa", "JazzCash", "Bank transfer", "Other")

@Composable
fun TransactionsScreen(state: UiState, vm: MainViewModel, onShift: (Long) -> Unit) {
    var kind by remember { mutableStateOf<HistoryKind?>(null) }
    var catId by remember { mutableStateOf<Long?>(null) }
    var allMonths by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var openItem by remember { mutableStateOf<HistoryItem?>(null) }

    val base = if (allMonths) state.history else state.monthHistory
    val shown = base.filter { (kind == null || it.kind == kind) && (catId == null || it.categoryId == catId) &&
        (query.isBlank() || (it.title + " " + it.subtitle).contains(query, ignoreCase = true)) }

    Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp)) {
        Text("Transactions", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 12.dp))
        if (!allMonths) MonthSwitcher(state.month, onShift)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search") })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            item { FilterChip(allMonths, { allMonths = !allMonths }, { Text("All months") }) }
            item { FilterChip(kind == null, { kind = null }, { Text("All types") }) }
            items(HistoryKind.values().toList()) { k -> FilterChip(kind == k, { kind = if (kind == k) null else k }, { Text(k.label) }) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
            items(state.categories) { c -> FilterChip(catId == c.id, { catId = if (catId == c.id) null else c.id }, { Text(c.name) }) }
        }
        Text("${shown.size} records · expenses ${Money.format(shown.filter { it.kind != HistoryKind.ATM }.sumOf { it.amountMinor })}", color = HV.Muted)
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            if (shown.isEmpty()) item { Text("No transactions match.", color = HV.Muted, modifier = Modifier.padding(top = 24.dp)) }
            items(shown, key = { it.key }) { row -> HistoryRow(row, state) { openItem = row } }
        }
    }

    openItem?.let { item ->
        if (item.tx != null) TransactionEditDialog(item.tx, state, vm) { openItem = null }
        else if (item.withdrawal != null) WithdrawalDialog(item, vm) { openItem = null }
    }
}

@Composable
private fun TransactionEditDialog(tx: TransactionEntity, state: UiState, vm: MainViewModel, onDismiss: () -> Unit) {
    var amount by remember { mutableStateOf(Money.toInputText(tx.amountMinor)) }
    var desc by remember { mutableStateOf(tx.description) }
    var note by remember { mutableStateOf(tx.note) }
    var cat by remember { mutableStateOf(tx.categoryId) }
    var method by remember { mutableStateOf(tx.paymentMethod) }
    var confirmDelete by remember { mutableStateOf(false) }
    var newCat by remember { mutableStateOf(false) }
    val minor = Money.parseMinor(amount) ?: 0L
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = HV.NavyLight,
        title = { Text("Edit transaction") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${fmtDateShort(tx.date)} · ${tx.sourceApp}${tx.reference?.let { " · Ref $it" } ?: ""}", color = HV.Muted)
                OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), label = { Text("Amount") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("Description") }, singleLine = true)
                CategoryChips(state.categories, cat, { cat = it }, { newCat = true })
                MethodChips(method) { method = it }
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Note") })
                TextButton(onClick = { confirmDelete = true }) { Text("Delete transaction", color = HV.Red) }
            }
        },
        confirmButton = {
            TextButton(enabled = minor > 0 && cat != null, onClick = {
                vm.launch { vm.repo.updateTransaction(tx.copy(amountMinor = minor, description = desc.trim(), note = note.trim(), categoryId = cat, paymentMethod = method)) }
                onDismiss()
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
    if (newCat) CategoryEditorDialog(null, { n, i, c -> vm.repo.saveCategory(0, n, i, c) }, { newCat = false })
    if (confirmDelete) ConfirmDeleteDialog("Delete this transaction?", "${Money.format(tx.amountMinor)} will be permanently removed from your records and totals.",
        { vm.launch { vm.repo.deleteTransaction(tx.id) }; onDismiss() }, { confirmDelete = false })
}

@Composable
private fun WithdrawalDialog(item: HistoryItem, vm: MainViewModel, onDismiss: () -> Unit) {
    val w = item.withdrawal!!
    var confirmDelete by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = HV.NavyLight,
        title = { Text("Cash withdrawal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(Money.format(w.amountMinor), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("${fmtDate(w.date)} · ${w.source}", color = HV.Muted)
                w.reference?.let { Text("Reference $it", color = HV.Muted) }
                Text(if (item.allocationText.isBlank()) "Nothing earmarked — all unallocated." else "Earmarked: ${item.allocationText}")
                if (w.note.isNotBlank()) Text("Note: ${w.note}")
                Text("Not counted as an expense. Cash you spend from it is recorded separately.", color = HV.Muted)
                TextButton(onClick = { confirmDelete = true }) { Text("Delete withdrawal", color = HV.Red) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
    if (confirmDelete) ConfirmDeleteDialog("Delete this withdrawal?", "Its category earmarks will be removed too. Cash spends already recorded stay.",
        { vm.launch { vm.repo.deleteWithdrawal(w.id) }; onDismiss() }, { confirmDelete = false })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MethodChips(selected: String, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PAYMENT_METHODS.forEach { m -> FilterChip(selected.equals(m, true), { onSelect(m) }, { Text(m) }) }
    }
}
