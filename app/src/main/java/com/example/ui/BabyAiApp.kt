package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AuroraBackdrop
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.ToolsScreen
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhite
import kotlinx.coroutines.launch

private data class NavDestination(
    val screen: AppScreen,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavDestination(AppScreen.HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavDestination(AppScreen.CHAT, R.string.nav_chat, Icons.AutoMirrored.Rounded.Chat, Icons.AutoMirrored.Outlined.Chat, "nav_chat"),
    NavDestination(AppScreen.STUDIO, R.string.nav_studio, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_studio"),
    NavDestination(AppScreen.TOOLS, R.string.nav_tools, Icons.Rounded.Build, Icons.Outlined.Build, "nav_tools"),
    NavDestination(AppScreen.SETTINGS, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings"),
)

@Composable
fun BabyAiApp(viewModel: BabyAiViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val networkStatus by viewModel.networkStatus.collectAsStateWithLifecycle()
    val messages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val totalMessageCount by viewModel.totalMessageCount.collectAsStateWithLifecycle()
    val diagnostics by viewModel.diagnostics.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val importedModel by viewModel.importedModel.collectAsStateWithLifecycle()
    val isImportingModel by viewModel.isImportingModel.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val hasOfflineUrduVoice by viewModel.hasOfflineUrduVoice.collectAsStateWithLifecycle()

    val isThinking by viewModel.isThinking.collectAsStateWithLifecycle()
    val isListening by viewModel.isListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val studioPromptInitial by viewModel.studioPromptInitial.collectAsStateWithLifecycle()
    val studioCreations by viewModel.studioCreations.collectAsStateWithLifecycle()
    val selectedStudioPreview by viewModel.selectedStudioPreview.collectAsStateWithLifecycle()
    val isGeneratingMedia by viewModel.isGeneratingMedia.collectAsStateWithLifecycle()
    val mediaProgress by viewModel.mediaProgress.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.speakingMessageId.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val voiceRmsDb by viewModel.voiceRmsDb.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showMicRationale by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            viewModel.startVoiceListening(onResultToChat = currentScreen == AppScreen.CHAT)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Microphone permission denied. You can still type anytime.")
            }
        }
    }

    fun handleMicToggle() {
        if (isListening) {
            viewModel.stopVoiceListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        if (granted) {
            viewModel.startVoiceListening(onResultToChat = currentScreen == AppScreen.CHAT)
        } else {
            showMicRationale = true
        }
    }

    LaunchedEffect(voiceError) {
        voiceError?.let { err ->
            snackbarHostState.showSnackbar(err)
            viewModel.clearVoiceError()
        }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    // Back handling for custom state navigation
    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        viewModel.navigateTo(AppScreen.HOME)
    }

    val latestAssistantReply = remember(messages) {
        messages.lastOrNull { it.role == "assistant" }
    }

    AuroraBackdrop(lowPowerMode = prefs.lowEndOptimization) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            tonalElevation = 0.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentScreen == item.screen
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.screen) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                        ) {
                            navItems.forEach { item ->
                                val selected = currentScreen == item.screen
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.navigateTo(item.screen) },
                                    modifier = Modifier.testTag(item.testTag),
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = stringResource(item.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.tertiary,
                                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        AnimatedContent(
                            targetState = currentScreen,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "screenTransition"
                        ) { screen ->
                            when (screen) {
                                AppScreen.HOME -> HomeScreen(
                                    prefs = prefs,
                                    networkStatus = networkStatus,
                                    isListening = isListening,
                                    isSpeaking = isSpeaking,
                                    isThinking = isThinking,
                                    voiceRmsDb = voiceRmsDb,
                                    partialTranscript = partialTranscript,
                                    latestReply = latestAssistantReply,
                                    hasImportedGguf = importedModel != null,
                                    onMicToggle = ::handleMicToggle,
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onSpeakLatest = { msg -> viewModel.speakText(msg.content, msg.languageCode, msg.id) },
                                    onLanguageSelected = viewModel::setLanguage,
                                    onQuickPrompt = { prompt -> viewModel.sendMessage(prompt, navigateToChat = true) },
                                    onOpenChat = { viewModel.navigateTo(AppScreen.CHAT) },
                                    onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                    onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                                    onNetworkPillClick = { viewModel.navigateTo(AppScreen.SETTINGS) }
                                )

                                AppScreen.CHAT -> ChatScreen(
                                    messages = messages,
                                    isThinking = isThinking,
                                    isListening = isListening,
                                    isSpeaking = isSpeaking,
                                    speakingMessageId = speakingMessageId,
                                    partialTranscript = partialTranscript,
                                    voiceRmsDb = voiceRmsDb,
                                    networkMode = prefs.networkMode,
                                    isConnected = networkStatus.isConnected,
                                    onBack = { viewModel.navigateTo(AppScreen.HOME) },
                                    onNewChat = viewModel::startNewChat,
                                    onOpenHistory = { viewModel.navigateTo(AppScreen.HISTORY) },
                                    onSendMessage = { viewModel.sendMessage(it) },
                                    onMicToggle = ::handleMicToggle,
                                    onSpeakMessage = { msg -> viewModel.speakText(msg.content, msg.languageCode, msg.id) },
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onCopied = {
                                        scope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                                    }
                                )

                                AppScreen.STUDIO -> StudioScreen(
                                    promptInitial = studioPromptInitial,
                                    isGenerating = isGeneratingMedia,
                                    generationProgress = mediaProgress,
                                    creations = studioCreations,
                                    selectedPreview = selectedStudioPreview,
                                    onSelectPreview = viewModel::selectStudioPreview,
                                    onGeneratePhoto = viewModel::generateOfflinePhoto,
                                    onGenerateVideo = viewModel::generateOfflineVideo,
                                    onSaveToGallery = viewModel::saveStudioItem,
                                    onShare = viewModel::shareStudioItem,
                                    onDelete = viewModel::deleteStudioItem
                                )

                                AppScreen.HISTORY -> HistoryScreen(
                                    conversations = conversations,
                                    onOpenConversation = viewModel::openConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onClearAll = viewModel::clearAllChatHistory,
                                    onNewChat = viewModel::startNewChat
                                )

                                AppScreen.TOOLS -> ToolsScreen(
                                    diagnostics = diagnostics,
                                    networkStatus = networkStatus,
                                    installedApps = installedApps,
                                    reminders = reminders,
                                    isSpeaking = isSpeaking,
                                    isTorchOn = isTorchOn,
                                    onToggleTorch = viewModel::toggleTorch,
                                    onOpenCamera = viewModel::openCamera,
                                    onOpenDialer = viewModel::openDialer,
                                    onOpenSms = viewModel::openSms,
                                    onStartQuickTimer = { secs -> viewModel.setTimer(secs, "Baby AI Timer") },
                                    onSetAlarm = viewModel::setAlarm,
                                    onAddReminder = viewModel::addReminder,
                                    onToggleReminder = viewModel::toggleReminder,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onReadTextAloud = { viewModel.speakText(it) },
                                    onStopSpeaking = viewModel::stopSpeaking,
                                    onOpenSettings = viewModel::openSystemSettings,
                                    onLaunchApp = viewModel::launchApp,
                                    onRefreshDevice = {
                                        viewModel.refreshDiagnostics()
                                        viewModel.loadInstalledApps()
                                    }
                                )

                                AppScreen.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    networkStatus = networkStatus,
                                    diagnostics = diagnostics,
                                    importedModel = importedModel,
                                    isImportingModel = isImportingModel,
                                    isNativeLlamaLoaded = viewModel.isNativeLlamaLoaded,
                                    availableVoices = availableVoices,
                                    hasOfflineUrduVoice = hasOfflineUrduVoice,
                                    hasMicPermission = hasMicPermission,
                                    totalMessageCount = totalMessageCount,
                                    onLanguageSelected = viewModel::setLanguage,
                                    onNetworkModeSelected = viewModel::setNetworkMode,
                                    onThemeModeSelected = viewModel::setThemeMode,
                                    onAutoSpeakChanged = viewModel::setAutoSpeak,
                                    onSpeechRateChanged = viewModel::setSpeechRate,
                                    onSpeechPitchChanged = viewModel::setSpeechPitch,
                                    onSpeechVolumeChanged = viewModel::setSpeechVolume,
                                    onVoiceSelected = viewModel::setSelectedVoiceName,
                                    onPreferOfflineSttChanged = viewModel::setPreferOfflineStt,
                                    onLowEndOptChanged = viewModel::setLowEndOptimization,
                                    onTestVoice = viewModel::testFemaleVoice,
                                    onOpenTtsSettings = viewModel::openTtsSettings,
                                    onOpenVoiceInputSettings = viewModel::openVoiceInputSettings,
                                    onImportModel = viewModel::importGgufModel,
                                    onRemoveModel = viewModel::removeImportedModel,
                                    onRequestMicPermission = { showMicRationale = true },
                                    onClearAllChats = viewModel::clearAllChatHistory,
                                    onClearAllReminders = viewModel::clearAllReminders
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMicRationale) {
        AlertDialog(
            onDismissRequest = { showMicRationale = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Allow Microphone Access?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text(stringResource(R.string.mic_permission_rationale), color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        showMicRationale = false
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                    modifier = Modifier.testTag("confirm_mic_permission_btn")
                ) {
                    Text(stringResource(R.string.btn_grant_permission), color = IceWhite)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMicRationale = false }) {
                    Text(stringResource(R.string.btn_cancel), color = MaterialTheme.colorScheme.tertiary)
                }
            }
        )
    }
}
