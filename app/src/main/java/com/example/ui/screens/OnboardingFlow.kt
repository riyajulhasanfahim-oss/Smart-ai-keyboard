package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.keyboard.KeyboardActivationStatus
import com.example.keyboard.KeyboardStatusHelper
import com.example.settings.KeyboardSettings
import com.example.ui.components.GoogleSignInPillButton
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.OnboardingProgressHeader
import com.example.ui.components.PrimaryMintButton
import com.example.ui.components.SmartAiLogoMark
import com.example.ui.theme.BanglaFont
import com.example.ui.theme.DisplayFont
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.MintTeal
import com.example.ui.theme.MintTealContainer
import com.example.ui.theme.OnMintTeal
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TextTertiary

@Composable
fun OnboardingFlow(
    settings: KeyboardSettings,
    keyboardStatus: KeyboardActivationStatus,
    isSigningIn: Boolean,
    authError: String?,
    onGoogleSignIn: () -> Unit,
    onPrivacyAccepted: (Boolean) -> Unit,
    onToggleLanguage: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    onComplete: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    val context = LocalContext.current

    BackHandler(enabled = step > 1) {
        step -= 1
    }

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        micGranted = result[Manifest.permission.RECORD_AUDIO] ?: micGranted
        cameraGranted = result[Manifest.permission.CAMERA] ?: cameraGranted
        step = 4
    }

    ObsidianEmeraldBackground(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        glowStrength = 0.85f
    ) {
        when (step) {
            1 -> WelcomeStep(
                privacyAccepted = settings.privacyAccepted,
                isSigningIn = isSigningIn,
                authError = authError,
                onPrivacyToggle = onPrivacyAccepted,
                onContinueGoogle = {
                    onPrivacyAccepted(true)
                    onGoogleSignIn()
                },
                onNotNow = {
                    onPrivacyAccepted(true)
                    step = 2
                }
            )

            2 -> LanguageSelectionStep(
                enabledLanguages = settings.enabledLanguages,
                onToggleLanguage = onToggleLanguage,
                onBack = { step = 1 },
                onNext = { step = 3 }
            )

            3 -> PermissionsStep(
                micGranted = micGranted,
                cameraGranted = cameraGranted,
                onBack = { step = 2 },
                onAllow = {
                    permLauncher.launch(
                        arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                    )
                },
                onSkip = { step = 4 }
            )

            4 -> EnableKeyboardStep(
                isEnabled = keyboardStatus.isEnabled,
                onBack = { step = 3 },
                onOpenSettings = {
                    KeyboardStatusHelper.openKeyboardSettings(context)
                },
                onNext = {
                    onRefreshStatus()
                    step = 5
                }
            )

            5 -> ChooseKeyboardStep(
                keyboardStatus = keyboardStatus,
                onBack = { step = 4 },
                onPickKeyboard = {
                    KeyboardStatusHelper.showInputMethodPicker(context)
                },
                onFinish = {
                    onRefreshStatus()
                    onComplete()
                }
            )
        }
    }
}

