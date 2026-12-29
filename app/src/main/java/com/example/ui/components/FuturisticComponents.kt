package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AmberOffline
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.IceWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.RoseGlow
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    lowPowerMode: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    val isDark = LocalIsDarkTheme.current
    val baseBg = MaterialTheme.colorScheme.background
    val glowScale = if (isDark) 1f else 0.45f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val phase = if (lowPowerMode) 0.35f else drift

            // Top-left electric violet nebula
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ElectricViolet.copy(alpha = 0.24f * glowScale), Color.Transparent),
                    center = Offset(w * (0.18f + 0.10f * phase), h * (0.14f + 0.05f * phase)),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * (0.18f + 0.10f * phase), h * (0.14f + 0.05f * phase))
            )

            // Right-middle sapphire blue glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CyberSapphire.copy(alpha = 0.20f * glowScale), Color.Transparent),
                    center = Offset(w * (0.86f - 0.08f * phase), h * 0.38f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * (0.86f - 0.08f * phase), h * 0.38f)
            )

            // Bottom subtle cyan bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AuroraCyan.copy(alpha = 0.10f * glowScale), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.88f),
                    radius = w * 0.75f
                ),
                radius = w * 0.75f,
                center = Offset(w * 0.5f, h * 0.88f)
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    backgroundColor: Color = MaterialTheme.colorScheme.surfaceContainer.copy(
        alpha = if (LocalIsDarkTheme.current) 0.78f else 0.94f
    ),
    cornerRadius: Dp = 20.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Surface(
        modifier = modifier
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = if (LocalIsDarkTheme.current) 2.dp else 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun NetworkStatusPill(
    isConnected: Boolean,
    transportLabel: String,
    isOnlineModeSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when {
            isConnected && isOnlineModeSelected -> AmberOffline
            isConnected -> EmeraldOnline
            else -> AuroraCyan
        },
        label = "statusDot"
    )
    val label = when {
        isConnected && isOnlineModeSelected -> "Online • Setup"
        isConnected -> "$transportLabel • Offline AI"
        else -> "Offline Ready"
    }

    Surface(
        modifier = modifier
            .testTag("network_status_pill")
            .height(48.dp),
        color = Color.Transparent,
        onClick = onClick,
        shape = CircleShape
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                    .border(1.dp, dotColor.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = if (isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = dotColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BabyAiAvatarOrb(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    voiceLevel: Float,
    lowPowerMode: Boolean,
    size: Dp = 228.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "orb")
    val orbitAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 3200 else 11000,
                easing = LinearEasing
            )
        ),
        label = "orbitAngle"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.965f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathe"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = when {
            isListening -> 1f + (voiceLevel.coerceIn(0f, 1f) * 0.14f)
            isSpeaking -> 1.05f
            isThinking -> 1.03f
            else -> 1f
        },
        animationSpec = spring(stiffness = 260f),
        label = "reactiveBoost"
    )

    val activeAccent by animateColorAsState(
        targetValue = when {
            isListening -> AuroraCyan
            isSpeaking -> RoseGlow
            isThinking -> CyberSapphire
            else -> ElectricViolet
        },
        label = "activeAccent"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_baby_ai_avatar_1798522891277)
    } else {
        null
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        // Back luminous aura
        Box(
            modifier = Modifier
                .size(size * 0.86f)
                .scale(if (lowPowerMode) 1f else breathe * reactiveBoost)
                .blur(if (lowPowerMode) 0.dp else 28.dp)
                .background(
                    brush = Brush.radialGradient(
                        listOf(
                            activeAccent.copy(alpha = if (isListening || isSpeaking) 0.62f else 0.38f),
                            CyberSapphire.copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // Orbital neon rings + traveling particle dots
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension * 0.47f
            val innerR = this.size.minDimension * 0.415f

            drawCircle(
                brush = Brush.sweepGradient(
                    listOf(
                        ElectricViolet.copy(alpha = 0.15f),
                        AuroraCyan.copy(alpha = 0.85f),
                        CyberSapphire.copy(alpha = 0.45f),
                        RoseGlow.copy(alpha = 0.75f),
                        ElectricViolet.copy(alpha = 0.15f)
                    )
                ),
                radius = outerR,
                center = center,
                style = Stroke(width = if (isListening || isSpeaking) 3.5f else 2f, cap = StrokeCap.Round)
            )

            drawCircle(
                color = activeAccent.copy(alpha = 0.28f),
                radius = innerR,
                center = center,
                style = Stroke(width = 1.5f)
            )

            if (!lowPowerMode) {
                val rad1 = (orbitAngle * PI / 180.0)
                val p1 = Offset(
                    x = center.x + (outerR * kotlin.math.cos(rad1)).toFloat(),
                    y = center.y + (outerR * sin(rad1)).toFloat()
                )
                drawCircle(color = AuroraCyan, radius = 6.dp.toPx(), center = p1)
                drawCircle(color = AuroraCyan.copy(alpha = 0.25f), radius = 12.dp.toPx(), center = p1)

                val rad2 = ((orbitAngle + 180f) * PI / 180.0)
                val p2 = Offset(
                    x = center.x + (outerR * kotlin.math.cos(rad2)).toFloat(),
                    y = center.y + (outerR * sin(rad2)).toFloat()
                )
                drawCircle(color = RoseGlow, radius = 4.5.dp.toPx(), center = p2)
            }
        }

        // Centered 3D Female AI Avatar portrait
        Box(
            modifier = Modifier
                .size(size * 0.75f)
                .scale(if (lowPowerMode) 1f else (0.985f + 0.015f * breathe) * reactiveBoost)
                .clip(CircleShape)
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(AuroraCyan, ElectricViolet, RoseGlow)),
                    shape = CircleShape
                )
                .background(ObsidianBlack)
        ) {
            AsyncImage(
                model = R.drawable.img_baby_ai_avatar_1798522891277,
                contentDescription = stringResource(R.string.cd_avatar),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun VoiceWaveformCanvas(
    isListening: Boolean,
    isSpeaking: Boolean,
    isThinking: Boolean,
    voiceLevel: Float,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 900 else 1800, easing = LinearEasing)
        ),
        label = "wavePhase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val barCount = 29
        val spacing = size.width / (barCount + 1)
        val barWidth = (spacing * 0.52f).coerceIn(3.dp.toPx(), 7.dp.toPx())
        val midY = size.height / 2f
        val maxHalf = size.height * 0.44f

        val energy = when {
            isListening -> 0.35f + voiceLevel.coerceIn(0f, 1f) * 0.65f
            isSpeaking -> 0.72f
            isThinking -> 0.45f
            else -> 0.14f
        }

        for (i in 0 until barCount) {
            val norm = (i.toFloat() / (barCount - 1)) * 2f - 1f
            val envelope = (1f - norm * norm).coerceAtLeast(0.12f)
            val wave = sin(phase * 1.4f + i * 0.55f)
            val barHalf = (maxHalf * energy * envelope * (0.48f + 0.52f * kotlin.math.abs(wave)))
                .coerceAtLeast(3.dp.toPx())
            val x = spacing * (i + 1) - barWidth / 2f

            val color = when {
                isSpeaking -> if (i % 2 == 0) RoseGlow else ElectricViolet
                isListening -> if (i % 2 == 0) AuroraCyan else CyberSapphire
                isThinking -> CyberSapphire
                else -> ElectricViolet.copy(alpha = 0.52f)
            }

            drawRoundRect(
                color = color,
                topLeft = Offset(x, midY - barHalf),
                size = Size(barWidth, barHalf * 2f),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun AnimatedMicButton(
    isListening: Boolean,
    isThinking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val transition = rememberInfiniteTransition(label = "micPulse")
    val pulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse"
    )
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulseAlpha"
    )

    Box(
        modifier = modifier.size(104.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isListening) {
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(pulse)
                    .background(AuroraCyan.copy(alpha = pulseAlpha), CircleShape)
            )
        }
        Surface(
            modifier = Modifier
                .size(76.dp)
                .testTag("mic_button"),
            shape = CircleShape,
            color = Color.Transparent,
            shadowElevation = if (isListening) 16.dp else 10.dp,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        brush = Brush.linearGradient(
                            colors = if (isListening) {
                                listOf(AuroraCyan, CyberSapphire)
                            } else {
                                listOf(ElectricViolet, CyberSapphire, AuroraCyan)
                            }
                        ),
                        shape = CircleShape
                    )
                    .border(1.5.dp, IceWhite.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Rounded.Stop
                        isThinking -> Icons.Rounded.GraphicEq
                        else -> Icons.Rounded.Mic
                    },
                    contentDescription = stringResource(
                        if (isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                    ),
                    tint = IceWhite,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun MetricBarRow(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.03f, 1f))
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(listOf(accent, ElectricViolet))
                    )
            )
        }
    }
}
