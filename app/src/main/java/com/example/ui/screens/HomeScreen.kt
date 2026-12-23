package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.remote.NoteCategory
import com.example.data.remote.UserProfile
import com.example.data.remote.WritingNote
import com.example.keyboard.KeyboardActivationStatus
import com.example.keyboard.KeyboardStatusHelper
import com.example.settings.KeyboardSettings
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.SignInPromptCard
import com.example.ui.components.SmartAiLogoMark
import com.example.ui.components.StatusPill
import com.example.ui.theme.BanglaFont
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

private data class BuiltInTemplate(
    val title: String,
    val preview: String,
    val fullBody: String
)

private val builtInTemplates = listOf(
    BuiltInTemplate(
        title = "Leave Application",
        preview = "তারিখ: [তারিখ]\nবরাবর,\nপ্রধান শিক্ষক / ম্যানেজার...",
        fullBody = "তারিখ: [তারিখ]\nবরাবর,\n[পদবি]\n[প্রতিষ্ঠানের নাম]\n\nবিষয়: ছুটির জন্য আবেদন।\n\nজনাব,\nসবিনয় নিবেদন এই যে, ব্যক্তিগত কারণে আমি আগামী [তারিখ] থেকে [তারিখ] পর্যন্ত উপস্থিত থাকতে পারবো না। অনুগ্রহ করে আমাকে উক্ত দিনগুলোর ছুটি মঞ্জুর করুন।\n\nবিনীত,\n[আপনার নাম]"
    ),
    BuiltInTemplate(
        title = "Formal CV Intro",
        preview = "[আপনার নাম]\nপেশা: [পদবি]\nদক্ষতা ও অভিজ্ঞতা...",
        fullBody = "নাম: [আপনার নাম]\nমোবাইল: [নম্বর]\nইমেইল: [ইমেইল]\n\nসংক্ষিপ্ত পরিচিতি:\nআমি একজন নিষ্ঠাবান ও দ্রুত শিখতে আগ্রহী পেশাদার। দলগতভাবে কাজ করা এবং সময়মতো দায়িত্ব সম্পন্ন করার অভিজ্ঞতা রয়েছে।"
    ),
    BuiltInTemplate(
        title = "Business Reply",
        preview = "ধন্যবাদ আপনার বার্তার জন্য। আমি এখন কাজটি শুরু করছি...",
        fullBody = "আসসালামু আলাইকুম ভাইয়া/আপু,\nধন্যবাদ আপনার বার্তার জন্য। আমি আপনার অনুরোধটি পেয়েছি এবং কাজটি শুরু করছি। সম্পন্ন হলেই আপনাকে জানিয়ে দেবো।"
    )
)

