package com.homeverse.ai

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.homeverse.ai.notif.NotificationHelper
import com.homeverse.ai.ui.MainViewModel
import com.homeverse.ai.ui.components.HvBackground
import com.homeverse.ai.ui.screens.*
import com.homeverse.ai.ui.theme.HV
import com.homeverse.ai.ui.theme.HomeverseTheme

private enum class Tab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    TRANSACTIONS("Transactions", Icons.Filled.Receipt),
    CATEGORIES("Categories", Icons.Filled.Category),
    REPORTS("Reports", Icons.Filled.PieChart),
}

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HomeverseTheme { Root(vm) } }
    }
}

@Composable
private fun Root(vm: MainViewModel) {
    val ctx = LocalContext.current
    val state by vm.state.collectAsState()
    val paused by vm.prefs.paused.collectAsState()
    val monitored by vm.prefs.monitored.collectAsState()

    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var overlay by rememberSaveable { mutableStateOf("") }          // "", "settings", "add", "cat"
    var overlayCat by rememberSaveable { mutableStateOf(-1L) }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val askNotif = { if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    LaunchedEffect(Unit) { askNotif() }

    val listenerOn = androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(ctx).contains(ctx.packageName)
    val detectionOn = listenerOn && !paused && monitored.isNotEmpty()

    BackHandler(enabled = overlay.isNotEmpty()) { overlay = "" }

    HvBackground {
        when (overlay) {
            "settings" -> SettingsScreen(vm, { overlay = "" }, askNotif)
            "add" -> AddScreen(state, vm) { overlay = "" }
            "cat" -> CategoryDetailScreen(overlayCat, state, vm, vm::shiftMonth) { overlay = "" }
            else -> Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    NavigationBar(containerColor = HV.NavyLight.copy(alpha = 0.94f)) {
                        Tab.values().forEach { t ->
                            NavigationBarItem(
                                selected = tab == t, onClick = { tab = t },
                                icon = { Icon(t.icon, t.label) }, label = { Text(t.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = HV.Cyan, selectedTextColor = HV.Cyan, indicatorColor = HV.Blue.copy(alpha = 0.25f)),
                            )
                        }
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(onClick = { overlay = "add" }, containerColor = HV.Blue, contentColor = Color.White) { Icon(Icons.Filled.Add, "Add expense") }
                },
            ) { pad ->
                Box(Modifier.padding(bottom = pad.calculateBottomPadding())) {
                    val openCat = { id: Long -> overlayCat = id; overlay = "cat" }
                    when (tab) {
                        Tab.HOME -> HomeScreen(state, detectionOn, vm::shiftMonth, { overlay = "settings" },
                            { ctx.startActivity(NotificationHelper.confirmIntent(ctx, null)) }, openCat, { tab = Tab.TRANSACTIONS })
                        Tab.TRANSACTIONS -> TransactionsScreen(state, vm, vm::shiftMonth)
                        Tab.CATEGORIES -> CategoriesScreen(state, vm, vm::shiftMonth, openCat)
                        Tab.REPORTS -> ReportsScreen(state, vm::shiftMonth, openCat)
                    }
                }
            }
        }
    }
}
