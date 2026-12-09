package com.homeverse.ai.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeverse.ai.ui.HistoryItem
import com.homeverse.ai.ui.HistoryKind
import com.homeverse.ai.ui.UiState
import com.homeverse.ai.ui.components.CategoryBadge
import com.homeverse.ai.ui.fmtDateShort
import com.homeverse.ai.ui.fmtMonth
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.Money
import java.time.YearMonth

@Composable
fun MonthSwitcher(month: YearMonth, onShift: (Long) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        IconButton(onClick = { onShift(-1) }) { Icon(Icons.Filled.ChevronLeft, "Previous month") }
        Text(fmtMonth(month).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        IconButton(onClick = { onShift(1) }, enabled = month < YearMonth.now()) { Icon(Icons.Filled.ChevronRight, "Next month") }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, accent: Color = HV.Text, sub: String? = null) {
    com.homeverse.ai.ui.components.GlassCard(modifier) {
        Text(label.uppercase(), color = HV.Muted, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Text(value, color = accent, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        sub?.let { Text(it, color = HV.Muted, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun HistoryRow(item: HistoryItem, state: UiState, onClick: () -> Unit) {
    val cat = item.categoryId?.let { state.byId[it] }
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        if (cat != null) CategoryBadge(cat.iconKey, cat.colorHex) else CategoryBadge("savings", 0xFF00D1FF)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(item.title, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text(listOf(fmtDateShort(item.date), item.subtitle).filter { it.isNotBlank() }.joinToString(" · "), color = HV.Muted,
                style = MaterialTheme.typography.bodyMedium, maxLines = 2)
        }
        Text(
            (if (item.kind == HistoryKind.ATM) "+" else "−") + Money.format(item.amountMinor),
            color = if (item.kind == HistoryKind.ATM) HV.Cyan else HV.Text, fontWeight = FontWeight.Bold,
        )
    }
}