@Composable
private fun WelcomeStep(
    privacyAccepted: Boolean,
    isSigningIn: Boolean,
    authError: String?,
    onPrivacyToggle: (Boolean) -> Unit,
    onContinueGoogle: () -> Unit,
    onNotNow: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        SmartAiLogoMark(size = 86.dp)
        Spacer(Modifier.height(18.dp))
        Text(
            text = "Smart AI Keyboard",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Type Smarter.\nWrite Better. Anywhere.",
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = DisplayFont,
                fontSize = 31.sp,
                lineHeight = 38.sp
            ),
            color = MintTeal,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Native Bangla & English keyboard with offline phonetic typing, AI writing tools, voice typing, clipboard privacy, and PC Connect.",
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.height(24.dp))

        MintCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = { onPrivacyToggle(!privacyAccepted) }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = privacyAccepted,
                    onCheckedChange = onPrivacyToggle,
                    colors = CheckboxDefaults.colors(
                        checkedColor = MintTeal,
                        checkmarkColor = OnMintTeal,
                        uncheckedColor = TextSecondary
                    ),
                    modifier = Modifier.testTag("privacy_checkbox")
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "I have read and agree to the privacy promise",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Basic Bangla & English typing works 100% offline. Password fields and private messages are never captured or uploaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        if (!authError.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = authError,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
        }

        Spacer(Modifier.height(16.dp))
        GoogleSignInPillButton(
            text = "Continue with Google",
            isLoading = isSigningIn,
            enabled = privacyAccepted,
            onClick = onContinueGoogle,
            testTag = "onboarding_google_btn"
        )
        Spacer(Modifier.height(10.dp))
        TextButton(
            onClick = onNotNow,
            enabled = privacyAccepted,
            modifier = Modifier.testTag("onboarding_not_now_btn")
        ) {
            Text(
                text = "Not now — set up keyboard offline",
                color = if (privacyAccepted) MintTeal else TextTertiary,
                style = MaterialTheme.typography.labelLarge
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "By continuing, you agree to Smart AI Keyboard's Terms & Privacy Policy.",
            style = MaterialTheme.typography.labelSmall,
            color = TextTertiary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LanguageSelectionStep(
    enabledLanguages: Set<String>,
    onToggleLanguage: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingProgressHeader(step = 2, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Which keyboards do you want?",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Switch between Bangla and English anytime using the globe button on your keyboard.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            Spacer(Modifier.height(24.dp))

            LanguageOptionCard(
                title = "বাংলা",
                subtitle = "Alphabetical · Phonetic · Probhat",
                isBangla = true,
                checked = enabledLanguages.contains("bn"),
                locked = false,
                onClick = { onToggleLanguage("bn") }
            )
            Spacer(Modifier.height(12.dp))
            LanguageOptionCard(
                title = "English",
                subtitle = "Always on · Standard QWERTY",
                isBangla = false,
                checked = true,
                locked = true,
                onClick = {}
            )
            Spacer(Modifier.height(20.dp))
            MintCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = SurfaceCard
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MintTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "You can change Bangla layouts (বর্ণমালা, ফোনেটিক, প্রভাত), themes, and key sounds anytime in Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            PrimaryMintButton(
                text = "Next",
                onClick = onNext,
                testTag = "onboarding_lang_next"
            )
        }
    }
}

