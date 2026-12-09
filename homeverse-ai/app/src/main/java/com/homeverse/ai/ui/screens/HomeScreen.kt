package com.homeverse.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.HistoryKind
import com.homeverse.ai.ui.UiState
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.fmtMonth
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money

@Composable
fun HomeScreen(
    state: UiState, detectionOn: Boolean, onShift: (Long) -> Unit, onSettings: () -> Unit,
    onPending: () -> Unit, onCategory: (Long) -> Unit, onSeeAll: () -> Unit,
) {
    val r = state.report
    val cash = state.cash
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("HOMEVERSE AI", color = HV.Cyan, style = MaterialTheme.typography.labelMedium)
                    Text("Household expenses", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onSettings) { Icon(Icons.Filled.Settings, "Settings") }
            }
            MonthSwitcher(state.month, onShift)
        }
        if (!detectionOn) item {
            GlassCard(Modifier.fillMaxWidth(), onClick = onSettings) {
                Text("Automatic detection is OFF", color = HV.Amber, fontWeight = FontWeight.Bold)
                Text("Tap to enable notification access and choose your payment apps.", color = HV.Muted)
            }
        }
        if (state.pending.isNotEmpty()) item {
            GlassCard(Modifier.fillMaxWidth(), onClick = onPending) {
                Text("${state.pending.size} detected transaction${if (state.pending.size > 1) "s" else ""} waiting for confirmation", color = HV.Cyan, fontWeight = FontWeight.Bold)
                Text("Tap to confirm — nothing is counted until you do.", color = HV.Muted)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("TOTAL EXPENSES · ${fmtMonth(state.month).uppercase()}", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Text(Money.format(r.totalExpensesMinor), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("${r.onlineCount + r.cashSpendCount} confirmed expenses", color = HV.Muted)
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile("ATM withdrawals", Money.format(r.atmWithdrawnMinor), Modifier.weight(1f), HV.Cyan, "${r.atmCount} this month")
                StatTile("Online payments", Money.format(r.onlineMinor), Modifier.weight(1f), HV.Blue, "${r.onlineCount} this month")
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("CASH IN HAND", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Text(Money.format(cash.remainingMinor), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = if (cash.remainingMinor < 0) HV.Red else HV.Green)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("Withdrawn", color = HV.Muted); Text(Money.format(cash.withdrawnMinor), fontWeight = FontWeight.SemiBold) }
                    Column { Text("Cash spent", color = HV.Muted); Text(Money.format(cash.spentMinor), fontWeight = FontWeight.SemiBold) }
                    Column { Text("Unallocated", color = HV.Muted); Text(Money.format(cash.unallocatedMinor), fontWeight = FontWeight.SemiBold) }
                }
                Text("All-time. ATM withdrawals are not expenses; only the cash you spend later is.", color = HV.Muted, style = MaterialTheme.typography.bodyMedium)
            }
        }
        item { SectionTitle("Category spending") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                if (r.categories.isEmpty()) {
                    Text("No confirmed expenses this month yet.", color = HV.Muted)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DonutChart(r.categories.map { Slice(it.totalMinor, Color(state.byId[it.categoryId]?.colorHex ?: 0xFF8A94B8)) }, diameter = 130.dp, thickness = 20.dp)
                        Spacer(Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            r.categories.take(5).forEach { ct ->
                                val c = state.byId[ct.categoryId]
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Box(Modifier.size(10.dp).background(Color(c?.colorHex ?: 0xFF8A94B8), androidx.compose.foundation.shape.CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                    Text(c?.name ?: "?", Modifier.weight(1f), maxLines = 1)
                                    Text(Money.formatPlain(ct.totalMinor), color = HV.Muted)
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Recent transactions", Modifier.weight(1f))
                TextButton(onClick = onSeeAll) { Text("See all") }
            }
        }
        val recent = state.history.take(6)
        if (recent.isEmpty()) item { Text("Nothing yet. Enable detection in Settings, or tap + to add an expense.", color = HV.Muted) }
        items(recent, key = { it.key }) { HistoryRow(it, state) { it.categoryId?.let(onCategory) } }
    }
}
