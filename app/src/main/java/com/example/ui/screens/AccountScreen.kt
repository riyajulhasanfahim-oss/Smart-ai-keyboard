package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.UserProfile
import com.example.settings.KeyboardSettings
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.SignInPromptCard
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintTeal
import com.example.ui.theme.MintTealDeep
import com.example.ui.theme.OnMintTeal
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    settings: KeyboardSettings,
    isSignedIn: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    profile: UserProfile?,
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfileDetails: (phone: String, profession: String) -> Unit,
    onDeleteAccountData: () -> Unit,
    onOpenKeyboardSettings: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenVoiceTyping: () -> Unit
) {
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.6f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Account",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
            }

            if (!isSignedIn) {
                item {
                    SignInPromptCard(
                        title = "Sign in to turn on cloud AI & sync",
                        subtitle = "The offline keyboard, voice mic, clipboard and themes work now.",
                        isLoading = isSigningIn,
                        errorMessage = authError,
                        onSignInClick = onGoogleSignIn
                    )
                }
            } else {
                // Profile header matching screenshot
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initial = (userDisplayName?.firstOrNull() ?: userEmail?.firstOrNull() ?: 'S').uppercaseChar()
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MintTealDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initial.toString(),
                                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = DisplayFont),
                                color = TextPrimary
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userDisplayName ?: "Smart AI User",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                            val meta = listOfNotNull(
                                profile?.phoneNumber?.takeIf { it.isNotBlank() },
                                profile?.profession?.takeIf { it.isNotBlank() }
                            ).joinToString(" · ")
                            if (meta.isNotBlank()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintTeal
                                )
                            }
                        }
                        IconButton(onClick = { showEditProfileDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit profile", tint = TextSecondary)
                        }
                    }
                }

                // Plan Usage Card
                item {
                    val used = (profile?.aiTasksUsed ?: settings.aiTasksUsedLocal.toLong()).toInt()
                    val limit = (profile?.aiTasksLimit ?: 15L).toInt().coerceAtLeast(1)
                    val typed = maxOf(settings.charactersTypedToday.toLong(), profile?.charactersTyped ?: 0L)
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Plan",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = SurfaceCardElevated,
                                    border = BorderStroke(1.dp, HairlineBorder)
                                ) {
                                    Text(
                                        text = profile?.plan ?: "Free",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "AI tasks this month",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "$used / $limit",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { (used.toFloat() / limit.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MintTeal,
                                trackColor = SurfaceCardElevated
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Typed today",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "$typed characters",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Main Settings Group
            item {
                MintCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        AccountMenuRow(
                            icon = Icons.Rounded.Keyboard,
                            title = "Keyboard settings",
                            subtitle = "Themes, Bangla layouts, vibration & sound",
                            onClick = onOpenKeyboardSettings,
                            testTag = "account_keyboard_settings"
                        )
                        HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                        AccountMenuRow(
                            icon = Icons.Rounded.ContentPaste,
                            title = "Clipboard history",
                            subtitle = "On-device storage & privacy controls",
                            onClick = onOpenClipboard,
                            testTag = "account_clipboard"
                        )
                        HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                        AccountMenuRow(
                            icon = Icons.Rounded.Mic,
                            title = "Voice typing",
                            subtitle = "Speak Bangla or English into any app",
                            onClick = onOpenVoiceTyping
                        )
                        HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                        AccountMenuRow(
                            icon = Icons.Rounded.Security,
                            title = "Privacy policy",
                            subtitle = "No passwords or keystrokes collected",
                            onClick = { showPrivacyDialog = true }
                        )
                        HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                        AccountMenuRow(
                            icon = Icons.Rounded.Info,
                            title = "About Smart AI Keyboard",
                            subtitle = "Version 1.0",
                            onClick = { showAboutDialog = true }
                        )
                    }
                }
            }

            if (isSignedIn) {
                item {
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            AccountMenuRow(
                                icon = Icons.AutoMirrored.Rounded.Logout,
                                title = "Sign out",
                                subtitle = null,
                                onClick = onSignOut,
                                testTag = "account_sign_out"
                            )
                            HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            AccountMenuRow(
                                icon = Icons.Rounded.DeleteForever,
                                title = "Delete account data",
                                subtitle = null,
                                tint = DangerRed,
                                onClick = { showDeleteConfirm = true }
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Smart AI Keyboard · Type Smarter. Write Better. Anywhere.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (showEditProfileDialog) {
        var phone by remember { mutableStateOf(profile?.phoneNumber.orEmpty()) }
        var profession by remember { mutableStateOf(profile?.profession.orEmpty()) }
        val presets = listOf("Student", "Teacher", "Writer", "Lawyer", "Doctor", "Business owner", "Employee")

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Two things about you", style = MaterialTheme.typography.titleLarge, color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Mobile number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintTeal,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    OutlinedTextField(
                        value = profession,
                        onValueChange = { profession = it },
                        label = { Text("Profession") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MintTeal,
                            unfocusedBorderColor = HairlineBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        )
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (profession == preset) MintTeal else SurfaceCardElevated,
                                border = BorderStroke(1.dp, if (profession == preset) MintTeal else HairlineBorder),
                                modifier = Modifier.clickable { profession = preset }
                            ) {
                                Text(
                                    text = "+ $preset",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (profession == preset) OnMintTeal else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfileDetails(phone, profession)
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintTeal, contentColor = OnMintTeal)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Privacy Promise", color = TextPrimary) },
            text = {
                Text(
                    "• Smart AI Keyboard never logs your keystrokes or collects passwords.\n" +
                        "• Clipboard history is stored strictly on this device and automatically skips password fields.\n" +
                        "• Basic Bangla & English typing works 100% offline.\n" +
                        "• Text is only sent to AI services when you explicitly tap an AI Writing Assistant action.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Got it", color = MintTeal)
                }
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = SurfaceCard,
            title = { Text("Smart AI Keyboard", color = TextPrimary) },
            text = {
                Text(
                    "Version 1.0\n\nType Smarter. Write Better. Anywhere.\n\nNative Android InputMethodService built with Kotlin, Jetpack Compose, offline Bangla layouts (Alphabetical, Phonetic, Probhat), local Room clipboard privacy, voice typing, and Firebase AI Logic.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text("Close", color = MintTeal)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = SurfaceCard,
            title = { Text("Delete cloud data?", color = TextPrimary) },
            text = {
                Text(
                    "This permanently deletes your profile, saved documents, paired PCs, and PC messages from cloud storage and signs you out.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccountData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed, contentColor = TextPrimary)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    tint: androidx.compose.ui.graphics.Color = MintTeal,
    onClick: () -> Unit,
    testTag: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = if (tint == DangerRed) DangerRed else TextPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = TextTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}
