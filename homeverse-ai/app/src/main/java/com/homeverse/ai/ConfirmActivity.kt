package com.homeverse.ai

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.lifecycleScope
import com.homeverse.ai.data.CategoryEntity
import com.homeverse.ai.data.PendingItem
import com.homeverse.ai.notif.NotificationHelper
import com.homeverse.ai.ui.components.*
import com.homeverse.ai.ui.fmtDate
import com.homeverse.ai.ui.theme.HV
import com.homeverse.ai.ui.theme.HomeverseTheme
import com.homeverse.core.AllocationValidator
import com.homeverse.core.Money
import com.homeverse.core.TxKind
import kotlinx.coroutines.launch

/**
 * The confirmation popup. Opened from the heads-up / full-screen notification, it works through every
 * detection still waiting (oldest first, or the one tapped). Nothing is saved as an expense until the
 * user confirms here; closing the screen leaves it pending.
 */
class ConfirmActivity : ComponentActivity() {
    private var requestedId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedId = intent.getStringExtra(NotificationHelper.EXTRA_ID)
        val app = application as HomeverseApp
        setContent {
            HomeverseTheme {
                val pending by app.repo.pending.collectAsState(initial = null)
                val categories by app.repo.categories.collectAsState(initial = emptyList())
                val list = pending
                HvBackground {
                    if (list == null) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    } else {
                        val current = list.firstOrNull { it.id == requestedId } ?: list.firstOrNull()
                        if (current == null) {
                            LaunchedEffect(Unit) { finish() }
                        } else {
                            key(current.id) {
                                PendingEditor(current, list.size - 1, categories, app, onClose = { finish() })
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedId = intent.getStringExtra(NotificationHelper.EXTRA_ID)
    }
}

@Composable
private fun PendingEditor(item: PendingItem, others: Int, categories: List<CategoryEntity>, app: HomeverseApp, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    val atm = item.kind == TxKind.ATM_WITHDRAWAL

    var amountText by remember { mutableStateOf(Money.toInputText(item.amountMinor)) }
    var merchant by remember { mutableStateOf(item.merchant ?: "") }
    var description by remember { mutableStateOf(item.merchant ?: "") }
    var note by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Long?>(null) }
    val allocText: SnapshotStateMap<Long, String> = remember { mutableStateMapOf() }
    var unallocText by remember { mutableStateOf("") }
    var showNewCategory by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(item.id) { app.repo.suggestedCategory(item.merchant)?.let { selected = it } }

    val amount = Money.parseMinor(amountText) ?: 0L
    val allocMap = allocationMap(allocText)
    val unalloc = Money.parseMinor(unallocText) ?: 0L
    val check = AllocationValidator.check(amount, allocMap, unalloc)
    val canConfirm = if (atm) check.ok else (amount > 0 && selected != null)

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("HOMEVERSE AI", color = HV.Cyan, style = MaterialTheme.typography.labelMedium)
        Text(if (atm) "ATM CASH WITHDRAWAL DETECTED" else "ONLINE PAYMENT DETECTED", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (others > 0) Text("$others more detection${if (others > 1) "s" else ""} waiting after this one", color = HV.Amber)

        GlassCard(Modifier.fillMaxWidth()) {
            OutlinedTextField(amountText, { amountText = it; error = null }, Modifier.fillMaxWidth(), label = { Text("Amount (PKR) — edit if wrong") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Spacer(Modifier.height(10.dp))
            Text("Source: ${item.source}${if (atm) " / ATM" else ""}")
            Text("Date: ${fmtDate(item.date)}", color = HV.Muted)
            item.reference?.let { Text("Reference: $it", color = HV.Muted) }
            if (!atm) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(merchant, { merchant = it }, Modifier.fillMaxWidth(), label = { Text("Merchant") }, singleLine = true)
            }
        }

        Text(if (atm) "What did you withdraw this money for?" else "What did you spend this money on?", style = MaterialTheme.typography.titleLarge)

        if (!atm) {
            CategoryChips(categories, selected, { selected = it }, { showNewCategory = true })
            OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("Description") }, singleLine = true)
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Note (optional)") })
        } else {
            Text("Cash in hand is not an expense yet. Earmark it for categories; spending is recorded later and deducted from these.", color = HV.Muted, style = MaterialTheme.typography.bodyMedium)
            AllocationEditor(categories, amount, allocText, unallocText, { unallocText = it; error = null }, { showNewCategory = true })
        }

        error?.let { Text(it, color = HV.Red) }

        Button(
            onClick = {
                scope.launch {
                    if (atm) {
                        error = app.repo.confirmWithdrawal(item.id, amount, allocMap, unalloc, note)
                    } else {
                        app.repo.confirmOnline(item.id, amount, selected!!, merchant, description, note)
                    }
                    if (error == null) NotificationHelper.cancel(app, item.id)
                }
            },
            enabled = canConfirm, modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(if (atm) "Confirm allocation" else "Confirm expense", fontWeight = FontWeight.Bold) }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onClose) { Text("Decide later") }
            TextButton(onClick = { scope.launch { app.repo.dismiss(item); NotificationHelper.cancel(app, item.id) } }) {
                Text("Not an expense — ignore", color = HV.Red)
            }
        }
    }

    if (showNewCategory) CategoryEditorDialog(null, { n, i, c -> app.repo.saveCategory(0, n, i, c) }, { showNewCategory = false })
}
