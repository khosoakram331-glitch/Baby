package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.LanguageDetector
import com.example.data.db.ChatMessageEntity
import com.example.data.db.NetworkModePreference
import com.example.ui.components.GlassCard
import com.example.ui.components.VoiceWaveformCanvas
import com.example.ui.theme.AmberOffline
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OutlineViolet
import com.example.ui.theme.RoseGlow

private val chatSuggestions = listOf(
    "Sunset mountain photo banao",
    "Neon city video banao",
    "Kya haal hai dost? 😊",
    "Ek mazedaar joke sunao",
    "Flashlight on karo",
    "5 min ka timer lagao",
    "Sade 7 baje alarm lagao",
    "Mera naam Ali hai",
    "10 km to miles",
    "وقت کیا ہوا ہے؟"
)

@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    isThinking: Boolean,
    isListening: Boolean,
    isSpeaking: Boolean,
    speakingMessageId: Long?,
    partialTranscript: String,
    voiceRmsDb: Float,
    networkMode: NetworkModePreference,
    isConnected: Boolean,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onSendMessage: (String) -> Unit,
    onMicToggle: () -> Unit,
    onSpeakMessage: (ChatMessageEntity) -> Unit,
    onStopSpeaking: () -> Unit,
    onCopied: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isThinking) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Baby AI Chat",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isListening -> "Listening locally…"
                            isThinking -> "Processing offline…"
                            isSpeaking -> "Speaking aloud…"
                            networkMode == NetworkModePreference.ONLINE_PREFERRED && isConnected -> "Online mode (Setup needed)"
                            else -> "Offline • Local Memory Active"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isSpeaking) {
                    IconButton(onClick = onStopSpeaking, modifier = Modifier.testTag("chat_stop_speaking_btn")) {
                        Icon(Icons.Rounded.Stop, stringResource(R.string.cd_stop_speaking), tint = RoseGlow)
                    }
                }
                IconButton(onClick = onOpenHistory, modifier = Modifier.testTag("chat_history_btn")) {
                    Icon(Icons.Rounded.History, stringResource(R.string.nav_history), tint = MaterialTheme.colorScheme.onBackground)
                }
                IconButton(onClick = onNewChat, modifier = Modifier.testTag("chat_new_btn")) {
                    Icon(Icons.Rounded.AddComment, stringResource(R.string.cd_new_chat), tint = MaterialTheme.colorScheme.tertiary)
                }
            }

            // Firebase-declined transparent Online mode notice
            AnimatedVisibility(visible = networkMode == NetworkModePreference.ONLINE_PREFERRED) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = AmberOffline.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, AmberOffline.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Info, null, tint = AmberOffline, modifier = Modifier.size(18.dp))
                        Text(
                            text = stringResource(R.string.online_firebase_notice),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Message List
            if (messages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Start a private conversation",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Talk in English, Roman Urdu, or اردو. Everything is stored locally on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(chatSuggestions) { prompt ->
                            Surface(
                                modifier = Modifier.height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                onClick = { onSendMessage(prompt) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(prompt, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(
                            message = msg,
                            isCurrentlySpeaking = isSpeaking && speakingMessageId == msg.id,
                            onSpeak = {
                                if (isSpeaking && speakingMessageId == msg.id) onStopSpeaking()
                                else onSpeakMessage(msg)
                            },
                            onCopy = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Baby AI", msg.content))
                                onCopied()
                            }
                        )
                    }
                    if (isThinking) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Baby AI is thinking locally…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Listening Waveform Strip
            AnimatedVisibility(visible = isListening) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Text(
                            text = if (partialTranscript.isNotBlank()) "“$partialTranscript”" else "Listening… speak now",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary,
                            maxLines = 2
                        )
                        VoiceWaveformCanvas(
                            isListening = true,
                            isSpeaking = false,
                            isThinking = false,
                            voiceLevel = voiceRmsDb,
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
            }

            // Bottom Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("chat_mic_btn"),
                    shape = CircleShape,
                    color = if (isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, if (isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outline),
                    onClick = onMicToggle
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = stringResource(
                                if (isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                            ),
                            tint = if (isListening) MaterialTheme.colorScheme.onTertiary else MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    placeholder = {
                        Text(
                            "Message in EN, Roman Urdu, اردو…",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                        cursorColor = MaterialTheme.colorScheme.tertiary
                    )
                )

                Surface(
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("chat_send_btn"),
                    shape = CircleShape,
                    color = Color.Transparent,
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendMessage(inputText)
                            inputText = ""
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(listOf(ElectricViolet, CyberSapphire)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = IceWhite,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessageEntity,
    isCurrentlySpeaking: Boolean,
    onSpeak: () -> Unit,
    onCopy: () -> Unit
) {
    val isUser = message.role == "user"
    val isRtl = LanguageDetector.isRtl(message.languageCode, message.content)

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (isUser) 20.dp else 6.dp,
            bottomEnd = if (isUser) 6.dp else 20.dp
        )

        Box(
            modifier = Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(
                    if (isUser) {
                        Brush.linearGradient(listOf(ElectricViolet, CyberSapphire))
                    } else {
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.surfaceContainerHigh,
                                MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    }
                )
                .border(
                    width = 1.dp,
                    color = when {
                        isUser -> IceWhite.copy(alpha = 0.16f)
                        message.isNotice -> AmberOffline.copy(alpha = 0.48f)
                        isCurrentlySpeaking -> RoseGlow.copy(alpha = 0.7f)
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                    shape = bubbleShape
                )
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            CompositionLocalProvider(
                LocalLayoutDirection provides if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!isUser) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = message.engineTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (message.isNotice) AmberOffline else MaterialTheme.colorScheme.tertiary
                            )
                            if (message.actionLabel != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = EmeraldOnline.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = EmeraldOnline,
                                            modifier = Modifier.size(10.dp)
                                        )
                                        Text(
                                            text = message.actionLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldOnline
                                        )
                                    }
                                }
                            }
                        }
                    }

                    FormattedMessageContent(message.content, isUser = isUser)
                }
            }
        }

        if (!isUser) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 2.dp)
            ) {
                IconButton(onClick = onSpeak) {
                    Icon(
                        imageVector = if (isCurrentlySpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                        contentDescription = stringResource(
                            if (isCurrentlySpeaking) R.string.cd_stop_speaking else R.string.cd_speak_message
                        ),
                        tint = if (isCurrentlySpeaking) RoseGlow else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = stringResource(R.string.cd_copy_message),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FormattedMessageContent(content: String, isUser: Boolean) {
    val segments = remember(content) { content.split("```") }
    val bodyColor = if (isUser) IceWhite else MaterialTheme.colorScheme.onSurface
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        segments.forEachIndexed { index, seg ->
            val trimmed = seg.trim()
            if (trimmed.isEmpty()) return@forEachIndexed
            if (index % 2 == 1) {
                val lines = trimmed.lines()
                val langHint = if (lines.firstOrNull()?.matches(Regex("^[a-zA-Z]{1,12}$")) == true) lines.first() else ""
                val code = if (langHint.isNotEmpty()) lines.drop(1).joinToString("\n") else trimmed
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBlack.copy(alpha = 0.90f))
                        .border(1.dp, OutlineViolet.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .padding(10.dp)
                ) {
                    if (langHint.isNotEmpty()) {
                        Text(
                            text = langHint.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = IceWhite.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = code,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = IceWhite
                    )
                }
            } else {
                Text(
                    text = trimmed.replace("**", ""),
                    style = MaterialTheme.typography.bodyLarge,
                    color = bodyColor
                )
            }
        }
    }
}
