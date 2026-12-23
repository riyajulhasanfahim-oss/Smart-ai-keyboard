package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.AiWritingViewModel
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.remote.CloudRepository
import com.example.data.remote.NoteCategory
import com.example.data.remote.PairedDevice
import com.example.data.remote.PcMessage
import com.example.data.remote.UserProfile
import com.example.data.remote.WritingNote
import com.example.firebase.configureAppCheck
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.ClipboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KeyboardSettingsScreen
import com.example.ui.screens.OnboardingFlow
import com.example.ui.screens.PcConnectScreen
import com.example.ui.theme.MintTeal
import com.example.ui.theme.MintTealContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SmartAiKeyboardTheme
import com.example.ui.theme.SurfaceNav
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AppViewModel
import com.example.viewmodel.CloudAccountViewModel
import com.example.viewmodel.CloudUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private enum class MainTab(val label: String, val tag: String) {
    HOME("Home", "tab_home"),
    AI_STUDIO("AI Studio", "tab_ai"),
    PC("PC", "tab_pc"),
    ACCOUNT("Account", "tab_account")
}

private enum class SubScreen { NONE, SETTINGS, CLIPBOARD }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI/ViewModels
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge layout
        enableEdgeToEdge()

        val initialTarget = intent?.getStringExtra("target_route")

        setContent {
            SmartAiKeyboardTheme {
                SmartAiAppRoot(initialTargetRoute = initialTarget)
            }
        }
    }
}

