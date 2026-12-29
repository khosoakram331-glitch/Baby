package com.example.ui.screens

import android.provider.Settings
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardVoice
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.DeviceDiagnostics
import com.example.core.InstalledAppInfo
import com.example.core.NetworkStatus
import com.example.data.db.ReminderEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricBarRow
import com.example.ui.components.SectionHeader
import com.example.ui.theme.AmberOffline
import com.example.ui.theme.CoralError
import com.example.ui.theme.CyberSapphire
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.IceWhite
import com.example.ui.theme.RoseGlow
import java.util.Calendar
import java.util.Locale

private data class SettingsShortcut(
    val label: String,
    val action: String,
    val icon: ImageVector
)

private val settingsShortcuts = listOf(
    SettingsShortcut("Wi-Fi", Settings.ACTION_WIFI_SETTINGS, Icons.Rounded.Wifi),
    SettingsShortcut("Bluetooth", Settings.ACTION_BLUETOOTH_SETTINGS, Icons.Rounded.Bluetooth),
    SettingsShortcut("Display", Settings.ACTION_DISPLAY_SETTINGS, Icons.Rounded.Brightness6),
    SettingsShortcut("Sound", Settings.ACTION_SOUND_SETTINGS, Icons.Rounded.VolumeUp),
    SettingsShortcut("TTS Voices", "com.android.settings.TTS_SETTINGS", Icons.Rounded.RecordVoiceOver),
    SettingsShortcut("Voice Input", Settings.ACTION_INPUT_METHOD_SETTINGS, Icons.Rounded.KeyboardVoice),
    SettingsShortcut("All Settings", Settings.ACTION_SETTINGS, Icons.Rounded.Settings),
)

