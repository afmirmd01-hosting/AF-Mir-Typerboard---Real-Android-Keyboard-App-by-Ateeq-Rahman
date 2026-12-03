package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ShortcutEntity
import com.example.ui.components.WhatsAppSupportButton
import com.example.ui.theme.CarbonBorder
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.EmeraldGreen
import com.example.ui.theme.PitchBlackBg

@Composable
fun ShortcutsScreen(
    shortcuts: List<ShortcutEntity>,
    onSaveShortcut: (id: Int, trigger: String, expansion: String, category: String, autoDropSend: Boolean) -> Unit,
    onDeleteShortcut: (Int) -> Unit,
    onTestDropShortcut: (ShortcutEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var editingShortcut by remember { mutableStateOf<ShortcutEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val categories = listOf("All", "Auto Drop", "Quick", "Greeting", "Business", "Custom")

    val filtered = remember(shortcuts, searchQuery, selectedCategory) {
        shortcuts.filter { item ->
            val catOk = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val queryOk = searchQuery.isBlank() ||
                item.trigger.contains(searchQuery, ignoreCase = true) ||
                item.expansion.contains(searchQuery, ignoreCase = true)
            catOk && queryOk
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(PitchBlackBg),
        containerColor = PitchBlackBg,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingShortcut = null
                    showCreateDialog = true
                },
                containerColor = EmeraldGreen,
                contentColor = Color(0xFF031A0E),
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("add_shortcut_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Custom Shortcut")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "AF Mir Typerboard",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Custom Shortcuts • Jaise 's' dabaye to aapka naam Auto Drop ho",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EmeraldGreen
                )

                Spacer(Modifier.height(10.dp))

                WhatsAppSupportButton(
                    label = "WhatsApp Ateeq Rahman (03701849710)",
                    modifier = Modifier.height(44.dp),
                    testTag = "shortcuts_whatsapp_btn"
                )

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    placeholder = { Text("Search triggers (e.g. s, /salam)...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shortcut_search_input")
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (active) EmeraldGreen else CarbonSurface,
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (active) EmeraldGreen else CarbonBorder,
                                    RoundedCornerShape(50)
                                )
                                .clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color(0xFF031A0E) else Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filtered, key = { it.id }) { shortcut ->
                        ShortcutCard(
                            shortcut = shortcut,
                            onEdit = {
                                editingShortcut = shortcut
                                showCreateDialog = true
                            },
                            onDelete = { onDeleteShortcut(shortcut.id) },
                            onTestDrop = { onTestDropShortcut(shortcut) }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ShortcutEditorDialog(
            initial = editingShortcut,
            onDismiss = { showCreateDialog = false },
            onSave = { trigger, expansion, category, autoDropSend ->
                onSaveShortcut(editingShortcut?.id ?: 0, trigger, expansion, category, autoDropSend)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ShortcutCard(
    shortcut: ShortcutEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onTestDrop: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CarbonSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CarbonBorder, RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(EmeraldGreen.copy(alpha = 0.18f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = shortcut.trigger,
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF161E22)
                    ) {
                        Text(
                            text = shortcut.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row {
                    IconButton(onClick = onTestDrop) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = "Test in Sandbox",
                            tint = EmeraldGreen
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Shortcut",
                            tint = EmeraldGreen
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete Shortcut",
                            tint = CoralAlert
                        )
                    }
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = shortcut.expansion,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ShortcutEditorDialog(
    initial: ShortcutEntity?,
    onDismiss: () -> Unit,
    onSave: (trigger: String, expansion: String, category: String, autoDropSend: Boolean) -> Unit
) {
    var trigger by remember { mutableStateOf(initial?.trigger ?: "") }
    var expansion by remember { mutableStateOf(initial?.expansion ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "Quick") }
    var autoDropSend by remember { mutableStateOf(initial?.autoDropSend ?: true) }

    val categories = listOf("Auto Drop", "Quick", "Greeting", "Business", "Custom")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        title = {
            Text(
                if (initial == null) "New Custom Shortcut" else "Edit Shortcut",
                color = Color.White
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = trigger,
                    onValueChange = { trigger = it },
                    label = { Text("Trigger (e.g. s, gm, /pay)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_trigger_input")
                )
                OutlinedTextField(
                    value = expansion,
                    onValueChange = { expansion = it },
                    label = { Text("Auto-Typed Name / Phrase") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("dialog_expansion_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == category
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) EmeraldGreen else Color(0xFF161E22),
                            modifier = Modifier.clickable { category = cat }
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color(0xFF031A0E) else Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Auto-Drop & Send on trigger",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White
                    )
                    Switch(
                        checked = autoDropSend,
                        onCheckedChange = { autoDropSend = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(trigger, expansion, category, autoDropSend) },
                enabled = trigger.isNotBlank() && expansion.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldGreen,
                    contentColor = Color(0xFF031A0E)
                ),
                modifier = Modifier.testTag("dialog_save_shortcut_btn")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.78f))
            }
        }
    )
}
