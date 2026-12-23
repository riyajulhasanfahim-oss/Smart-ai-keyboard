package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.AiUiState
import com.example.ai.AiWritingTask
import com.example.ai.AiWritingViewModel
import com.example.data.remote.NoteCategory
import com.example.settings.KeyboardLanguage
import com.example.ui.components.MintCard
import com.example.ui.components.ObsidianEmeraldBackground
import com.example.ui.components.PrimaryMintButton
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
fun AiStudioScreen(
    aiViewModel: AiWritingViewModel,
    initialMode: Int = 0, // 0 = AI Writer, 1 = Voice Typing
    initialText: String? = null,
    voiceLanguage: KeyboardLanguage,
    isSignedIn: Boolean,
    onVoiceLanguageChange: (KeyboardLanguage) -> Unit,
    onAiTaskCompleted: () -> Unit,
    onSaveNote: (title: String, content: String, category: NoteCategory) -> Unit
) {
    val context = LocalContext.current
    val aiState by aiViewModel.uiState.collectAsStateWithLifecycle()

    var mode by remember { mutableIntStateOf(initialMode) }
    var inputText by remember { mutableStateOf(initialText.orEmpty()) }
    var selectedTask by remember { mutableStateOf(AiWritingTask.FIX_GRAMMAR) }

    LaunchedEffect(initialText) {
        if (!initialText.isNullOrBlank()) {
            inputText = initialText
            mode = 0
        }
    }
    LaunchedEffect(initialMode) {
        mode = initialMode
    }

    ObsidianEmeraldBackground(modifier = Modifier.fillMaxSize(), glowStrength = 0.65f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "AI Studio",
                    style = MaterialTheme.typography.headlineLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Grammar fix, rewriting, Bangla ↔ English translation, and live voice typing.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }

            // Segmented mode toggle
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, HairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf("AI Writer", "Voice Typing").forEachIndexed { idx, label ->
                            val selected = mode == idx
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MintTeal else androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { mode = idx }
                                    .testTag(if (idx == 0) "ai_tab_writer" else "ai_tab_voice")
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) OnMintTeal else TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (mode == 0) {
                item {
                    MintCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Your text",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (inputText.isNotBlank()) {
                                    TextButton(onClick = { inputText = ""; aiViewModel.clear() }) {
                                        Text("Clear", color = TextSecondary)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        "Write or paste Bangla / English text here...",
                                        color = TextTertiary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ai_input_field"),
                                minLines = 4,
                                maxLines = 8,
                                shape = RoundedCornerShape(14.dp),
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
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = "Choose action",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AiWritingTask.entries.forEach { task ->
                                    val active = selectedTask == task
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (active) MintTealContainer else SurfaceCardElevated,
                                        border = BorderStroke(
                                            1.dp,
                                            if (active) MintTeal else HairlineBorder
                                        ),
                                        modifier = Modifier.clickable { selectedTask = task }
                                    ) {
                                        Text(
                                            text = task.shortLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = BanglaFont),
                                            color = if (active) MintTeal else TextPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            PrimaryMintButton(
                                text = "Run ${selectedTask.label}",
                                icon = Icons.Rounded.AutoAwesome,
                                loading = aiState is AiUiState.Loading,
                                onClick = {
                                    aiViewModel.runTask(inputText, selectedTask) {
                                        onAiTaskCompleted()
                                    }
                                },
                                testTag = "ai_run_button"
                            )
                        }
                    }
                }

                // AI Output / Streaming / Error Card
                item {
                    when (val state = aiState) {
                        AiUiState.Idle -> Unit
                        AiUiState.Loading -> {
                            MintCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        color = MintTeal,
                                        strokeWidth = 2.5.dp
                                    )
                                    Text(
                                        "Thinking with Smart AI...",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        is AiUiState.Streaming -> {
                            AiResultCard(
                                title = "Generating...",
                                text = state.text,
                                showActions = false,
                                isSignedIn = isSignedIn,
                                onCopy = {},
                                onUseAsInput = {},
                                onSave = {}
                            )
                        }
                        is AiUiState.Success -> {
                            AiResultCard(
                                title = state.task.label,
                                text = state.text,
                                showActions = true,
                                isSignedIn = isSignedIn,
                                onCopy = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("AI Result", state.text))
                                    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                },
                                onUseAsInput = { inputText = state.text },
                                onSave = {
                                    onSaveNote(state.task.label, state.text, NoteCategory.AI)
                                }
                            )
                        }
                        is AiUiState.Error -> {
                            MintCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = DangerRed.copy(alpha = 0.55f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "Could not complete AI request",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DangerRed
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = state.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    VoiceTypingPanel(
                        voiceLanguage = voiceLanguage,
                        isSignedIn = isSignedIn,
                        onLanguageChange = onVoiceLanguageChange,
                        onSendToAi = { transcript ->
                            inputText = transcript
                            mode = 0
                            selectedTask = AiWritingTask.POLISH_VOICE
                            aiViewModel.runTask(transcript, AiWritingTask.POLISH_VOICE) {
                                onAiTaskCompleted()
                            }
                        },
                        onSaveTranscript = { transcript ->
                            onSaveNote("Voice Note", transcript, NoteCategory.VOICE)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun AiResultCard(
    title: String,
    text: String,
    showActions: Boolean,
    isSignedIn: Boolean,
    onCopy: () -> Unit,
    onUseAsInput: () -> Unit,
    onSave: () -> Unit
) {
    MintCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = MintTeal.copy(alpha = 0.55f)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = MintTeal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MintTeal
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = BanglaFont),
                color = TextPrimary
            )
            if (showActions) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintTeal,
                        modifier = Modifier.clickable(onClick = onCopy)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ContentCopy, null, tint = OnMintTeal, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy", style = MaterialTheme.typography.labelLarge, color = OnMintTeal)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCardElevated,
                        border = BorderStroke(1.dp, HairlineBorder),
                        modifier = Modifier.clickable(onClick = onUseAsInput)
                    ) {
                        Text(
                            "Replace",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                        )
                    }
                    if (isSignedIn) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCardElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.clickable(onClick = onSave)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, null, tint = MintTeal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Save", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceTypingPanel(
    voiceLanguage: KeyboardLanguage,
    isSignedIn: Boolean,
    onLanguageChange: (KeyboardLanguage) -> Unit,
    onSendToAi: (String) -> Unit,
    onSaveTranscript: (String) -> Unit
) {
    val context = LocalContext.current
    var transcript by remember { mutableStateOf("") }
    var partialText by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                recognizer?.destroy()
            } catch (_: Exception) {
            }
        }
    }

    fun beginListening() {
        errorMsg = null
        if (recognizer == null) {
            errorMsg = "Android Speech Recognition service is not available on this device/emulator."
            return
        }
        val langTag = if (voiceLanguage == KeyboardLanguage.BANGLA) "bn-BD" else "en-US"
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { isListening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { isListening = false }
            override fun onError(error: Int) {
                isListening = false
                errorMsg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Didn't catch that. Tap the mic and try again."
                    SpeechRecognizer.ERROR_NETWORK -> "Network needed for speech recognition."
                    SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                    else -> "Voice input stopped (code $error)."
                }
            }
            override fun onResults(results: Bundle?) {
                val match = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (!match.isNullOrBlank()) {
                    transcript = if (transcript.isBlank()) match else "$transcript $match"
                }
                partialText = ""
                isListening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialText = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            isListening = false
            errorMsg = e.localizedMessage ?: "Failed to start voice recognition."
        }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) beginListening() else errorMsg = "Microphone permission is required for voice typing."
    }

    val pulse = rememberInfiniteTransition(label = "micPulse")
    val scale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening) 1.12f else 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "scale"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Language picker
        MintCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyboardLanguage.entries.forEach { lang ->
                    val active = voiceLanguage == lang
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MintTealContainer else SurfaceCardElevated,
                        border = BorderStroke(1.dp, if (active) MintTeal else HairlineBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onLanguageChange(lang) }
                    ) {
                        Text(
                            text = "${lang.nativeLabel} (${lang.label})",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = BanglaFont),
                            color = if (active) MintTeal else TextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Big mic capture card
        MintCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 28.dp, horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(if (isListening) DangerRed else MintTeal)
                        .border(4.dp, if (isListening) DangerRed.copy(0.25f) else MintTeal.copy(0.25f), CircleShape)
                        .clickable {
                            if (isListening) {
                                recognizer?.stopListening()
                                isListening = false
                            } else if (!hasMicPermission) {
                                permLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            } else {
                                beginListening()
                            }
                        }
                        .testTag("voice_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isListening) "Stop listening" else "Start voice typing",
                        tint = OnMintTeal,
                        modifier = Modifier.size(40.dp)
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (isListening) {
                        if (voiceLanguage == KeyboardLanguage.BANGLA) "শুনছি... বাংলায় বলুন" else "Listening... Speak now"
                    } else {
                        "Tap to speak in ${voiceLanguage.label}"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = BanglaFont),
                    color = TextPrimary
                )
                if (partialText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = partialText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = BanglaFont),
                        color = MintTeal,
                        textAlign = TextAlign.Center
                    )
                }
                if (!errorMsg.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        color = DangerRed,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Transcript card
        MintCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Transcript", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    placeholder = { Text("Spoken text appears here. You can also edit it directly.", color = TextTertiary) },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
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
                if (transcript.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintTeal,
                            modifier = Modifier.clickable { onSendToAi(transcript) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, tint = OnMintTeal, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Polish with AI", style = MaterialTheme.typography.labelLarge, color = OnMintTeal)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SurfaceCardElevated,
                            border = BorderStroke(1.dp, HairlineBorder),
                            modifier = Modifier.clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Voice Transcript", transcript))
                                Toast.makeText(context, "Copied transcript", Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text("Copy", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                        }
                        if (isSignedIn) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceCardElevated,
                                border = BorderStroke(1.dp, HairlineBorder),
                                modifier = Modifier.clickable { onSaveTranscript(transcript) }
                            ) {
                                Text("Save", style = MaterialTheme.typography.labelLarge, color = TextPrimary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
