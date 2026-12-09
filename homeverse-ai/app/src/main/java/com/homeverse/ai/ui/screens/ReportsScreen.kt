package com.homeverse.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.UiState
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.fmtMonth
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money

@Composable
fun ReportsScreen(state: UiState, onShift: (Long) -> Unit, onCategory: (Long) -> Unit) {
    val r = state.report
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("Monthly report", style = MaterialTheme.typography.titleLarge)
            MonthSwitcher(state.month, onShift)
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text(fmtMonth(state.month).uppercase(), color = HV.Cyan, style = MaterialTheme.typography.labelMedium)
                Text("Total Expenses: ${Money.format(r.totalExpensesMinor)}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column { Text("Online payments", color = HV.Muted); Text(Money.format(r.onlineMinor), fontWeight = FontWeight.SemiBold) }
                    Column { Text("Cash spent", color = HV.Muted); Text(Money.format(r.cashSpentMinor), fontWeight = FontWeight.SemiBold) }
                }
                Spacer(Modifier.height(6.dp))
                Text("ATM withdrawals: ${Money.format(r.atmWithdrawnMinor)} (${r.atmCount}) — cash in hand, not counted as expense", color = HV.Muted)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("CATEGORY BREAKDOWN", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    DonutChart(r.categories.map { Slice(it.totalMinor, Color(state.byId[it.categoryId]?.colorHex ?: 0xFF8A94B8)) })
                    if (r.categories.isEmpty()) Text("No data", color = HV.Muted)
                }
                Spacer(Modifier.height(12.dp))
                r.categories.forEach { ct ->
                    val c = state.byId[ct.categoryId]
                    val pct = if (r.totalExpensesMinor > 0) ct.totalMinor * 100.0 / r.totalExpensesMinor else 0.0
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).background(Color(c?.colorHex ?: 0xFF8A94B8), CircleShape))
                        Spacer(Modifier.width(10.dp))
                        TextButton(onClick = { onCategory(ct.categoryId) }, contentPadding = PaddingValues(0.dp), modifier = Modifier.weight(1f)) {
                            Text("${c?.name ?: "?"}  (${ct.count})", Modifier.weight(1f), color = HV.Text)
                        }
                        Text("${"%.0f".format(pct)}%  ", color = HV.Muted)
                        Text(Money.format(ct.totalMinor), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("DAILY SPENDING", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(10.dp))
                BarChart(r.daily.map { it.totalMinor })
                val peak = r.daily.maxByOrNull { it.totalMinor }
                if (peak != null && peak.totalMinor > 0) Text("Highest day: ${peak.day.dayOfMonth} ${state.month.month.name.lowercase().replaceFirstChar { it.uppercase() }} · ${Money.format(peak.totalMinor)}", color = HV.Muted)
                Text("Days with spending: ${r.daily.count { it.totalMinor > 0 }} of ${r.daily.size}", color = HV.Muted)
            }
        }
    }
}
