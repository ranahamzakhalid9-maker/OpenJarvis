package com.homeverse.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.*
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(state: UiState, vm: MainViewModel, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var isAtm by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf<Long?>(null) }
    var desc by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var method by remember { mutableStateOf("Cash") }
    var dateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDate by remember { mutableStateOf(false) }
    var showNewCat by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val allocText = remember { mutableStateMapOf<Long, String>() }
    var unallocText by remember { mutableStateOf("") }

    val amount = Money.parseMinor(amountText) ?: 0L
    val cashLeft = cat?.let { state.cash.perCategory[it] }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = onDone) { Icon(Icons.Filled.ArrowBack, "Back") }
            Text(if (isAtm) "Add ATM withdrawal" else "Add expense", style = MaterialTheme.typography.titleLarge)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!isAtm, { isAtm = false }, { Text("Expense") })
            FilterChip(isAtm, { isAtm = true }, { Text("ATM withdrawal") })
        }
        OutlinedTextField(amountText, { amountText = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Amount (PKR)") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        OutlinedButton(onClick = { showDate = true }) { Text("Date: ${fmtDate(dateMillis)}") }

        if (!isAtm) {
            Text("Category", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
            CategoryChips(state.categories, cat, { cat = it }, { showNewCat = true })
            Text("Payment method", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
            MethodChips(method) { method = it }
            if (method == "Cash" && cashLeft != null && cashLeft.allocatedMinor > 0)
                Text("Cash earmarked for this category: ${Money.format(cashLeft.leftMinor)} left. This spend will be deducted from it.", color = HV.Cyan)
            else if (method == "Cash") Text("Recorded as cash spend and deducted from your cash in hand.", color = HV.Muted)
            OutlinedTextField(desc, { desc = it }, Modifier.fillMaxWidth(), label = { Text("Description") }, singleLine = true)
        } else {
            Text("Earmark the cash for categories (it is not an expense until you spend it):", color = HV.Muted)
            AllocationEditor(state.categories, amount, allocText, unallocText, { unallocText = it; error = null }, { showNewCat = true })
        }
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Notes") })
        error?.let { Text(it, color = HV.Red) }

        Button(modifier = Modifier.fillMaxWidth().height(52.dp), enabled = amount > 0 && (isAtm || cat != null), onClick = {
            scope.launch {
                if (isAtm) {
                    error = vm.repo.addManualWithdrawal(amount, dateMillis, allocationMap(allocText), Money.parseMinor(unallocText) ?: 0L, note)
                } else {
                    vm.repo.addManualExpense(amount, cat!!, dateMillis, desc, method, note)
                }
                if (error == null) onDone()
            }
        }) { Text("Save", fontWeight = FontWeight.Bold) }
        Spacer(Modifier.height(80.dp))
    }

    if (showDate) {
        val zone = ZoneId.systemDefault()
        val ps = rememberDatePickerState(initialSelectedDateMillis = Instant.ofEpochMilli(dateMillis).atZone(zone).toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
        DatePickerDialog(onDismissRequest = { showDate = false }, confirmButton = {
            TextButton(onClick = {
                ps.selectedDateMillis?.let { picked ->
                    val d: LocalDate = Instant.ofEpochMilli(picked).atZone(ZoneOffset.UTC).toLocalDate()
                    val t = if (d == LocalDate.now()) LocalTime.now() else LocalTime.NOON
                    dateMillis = d.atTime(t).atZone(zone).toInstant().toEpochMilli()
                }
                showDate = false
            }) { Text("OK") }
        }) { DatePicker(ps) }
    }
    if (showNewCat) CategoryEditorDialog(null, { n, i, c -> vm.repo.saveCategory(0, n, i, c) }, { showNewCat = false })
}
