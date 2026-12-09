package com.homeverse.ai.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.homeverse.ai.data.CategoryEntity
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.AllocationValidator
import com.homeverse.core.Money

/** Parsed allocation state shared by the confirm popup and manual ATM entry. */
fun allocationMap(texts: Map<Long, String>): Map<Long, Long> =
    texts.mapNotNull { (k, v) -> Money.parseMinor(v)?.takeIf { it > 0 }?.let { k to it } }.toMap()

/** One amount field per category + an explicit "Unallocated" line. The pieces must add up to [totalMinor]. */
@Composable
fun AllocationEditor(
    categories: List<CategoryEntity>,
    totalMinor: Long,
    allocText: SnapshotStateMap<Long, String>,
    unallocText: String,
    onUnallocChange: (String) -> Unit,
    onNewCategory: () -> Unit,
) {
    val unalloc = Money.parseMinor(unallocText) ?: 0L
    val check = AllocationValidator.check(totalMinor, allocationMap(allocText), unalloc)
    GlassCard(Modifier.fillMaxWidth()) {
        categories.forEach { c ->
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(c.iconKey, c.colorHex, 34)
                Spacer(Modifier.width(10.dp))
                Text(c.name, Modifier.weight(1f))
                OutlinedTextField(allocText[c.id] ?: "", { allocText[c.id] = it }, Modifier.width(130.dp), singleLine = true,
                    placeholder = { Text("0") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Unallocated (keep as cash)", Modifier.weight(1f), color = HV.Cyan)
            OutlinedTextField(unallocText, onUnallocChange, Modifier.width(130.dp), singleLine = true,
                placeholder = { Text("0") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        TextButton(onClick = onNewCategory) { Text("+ New category") }
    }
    Text(
        "Allocated ${Money.format(check.allocatedMinor + check.unallocatedMinor)} of ${Money.format(totalMinor)}" +
            if (check.ok) "  ✓ ready" else "  — ${check.error}",
        color = if (check.ok) HV.Green else HV.Amber, fontWeight = FontWeight.SemiBold,
    )
    if (check.remainingMinor > 0) {
        TextButton(onClick = { onUnallocChange(Money.toInputText(unalloc + check.remainingMinor)) }) {
            Text("Put the remaining ${Money.format(check.remainingMinor)} in Unallocated")
        }
    }
}
