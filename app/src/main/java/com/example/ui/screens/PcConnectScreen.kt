package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.PairedDevice
import com.example.data.remote.PcMessage
import com.example.pcconnect.PcConnectHelper
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.SignInPromptCard
import com.example.ui.theme.BanglaFont
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DisplayFont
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
fun PcConnectScreen(
    isSignedIn: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    pairedDevices: List<PairedDevice>,
    messages: List<PcMessage>,
    onGoogleSignIn: () -> Unit,
    onPairDevice: (deviceName: String, token: String) -> Unit,
    onRemoveDevice: (deviceId: String) -> Unit,
    onSendMessage: (deviceName: String, text: String) -> Unit
) {
    val context = LocalContext.current
    var session by remember { mutableStateOf(PcConnectHelper.generateSession()) }
    var showQrDialog by remember { mutableStateOf(false) }
    var pcNameInput by remember { mutableStateOf("My Laptop") }
    var draft by remember { mutableStateOf("") }

    val activeDevice = pairedDevices.firstOrNull()

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.6f) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text(
                        text = "PC",
                        style = MaterialTheme.typography.headlineLarge,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Pair a computer securely to send Bangla & English text from your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                if (!isSignedIn) {
                    item {
                        SignInPromptCard(
                            title = "Sign in to connect a PC",
                            subtitle = "Cloud message sync and QR device pairing require your Google account. Typed passwords are never sent.",
                            isLoading = isSigningIn,
                            errorMessage = authError,
                            onSignInClick = onGoogleSignIn
                        )
                    }
                } else {
                    if (pairedDevices.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DesktopWindows,
                                    contentDescription = null,
                                    tint = TextTertiary,
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "No PC is paired",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextSecondary
                                )
                            }
                        }
                    }

                    // Add a PC Button (matches screenshot pill button)
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showQrDialog = true }
                                .testTag("pc_add_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 15.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCode2,
                                    contentDescription = null,
                                    tint = MintTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = "Add a PC",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }

                    // Paired Devices
                    if (pairedDevices.isNotEmpty()) {
                        item {
                            Text(
                                text = "Paired devices",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        items(pairedDevices, key = { it.id }) { device ->
                            MintCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MintTealContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.DesktopWindows,
                                            contentDescription = null,
                                            tint = MintTeal,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = device.deviceName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Token: ${device.pairingToken.take(10)}•••",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    IconButton(onClick = { onRemoveDevice(device.id) }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Remove PC",
                                            tint = DangerRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Security info card
                    item {
                        MintCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MintTeal,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Scoped pairing architecture",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Each pairing generates a fresh random session token stored strictly under your private account. Messages are only synced when you explicitly tap Send.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Message history
                    item {
                        Text(
                            text = "PC history",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                    if (messages.isEmpty()) {
                        item {
                            Text(
                                text = "Nothing yet — send a message below to sync with your paired PC.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextTertiary
                            )
                        }
                    } else {
                        items(messages, key = { it.id }) { msg ->
                            MintCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = msg.deviceName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MintTeal
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = BanglaFont),
                                        color = TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom composer bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, if (isSignedIn) MintTeal.copy(alpha = 0.45f) else HairlineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isSignedIn) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = TextTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Write to the PC · sign-in needed",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextTertiary,
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp)
                        )
                    } else {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            placeholder = { Text("Write to the PC...", color = TextTertiary) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = MintTeal
                            ),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = BanglaFont),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pc_message_input")
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isSignedIn && draft.isNotBlank()) MintTeal else SurfaceCardElevated)
                            .clickable(enabled = isSignedIn && draft.isNotBlank()) {
                                val target = activeDevice?.deviceName ?: "Paired PC"
                                onSendMessage(target, draft.trim())
                                draft = ""
                            }
                            .testTag("pc_send_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Send to PC",
                            tint = if (isSignedIn && draft.isNotBlank()) OnMintTeal else TextTertiary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }

    if (showQrDialog) {
        val matrix = remember(session.qrPayload) {
            PcConnectHelper.buildVisualMatrix(session.qrPayload)
        }
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            containerColor = SurfaceCard,
            title = {
                Text(
                    "Pair a PC",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // Clean visual pairing QR matrix on white card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        modifier = Modifier.size(190.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                            val cells = matrix.size
                            val cellSize = size.width / cells
                            for (r in 0 until cells) {
                                for (c in 0 until cells) {
                                    if (matrix[r][c]) {
                                        drawRect(
                                            color = Color(0xFF0A1F19),
                                            topLeft = Offset(c * cellSize, r * cellSize),
                                            size = Size(cellSize + 0.5f, cellSize + 0.5f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = session.pairingCode,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFont,
                            letterSpacing = 1.5.sp
                        ),
                        color = MintTeal
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("PC Pairing Payload", session.qrPayload))
                                Toast.makeText(context, "Pairing code copied", Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, modifier = Modifier.size(16.dp), tint = MintTeal)
                            Spacer(Modifier.width(4.dp))
                            Text("Copy", color = TextPrimary)
                        }
                        OutlinedButton(
                            onClick = { session = PcConnectHelper.generateSession() },
                            border = BorderStroke(1.dp, HairlineBorder)
                        ) {
                            Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp), tint = MintTeal)
                            Spacer(Modifier.width(4.dp))
                            Text("New", color = TextPrimary)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pcNameInput,
                        onValueChange = { pcNameInput = it },
                        label = { Text("Device label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintTeal,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Scan or enter this pairing token in a compatible Smart AI Keyboard desktop companion.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPairDevice(pcNameInput.ifBlank { "My Laptop" }, session.pairingToken)
                        showQrDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintTeal, contentColor = OnMintTeal)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save PC")
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}
