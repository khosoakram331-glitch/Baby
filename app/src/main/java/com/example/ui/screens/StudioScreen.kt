package com.example.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.core.GeneratedMediaItem
import com.example.core.StudioArtStyle
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseGlow
import java.io.File

private val promptIdeas = listOf(
    "Neon futuristic city at night",
    "Golden sunset over mountains",
    "Chaand aur sitaron wali raat",
    "Galaxy planet in deep space",
    "Barish aur thandi hawa",
    "Pyar aur glowing hearts"
)

@Composable
fun StudioScreen(
    promptInitial: String,
    isGenerating: Boolean,
    generationProgress: Float,
    creations: List<GeneratedMediaItem>,
    selectedPreview: GeneratedMediaItem?,
    onSelectPreview: (GeneratedMediaItem?) -> Unit,
    onGeneratePhoto: (prompt: String, caption: String, style: StudioArtStyle) -> Unit,
    onGenerateVideo: (prompt: String, caption: String, style: StudioArtStyle, verticalReel: Boolean, durationSec: Int, photoUri: Uri?) -> Unit,
    onSaveToGallery: (GeneratedMediaItem) -> Unit,
    onShare: (GeneratedMediaItem) -> Unit,
    onDelete: (GeneratedMediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var promptText by remember(promptInitial) {
        mutableStateOf(promptInitial.ifBlank { "Neon futuristic city at night" })
    }
    var captionText by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(StudioArtStyle.NEON_CYBER) }
    var isVideoMode by remember { mutableStateOf(false) }
    var isVerticalReel by remember { mutableStateOf(true) }
    var videoDurationSec by remember { mutableIntStateOf(4) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> pickedPhotoUri = uri }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI Studio",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "100% Free & Offline Photo + Video",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = EmeraldOnline.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldOnline.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.WifiOff, null, tint = EmeraldOnline, modifier = Modifier.size(14.dp))
                        Text("FREE • OFFLINE", style = MaterialTheme.typography.labelSmall, color = EmeraldOnline)
                    }
                }
            }

            // Honest transparent note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Data OFF ho tab bhi real 1080p PNG photos aur H.264 MP4 videos phone par free bante hain (no watermark). Photorealistic neural AI images/video ke liye cloud GPU ya heavy offline model zaroori hota hai.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Mode Switch: Photo vs Video
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f).height(52.dp).testTag("studio_mode_photo"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    onClick = { isVideoMode = false }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (!isVideoMode) Brush.horizontalGradient(listOf(ElectricViolet, CyberSapphire))
                                else Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Image,
                                null,
                                tint = if (!isVideoMode) IceWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Photo (PNG)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (!isVideoMode) IceWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f).height(52.dp).testTag("studio_mode_video"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Transparent,
                    onClick = { isVideoMode = true }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (isVideoMode) Brush.horizontalGradient(listOf(RoseGlow, ElectricViolet))
                                else Brush.horizontalGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.surfaceContainerHigh,
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                Icons.Rounded.MovieCreation,
                                null,
                                tint = if (isVideoMode) IceWhite else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                "Video (MP4)",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isVideoMode) IceWhite else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // Active Preview Card (Photo or looping MP4 VideoView!)
            AnimatedVisibility(visible = selectedPreview != null) {
                selectedPreview?.let { item ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onSelectPreview(null) }) {
                                Icon(Icons.Rounded.Close, "Close preview", tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(if (item.isVideo && item.height > item.width) 9f / 14f else 1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(ObsidianBlack),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item.isVideo) {
                                var videoError by remember(item.filePath) { mutableStateOf(false) }
                                if (videoError) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(16.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.MovieCreation,
                                            contentDescription = "Video playback error",
                                            tint = CoralError,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Text(
                                            text = "Is device par yeh MP4 preview play nahi ho saka. Share ya Save karke Gallery player mein kholein.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = IceWhite
                                        )
                                    }
                                } else {
                                    AndroidView(
                                        factory = { ctx ->
                                            VideoView(ctx).apply {
                                                setOnPreparedListener { mp ->
                                                    mp.isLooping = true
                                                    start()
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    videoError = true
                                                    true
                                                }
                                            }
                                        },
                                        update = { view ->
                                            val targetUri = Uri.fromFile(File(item.filePath))
                                            if (view.tag != item.filePath) {
                                                view.tag = item.filePath
                                                view.setVideoURI(targetUri)
                                                view.start()
                                            }
                                        },
                                        onRelease = { view ->
                                            try { view.stopPlayback() } catch (_: Exception) {}
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = File(item.filePath),
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveToGallery(item) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("studio_save_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                            ) {
                                Icon(Icons.Rounded.Download, null, tint = IceWhite, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save", color = IceWhite)
                            }
                            OutlinedButton(
                                onClick = { onShare(item) },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("studio_share_btn")
                            ) {
                                Icon(Icons.Rounded.Share, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Share", color = MaterialTheme.colorScheme.onSurface)
                            }
                            IconButton(
                                onClick = { onDelete(item) },
                                modifier = Modifier.testTag("studio_delete_btn")
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete creation", tint = CoralError)
                            }
                        }
                    }
                }
            }

            // Creator Form
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    modifier = Modifier.fillMaxWidth().testTag("studio_prompt_input"),
                    label = { Text("Scene / Prompt (EN, Roman Urdu, اردو)") },
                    placeholder = { Text("e.g., Sunset over mountains, Neon city, Chaand raat") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(promptIdeas) { idea ->
                        Surface(
                            modifier = Modifier.height(48.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            onClick = { promptText = idea }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(idea, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = captionText,
                    onValueChange = { captionText = it },
                    modifier = Modifier.fillMaxWidth().testTag("studio_caption_input"),
                    label = { Text("Optional text overlay (e.g., Your name / Eid Mubarak)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("Art Style", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(StudioArtStyle.entries) { style ->
                        val selected = selectedStyle == style
                        Surface(
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) Color(style.accentHex).copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) Color(style.accentHex) else MaterialTheme.colorScheme.outlineVariant),
                            onClick = { selectedStyle = style }
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(style.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                // Video-Only Controls: Aspect, Duration, Animate Own Photo
                AnimatedVisibility(visible = isVideoMode) {
                    Column(modifier = Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(true to "Reel 9:16", false to "Square 1:1").forEach { (vert, label) ->
                                val selected = isVerticalReel == vert
                                Surface(
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = { isVerticalReel = vert }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(3, 4, 6).forEach { secs ->
                                val selected = videoDurationSec == secs
                                Surface(
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) CyberSapphire else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    onClick = { videoDurationSec = secs }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            "${secs}s",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("studio_pick_photo_btn")
                        ) {
                            Icon(Icons.Rounded.Image, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (pickedPhotoUri == null) "Animate My Photo (Optional)" else "Photo Selected ✓ (Tap to change)",
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (pickedPhotoUri != null) {
                            OutlinedButton(
                                onClick = { pickedPhotoUri = null },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("Use AI Scene Instead", color = MaterialTheme.colorScheme.tertiary)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isGenerating) {
                    LinearProgressIndicator(
                        progress = { generationProgress.coerceIn(0.05f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                        color = MaterialTheme.colorScheme.tertiary,
                        trackColor = MaterialTheme.colorScheme.outlineVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isVideoMode) "Rendering MP4 offline… ${(generationProgress * 100).toInt()}%" else "Generating HD PNG offline…",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else {
                    Button(
                        onClick = {
                            if (isVideoMode) {
                                onGenerateVideo(
                                    promptText, captionText, selectedStyle,
                                    isVerticalReel, videoDurationSec, pickedPhotoUri
                                )
                            } else {
                                onGeneratePhoto(promptText, captionText, selectedStyle)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("studio_generate_btn"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isVideoMode) RoseGlow else ElectricViolet
                        )
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = IceWhite, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isVideoMode) "Create Free Offline Video" else "Create Free Offline Photo",
                            style = MaterialTheme.typography.labelLarge,
                            color = IceWhite
                        )
                    }
                }
            }

            // Recent Creations Gallery
            if (creations.isNotEmpty()) {
                SectionHeader("Your Local Creations", "${creations.size} files saved offline")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(creations, key = { it.id }) { item ->
                        Surface(
                            modifier = Modifier
                                .width(126.dp)
                                .height(152.dp)
                                .testTag("studio_item_${item.id}"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (selectedPreview?.id == item.id) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            onClick = { onSelectPreview(item) }
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(108.dp)
                                        .background(ObsidianBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (item.isVideo) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Play video",
                                            tint = IceWhite,
                                            modifier = Modifier.size(38.dp)
                                        )
                                    } else {
                                        AsyncImage(
                                            model = File(item.filePath),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                                Text(
                                    text = if (item.isVideo) "MP4 Video" else "HD Photo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (item.isVideo) RoseGlow else MaterialTheme.colorScheme.tertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
