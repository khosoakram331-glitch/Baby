package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.NetworkStatus
import com.example.data.db.AssistantLanguage
import com.example.data.db.BabyAiPreferences
import com.example.data.db.ChatMessageEntity
import com.example.data.db.NetworkModePreference
import com.example.ui.components.AnimatedMicButton
import com.example.ui.components.BabyAiAvatarOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.NetworkStatusPill
import com.example.ui.components.VoiceWaveformCanvas
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.IceWhite
import com.example.ui.theme.RoseGlow

private data class QuickPromptItem(
    val label: String,
    val prompt: String,
    val icon: ImageVector
)

private val quickPrompts = listOf(
    QuickPromptItem("Photo Banao", "Sunset mountain photo banao", Icons.Rounded.Image),
    QuickPromptItem("Video Banao", "Neon city video banao", Icons.Rounded.MovieCreation),
    QuickPromptItem("Dost Chat", "Yaar kya haal hai, thodi gup shup karte hain!", Icons.Rounded.Mood),
    QuickPromptItem("Flashlight", "Flashlight on karo", Icons.Rounded.FlashlightOn),
    QuickPromptItem("Timer 5m", "5 min ka timer lagao", Icons.Rounded.Timer),
    QuickPromptItem("Alarm 7 AM", "Sade 7 baje alarm lagao", Icons.Rounded.Alarm),
    QuickPromptItem("Camera", "Camera kholo", Icons.Rounded.CameraAlt),
    QuickPromptItem("Dialer", "Phone dialer kholo", Icons.Rounded.Call),
    QuickPromptItem("Joke Sunao", "Ek mazedaar joke sunao", Icons.Rounded.AutoAwesome),
    QuickPromptItem("Battery Info", "Battery kitni hai aur device info batao", Icons.Rounded.BatteryChargingFull),
    QuickPromptItem("Python Code", "Show me a Python function example", Icons.Rounded.Code),
    QuickPromptItem("Polite Email", "Write a polite email", Icons.Rounded.EditNote),
)

@Composable
fun HomeScreen(
    prefs: BabyAiPreferences,
    networkStatus: NetworkStatus,
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    voiceRmsDb: Float,
    partialTranscript: String,
    latestReply: ChatMessageEntity?,
    hasImportedGguf: Boolean,
    onMicToggle: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSpeakLatest: (ChatMessageEntity) -> Unit,
    onLanguageSelected: (AssistantLanguage) -> Unit,
    onQuickPrompt: (String) -> Unit,
    onOpenChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onNetworkPillClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = when (prefs.language) {
        AssistantLanguage.URDU -> "السلام علیکم${if (prefs.userName.isNotBlank()) " ${prefs.userName}" else ""}"
        AssistantLanguage.ROMAN_URDU -> "Salam${if (prefs.userName.isNotBlank()) " ${prefs.userName}" else ""}! Main ready hoon"
        else -> if (prefs.userName.isNotBlank()) "Hello, ${prefs.userName}" else "Hello! How can I help?"
    }

    val statusText = when {
        isListening -> stringResource(R.string.status_listening)
        isThinking -> stringResource(R.string.status_thinking)
        isSpeaking -> stringResource(R.string.status_speaking)
        networkStatus.isConnected && prefs.networkMode == NetworkModePreference.ONLINE_PREFERRED ->
            stringResource(R.string.status_online_needs_firebase)
        else -> stringResource(R.string.status_offline)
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
                .widthIn(max = 580.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (hasImportedGguf) "Local GGUF • ${prefs.activeGgufName.take(18)}"
                        else stringResource(R.string.tagline_offline),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenHistory, modifier = Modifier.testTag("home_history_btn")) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(R.string.nav_history),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    NetworkStatusPill(
                        isConnected = networkStatus.isConnected,
                        transportLabel = networkStatus.transportLabel,
                        isOnlineModeSelected = prefs.networkMode == NetworkModePreference.ONLINE_PREFERRED,
                        onClick = onNetworkPillClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Language Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                AssistantLanguage.entries.forEach { lang ->
                    val selected = prefs.language == lang
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("lang_chip_${lang.code}"),
                        color = Color.Transparent,
                        onClick = { onLanguageSelected(lang) },
                        shape = CircleShape
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) {
                                            Brush.horizontalGradient(listOf(ElectricViolet, CyberSapphire))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    MaterialTheme.colorScheme.surfaceContainerHigh,
                                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                                )
                                            )
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = lang.nativeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Animated 3D Female AI Assistant Avatar
            BabyAiAvatarOrb(
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                voiceLevel = voiceRmsDb,
                lowPowerMode = prefs.lowEndOptimization,
                size = 224.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = greeting,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isListening && partialTranscript.isNotBlank()) "“$partialTranscript”" else statusText,
                style = MaterialTheme.typography.bodyMedium,
                color = when {
                    isListening -> MaterialTheme.colorScheme.tertiary
                    isSpeaking -> RoseGlow
                    isThinking -> CyberSapphire
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Reactive Voice Waveform
            VoiceWaveformCanvas(
                isListening = isListening,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                voiceLevel = voiceRmsDb
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Mic + Secondary Voice/Chat Actions
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("home_open_model_btn"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = onOpenSettings
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Memory,
                            contentDescription = "Offline AI Model settings",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                AnimatedMicButton(
                    isListening = isListening,
                    isThinking = isThinking,
                    onClick = onMicToggle
                )

                Surface(
                    modifier = Modifier
                        .size(54.dp)
                        .testTag("home_open_chat_btn"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    onClick = if (isSpeaking) onStopSpeaking else onOpenChat
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Chat,
                            contentDescription = stringResource(
                                if (isSpeaking) R.string.cd_stop_speaking else R.string.nav_chat
                            ),
                            tint = if (isSpeaking) RoseGlow else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Text(
                text = if (isListening) "Tap to stop listening" else "Tap mic to speak (English • Roman Urdu • اردو)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Quick Command Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(horizontal = 2.dp)
            ) {
                items(quickPrompts) { item ->
                    Surface(
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("quick_prompt_${item.label.lowercase().replace(" ", "_")}"),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { onQuickPrompt(item.prompt) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Latest Response Card or Welcome Tip Card
            AnimatedVisibility(visible = latestReply != null, enter = fadeIn(), exit = fadeOut()) {
                latestReply?.let { reply ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = ElectricViolet.copy(alpha = 0.45f),
                        onClick = onOpenChat
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = reply.engineTag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { if (isSpeaking) onStopSpeaking() else onSpeakLatest(reply) },
                                    modifier = Modifier.testTag("home_speak_reply_btn")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                        contentDescription = stringResource(
                                            if (isSpeaking) R.string.cd_stop_speaking else R.string.cd_speak_message
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Open full chat",
                                    tint = ElectricViolet,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = reply.content.replace("```", "").trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (latestReply == null) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_type_prompt_card"),
                    onClick = onOpenChat
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ask Baby AI anything",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Works offline • Voice & text • Stored privately on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open chat",
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
