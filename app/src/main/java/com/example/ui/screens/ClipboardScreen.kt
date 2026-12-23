package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ClipboardItem
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.BanglaFont
import com.example.ui.theme.DangerRed
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintTeal
import com.example.ui.theme.MintTealContainer
import com.example.ui.theme.OnMintTeal
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.SurfaceInput
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun ClipboardScreen(
    enabled: Boolean,
    items: List<ClipboardItem>,
    onBack: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onAddManual: (String) -> Unit,
    onTogglePin: (ClipboardItem) -> Unit,
    onDelete: (Long) -> Unit,
    onClearUnpinned: () -> Unit,
    onClearAll: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }

    val filtered = remember(items, query) {
        if (query.isBlank()) items else items.filter { it.text.contains(query, ignoreCase = true) }
    }

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.5f) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenHeader(
                title = "Clipboard",
                onBack = onBack,
                trailing = {
                    IconButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add snippet", tint = MintTeal)
                    }
                    if (items.isNotEmpty()) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear clipboard", tint = TextSecondary)
                        }
                    }
                }
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MintCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = MintTealContainer.copy(alpha = 0.35f),
                        borderColor = MintTeal.copy(alpha = 0.4f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Security, null, tint = MintTeal, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Save clipboard history", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    "Stored strictly on this device. Password & sensitive fields are always skipped.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = enabled,
                                onCheckedChange = onToggleEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnMintTeal,
                                    checkedTrackColor = MintTeal,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = SurfaceCardElevated
                                )
                            )
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search saved clips...", color = TextTertiary) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintTeal,
                            unfocusedBorderColor = HairlineBorder,
                            focusedContainerColor = SurfaceInput,
                            unfocusedContainerColor = SurfaceInput,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        MintCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No clips saved yet", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Copy any text in WhatsApp, Chrome, or tap + above to save a reusable Bangla or English snippet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { clip ->
                        MintCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = if (clip.pinned) MintTeal.copy(alpha = 0.5f) else HairlineBorder
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = clip.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = BanglaFont),
                                    color = TextPrimary,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (clip.pinned) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = MintTealContainer,
                                            border = BorderStroke(1.dp, MintTeal.copy(alpha = 0.4f))
                                        ) {
                                            Text(
                                                "Pinned",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MintTeal,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onTogglePin(clip) }) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (clip.pinned) "Unpin" else "Pin",
                                            tint = if (clip.pinned) MintTeal else TextSecondary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    IconButton(onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("Clip", clip.text))
                                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", tint = TextSecondary, modifier = Modifier.size(19.dp))
                                    }
                                    IconButton(onClick = { onDelete(clip.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = DangerRed, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var snippet by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Add quick snippet", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = snippet,
                    onValueChange = { snippet = it },
                    placeholder = { Text("Enter Bangla or English text...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MintTeal,
                        unfocusedBorderColor = HairlineBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (snippet.isNotBlank()) onAddManual(snippet)
                        showAddDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintTeal, contentColor = OnMintTeal)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel", color = TextSecondary) }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Clear clipboard history?", color = TextPrimary) },
            text = { Text("You can remove only unpinned clips or wipe all saved clips from this device.", color = TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { onClearAll(); showClearDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = TextPrimary)
                ) { Text("Clear all") }
            },
            dismissButton = {
                TextButton(onClick = { onClearUnpinned(); showClearDialog = false }) {
                    Text("Unpinned only", color = MintTeal)
                }
            }
        )
    }
}
