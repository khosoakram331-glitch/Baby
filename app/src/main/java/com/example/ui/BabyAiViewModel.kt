package com.example.ui

import android.app.Application
import android.net.Uri
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AiBrainRepository
import com.example.core.DefaultAiBrainRepository
import com.example.core.DeviceDiagnostics
import com.example.core.GeneratedMediaItem
import com.example.core.GgufModelInfo
import com.example.core.GgufModelManager
import com.example.core.InstalledAppInfo
import com.example.core.LanguageDetector
import com.example.core.LlamaCppBridge
import com.example.core.LocalOfflineBrain
import com.example.core.ModelImportResult
import com.example.core.NetworkMonitor
import com.example.core.NetworkStatus
import com.example.core.OfflineMediaStudio
import com.example.core.PhoneActionController
import com.example.core.StudioArtStyle
import com.example.core.TtsVoiceOption
import com.example.core.VoiceEngine
import com.example.data.db.AppThemeMode
import com.example.data.db.AssistantLanguage
import com.example.data.db.BabyAiDatabase
import com.example.data.db.BabyAiPreferences
import com.example.data.db.BabyAiRepository
import com.example.data.db.ChatMessageEntity
import com.example.data.db.ConversationEntity
import com.example.data.db.NetworkModePreference
import com.example.data.db.ReminderEntity
import com.example.data.db.SettingsDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HOME, CHAT, STUDIO, HISTORY, TOOLS, SETTINGS
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class BabyAiViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BabyAiDatabase.getInstance(application)
    private val repo = BabyAiRepository(db.babyAiDao())
    private val settingsStore = SettingsDataStore(application)
    val modelManager = GgufModelManager(application)
    val phoneActions = PhoneActionController(application)
    val voiceEngine = VoiceEngine(application)
    val mediaStudio = OfflineMediaStudio(application)
    private val networkMonitor = NetworkMonitor(application)
    private val aiRepository: AiBrainRepository = DefaultAiBrainRepository(
        LocalOfflineBrain(phoneActions, modelManager)
    )

    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isImportingModel = MutableStateFlow(false)
    val isImportingModel: StateFlow<Boolean> = _isImportingModel.asStateFlow()

    private val _importedModel = MutableStateFlow<GgufModelInfo?>(null)
    val importedModel: StateFlow<GgufModelInfo?> = _importedModel.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _diagnostics = MutableStateFlow(phoneActions.getDeviceDiagnostics())
    val diagnostics: StateFlow<DeviceDiagnostics> = _diagnostics.asStateFlow()

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _studioPromptInitial = MutableStateFlow("")
    val studioPromptInitial: StateFlow<String> = _studioPromptInitial.asStateFlow()

    private val _studioCreations = MutableStateFlow<List<GeneratedMediaItem>>(emptyList())
    val studioCreations: StateFlow<List<GeneratedMediaItem>> = _studioCreations.asStateFlow()

    private val _selectedStudioPreview = MutableStateFlow<GeneratedMediaItem?>(null)
    val selectedStudioPreview: StateFlow<GeneratedMediaItem?> = _selectedStudioPreview.asStateFlow()

    private val _isGeneratingMedia = MutableStateFlow(false)
    val isGeneratingMedia: StateFlow<Boolean> = _isGeneratingMedia.asStateFlow()

    private val _mediaProgress = MutableStateFlow(0f)
    val mediaProgress: StateFlow<Float> = _mediaProgress.asStateFlow()

    val isNativeLlamaLoaded: Boolean = LlamaCppBridge.isNativeLibraryLoaded

    val preferences: StateFlow<BabyAiPreferences> = settingsStore.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BabyAiPreferences())

    val conversations: StateFlow<List<ConversationEntity>> = repo.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = repo.reminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalMessageCount: StateFlow<Int> = repo.totalMessageCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val activeMessages: StateFlow<List<ChatMessageEntity>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId == null) flowOf(emptyList()) else repo.observeMessages(convId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val networkStatus: StateFlow<NetworkStatus> = networkMonitor.status
    val ttsReady: StateFlow<Boolean> = voiceEngine.ttsReady
    val availableVoices: StateFlow<List<TtsVoiceOption>> = voiceEngine.availableVoices
    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val speakingMessageId: StateFlow<Long?> = voiceEngine.speakingMessageId
    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val partialTranscript: StateFlow<String> = voiceEngine.partialTranscript
    val voiceRmsDb: StateFlow<Float> = voiceEngine.voiceRmsDb
    val voiceError: StateFlow<String?> = voiceEngine.voiceError
    val hasOfflineUrduVoice: StateFlow<Boolean> = voiceEngine.hasOfflineVoiceForUrdu

    init {
        viewModelScope.launch {
            val prefs = settingsStore.preferences.first()
            if (prefs.activeGgufPath.isNotBlank()) {
                val info = modelManager.inspectExistingModel(prefs.activeGgufPath)
                if (info != null) {
                    _importedModel.value = info
                } else {
                    settingsStore.clearActiveGguf()
                }
            }
            val diag = phoneActions.getDeviceDiagnostics()
            _diagnostics.value = diag
            if (diag.isLowRamDevice && !prefs.lowEndOptimization) {
                settingsStore.setLowEndOptimization(true)
            }
            loadInstalledApps()
            _studioCreations.value = mediaStudio.loadSavedCreations()
        }
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
        if (screen == AppScreen.TOOLS) {
            refreshDiagnostics()
            if (_installedApps.value.isEmpty()) loadInstalledApps()
        } else if (screen == AppScreen.SETTINGS) {
            refreshDiagnostics()
            voiceEngine.refreshVoices()
        }
    }

    fun refreshDiagnostics() {
        _diagnostics.value = phoneActions.getDeviceDiagnostics()
        networkMonitor.refresh()
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            _installedApps.value = phoneActions.getLaunchableApps()
        }
    }

    fun openConversation(conversationId: Long) {
        _activeConversationId.value = conversationId
        _currentScreen.value = AppScreen.CHAT
    }

    fun startNewChat() {
        _activeConversationId.value = null
        _currentScreen.value = AppScreen.CHAT
    }

    fun sendMessage(rawText: String, navigateToChat: Boolean = false) {
        val text = rawText.trim()
        if (text.isBlank()) return

        if (navigateToChat) _currentScreen.value = AppScreen.CHAT

        viewModelScope.launch {
            val prefs = preferences.value
            val detectedLang = LanguageDetector.detect(text, prefs.language)
            val net = networkStatus.value
            val modeLabel = if (net.isConnected && prefs.networkMode == NetworkModePreference.ONLINE_PREFERRED) {
                "Online (Setup needed)"
            } else {
                "Offline Brain"
            }

            val convId = _activeConversationId.value ?: withContext(Dispatchers.IO) {
                repo.createConversation(
                    title = text.take(48),
                    languageCode = detectedLang,
                    modeLabel = modeLabel
                )
            }.also { _activeConversationId.value = it }

            val recentHistory = withContext(Dispatchers.IO) {
                repo.getRecentMessages(convId, limit = if (prefs.lowEndOptimization) 6 else 12)
            }

            withContext(Dispatchers.IO) {
                repo.addMessage(
                    conversationId = convId,
                    role = "user",
                    content = text,
                    languageCode = detectedLang,
                    engineTag = "You"
                )
            }

            _isThinking.value = true
            try {
                val reply = aiRepository.generateReply(
                    userText = text,
                    languageCode = detectedLang,
                    history = recentHistory,
                    rememberedUserName = prefs.userName,
                    activeGgufName = prefs.activeGgufName,
                    activeGgufPath = prefs.activeGgufPath,
                    networkMode = prefs.networkMode,
                    isInternetConnected = net.isConnected
                )

                reply.rememberedName?.let { settingsStore.setUserName(it) }
                reply.createdReminder?.let { (title, note, dueAt) ->
                    withContext(Dispatchers.IO) {
                        repo.addReminder(title, note, dueAt)
                    }
                }

                val assistantMsgId = withContext(Dispatchers.IO) {
                    repo.addMessage(
                        conversationId = convId,
                        role = "assistant",
                        content = reply.text,
                        languageCode = reply.languageCode,
                        engineTag = reply.engineTag,
                        actionLabel = reply.actionLabel,
                        isNotice = reply.isNotice
                    )
                }

                if (prefs.autoSpeakReplies || reply.speakTextOverride != null) {
                    speakText(
                        text = reply.speakTextOverride ?: reply.text,
                        languageCode = reply.languageCode,
                        messageId = assistantMsgId
                    )
                }

                // Trigger offline photo/video studio automatically when asked in chat
                reply.studioPhotoPrompt?.let { prompt ->
                    _studioPromptInitial.value = prompt
                    _currentScreen.value = AppScreen.STUDIO
                    generateOfflinePhoto(prompt, "", StudioArtStyle.NEON_CYBER)
                }
                reply.studioVideoPrompt?.let { prompt ->
                    _studioPromptInitial.value = prompt
                    _currentScreen.value = AppScreen.STUDIO
                    generateOfflineVideo(prompt, "", StudioArtStyle.NEON_CYBER, true, 4, null)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.IO) {
                    repo.addMessage(
                        conversationId = convId,
                        role = "assistant",
                        content = "Sorry, something went wrong locally: ${e.localizedMessage ?: "unexpected error"}. Please try again.",
                        languageCode = "en",
                        engineTag = "Error",
                        isNotice = true
                    )
                }
            } finally {
                _isThinking.value = false
            }
        }
    }

    fun startVoiceListening(onResultToChat: Boolean = false) {
        val prefs = preferences.value
        val sttLang = when (prefs.language) {
            AssistantLanguage.URDU -> "ur"
            AssistantLanguage.ROMAN_URDU -> "roman_ur"
            else -> "en"
        }
        voiceEngine.startListening(
            languageCode = sttLang,
            preferOffline = prefs.preferOfflineStt
        ) { spoken ->
            sendMessage(spoken, navigateToChat = onResultToChat)
        }
    }

    fun stopVoiceListening() = voiceEngine.stopListening()

    fun speakText(text: String, languageCode: String? = null, messageId: Long? = null) {
        val prefs = preferences.value
        val lang = languageCode ?: LanguageDetector.detect(text, prefs.language)
        voiceEngine.speak(
            text = text,
            languageCode = lang,
            preferredVoiceName = prefs.selectedVoiceName,
            rate = prefs.speechRate,
            pitch = prefs.speechPitch,
            volume = prefs.speechVolume,
            messageId = messageId
        )
    }

    fun stopSpeaking() = voiceEngine.stopSpeaking()

    fun clearVoiceError() = voiceEngine.clearError()

    fun testFemaleVoice() {
        val prefs = preferences.value
        val sample = when (prefs.language) {
            AssistantLanguage.URDU -> "السلام علیکم! میں بیبی اے آئی ہوں، آپ کی آف لائن اسسٹنٹ۔"
            AssistantLanguage.ROMAN_URDU -> "Assalam-o-Alaikum! Main Baby AI hoon, aapki friendly offline personal assistant."
            else -> "Hello! I'm Baby AI, your friendly offline personal assistant. How can I help you today?"
        }
        speakText(sample, if (prefs.language == AssistantLanguage.AUTO) "en" else prefs.language.code)
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteConversation(id)
            if (_activeConversationId.value == id) {
                _activeConversationId.value = null
            }
        }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteAllConversations()
            _activeConversationId.value = null
            _statusBanner.value = "All local chat history deleted."
        }
    }

    fun addReminder(title: String, note: String, dueAtMillis: Long, exportToCalendar: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.addReminder(title, note, dueAtMillis)
            }
            if (exportToCalendar) {
                val res = phoneActions.addCalendarReminder(title, note, dueAtMillis)
                _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Saved locally." }
            } else {
                _statusBanner.value = "Reminder saved locally."
            }
        }
    }

    fun toggleReminder(id: Long, completed: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.toggleReminder(id, completed)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteReminder(id)
        }
    }

    fun clearAllReminders() {
        viewModelScope.launch(Dispatchers.IO) {
            repo.deleteAllReminders()
            _statusBanner.value = "All local reminders cleared."
        }
    }

    fun launchApp(packageName: String, label: String) {
        val res = phoneActions.launchAppByPackage(packageName)
        _statusBanner.value = if (res.isSuccess) "Opening $label…" else res.exceptionOrNull()?.localizedMessage
    }

    fun setAlarm(hour: Int, minute: Int, label: String) {
        val res = phoneActions.setAlarm(hour, minute, label)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Could not open Clock app." }
    }

    fun toggleTorch() {
        val next = !_isTorchOn.value
        val res = phoneActions.setTorch(next)
        if (res.isSuccess) {
            _isTorchOn.value = next
            _statusBanner.value = if (next) "Flashlight ON" else "Flashlight OFF"
        } else {
            _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable."
        }
    }

    fun setTimer(seconds: Int, label: String) {
        val res = phoneActions.setTimer(seconds, label)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Timer unavailable." }
    }

    fun openCamera() {
        val res = phoneActions.openCamera()
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Camera unavailable." }
    }

    fun openDialer() {
        val res = phoneActions.openDialer("")
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Dialer unavailable." }
    }

    fun openSms() {
        val res = phoneActions.openSmsComposer("", "")
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Messages unavailable." }
    }

    fun selectStudioPreview(item: GeneratedMediaItem?) {
        _selectedStudioPreview.value = item
    }

    fun generateOfflinePhoto(prompt: String, caption: String, style: StudioArtStyle) {
        if (_isGeneratingMedia.value) return
        viewModelScope.launch {
            _isGeneratingMedia.value = true
            _mediaProgress.value = 0.25f
            val res = mediaStudio.generatePhoto(prompt, caption, style)
            _mediaProgress.value = 1f
            _isGeneratingMedia.value = false
            res.onSuccess { item ->
                _studioCreations.value = listOf(item) + _studioCreations.value.filterNot { it.id == item.id }
                _selectedStudioPreview.value = item
                _statusBanner.value = "Free offline photo ready! Tap Save or Share."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Photo generation failed."
            }
        }
    }

    fun generateOfflineVideo(
        prompt: String,
        caption: String,
        style: StudioArtStyle,
        verticalReel: Boolean,
        durationSec: Int,
        photoUri: Uri?
    ) {
        if (_isGeneratingMedia.value) return
        viewModelScope.launch {
            _isGeneratingMedia.value = true
            _mediaProgress.value = 0.05f
            val res = mediaStudio.generateVideo(
                prompt = prompt,
                caption = caption,
                style = style,
                verticalReel = verticalReel,
                durationSeconds = durationSec,
                sourcePhotoUri = photoUri,
                onProgress = { p -> _mediaProgress.value = p }
            )
            _isGeneratingMedia.value = false
            res.onSuccess { item ->
                _studioCreations.value = listOf(item) + _studioCreations.value.filterNot { it.id == item.id }
                _selectedStudioPreview.value = item
                _statusBanner.value = "Free offline MP4 video ready! Tap Save or Share."
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Video encoding failed."
            }
        }
    }

    fun saveStudioItem(item: GeneratedMediaItem) {
        viewModelScope.launch {
            val res = mediaStudio.saveToGallery(item)
            _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Could not save file." }
        }
    }

    fun shareStudioItem(item: GeneratedMediaItem) {
        val res = mediaStudio.shareItem(item)
        if (res.isFailure) {
            _statusBanner.value = res.exceptionOrNull()?.localizedMessage ?: "Share failed."
        }
    }

    fun deleteStudioItem(item: GeneratedMediaItem) {
        viewModelScope.launch {
            mediaStudio.deleteItem(item)
            _studioCreations.value = _studioCreations.value.filterNot { it.id == item.id }
            if (_selectedStudioPreview.value?.id == item.id) {
                _selectedStudioPreview.value = null
            }
            _statusBanner.value = "Deleted local creation."
        }
    }

    fun openSystemSettings(action: String, label: String) {
        val res = phoneActions.openSettings(action, label)
        _statusBanner.value = res.getOrElse { it.localizedMessage ?: "Could not open settings." }
    }

    fun openTtsSettings() = openSystemSettings("com.android.settings.TTS_SETTINGS", "Text-to-Speech")

    fun openVoiceInputSettings() = openSystemSettings(Settings.ACTION_INPUT_METHOD_SETTINGS, "Voice & Keyboard")

    fun importGgufModel(uri: Uri) {
        if (_isImportingModel.value) return
        viewModelScope.launch {
            _isImportingModel.value = true
            when (val result = modelManager.importModel(uri)) {
                is ModelImportResult.Success -> {
                    _importedModel.value = result.info
                    settingsStore.setActiveGguf(result.info.filePath, result.info.fileName)
                    _statusBanner.value = "Verified GGUF v${result.info.formatVersion}: ${result.info.modelName}"
                }
                is ModelImportResult.Failure -> {
                    _statusBanner.value = result.error
                }
            }
            _isImportingModel.value = false
            refreshDiagnostics()
        }
    }

    fun removeImportedModel() {
        viewModelScope.launch {
            val currentPath = preferences.value.activeGgufPath
            modelManager.deleteModel(currentPath)
            settingsStore.clearActiveGguf()
            _importedModel.value = null
            _statusBanner.value = "Local model file removed from app storage."
            refreshDiagnostics()
        }
    }

    fun setLanguage(lang: AssistantLanguage) {
        viewModelScope.launch { settingsStore.setLanguage(lang) }
    }

    fun setNetworkMode(mode: NetworkModePreference) {
        viewModelScope.launch { settingsStore.setNetworkMode(mode) }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { settingsStore.setThemeMode(mode) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setAutoSpeak(enabled) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { settingsStore.setSpeechRate(rate) }
    }

    fun setSpeechPitch(pitch: Float) {
        viewModelScope.launch { settingsStore.setSpeechPitch(pitch) }
    }

    fun setSpeechVolume(volume: Float) {
        viewModelScope.launch { settingsStore.setSpeechVolume(volume) }
    }

    fun setSelectedVoiceName(name: String) {
        viewModelScope.launch { settingsStore.setSelectedVoiceName(name) }
    }

    fun setLowEndOptimization(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setLowEndOptimization(enabled) }
    }

    fun setPreferOfflineStt(enabled: Boolean) {
        viewModelScope.launch { settingsStore.setPreferOfflineStt(enabled) }
    }

    fun dismissBanner() {
        _statusBanner.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
        networkMonitor.unregister()
    }
}
