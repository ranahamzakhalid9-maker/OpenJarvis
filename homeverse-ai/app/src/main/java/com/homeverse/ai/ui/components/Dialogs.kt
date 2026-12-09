package com.homeverse.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.homeverse.ai.data.CategoryEntity
import com.homeverse.ai.ui.theme.HV
import kotlinx.coroutines.launch

@Composable
fun CategoryBadge(iconKey: String, color: Long, size: Int = 40) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(Color(color).copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
    ) { Icon(IconCatalog.get(iconKey), null, tint = Color(color), modifier = Modifier.size((size * 0.55f).dp)) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(initial: CategoryEntity?, onSave: suspend (name: String, icon: String, color: Long) -> String?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var icon by remember { mutableStateOf(initial?.iconKey ?: "cart") }
    var color by remember { mutableStateOf(initial?.colorHex ?: CategoryColors[0]) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HV.NavyLight,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it; error = null }, label = { Text("Name") }, singleLine = true,
                    enabled = initial?.isDefault != true, isError = error != null, supportingText = error?.let { { Text(it) } },
                )
                Text("Icon", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconCatalog.icons.forEach { (k, v) ->
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                                .background(if (k == icon) Color(color).copy(alpha = 0.3f) else Color.White.copy(alpha = 0.06f))
                                .clickable { icon = k },
                            contentAlignment = Alignment.Center,
                        ) { Icon(v, null, tint = if (k == icon) Color(color) else HV.Muted, modifier = Modifier.size(22.dp)) }
                    }
                }
                Text("Color", color = HV.Muted, style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryColors.forEach { c ->
                        Box(
                            Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                                .border(if (c == color) 2.dp else 0.dp, Color.White, CircleShape).clickable { color = c },
                            contentAlignment = Alignment.Center,
                        ) { if (c == color) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(16.dp)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { scope.launch { error = onSave(name, icon, color); if (error == null) onDismiss() } }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Wrapped chips of every category plus "+ New". Selected one is highlighted. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryChips(categories: List<CategoryEntity>, selectedId: Long?, onSelect: (Long) -> Unit, onNew: (() -> Unit)?) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        categories.forEach { c ->
            FilterChip(
                selected = c.id == selectedId, onClick = { onSelect(c.id) }, label = { Text(c.name) },
                leadingIcon = { Icon(IconCatalog.get(c.iconKey), null, tint = Color(c.colorHex), modifier = Modifier.size(18.dp)) },
            )
        }
        if (onNew != null) AssistChip(onClick = onNew, label = { Text("New") }, leadingIcon = { Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp)) })
    }
}

@Composable
fun ConfirmDeleteDialog(title: String, message: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = HV.NavyLight,
        title = { Text(title) }, text = { Text(message) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text("Delete", color = HV.Red, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
