package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DeviceDiagnostics
import com.example.core.GgufModelInfo
import com.example.core.ModelCompatibility
import com.example.core.NetworkStatus
import com.example.core.TtsVoiceOption
import androidx.compose.material.icons.rounded.Palette
import com.example.data.db.AppThemeMode
import com.example.data.db.AssistantLanguage
import com.example.data.db.BabyAiPreferences
import com.example.data.db.NetworkModePreference
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberOffline
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.IceWhite
import java.util.Locale

@Composable
fun SettingsScreen(
    prefs: BabyAiPreferences,
    networkStatus: NetworkStatus,
    diagnostics: DeviceDiagnostics,
    importedModel: GgufModelInfo?,
    isImportingModel: Boolean,
    isNativeLlamaLoaded: Boolean,
    availableVoices: List<TtsVoiceOption>,
    hasOfflineUrduVoice: Boolean,
    hasMicPermission: Boolean,
    totalMessageCount: Int,
    onLanguageSelected: (AssistantLanguage) -> Unit,
    onNetworkModeSelected: (NetworkModePreference) -> Unit,
    onThemeModeSelected: (AppThemeMode) -> Unit,
    onAutoSpeakChanged: (Boolean) -> Unit,
    onSpeechRateChanged: (Float) -> Unit,
    onSpeechPitchChanged: (Float) -> Unit,
    onSpeechVolumeChanged: (Float) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onPreferOfflineSttChanged: (Boolean) -> Unit,
    onLowEndOptChanged: (Boolean) -> Unit,
    onTestVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onOpenVoiceInputSettings: () -> Unit,
    onImportModel: (Uri) -> Unit,
    onRemoveModel: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onClearAllChats: () -> Unit,
    onClearAllReminders: () -> Unit,
    modifier: Modifier = Modifier
) {
    var voiceMenuExpanded by remember { mutableStateOf(false) }
    var showClearChatsDialog by remember { mutableStateOf(false) }
    var showClearRemindersDialog by remember { mutableStateOf(false) }

    val modelPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) onImportModel(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Theme, offline AI model, female voice, network & privacy",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            // 0. Appearance (Dark / Light / System Theme)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = MaterialTheme.colorScheme.outlineVariant
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Palette, null, tint = MaterialTheme.colorScheme.tertiary)
                    SectionHeader("Appearance", "Switch between Dark, Light, or System theme")
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppThemeMode.entries.forEach { mode ->
                        val selected = prefs.themeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("theme_chip_${mode.code}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricViolet else MaterialTheme.colorScheme.outlineVariant
                            ),
                            onClick = { onThemeModeSelected(mode) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // 1. Offline AI Model (GGUF / llama.cpp Manager)
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = ElectricViolet.copy(alpha = 0.45f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Memory, null, tint = MaterialTheme.colorScheme.tertiary)
                    SectionHeader(
                        "Offline AI Model (GGUF)",
                        "llama.cpp compatible binary header validator & local storage"
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(
                        1.dp,
                        if (isNativeLlamaLoaded) EmeraldOnline.copy(alpha = 0.5f) else AmberOffline.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isNativeLlamaLoaded) {
                            "Native runtime: libllama_jni.so LOADED ✓"
                        } else {
                            "Native runtime: libllama_jni.so not bundled yet. You can import and validate any .gguf model file now; Baby AI answers offline using its built-in Urdu/Roman Urdu/English engine until llama.cpp NDK library is compiled into the APK."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (importedModel != null) {
                    val compatColor = when (importedModel.compatibility) {
                        ModelCompatibility.OPTIMAL -> EmeraldOnline
                        ModelCompatibility.TIGHT_RAM -> AmberOffline
                        else -> CoralError
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, compatColor.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(importedModel.modelName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(
                                text = "GGUF v${importedModel.formatVersion} • Arch: ${importedModel.architecture} • ${String.format(Locale.US, "%.1f", importedModel.fileSizeMb)} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Tensors: ${importedModel.tensorCount} • Context: ${importedModel.contextLength ?: "auto"} • Est. RAM: ${importedModel.estimatedRamMb} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Device check: ${importedModel.compatibility.label} (${importedModel.deviceAvailableRamMb} MB free)",
                                style = MaterialTheme.typography.labelMedium,
                                color = compatColor
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Text(
                        text = "No .gguf model imported yet. Recommended for phones: Q4_K_M 1B–3B models (free storage: ${diagnostics.availableStorageMb / 1024} GB, free RAM: ${diagnostics.availableRamMb} MB).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { modelPicker.launch(arrayOf("*/*")) },
                        enabled = !isImportingModel,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("import_gguf_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                    ) {
                        if (isImportingModel) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = IceWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.FolderOpen, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (importedModel == null) "Import .GGUF" else "Replace", color = IceWhite)
                        }
                    }
                    if (importedModel != null) {
                        OutlinedButton(
                            onClick = onRemoveModel,
                            modifier = Modifier.height(48.dp).testTag("remove_gguf_btn")
                        ) {
                            Text("Remove", color = CoralError)
                        }
                    }
                }
            }

            // 2. Female Voice & Language
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.tertiary)
                    SectionHeader("Female Voice & Language", "Offline Text-to-Speech & Speech Recognition")
                }
                Spacer(modifier = Modifier.height(12.dp))

                Text("Assistant Language", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistantLanguage.entries.forEach { lang ->
                        val selected = prefs.language == lang
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) ElectricViolet else MaterialTheme.colorScheme.outlineVariant),
                            onClick = { onLanguageSelected(lang) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    lang.nativeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Voice Picker
                Text("Voice Selection (Female prioritized)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                Box {
                    val currentLabel = availableVoices
                        .firstOrNull { it.name == prefs.selectedVoiceName }
                        ?.displayLabel
                        ?: "Auto (Best Offline Female Voice)"
                    OutlinedButton(
                        onClick = { voiceMenuExpanded = true },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("voice_picker_btn")
                    ) {
                        Text(currentLabel, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                    DropdownMenu(
                        expanded = voiceMenuExpanded,
                        onDismissRequest = { voiceMenuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Auto (Best Offline Female Voice)") },
                            onClick = {
                                voiceMenuExpanded = false
                                onVoiceSelected("")
                            }
                        )
                        availableVoices.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.displayLabel) },
                                onClick = {
                                    voiceMenuExpanded = false
                                    onVoiceSelected(option.name)
                                }
                            )
                        }
                    }
                }

                if (!hasOfflineUrduVoice) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Tip: No offline Urdu TTS voice pack detected yet. Open TTS Settings below to download Urdu (Pakistan/India) voice data for offline Urdu speech.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberOffline
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Sliders: Speed, Pitch, Volume
                SettingSlider(
                    label = "Speaking Speed",
                    value = prefs.speechRate,
                    valueRange = 0.6f..1.6f,
                    valueText = String.format(Locale.US, "%.2fx", prefs.speechRate),
                    onValueChange = onSpeechRateChanged
                )
                SettingSlider(
                    label = "Voice Pitch (warmth)",
                    value = prefs.speechPitch,
                    valueRange = 0.75f..1.4f,
                    valueText = String.format(Locale.US, "%.2fx", prefs.speechPitch),
                    onValueChange = onSpeechPitchChanged
                )
                SettingSlider(
                    label = "Voice Volume",
                    value = prefs.speechVolume,
                    valueRange = 0.1f..1.0f,
                    valueText = "${(prefs.speechVolume * 100).toInt()}%",
                    onValueChange = onSpeechVolumeChanged
                )

                SwitchRow(
                    title = "Auto-speak replies",
                    subtitle = "Automatically read Baby AI answers aloud",
                    checked = prefs.autoSpeakReplies,
                    onCheckedChange = onAutoSpeakChanged
                )
                SwitchRow(
                    title = "Prefer offline speech recognition",
                    subtitle = "Keep voice-to-text on device when language packs are installed",
                    checked = prefs.preferOfflineStt,
                    onCheckedChange = onPreferOfflineSttChanged
                )

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onTestVoice,
                        modifier = Modifier.weight(1f).height(48.dp).testTag("test_voice_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberSapphire)
                    ) {
                        Text("Test Voice", color = IceWhite)
                    }
                    OutlinedButton(
                        onClick = onOpenTtsSettings,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Settings, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("TTS Packs", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = onOpenVoiceInputSettings,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Manage Offline Speech Input Packs", color = MaterialTheme.colorScheme.tertiary)
                }
            }

            // 3. Network & AI Mode
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Wifi, null, tint = MaterialTheme.colorScheme.tertiary)
                    SectionHeader(
                        "Network & AI Mode",
                        "Live status: ${if (networkStatus.isConnected) "Connected (${networkStatus.transportLabel})" else "Offline"}"
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NetworkModePreference.entries.forEach { mode ->
                        val selected = prefs.networkMode == mode
                        Surface(
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) ElectricViolet else MaterialTheme.colorScheme.outlineVariant),
                            onClick = { onNetworkModeSelected(mode) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    mode.label.replace(" Mode", ""),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (prefs.networkMode == NetworkModePreference.ONLINE_PREFERRED) {
                        stringResource(R.string.online_firebase_notice)
                    } else {
                        "Baby AI automatically detects connectivity and never claims internet access when offline. Carrier or mobile network hardware faults cannot be repaired by software."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (prefs.networkMode == NetworkModePreference.ONLINE_PREFERRED) AmberOffline
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 4. Performance & Permissions
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Speed, null, tint = ElectricViolet)
                    SectionHeader("Performance & Permissions", "Optimize for low-end Android devices")
                }
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow(
                    title = "Low-end device optimization",
                    subtitle = "Reduces blur animations and trims context window to save RAM & battery",
                    checked = prefs.lowEndOptimization,
                    onCheckedChange = onLowEndOptChanged
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Mic,
                                null,
                                tint = if (hasMicPermission) EmeraldOnline else AmberOffline
                            )
                            Column {
                                Text("Microphone", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Text(
                                    if (hasMicPermission) "Allowed (foreground tap only)" else "Not granted",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hasMicPermission) EmeraldOnline else AmberOffline
                                )
                            }
                        }
                        if (!hasMicPermission) {
                            OutlinedButton(onClick = onRequestMicPermission) {
                                Text("Allow", color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }
            }

            // 5. Privacy & Local Data Control
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = EmeraldOnline.copy(alpha = 0.35f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Lock, null, tint = EmeraldOnline)
                    SectionHeader("Privacy & Local Data", "$totalMessageCount messages stored on device")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• Zero unnecessary data collection or cloud backups (allowBackup=false).\n• No hidden background audio recording.\n• Permissions are requested only when you tap voice features.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { showClearChatsDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_clear_chats_btn")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, null, tint = CoralError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Chats", color = CoralError)
                    }
                    OutlinedButton(
                        onClick = { showClearRemindersDialog = true },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_clear_reminders_btn")
                    ) {
                        Text("Clear Reminders", color = AmberOffline)
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showClearChatsDialog) {
        AlertDialog(
            onDismissRequest = { showClearChatsDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Delete all chat history?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("This permanently erases all local chats from this device.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearChatsDialog = false
                        onClearAllChats()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) { Text("Delete", color = IceWhite) }
            },
            dismissButton = {
                TextButton(onClick = { showClearChatsDialog = false }) { Text("Cancel", color = MaterialTheme.colorScheme.tertiary) }
            }
        )
    }

    if (showClearRemindersDialog) {
        AlertDialog(
            onDismissRequest = { showClearRemindersDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title = { Text("Delete all reminders?", color = MaterialTheme.colorScheme.onSurface) },
            text = { Text("This removes all locally saved reminders from Baby AI.", color = MaterialTheme.colorScheme.onSurfaceVariant) },
            confirmButton = {
                Button(
                    onClick = {
                        showClearRemindersDialog = false
                        onClearAllReminders()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralError)
                ) { Text("Delete", color = IceWhite) }
            },
            dismissButton = {
                TextButton(onClick = { showClearRemindersDialog = false }) { Text("Cancel", color = MaterialTheme.colorScheme.tertiary) }
            }
        )
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueText: String,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.tertiary,
                activeTrackColor = ElectricViolet,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant
            )
        )
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = IceWhite,
                checkedTrackColor = ElectricViolet
            )
        )
    }
}
