package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClipboardDatabase
import com.example.data.local.ClipboardItem
import com.example.data.local.ClipboardRepository
import com.example.data.remote.CloudRepository
import com.example.data.remote.NoteCategory
import com.example.data.remote.PairedDevice
import com.example.data.remote.PcMessage
import com.example.data.remote.UserProfile
import com.example.data.remote.WritingNote
import com.example.keyboard.KeyboardActivationStatus
import com.example.keyboard.KeyboardStatusHelper
import com.example.settings.BanglaLayoutType
import com.example.settings.KeyboardLanguage
import com.example.settings.KeyboardPreferences
import com.example.settings.KeyboardSettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudUiState<out T> {
    data object SignedOut : CloudUiState<Nothing>
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

class AppViewModel(
    appContext: Context,
    val prefs: KeyboardPreferences = KeyboardPreferences.getInstance(appContext),
    private val clipboardRepo: ClipboardRepository = ClipboardRepository(
        ClipboardDatabase.getInstance(appContext).clipboardDao()
    )
) : ViewModel() {

    private val context = appContext.applicationContext

    val settings: StateFlow<KeyboardSettings> = prefs.settings

    val clipboardItems: StateFlow<List<ClipboardItem>> = clipboardRepo.items
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _keyboardStatus = MutableStateFlow(KeyboardStatusHelper.checkStatus(context))
    val keyboardStatus: StateFlow<KeyboardActivationStatus> = _keyboardStatus.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    fun refreshKeyboardStatus() {
        _keyboardStatus.value = KeyboardStatusHelper.checkStatus(context)
    }

    fun showMessage(msg: String) {
        _feedbackBanner.value = msg
    }

    fun clearMessage() {
        _feedbackBanner.value = null
    }

    fun setTheme(id: String) = prefs.setThemeId(id)
    fun setBanglaLayout(layout: BanglaLayoutType) = prefs.setBanglaLayout(layout)
    fun setDefaultLanguage(lang: KeyboardLanguage) = prefs.setDefaultLanguage(lang)
    fun setVoiceLanguage(lang: KeyboardLanguage) = prefs.setVoiceLanguage(lang)
    fun setVibrate(enabled: Boolean) = prefs.setVibrateOnKey(enabled)
    fun setSound(enabled: Boolean) = prefs.setSoundOnKey(enabled)
    fun setShowNumberRow(enabled: Boolean) = prefs.setShowNumberRow(enabled)
    fun setAutoCap(enabled: Boolean) = prefs.setAutoCapitalize(enabled)
    fun setClipboardEnabled(enabled: Boolean) = prefs.setClipboardEnabled(enabled)
    fun setKeyHeightScale(scale: Float) = prefs.setKeyHeightScale(scale)
    fun setOnboardingCompleted(done: Boolean) = prefs.setOnboardingCompleted(done)
    fun setPrivacyAccepted(accepted: Boolean) = prefs.setPrivacyAccepted(accepted)
    fun toggleLanguageEnabled(code: String) = prefs.toggleLanguageEnabled(code)
    fun incrementLocalAiTask() = prefs.incrementAiTaskCount()

    fun addClipManually(text: String) {
        viewModelScope.launch {
            clipboardRepo.recordClip(text)
            showMessage("Saved to local clipboard")
        }
    }

    fun toggleClipPin(item: ClipboardItem) {
        viewModelScope.launch { clipboardRepo.togglePin(item) }
    }

    fun deleteClip(id: Long) {
        viewModelScope.launch { clipboardRepo.delete(id) }
    }

    fun clearUnpinnedClips() {
        viewModelScope.launch {
            clipboardRepo.clearUnpinned()
            showMessage("Unpinned clipboard items cleared")
        }
    }

    fun clearAllClips() {
        viewModelScope.launch {
            clipboardRepo.clearAll()
            showMessage("All clipboard history cleared")
        }
    }
}

/**
 * Auth-scoped ViewModel instantiated ONLY inside `key(uid)` when a user is signed in.
 */
class CloudAccountViewModel(
    private val uid: String,
    private val displayName: String,
    private val email: String?,
    private val prefs: KeyboardPreferences,
    private val repo: CloudRepository
) : ViewModel() {

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    val profileState: StateFlow<CloudUiState<UserProfile?>> = repo.observeProfile()
        .map<UserProfile?, CloudUiState<UserProfile?>> { CloudUiState.Success(it) }
        .catch { error -> emitOrRethrow(error, "Unable to load profile") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Loading)

    val notesState: StateFlow<CloudUiState<List<WritingNote>>> = repo.observeNotes()
        .map<List<WritingNote>, CloudUiState<List<WritingNote>>> { CloudUiState.Success(it) }
        .catch { error -> emitOrRethrow(error, "Unable to load saved documents") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Loading)

    val devicesState: StateFlow<CloudUiState<List<PairedDevice>>> = repo.observePairedDevices()
        .map<List<PairedDevice>, CloudUiState<List<PairedDevice>>> { CloudUiState.Success(it) }
        .catch { error -> emitOrRethrow(error, "Unable to load paired PCs") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Loading)

    val pcMessagesState: StateFlow<CloudUiState<List<PcMessage>>> = repo.observePcMessages()
        .map<List<PcMessage>, CloudUiState<List<PcMessage>>> { CloudUiState.Success(it) }
        .catch { error -> emitOrRethrow(error, "Unable to load PC messages") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), CloudUiState.Loading)

    init {
        viewModelScope.launch {
            repo.ensureProfile(displayName, email, prefs.snapshot().charactersTypedToday)
        }
    }

    fun clearStatus() {
        _actionStatus.value = null
    }

    fun updateProfileDetails(phone: String, profession: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.updateProfileDetails(phone, profession)
            res.fold(
                onSuccess = {
                    _actionStatus.value = "Profile saved"
                    onDone(true)
                },
                onFailure = { e ->
                    _actionStatus.value = e.localizedMessage ?: "Could not save profile"
                    onDone(false)
                }
            )
        }
    }

    fun saveNote(title: String, content: String, category: NoteCategory, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.saveNote(title, content, category)
            res.fold(
                onSuccess = {
                    _actionStatus.value = "Saved to your documents"
                    onDone(true)
                },
                onFailure = { e ->
                    _actionStatus.value = e.localizedMessage ?: "Could not save document"
                    onDone(false)
                }
            )
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            repo.deleteNote(noteId)
        }
    }

    fun incrementAiUsage() {
        viewModelScope.launch { repo.incrementAiUsage() }
    }

    fun pairDevice(name: String, token: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.pairDevice(name, token)
            res.fold(
                onSuccess = {
                    _actionStatus.value = "PC paired: $name"
                    onDone(true)
                },
                onFailure = { e ->
                    _actionStatus.value = e.localizedMessage ?: "Could not pair PC"
                    onDone(false)
                }
            )
        }
    }

    fun removeDevice(deviceId: String) {
        viewModelScope.launch {
            repo.removePairedDevice(deviceId)
            _actionStatus.value = "PC removed"
        }
    }

    fun sendPcMessage(deviceName: String, text: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repo.sendPcMessage(deviceName, text)
            res.fold(
                onSuccess = {
                    _actionStatus.value = "Sent to $deviceName"
                    onDone(true)
                },
                onFailure = { e ->
                    _actionStatus.value = e.localizedMessage ?: "Failed to send message"
                    onDone(false)
                }
            )
        }
    }

    fun deleteAllCloudData(onComplete: () -> Unit) {
        viewModelScope.launch {
            repo.deleteAccountData()
            onComplete()
        }
    }

    private suspend fun <T> kotlinx.coroutines.flow.FlowCollector<CloudUiState<T>>.emitOrRethrow(
        error: Throwable,
        fallback: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(CloudUiState.Error(rootError.message ?: fallback))
    }
}