@Composable
private fun SmartAiAppRoot(initialTargetRoute: String?) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember { CredentialManager.create(context) }

    val appViewModel: AppViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AppViewModel(context.applicationContext) }
        }
    )
    val aiViewModel: AiWritingViewModel = viewModel()

    val settings by appViewModel.settings.collectAsStateWithLifecycle()
    val keyboardStatus by appViewModel.keyboardStatus.collectAsStateWithLifecycle()
    val clipboardItems by appViewModel.clipboardItems.collectAsStateWithLifecycle()
    val banner by appViewModel.feedbackBanner.collectAsStateWithLifecycle()

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf(SubScreen.NONE) }
    var aiInitialMode by remember { mutableIntStateOf(0) }
    var aiInitialText by remember { mutableStateOf<String?>(null) }

    // Listen for Firebase Auth state changes
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    // Attempt silent auto sign-in once on startup if onboarding was already done
    LaunchedEffect(Unit) {
        if (settings.onboardingCompleted && Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {}
            )
        }
    }

    // Refresh real Android IME activation state whenever user returns from System Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                appViewModel.refreshKeyboardStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Deep-route from IME toolbar shortcuts (Settings, Clipboard, AI Writer, Voice)
    LaunchedEffect(initialTargetRoute) {
        when (initialTargetRoute) {
            "settings" -> {
                appViewModel.setOnboardingCompleted(true)
                subScreen = SubScreen.SETTINGS
            }
            "clipboard" -> {
                appViewModel.setOnboardingCompleted(true)
                subScreen = SubScreen.CLIPBOARD
            }
            "ai_writer" -> {
                appViewModel.setOnboardingCompleted(true)
                aiInitialMode = 0
                activeTab = MainTab.AI_STUDIO
                subScreen = SubScreen.NONE
            }
            "voice" -> {
                appViewModel.setOnboardingCompleted(true)
                aiInitialMode = 1
                activeTab = MainTab.AI_STUDIO
                subScreen = SubScreen.NONE
            }
        }
    }

    LaunchedEffect(banner) {
        banner?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            appViewModel.clearMessage()
        }
    }

    val startGoogleSignIn: () -> Unit = {
        authError = null
        isSigningIn = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = {
                isSigningIn = false
                currentUser = Firebase.auth.currentUser
                appViewModel.showMessage("Signed in with Google")
            },
            onAuthError = { msg ->
                isSigningIn = false
                authError = msg
            },
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    if (!settings.onboardingCompleted) {
        OnboardingFlow(
            settings = settings,
            keyboardStatus = keyboardStatus,
            isSigningIn = isSigningIn,
            authError = authError,
            onGoogleSignIn = startGoogleSignIn,
            onPrivacyAccepted = appViewModel::setPrivacyAccepted,
            onToggleLanguage = appViewModel::toggleLanguageEnabled,
            onRefreshStatus = appViewModel::refreshKeyboardStatus,
            onComplete = { appViewModel.setOnboardingCompleted(true) }
        )
        return
    }

    // Wrap authenticated Firestore ViewModel strictly inside key(uid)
    val signedInUser = currentUser
    if (signedInUser != null) {
        key(signedInUser.uid) {
            val cloudViewModel: CloudAccountViewModel = viewModel(
                key = signedInUser.uid,
                factory = viewModelFactory {
                    initializer {
                        CloudAccountViewModel(
                            uid = signedInUser.uid,
                            displayName = signedInUser.displayName ?: "Smart AI User",
                            email = signedInUser.email,
                            prefs = appViewModel.prefs,
                            repo = CloudRepository(context.applicationContext)
                        )
                    }
                }
            )
            val profileState by cloudViewModel.profileState.collectAsStateWithLifecycle()
            val notesState by cloudViewModel.notesState.collectAsStateWithLifecycle()
            val devicesState by cloudViewModel.devicesState.collectAsStateWithLifecycle()
            val messagesState by cloudViewModel.pcMessagesState.collectAsStateWithLifecycle()
            val actionStatus by cloudViewModel.actionStatus.collectAsStateWithLifecycle()

            LaunchedEffect(actionStatus) {
                actionStatus?.let {
                    Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
                    cloudViewModel.clearStatus()
                }
            }

            MainAppScaffold(
                appViewModel = appViewModel,
                aiViewModel = aiViewModel,
                settings = settings,
                keyboardStatus = keyboardStatus,
                clipboardItems = clipboardItems,
                isSignedIn = true,
                userDisplayName = signedInUser.displayName,
                userEmail = signedInUser.email,
                profile = (profileState as? CloudUiState.Success)?.data,
                notes = (notesState as? CloudUiState.Success)?.data.orEmpty(),
                pairedDevices = (devicesState as? CloudUiState.Success)?.data.orEmpty(),
                pcMessages = (messagesState as? CloudUiState.Success)?.data.orEmpty(),
                isSigningIn = isSigningIn,
                authError = authError,
                activeTab = activeTab,
                subScreen = subScreen,
                aiInitialMode = aiInitialMode,
                aiInitialText = aiInitialText,
                onSelectTab = { activeTab = it; subScreen = SubScreen.NONE },
                onSetSubScreen = { subScreen = it },
                onOpenAi = { mode, text ->
                    aiInitialMode = mode
                    aiInitialText = text
                    activeTab = MainTab.AI_STUDIO
                    subScreen = SubScreen.NONE
                },
                onGoogleSignIn = startGoogleSignIn,
                onSignOut = {
                    signOutUser(credentialManager, scope) {
                        currentUser = null
                        appViewModel.showMessage("Signed out")
                    }
                },
                onUpdateProfile = { phone, prof -> cloudViewModel.updateProfileDetails(phone, prof) },
                onSaveNote = { title, content, cat -> cloudViewModel.saveNote(title, content, cat) },
                onAiTaskDone = {
                    appViewModel.incrementLocalAiTask()
                    cloudViewModel.incrementAiUsage()
                },
                onPairDevice = { name, token -> cloudViewModel.pairDevice(name, token) },
                onRemoveDevice = { id -> cloudViewModel.removeDevice(id) },
                onSendPcMessage = { name, text -> cloudViewModel.sendPcMessage(name, text) },
                onDeleteCloudData = {
                    cloudViewModel.deleteAllCloudData {
                        signOutUser(credentialManager, scope) {
                            currentUser = null
                            appViewModel.showMessage("Account data deleted")
                        }
                    }
                }
            )
        }
    } else {
        MainAppScaffold(
            appViewModel = appViewModel,
            aiViewModel = aiViewModel,
            settings = settings,
            keyboardStatus = keyboardStatus,
            clipboardItems = clipboardItems,
            isSignedIn = false,
            userDisplayName = null,
            userEmail = null,
            profile = null,
            notes = emptyList(),
            pairedDevices = emptyList(),
            pcMessages = emptyList(),
            isSigningIn = isSigningIn,
            authError = authError,
            activeTab = activeTab,
            subScreen = subScreen,
            aiInitialMode = aiInitialMode,
            aiInitialText = aiInitialText,
            onSelectTab = { activeTab = it; subScreen = SubScreen.NONE },
            onSetSubScreen = { subScreen = it },
            onOpenAi = { mode, text ->
                aiInitialMode = mode
                aiInitialText = text
                activeTab = MainTab.AI_STUDIO
                subScreen = SubScreen.NONE
            },
            onGoogleSignIn = startGoogleSignIn,
            onSignOut = {},
            onUpdateProfile = { _, _ -> },
            onSaveNote = { _, _, _ -> appViewModel.showMessage("Sign in to save notes") },
            onAiTaskDone = { appViewModel.incrementLocalAiTask() },
            onPairDevice = { _, _ -> },
            onRemoveDevice = {},
            onSendPcMessage = { _, _ -> },
            onDeleteCloudData = {}
        )
    }
}

