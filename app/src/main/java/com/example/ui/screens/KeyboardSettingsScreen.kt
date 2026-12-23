package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.keyboard.KeyboardActivationStatus
import com.example.keyboard.KeyboardStatusHelper
import com.example.keyboard.KeyboardThemes
import com.example.settings.BanglaLayoutType
import com.example.settings.KeyboardLanguage
import com.example.settings.KeyboardSettings
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.StatusPill
import com.example.ui.components.SubScreenHeader
import com.example.ui.theme.BanglaFont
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
fun KeyboardSettingsScreen(
    settings: KeyboardSettings,
    keyboardStatus: KeyboardActivationStatus,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectBanglaLayout: (BanglaLayoutType) -> Unit,
    onSelectDefaultLanguage: (KeyboardLanguage) -> Unit,
    onToggleVibrate: (Boolean) -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleNumberRow: (Boolean) -> Unit,
    onToggleAutoCap: (Boolean) -> Unit,
    onToggleClipboard: (Boolean) -> Unit,
    onHeightScaleChange: (Float) -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var sampleText by remember { mutableStateOf("") }
    val activeTheme = KeyboardThemes.byId(settings.themeId)

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.5f) {
        Column(modifier = Modifier.fillMaxSize()) {
            SubScreenHeader(title = "Keyboard Settings", onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Activation Status
                item {
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "System keyboard status",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    label = if (keyboardStatus.isReady) "Active" else if (keyboardStatus.isEnabled) "Enabled" else "Off",
                                    active = keyboardStatus.isReady
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = SurfaceCardElevated,
                                    border = BorderStroke(1.dp, HairlineBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { KeyboardStatusHelper.openKeyboardSettings(context) }
                                ) {
                                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                        Text("Enable in Settings", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MintTeal,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { KeyboardStatusHelper.showInputMethodPicker(context) }
                                ) {
                                    Box(Modifier.padding(vertical = 11.dp), contentAlignment = Alignment.Center) {
                                        Text("Choose Keyboard", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = OnMintTeal)
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Theme Preview
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color(activeTheme.backgroundColor),
                        border = BorderStroke(1.dp, Color(activeTheme.dividerColor)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            val row1 = if (settings.defaultLanguage == KeyboardLanguage.BANGLA) {
                                listOf("ক", "খ", "গ", "ঘ", "ঙ", "চ", "ছ", "জ")
                            } else {
                                listOf("Q", "W", "E", "R", "T", "Y", "U", "I")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row1.forEach { label ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(activeTheme.keyColor)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            color = Color(activeTheme.textColor),
                                            fontFamily = BanglaFont,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(activeTheme.specialKeyColor)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("!?#", color = Color(activeTheme.textColor), fontSize = 11.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(4f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(activeTheme.keyColor)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${activeTheme.name} · ${settings.defaultLanguage.nativeLabel}",
                                        color = Color(activeTheme.subTextColor),
                                        fontFamily = BanglaFont,
                                        fontSize = 12.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color(activeTheme.actionKeyColor)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("↵", color = Color(activeTheme.actionKeyTextColor), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Theme Swatches
                item {
                    Text("Themes", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(KeyboardThemes.all, key = { it.id }) { theme ->
                            val selected = theme.id == settings.themeId
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(theme.backgroundColor),
                                border = BorderStroke(
                                    if (selected) 2.dp else 1.dp,
                                    if (selected) MintTeal else HairlineBorder
                                ),
                                modifier = Modifier
                                    .width(136.dp)
                                    .clickable { onSelectTheme(theme.id) }
                                    .testTag("theme_card_${theme.id}")
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(theme.keyColor)))
                                        Box(Modifier.size(18.dp).clip(RoundedCornerShape(4.dp)).background(Color(theme.actionKeyColor)))
                                        Spacer(Modifier.weight(1f))
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = MintTeal, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(theme.name, style = MaterialTheme.typography.labelLarge, color = Color(theme.textColor))
                                    Text(theme.subtitle, style = MaterialTheme.typography.labelSmall, color = Color(theme.subTextColor), maxLines = 1)
                                }
                            }
                        }
                    }
                }

                // Default Language
                item {
                    Text("Default Language", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KeyboardLanguage.entries.forEach { lang ->
                            val active = settings.defaultLanguage == lang
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) MintTealContainer else SurfaceCard,
                                border = BorderStroke(1.dp, if (active) MintTeal else HairlineBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSelectDefaultLanguage(lang) }
                            ) {
                                Box(Modifier.padding(vertical = 13.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        "${lang.nativeLabel} (${lang.label})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = BanglaFont),
                                        color = if (active) MintTeal else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // Bangla Layout Picker
                item {
                    Text("Bangla Layout", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            BanglaLayoutType.entries.forEachIndexed { idx, layout ->
                                val selected = settings.banglaLayout == layout
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectBanglaLayout(layout) }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(layout.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(layout.subtitle, style = MaterialTheme.typography.labelSmall.copy(fontFamily = BanglaFont), color = TextSecondary)
                                    }
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MintTeal)
                                    }
                                }
                                if (idx < BanglaLayoutType.entries.lastIndex) {
                                    HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                                }
                            }
                        }
                    }
                }

                // Feedback & Preferences Switches
                item {
                    Text("Typing Preferences", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(Modifier.height(8.dp))
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column {
                            SettingToggleRow("Vibration on keypress", "Subtle haptic tap feedback", settings.vibrateOnKey, onToggleVibrate)
                            HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            SettingToggleRow("Sound on keypress", "Soft system key click sound", settings.soundOnKey, onToggleSound)
                            HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            SettingToggleRow("Show number row", "Display digits above letter keys", settings.showNumberRow, onToggleNumberRow)
                            HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            SettingToggleRow("Auto-capitalize English", "Capitalize first letter of sentences", settings.autoCapitalize, onToggleAutoCap)
                            HorizontalDivider(color = HairlineBorder, thickness = 0.8.dp)
                            SettingToggleRow("On-device clipboard history", "Skip password fields automatically", settings.clipboardEnabled, onToggleClipboard)
                        }
                    }
                }

                // Height slider
                item {
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row {
                                Text("Keyboard height", style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                Text("${(settings.keyHeightScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge, color = MintTeal)
                            }
                            Slider(
                                value = settings.keyHeightScale,
                                onValueChange = onHeightScaleChange,
                                valueRange = 0.85f..1.25f,
                                colors = SliderDefaults.colors(
                                    thumbColor = MintTeal,
                                    activeTrackColor = MintTeal,
                                    inactiveTrackColor = SurfaceCardElevated
                                )
                            )
                        }
                    }
                }

                // Live Test Box
                item {
                    OutlinedTextField(
                        value = sampleText,
                        onValueChange = { sampleText = it },
                        placeholder = { Text("Tap here to test your updated keyboard...", color = TextTertiary) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = BanglaFont),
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
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnMintTeal,
                checkedTrackColor = MintTeal,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = SurfaceCardElevated
            )
        )
    }
}