@Composable
private fun LanguageOptionCard(
    title: String,
    subtitle: String,
    isBangla: Boolean,
    checked: Boolean,
    locked: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !locked, onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (checked) MintTealContainer.copy(alpha = 0.55f) else SurfaceCard,
        border = BorderStroke(1.dp, if (checked) MintTeal.copy(alpha = 0.65f) else HairlineBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (checked) MintTeal else SurfaceCardElevated)
                    .border(
                        1.dp,
                        if (checked) MintTeal else HairlineBorder,
                        RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (checked) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = OnMintTeal,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = if (isBangla) BanglaFont else DisplayFont,
                        fontSize = 18.sp
                    ),
                    color = TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            if (locked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "Always enabled",
                    tint = TextTertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun PermissionsStep(
    micGranted: Boolean,
    cameraGranted: Boolean,
    onBack: () -> Unit,
    onAllow: () -> Unit,
    onSkip: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingProgressHeader(step = 3, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "A few permissions",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Allow them once for voice typing and PC Connect QR pairing. Basic typing works even without them.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            Spacer(Modifier.height(24.dp))

            MintCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    PermissionRow(
                        icon = Icons.Rounded.Mic,
                        title = "Microphone",
                        description = "To type Bangla or English by speaking right from your keyboard.",
                        granted = micGranted
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(HairlineBorder)
                    )
                    Spacer(Modifier.height(18.dp))
                    PermissionRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera",
                        description = "To scan the QR code that pairs your PC securely.",
                        granted = cameraGranted
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            MintCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = MintTeal,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Android asks next, one by one. Choose \"While using the app\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            PrimaryMintButton(
                text = if (micGranted && cameraGranted) "Continue" else "Allow",
                onClick = { if (micGranted && cameraGranted) onSkip() else onAllow() },
                testTag = "onboarding_allow_perms"
            )
            TextButton(
                onClick = onSkip,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text("Skip for now", color = TextSecondary)
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    granted: Boolean
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
            contentDescription = null,
            tint = MintTeal,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(26.dp)
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (granted) "$title · Allowed" else title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun EnableKeyboardStep(
    isEnabled: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingProgressHeader(step = 4, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Turn the keyboard on",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "For safety, Android requires you to enable any third-party keyboard in system settings.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            Spacer(Modifier.height(22.dp))

            StepInstructionRow(
                number = "1",
                title = "Turn on \"Smart AI Keyboard\"",
                subtitle = "The button below opens Manage on-screen keyboards"
            )
            Spacer(Modifier.height(14.dp))
            StepInstructionRow(
                number = "2",
                title = "Tap \"OK\" on Android's confirmation",
                subtitle = "Android shows this notice for every custom keyboard"
            )
            Spacer(Modifier.height(24.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SurfaceCard.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (isEnabled) MintTeal else HairlineBorder)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isEnabled) "Smart AI Keyboard is enabled" else "What you will see in settings",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isEnabled) MintTeal else TextSecondary
                    )
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceCardElevated,
                        border = BorderStroke(1.dp, HairlineBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SmartAiLogoMark(size = 34.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Smart AI Keyboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = true,
                                onCheckedChange = null,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = OnMintTeal,
                                    checkedTrackColor = MintTeal
                                )
                            )
                        }
                    }
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            if (isEnabled) {
                PrimaryMintButton(
                    text = "Next",
                    onClick = onNext,
                    icon = Icons.Rounded.CheckCircle,
                    testTag = "onboarding_enable_next"
                )
            } else {
                PrimaryMintButton(
                    text = "Go to settings",
                    onClick = onOpenSettings,
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    testTag = "onboarding_go_settings"
                )
                TextButton(
                    onClick = onNext,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Continue to next step", color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun ChooseKeyboardStep(
    keyboardStatus: KeyboardActivationStatus,
    onBack: () -> Unit,
    onPickKeyboard: () -> Unit,
    onFinish: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OnboardingProgressHeader(step = 5, onBack = onBack)
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Choose Smart AI Keyboard",
                style = MaterialTheme.typography.headlineLarge,
                color = TextPrimary
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "The final step. Once selected, Smart AI Keyboard works inside WhatsApp, Messenger, Facebook, and every app. Long-press the globe key to switch back anytime.",
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary
            )
            Spacer(Modifier.height(26.dp))

            MintCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (keyboardStatus.isSelected) MintTeal else HairlineBorder
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = if (keyboardStatus.isSelected) "Ready to type!" else "Choose input method",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (keyboardStatus.isSelected) MintTeal else TextPrimary
                    )
                    Spacer(Modifier.height(16.dp))
                    RadioPreviewRow(
                        label = "Smart AI Keyboard",
                        selected = true
                    )
                    Spacer(Modifier.height(12.dp))
                    RadioPreviewRow(
                        label = "Your previous keyboard",
                        selected = false
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = null,
                    tint = MintTeal,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Bangla & English offline typing active right away.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            if (!keyboardStatus.isSelected) {
                PrimaryMintButton(
                    text = "Choose keyboard",
                    onClick = onPickKeyboard,
                    testTag = "onboarding_choose_kb"
                )
                Spacer(Modifier.height(6.dp))
                TextButton(
                    onClick = onFinish,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .testTag("onboarding_finish_dashboard")
                ) {
                    Text("Open Dashboard", color = MintTeal)
                }
            } else {
                PrimaryMintButton(
                    text = "Start using Smart AI Keyboard",
                    onClick = onFinish,
                    icon = Icons.Rounded.CheckCircle,
                    testTag = "onboarding_finish_ready"
                )
            }
        }
    }
}

@Composable
private fun StepInstructionRow(
    number: String,
    title: String,
    subtitle: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MintTealContainer)
                .border(1.dp, MintTeal.copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelLarge,
                color = MintTeal
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun RadioPreviewRow(label: String, selected: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(2.dp, if (selected) MintTeal else TextTertiary, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(MintTeal)
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) TextPrimary else TextSecondary
        )
    }
}