@Composable
private fun MainAppScaffold(
    appViewModel: AppViewModel,
    aiViewModel: AiWritingViewModel,
    settings: com.example.settings.KeyboardSettings,
    keyboardStatus: com.example.keyboard.KeyboardActivationStatus,
    clipboardItems: List<com.example.data.local.ClipboardItem>,
    isSignedIn: Boolean,
    userDisplayName: String?,
    userEmail: String?,
    profile: UserProfile?,
    notes: List<WritingNote>,
    pairedDevices: List<PairedDevice>,
    pcMessages: List<PcMessage>,
    isSigningIn: Boolean,
    authError: String?,
    activeTab: MainTab,
    subScreen: SubScreen,
    aiInitialMode: Int,
    aiInitialText: String?,
    onSelectTab: (MainTab) -> Unit,
    onSetSubScreen: (SubScreen) -> Unit,
    onOpenAi: (mode: Int, text: String?) -> Unit,
    onGoogleSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onSaveNote: (String, String, NoteCategory) -> Unit,
    onAiTaskDone: () -> Unit,
    onPairDevice: (String, String) -> Unit,
    onRemoveDevice: (String) -> Unit,
    onSendPcMessage: (String, String) -> Unit,
    onDeleteCloudData: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (subScreen == SubScreen.NONE) {
                NavigationBar(
                    containerColor = SurfaceNav,
                    tonalElevation = 0.dp,
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = activeTab == tab
                        val icon = when (tab) {
                            MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                            MainTab.AI_STUDIO -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
                            MainTab.PC -> if (selected) Icons.Rounded.DesktopWindows else Icons.Outlined.DesktopWindows
                            MainTab.ACCOUNT -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.tag),
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MintTeal,
                                selectedTextColor = MintTeal,
                                indicatorColor = MintTealContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.statusBars)
                .then(
                    if (subScreen != SubScreen.NONE) {
                        Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    } else {
                        Modifier
                    }
                )
        ) {
            when (subScreen) {
                SubScreen.SETTINGS -> KeyboardSettingsScreen(
                    settings = settings,
                    keyboardStatus = keyboardStatus,
                    onBack = { onSetSubScreen(SubScreen.NONE) },
                    onSelectTheme = appViewModel::setTheme,
                    onSelectBanglaLayout = appViewModel::setBanglaLayout,
                    onSelectDefaultLanguage = appViewModel::setDefaultLanguage,
                    onToggleVibrate = appViewModel::setVibrate,
                    onToggleSound = appViewModel::setSound,
                    onToggleNumberRow = appViewModel::setShowNumberRow,
                    onToggleAutoCap = appViewModel::setAutoCap,
                    onToggleClipboard = appViewModel::setClipboardEnabled,
                    onHeightScaleChange = appViewModel::setKeyHeightScale
                )
                SubScreen.CLIPBOARD -> ClipboardScreen(
                    enabled = settings.clipboardEnabled,
                    items = clipboardItems,
                    onBack = { onSetSubScreen(SubScreen.NONE) },
                    onToggleEnabled = appViewModel::setClipboardEnabled,
                    onAddManual = appViewModel::addClipManually,
                    onTogglePin = appViewModel::toggleClipPin,
                    onDelete = appViewModel::deleteClip,
                    onClearUnpinned = appViewModel::clearUnpinnedClips,
                    onClearAll = appViewModel::clearAllClips
                )
                SubScreen.NONE -> when (activeTab) {
                    MainTab.HOME -> HomeScreen(
                        settings = settings,
                        keyboardStatus = keyboardStatus,
                        isSignedIn = isSignedIn,
                        userDisplayName = userDisplayName,
                        profile = profile,
                        notes = notes,
                        isSigningIn = isSigningIn,
                        authError = authError,
                        onGoogleSignIn = onGoogleSignIn,
                        onOpenAiWriter = { text -> onOpenAi(0, text) },
                        onOpenVoiceTyping = { onOpenAi(1, null) },
                        onOpenPcConnect = { onSelectTab(MainTab.PC) },
                        onOpenSettings = { onSetSubScreen(SubScreen.SETTINGS) },
                        onOpenClipboard = { onSetSubScreen(SubScreen.CLIPBOARD) },
                        onQuickSendToPc = { msg ->
                            val target = pairedDevices.firstOrNull()?.deviceName ?: "Paired PC"
                            onSendPcMessage(target, msg)
                        }
                    )
                    MainTab.AI_STUDIO -> AiStudioScreen(
                        aiViewModel = aiViewModel,
                        initialMode = aiInitialMode,
                        initialText = aiInitialText,
                        voiceLanguage = settings.voiceLanguage,
                        isSignedIn = isSignedIn,
                        onVoiceLanguageChange = appViewModel::setVoiceLanguage,
                        onAiTaskCompleted = onAiTaskDone,
                        onSaveNote = onSaveNote
                    )
                    MainTab.PC -> PcConnectScreen(
                        isSignedIn = isSignedIn,
                        isSigningIn = isSigningIn,
                        authError = authError,
                        pairedDevices = pairedDevices,
                        messages = pcMessages,
                        onGoogleSignIn = onGoogleSignIn,
                        onPairDevice = onPairDevice,
                        onRemoveDevice = onRemoveDevice,
                        onSendMessage = onSendPcMessage
                    )
                    MainTab.ACCOUNT -> AccountScreen(
                        settings = settings,
                        isSignedIn = isSignedIn,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        profile = profile,
                        isSigningIn = isSigningIn,
                        authError = authError,
                        onGoogleSignIn = onGoogleSignIn,
                        onSignOut = onSignOut,
                        onUpdateProfileDetails = onUpdateProfile,
                        onDeleteAccountData = onDeleteCloudData,
                        onOpenKeyboardSettings = { onSetSubScreen(SubScreen.SETTINGS) },
                        onOpenClipboard = { onSetSubScreen(SubScreen.CLIPBOARD) },
                        onOpenVoiceTyping = { onOpenAi(1, null) }
                    )
                }
            }
        }
    }
}
