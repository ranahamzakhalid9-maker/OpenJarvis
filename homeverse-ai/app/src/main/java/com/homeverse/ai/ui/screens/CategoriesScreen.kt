package com.homeverse.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeverse.ai.data.CategoryEntity
import com.homeverse.ai.ui.*
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money

@Composable
fun CategoriesScreen(state: UiState, vm: MainViewModel, onShift: (Long) -> Unit, onOpen: (Long) -> Unit) {
    var showNew by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Categories", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { showNew = true }) { Icon(Icons.Filled.Add, null); Spacer(Modifier.width(6.dp)); Text("Add Category") }
            }
            MonthSwitcher(state.month, onShift)
        }
        items(state.categories, key = { it.id }) { c ->
            val total = state.report.categories.firstOrNull { it.categoryId == c.id }
            GlassCard(Modifier.fillMaxWidth(), onClick = { onOpen(c.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryBadge(c.iconKey, c.colorHex, 46)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                        Text("${total?.count ?: 0} transaction${if ((total?.count ?: 0) == 1) "" else "s"}", color = HV.Muted)
                    }
                    Text(Money.format(total?.totalMinor ?: 0L), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (showNew) CategoryEditorDialog(null, { n, i, c -> vm.repo.saveCategory(0, n, i, c) }, { showNew = false })
}

@Composable
fun CategoryDetailScreen(categoryId: Long, state: UiState, vm: MainViewModel, onShift: (Long) -> Unit, onBack: () -> Unit) {
    val c = state.byId[categoryId]
    if (c == null) { LaunchedEffect(Unit) { onBack() }; return }
    var edit by remember { mutableStateOf(false) }
    var del by remember { mutableStateOf(false) }
    val total = state.report.categories.firstOrNull { it.categoryId == c.id }
    val catItems = state.monthHistory.filter { it.categoryId == c.id }
    val cashCat = state.cash.perCategory[c.id]

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
                CategoryBadge(c.iconKey, c.colorHex, 40)
                Spacer(Modifier.width(10.dp))
                Text(c.name.uppercase(), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = { edit = true }) { Text("Edit") }
                if (!c.isDefault) TextButton(onClick = { del = true }) { Text("Delete", color = HV.Red) }
            }
            MonthSwitcher(state.month, onShift)
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("SPENT THIS MONTH", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Text(Money.format(total?.totalMinor ?: 0L), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("${total?.count ?: 0} transactions", color = HV.Muted)
                if (cashCat != null && cashCat.allocatedMinor > 0) {
                    Spacer(Modifier.height(8.dp))
                    Text("Cash earmarked ${Money.format(cashCat.allocatedMinor)} · cash spent ${Money.format(cashCat.spentMinor)} · left ${Money.format(cashCat.leftMinor)}",
                        color = if (cashCat.leftMinor < 0) HV.Amber else HV.Cyan)
                }
            }
        }
        item { SectionTitle("Transactions") }
        if (catItems.isEmpty()) item { Text("No transactions in this category for this month.", color = HV.Muted) }
        items(catItems, key = { it.key }) { HistoryRow(it, state) {} }
    }

    if (edit) CategoryEditorDialog(c, { n, i, col -> vm.repo.saveCategory(c.id, n, i, col) }, { edit = false })
    if (del) DeleteCategoryDialog(c, state, vm, onBack) { del = false }
}

@Composable
private fun DeleteCategoryDialog(c: CategoryEntity, state: UiState, vm: MainViewModel, onDeleted: () -> Unit, onDismiss: () -> Unit) {
    var usage by remember { mutableStateOf<Int?>(null) }
    var moveTo by remember { mutableStateOf<Long?>(null) }
    val others = state.categories.filter { it.id != c.id }
    LaunchedEffect(c.id) { usage = vm.repo.usageCount(c.id); moveTo = others.firstOrNull { it.isDefault }?.id ?: others.firstOrNull()?.id }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = HV.NavyLight,
        title = { Text("Delete \"${c.name}\"?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val u = usage
                if (u == null) CircularProgressIndicator()
                else if (u == 0) Text("No records use this category.")
                else {
                    Text("$u record${if (u > 1) "s" else ""} use this category. They will be moved — nothing is lost. Move them to:")
                    CategoryChips(others, moveTo, { moveTo = it }, null)
                }
            }
        },
        confirmButton = {
            TextButton(enabled = usage != null && moveTo != null, onClick = { vm.launch { vm.repo.deleteCategory(c.id, moveTo!!) }; onDismiss(); onDeleted() }) {
                Text("Delete", color = HV.Red, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