@Composable
fun HomeScreen(
    settings: KeyboardSettings,
    keyboardStatus: KeyboardActivationStatus,
    isSignedIn: Boolean,
    userDisplayName: String?,
    profile: UserProfile?,
    notes: List<WritingNote>,
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignIn: () -> Unit,
    onOpenAiWriter: (String?) -> Unit,
    onOpenVoiceTyping: () -> Unit,
    onOpenPcConnect: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenClipboard: () -> Unit,
    onQuickSendToPc: (String) -> Unit
) {
    val context = LocalContext.current
    var testTypingText by remember { mutableStateOf("") }
    var quickPcDraft by remember { mutableStateOf("") }

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.72f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Greeting Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SmartAiLogoMark(size = 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSignedIn) "Welcome back" else "Welcome",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = if (isSignedIn && !userDisplayName.isNullOrBlank()) userDisplayName else "Smart AI Keyboard",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        label = if (keyboardStatus.isReady) "Active" else if (keyboardStatus.isEnabled) "Select IME" else "Enable IME",
                        active = keyboardStatus.isReady,
                        modifier = Modifier
                            .clickable {
                                if (!keyboardStatus.isEnabled) {
                                    KeyboardStatusHelper.openKeyboardSettings(context)
                                } else {
                                    KeyboardStatusHelper.showInputMethodPicker(context)
                                }
                            }
                            .testTag("home_status_pill")
                    )
                }
            }

            // Keyboard Activation Banner (always truthful to real OS IME status)
            if (!keyboardStatus.isReady) {
                item {
                    MintCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MintTeal.copy(alpha = 0.45f),
                        containerColor = MintTealContainer.copy(alpha = 0.45f)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = MintTeal,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (!keyboardStatus.isEnabled) {
                                        "Step 1: Enable Smart AI Keyboard"
                                    } else {
                                        "Step 2: Set as active keyboard"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Use real Bangla & English typing in WhatsApp, Messenger, Facebook, and every Android app.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MintTeal,
                                    modifier = Modifier
                                        .clickable {
                                            if (!keyboardStatus.isEnabled) {
                                                KeyboardStatusHelper.openKeyboardSettings(context)
                                            } else {
                                                KeyboardStatusHelper.showInputMethodPicker(context)
                                            }
                                        }
                                        .testTag("activate_keyboard_btn")
                                ) {
                                    Text(
                                        text = if (!keyboardStatus.isEnabled) "Open Settings" else "Switch Keyboard",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = OnMintTeal,
                                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                                    )
                                }
                                TextButton(onClick = onOpenSettings) {
                                    Text("Configure", color = MintTeal)
                                }
                            }
                        }
                    }
                }
            }

            // Stats Row
            item {
                val chars = maxOf(settings.charactersTypedToday.toLong(), profile?.charactersTyped ?: 0L)
                val tasksUsed = profile?.aiTasksUsed ?: settings.aiTasksUsedLocal.toLong()
                val tasksLimit = profile?.aiTasksLimit ?: 15L
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MintCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = chars.toString(),
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplayFont),
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "letters today",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    MintCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "$tasksUsed/$tasksLimit",
                                style = MaterialTheme.typography.headlineLarge.copy(fontFamily = DisplayFont),
                                color = TextPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "AI tasks this month",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // Sign-In card when signed out
            if (!isSignedIn) {
                item {
                    SignInPromptCard(
                        isLoading = isSigningIn,
                        errorMessage = authError,
                        onSignInClick = onGoogleSignIn
                    )
                }
            }

            // 3 Primary Action Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.AutoAwesome,
                        label = "AI Writer",
                        locked = false,
                        onClick = { onOpenAiWriter(null) },
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_ai"
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Mic,
                        label = "Voice Mic",
                        locked = false,
                        onClick = onOpenVoiceTyping,
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_voice"
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.DesktopWindows,
                        label = "PC",
                        locked = !isSignedIn,
                        onClick = onOpenPcConnect,
                        modifier = Modifier.weight(1f),
                        testTag = "home_action_pc"
                    )
                }
            }

            // Shortcut Chips Row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShortcutChip("Clipboard", Icons.Rounded.ContentPaste, onOpenClipboard)
                    ShortcutChip("Themes", Icons.Rounded.Palette, onOpenSettings)
                    ShortcutChip("Layouts", Icons.Rounded.Keyboard, onOpenSettings)
                    ShortcutChip("Settings", Icons.Rounded.Settings, onOpenSettings)
                }
            }

            // Real Test Keyboard Box
            item {
                MintCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Try typing here",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${settings.defaultLanguage.nativeLabel} · ${settings.banglaLayout.label}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = BanglaFont),
                                color = MintTeal
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = testTypingText,
                            onValueChange = { testTypingText = it },
                            placeholder = {
                                Text(
                                    "Tap here to test Smart AI Keyboard...",
                                    color = TextTertiary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_test_input"),
                            shape = RoundedCornerShape(14.dp),
                            minLines = 2,
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = BanglaFont),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MintTeal,
                                unfocusedBorderColor = HairlineBorder,
                                focusedContainerColor = SurfaceInput,
                                unfocusedContainerColor = SurfaceInput,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary,
                                cursorColor = MintTeal
                            )
                        )
                        if (testTypingText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { onOpenAiWriter(testTypingText) }) {
                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Polish with AI")
                                }
                                TextButton(onClick = { testTypingText = "" }) {
                                    Text("Clear", color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Templates Section
            item {
                Text(
                    text = "Quick Templates",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(builtInTemplates) { tpl ->
                        MintCard(
                            modifier = Modifier.width(190.dp),
                            containerColor = SurfaceCard
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SurfaceCardElevated
                                ) {
                                    Text(
                                        text = tpl.preview,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = BanglaFont,
                                            fontSize = 11.sp,
                                            lineHeight = 16.sp
                                        ),
                                        color = TextSecondary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = tpl.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText(tpl.title, tpl.fullBody))
                                            Toast.makeText(context, "Copied ${tpl.title}", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Rounded.ContentCopy,
                                            contentDescription = "Copy template",
                                            tint = TextSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(onClick = { onOpenAiWriter(tpl.fullBody) }) {
                                        Icon(
                                            Icons.Rounded.AutoAwesome,
                                            contentDescription = "Open in AI Writer",
                                            tint = MintTeal,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent saved items (if signed in)
            if (isSignedIn && notes.isNotEmpty()) {
                item {
                    Text(
                        text = "Recent",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                items(notes.take(4), key = { it.id }) { note ->
                    MintCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onOpenAiWriter(note.content) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MintTealContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when (NoteCategory.fromRaw(note.category)) {
                                        NoteCategory.VOICE -> Icons.Rounded.Mic
                                        else -> Icons.Rounded.AutoAwesome
                                    },
                                    contentDescription = null,
                                    tint = MintTeal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = note.content,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = BanglaFont),
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Quick Write to PC composer bar (mirrors screenshot bottom pill)
            item {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, if (isSignedIn) MintTeal.copy(alpha = 0.45f) else HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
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
                                    .clickable { onOpenPcConnect() }
                                    .padding(vertical = 10.dp)
                            )
                        } else {
                            OutlinedTextField(
                                value = quickPcDraft,
                                onValueChange = { quickPcDraft = it },
                                placeholder = { Text("Write to the PC...", color = TextTertiary) },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary,
                                    cursorColor = MintTeal
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = BanglaFont),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(if (isSignedIn) MintTeal else SurfaceCardElevated)
                                .clickable {
                                    if (!isSignedIn) {
                                        onOpenPcConnect()
                                    } else if (quickPcDraft.isNotBlank()) {
                                        onQuickSendToPc(quickPcDraft.trim())
                                        quickPcDraft = ""
                                    } else {
                                        onOpenPcConnect()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send to PC",
                                tint = if (isSignedIn) OnMintTeal else TextTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    locked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Sign in required",
                    tint = TextTertiary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(14.dp)
                )
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MintTeal,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = SurfaceCard,
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, null, tint = MintTeal, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextPrimary)
        }
    }
}