@Composable
fun ToolsScreen(
    diagnostics: DeviceDiagnostics,
    networkStatus: NetworkStatus,
    installedApps: List<InstalledAppInfo>,
    reminders: List<ReminderEntity>,
    isSpeaking: Boolean,
    isTorchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenSms: () -> Unit,
    onStartQuickTimer: (Int) -> Unit,
    onSetAlarm: (Int, Int, String) -> Unit,
    onAddReminder: (String, String, Long, Boolean) -> Unit,
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onReadTextAloud: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onOpenSettings: (String, String) -> Unit,
    onLaunchApp: (String, String) -> Unit,
    onRefreshDevice: () -> Unit,
    modifier: Modifier = Modifier
) {
    var alarmHour by remember { mutableIntStateOf(7) }
    var alarmMinute by remember { mutableIntStateOf(0) }
    var alarmLabel by remember { mutableStateOf("Wake up") }

    var reminderTitle by remember { mutableStateOf("") }
    var reminderMinutes by remember { mutableIntStateOf(30) }
    var exportToCalendar by remember { mutableStateOf(false) }

    var textToRead by remember { mutableStateOf("") }
    var appFilter by remember { mutableStateOf("") }

    val filteredApps = remember(installedApps, appFilter) {
        if (appFilter.isBlank()) installedApps
        else installedApps.filter { it.label.contains(appFilter, ignoreCase = true) }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Phone Tools",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Local Android actions & device telemetry",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                IconButton(onClick = onRefreshDevice, modifier = Modifier.testTag("tools_refresh_btn")) {
                    Icon(Icons.Rounded.Refresh, "Refresh device info", tint = MaterialTheme.colorScheme.tertiary)
                }
            }

            // 0. Quick Phone Actions Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                item {
                    Surface(
                        modifier = Modifier.height(56.dp).testTag("tools_torch_btn"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isTorchOn) AmberOffline.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (isTorchOn) AmberOffline else MaterialTheme.colorScheme.outline),
                        onClick = onToggleTorch
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                if (isTorchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                null,
                                tint = if (isTorchOn) AmberOffline else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(if (isTorchOn) "Torch ON" else "Torch OFF", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.height(56.dp).testTag("tools_camera_btn"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = onOpenCamera
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CameraAlt, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text("Camera", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.height(56.dp).testTag("tools_dialer_btn"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = onOpenDialer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Call, null, tint = EmeraldOnline, modifier = Modifier.size(18.dp))
                            Text("Dialer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.height(56.dp).testTag("tools_sms_btn"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = onOpenSms
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Message, null, tint = ElectricViolet, modifier = Modifier.size(18.dp))
                            Text("SMS", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                item {
                    Surface(
                        modifier = Modifier.height(56.dp).testTag("tools_timer_5m_btn"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { onStartQuickTimer(300) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Timer, null, tint = RoseGlow, modifier = Modifier.size(18.dp))
                            Text("5m Timer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // 1. Device Info & Local AI Readiness
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = MaterialTheme.colorScheme.tertiary)
                    Text("${diagnostics.manufacturer} ${diagnostics.model}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Android ${diagnostics.androidVersion} (API ${diagnostics.apiLevel}) • ${diagnostics.cpuCores} cores (${diagnostics.primaryAbi}) • ${networkStatus.transportLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                val ramUsedFrac = if (diagnostics.totalRamMb > 0) {
                    1f - (diagnostics.availableRamMb.toFloat() / diagnostics.totalRamMb.toFloat())
                } else 0.5f
                MetricBarRow(
                    label = "RAM Available",
                    valueText = "${diagnostics.availableRamMb} / ${diagnostics.totalRamMb} MB",
                    progress = ramUsedFrac,
                    accent = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(10.dp))
                val storageUsedFrac = if (diagnostics.totalStorageMb > 0) {
                    1f - (diagnostics.availableStorageMb.toFloat() / diagnostics.totalStorageMb.toFloat())
                } else 0.5f
                MetricBarRow(
                    label = "Internal Storage Free",
                    valueText = "${diagnostics.availableStorageMb / 1024} / ${diagnostics.totalStorageMb / 1024} GB",
                    progress = storageUsedFrac,
                    accent = CyberSapphire
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Battery: ${if (diagnostics.batteryPercent >= 0) "${diagnostics.batteryPercent}%" else "N/A"}${if (diagnostics.isCharging) " • Charging" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (diagnostics.batteryPercent in 0..20) AmberOffline else EmeraldOnline
                    )
                    if (diagnostics.isLowRamDevice) {
                        Text("Low-RAM Mode", style = MaterialTheme.typography.labelSmall, color = AmberOffline)
                    }
                }
            }

            // 2. Quick Alarm
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Set Alarm", "Opens your Clock app with pre-filled time")
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { alarmHour = (alarmHour + 1) % 24 },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("alarm_hour_btn")
                    ) {
                        Text(String.format(Locale.US, "Hour: %02d", alarmHour), color = MaterialTheme.colorScheme.onSurface)
                    }
                    OutlinedButton(
                        onClick = { alarmMinute = (alarmMinute + 15) % 60 },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("alarm_minute_btn")
                    ) {
                        Text(String.format(Locale.US, "Min: %02d", alarmMinute), color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = alarmLabel,
                    onValueChange = { alarmLabel = it },
                    modifier = Modifier.fillMaxWidth().testTag("alarm_label_input"),
                    label = { Text("Alarm label") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onSetAlarm(alarmHour, alarmMinute, alarmLabel) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("tools_set_alarm_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                ) {
                    Icon(Icons.Rounded.Alarm, null, tint = IceWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(String.format(Locale.US, "Prepare %02d:%02d Alarm", alarmHour, alarmMinute), color = IceWhite)
                }
            }

            // 3. Read User-Provided Text Aloud
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Read Text Aloud", "Uses Baby AI's offline female TTS voice")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = textToRead,
                    onValueChange = { textToRead = it },
                    modifier = Modifier.fillMaxWidth().testTag("read_text_input"),
                    placeholder = { Text("Paste or type English, Roman Urdu, or اردو text…") },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.tertiary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { if (textToRead.isNotBlank()) onReadTextAloud(textToRead) },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("read_aloud_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberSapphire)
                    ) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = IceWhite, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Read Aloud", color = IceWhite)
                    }
                    if (isSpeaking) {
                        OutlinedButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.height(48.dp).testTag("stop_read_btn")
                        ) {
                            Icon(Icons.Rounded.Stop, null, tint = RoseGlow)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop", color = RoseGlow)
                        }
                    }
                }
            }

            // 4. Local Reminders
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader("Local Reminders", "Saved in Room DB • optional Calendar export")
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = reminderTitle,
                    onValueChange = { reminderTitle = it },
                    modifier = Modifier.fillMaxWidth().testTag("reminder_title_input"),
                    placeholder = { Text("e.g., Drink water, Take medicine, Call Ammi") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(15 to "15m", 30 to "30m", 60 to "1h", 180 to "3h").forEach { (mins, label) ->
                        val selected = reminderMinutes == mins
                        Surface(
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricViolet else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) ElectricViolet else MaterialTheme.colorScheme.outlineVariant),
                            onClick = { reminderMinutes = mins }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) IceWhite else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = exportToCalendar,
                        onCheckedChange = { exportToCalendar = it },
                        colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.tertiary)
                    )
                    Text("Also open Android Calendar app", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
                Button(
                    onClick = {
                        if (reminderTitle.isNotBlank()) {
                            val cal = Calendar.getInstance().apply { add(Calendar.MINUTE, reminderMinutes) }
                            onAddReminder(reminderTitle, "Baby AI reminder", cal.timeInMillis, exportToCalendar)
                            reminderTitle = ""
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("add_reminder_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = IceWhite, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Reminder", color = IceWhite)
                }

                if (reminders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        reminders.take(8).forEach { rem ->
                            val timeStr = DateFormat.format("dd MMM, hh:mm a", rem.dueAtMillis).toString()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { onToggleReminder(rem.id, !rem.isCompleted) }) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = "Toggle reminder",
                                            tint = if (rem.isCompleted) EmeraldOnline else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rem.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (rem.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(timeStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    IconButton(onClick = { onDeleteReminder(rem.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete reminder", tint = CoralError)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Phone Settings Shortcuts
            SectionHeader("Phone Settings", "Open system controls & download offline voice packs")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(settingsShortcuts) { item ->
                    Surface(
                        modifier = Modifier.height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { onOpenSettings(item.action, item.label) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(item.icon, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Text(item.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // 6. Open Installed Applications
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Apps, null, tint = ElectricViolet)
                    SectionHeader("Installed Apps", "${installedApps.size} launchable apps")
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = appFilter,
                    onValueChange = { appFilter = it },
                    modifier = Modifier.fillMaxWidth().testTag("apps_search_field"),
                    placeholder = { Text("Search apps to launch…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.tertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricViolet,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (filteredApps.isEmpty()) {
                    Text(
                        text = "No matching launchable apps visible.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredApps.take(15).forEach { app ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                onClick = { onLaunchApp(app.packageName, app.label) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Open",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
