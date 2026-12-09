package com.homeverse.ai.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.homeverse.ai.data.CustomRule
import com.homeverse.ai.data.Prefs
import com.homeverse.ai.notif.DetectionLog
import com.homeverse.ai.notif.Outcome
import com.homeverse.ai.ui.fmtDateShort
import com.homeverse.ai.ui.MainViewModel
import com.homeverse.ai.ui.components.GlassCard
import com.homeverse.ai.ui.components.SectionTitle
import com.homeverse.ai.ui.theme.HV
import com.homeverse.core.RawNotification
import com.homeverse.core.TxKind
import kotlinx.coroutines.launch

private data class InstalledApp(val pkg: String, val label: String)

private fun launchableApps(ctx: Context): List<InstalledApp> {
    val pm = ctx.packageManager
    val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(i, PackageManager.MATCH_ALL)
        .map { InstalledApp(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
        .filter { it.pkg != ctx.packageName }
        .distinctBy { it.pkg }.sortedBy { it.label.lowercase() }
}

private fun listenerEnabled(ctx: Context) = NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)

private class Sample(val name: String, val text: String, val title: String = "", val expect: String)

private val SAMPLES = listOf(
    Sample("ATM withdrawal", "Rs. 10,000 has been withdrawn from your account at ATM Gulberg Lahore. Ref No {REF}. Available balance Rs. 45,200.", "HBL Alert", "ATM prompt"),
    Sample("JazzCash payment", "You have paid Rs 2,500 to Daraz Online successful. TID {REF}. Balance Rs 1,200", "JazzCash", "Online prompt"),
    Sample("Easypaisa bill", "Rs 8,400 paid to K-Electric. Trx ID {REF}", "Easypaisa", "Online prompt"),
    Sample("Debit card POS", "Debit card purchase of PKR 3,400.50 at Imtiaz Super Market. Ref {REF}", "Card alert", "Online prompt"),
    Sample("OTP", "Your OTP for payment of Rs 2,500 is 482913. Do not share it with anyone.", "Bank", "Ignored"),
    Sample("Login alert", "New login to your account from a new device.", "Easypaisa", "Ignored"),
    Sample("Balance alert", "Your available balance is Rs. 45,200 as of today.", "Bank", "Ignored"),
    Sample("Failed payment", "Transaction failed. Payment of Rs 2,500 to Daraz was declined.", "JazzCash", "Ignored"),
    Sample("Money received", "You have received Rs 2,000 from Ahmed.", "Easypaisa", "Ignored"),
)

@Composable
fun SettingsScreen(vm: MainViewModel, onBack: () -> Unit, requestPostNotifications: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(listenerEnabled(ctx)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) enabled = listenerEnabled(ctx) }
        lifecycle.addObserver(o); onDispose { lifecycle.removeObserver(o) }
    }
    val paused by vm.prefs.paused.collectAsState()
    val monitored by vm.prefs.monitored.collectAsState()
    val rules by vm.prefs.customRules.collectAsState()
    val log by DetectionLog.entries.collectAsState()
    val learning by DetectionLog.learning.collectAsState()
    var explain by remember { mutableStateOf(false) }
    var showRule by remember { mutableStateOf(false) }
    var appQuery by remember { mutableStateOf("") }
    val apps = remember { launchableApps(ctx) }
    var lastRaw by remember { mutableStateOf<RawNotification?>(null) }
    var results by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    fun runSample(s: Sample, again: Boolean) {
        val raw = if (again && lastRaw != null) lastRaw!! else RawNotification(
            "simulator", "Simulator", s.title, s.text.replace("{REF}", (100000000..999999999).random().toString()), System.currentTimeMillis())
        lastRaw = raw
        scope.launch {
            val out = vm.processor.process(raw, simulated = true)
            results = results + (s.name to when (out) {
                is Outcome.Ignored -> "Ignored — ${out.reason}"
                is Outcome.Prompted -> "Detected → popup notification sent (${out.summary})"
                Outcome.Duplicate -> "Duplicate rejected (not asked twice)"
                Outcome.Paused -> "Detection is paused"
                Outcome.NotMonitored -> "App not monitored"
            })
        }
    }

    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 110.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back") }
                Text("Settings", style = MaterialTheme.typography.titleLarge)
            }
        }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("AUTOMATIC DETECTION", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                Text(if (enabled) "Notification access: ON" else "Notification access: OFF", color = if (enabled) HV.Green else HV.Amber, fontWeight = FontWeight.Bold)
                Text("HOMEVERSE AI only reads notifications from the apps you tick below, parses them on this phone, and never stores the message text. It never asks for passwords, PINs or OTPs.", color = HV.Muted)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { if (enabled) ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) else explain = true }) {
                        Text(if (enabled) "Revoke / manage access" else "Enable access")
                    }
                    OutlinedButton(onClick = requestPostNotifications) { Text("Allow popups") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pause detection", Modifier.weight(1f))
                    Switch(paused, { vm.prefs.setPaused(it) })
                }
            }
        }
        item { SectionTitle("Detection log — why was it (not) detected?") }
        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Text("Shows what the selected apps really sent and what HOMEVERSE AI did with it. Kept in memory only; cleared when the app closes.", color = HV.Muted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Learning mode: list the package name of every app that notifies (content not read)", Modifier.weight(1f))
                    Switch(learning, { DetectionLog.learning.value = it })
                }
                TextButton(onClick = { DetectionLog.clear() }) { Text("Clear log") }
                if (log.isEmpty()) Text("Nothing yet. Make a payment, then come back here.", color = HV.Amber)
            }
        }
        items(log.size) { i ->
            val e = log[i]
            GlassCard(Modifier.fillMaxWidth()) {
                Text("${e.label} · ${e.pkg} · ${fmtDateShort(e.time)}", color = HV.Muted, style = MaterialTheme.typography.bodyMedium)
                if (e.title.isNotBlank()) Text(e.title, fontWeight = FontWeight.SemiBold)
                if (e.text.isNotBlank()) Text(e.text)
                Text(e.result, color = if (e.result.startsWith("DETECTED")) HV.Green else HV.Amber, fontWeight = FontWeight.SemiBold)
            }
        }
        item { SectionTitle("Apps to monitor (${monitored.size} selected)") }
        item { OutlinedTextField(appQuery, { appQuery = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Search installed apps") }) }
        val known = Prefs.KNOWN_APPS.keys
        val list = apps.filter { appQuery.isBlank() || it.label.contains(appQuery, true) }
            .sortedWith(compareByDescending<InstalledApp> { it.pkg in monitored }.thenByDescending { it.pkg in known }.thenBy { it.label.lowercase() })
        if (appQuery.isBlank()) item {
            Text("Easypaisa, JazzCash and your SMS app appear here only if installed. Bank SMS alerts arrive through your messaging app, so tick it to read them.", color = HV.Muted)
        }
        items(list.take(80), key = { it.pkg }) { a ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(a.pkg in monitored, { on -> vm.prefs.setMonitored(if (on) monitored + a.pkg else monitored - a.pkg) })
                Column { Text(a.label); Text(a.pkg, color = HV.Muted, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        item { SectionTitle("Notification formats (custom rules)") }
        item {
            Text("Banks word alerts differently. Add a rule if yours is missed. OTP / login / failed / incoming-money messages are always ignored, even by custom rules.", color = HV.Muted)
            rules.forEachIndexed { idx, r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Text(r.name, fontWeight = FontWeight.SemiBold); Text("${r.kind} · ${r.triggerRegex}", color = HV.Muted) }
                    TextButton(onClick = { vm.prefs.setCustomRules(rules.filterIndexed { i, _ -> i != idx }) }) { Text("Remove", color = HV.Red) }
                }
            }
            TextButton(onClick = { showRule = true }) { Text("+ Add rule") }
        }
        item { SectionTitle("Simulator — test detection without a real bank") }
        item { Text("Each button feeds a sample notification through the real parser, database and popup. “Resend” checks duplicate protection.", color = HV.Muted) }
        items(SAMPLES, key = { it.name }) { s ->
            GlassCard(Modifier.fillMaxWidth()) {
                Text("${s.name}  →  expected: ${s.expect}", fontWeight = FontWeight.SemiBold)
                Text(s.text.replace("{REF}", "123456789"), color = HV.Muted, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { runSample(s, false) }) { Text("Run") }
                    TextButton(onClick = { runSample(s, true) }, enabled = lastRaw != null) { Text("Resend last") }
                }
                results[s.name]?.let { Text(it, color = if (it.startsWith("Detected")) HV.Green else HV.Amber) }
            }
        }
    }

    if (explain) AlertDialog(
        onDismissRequest = { explain = false }, containerColor = HV.NavyLight,
        title = { Text("Allow notification access?") },
        text = { Text("Android will open its Notification Access page. Turn on HOMEVERSE AI there so it can see payment alerts from the apps you chose. Only those apps are read, everything stays on this phone, and you can switch it off any time.") },
        confirmButton = { TextButton(onClick = { explain = false; ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = { explain = false }) { Text("Not now") } },
    )
    if (showRule) RuleDialog({ vm.prefs.setCustomRules(rules + it) }, { showRule = false })
}

@Composable
private fun RuleDialog(onSave: (CustomRule) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf(TxKind.ONLINE_PAYMENT) }
    var trigger by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = HV.NavyLight, title = { Text("New detection rule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(kind == TxKind.ONLINE_PAYMENT, { kind = TxKind.ONLINE_PAYMENT }, { Text("Online") })
                    FilterChip(kind == TxKind.ATM_WITHDRAWAL, { kind = TxKind.ATM_WITHDRAWAL }, { Text("ATM") })
                }
                OutlinedTextField(trigger, { trigger = it }, label = { Text("Trigger words (regex), e.g. spent on card") })
                OutlinedTextField(amount, { amount = it }, label = { Text("Amount regex (optional, group 1)") })
                OutlinedTextField(merchant, { merchant = it }, label = { Text("Merchant regex (optional, group 1)") })
                error?.let { Text(it, color = HV.Red) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val r = CustomRule(name.trim(), kind, trigger.trim(), amount.trim(), merchant.trim())
                if (r.name.isEmpty() || r.triggerRegex.isEmpty()) error = "Name and trigger are required"
                else if (r.toParserRule() == null) error = "That pattern is not a valid regex"
                else { onSave(r); onDismiss() }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
