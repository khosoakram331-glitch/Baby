package com.example.core

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import java.net.URLEncoder
import java.util.Calendar

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

data class DeviceDiagnostics(
    val manufacturer: String,
    val model: String,
    val androidVersion: String,
    val apiLevel: Int,
    val cpuCores: Int,
    val primaryAbi: String,
    val availableRamMb: Long,
    val totalRamMb: Long,
    val availableStorageMb: Long,
    val totalStorageMb: Long,
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isLowRamDevice: Boolean
)

class PhoneActionController(private val context: Context) {

    @Volatile
    private var lastTorchState: Boolean = false

    fun getLaunchableApps(): List<InstalledAppInfo> {
        return try {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val pm = context.packageManager
            val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolveInfos
                .mapNotNull { info ->
                    val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                    if (pkg == context.packageName) return@mapNotNull null
                    val label = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    if (label.isBlank()) null else InstalledAppInfo(label, pkg)
                }
                .distinctBy { it.packageName }
                .sortedBy { it.label.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchAppByPackage(packageName: String): Result<String> {
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return Result.failure(IllegalStateException("App cannot be launched directly."))
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launchIntent)
            Result.success("Opened app successfully.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchAppByQuery(query: String): Result<String> {
        val raw = query.lowercase().trim()
        val aliasCandidates = when (raw) {
            "hisab", "calc" -> listOf("calculator", "calc")
            "ghari", "alarm app" -> listOf("clock", "alarm")
            "naqsha", "map" -> listOf("maps", "google maps")
            "tasveer", "photos" -> listOf("gallery", "photos")
            "gana", "songs", "audio" -> listOf("music", "spotify", "yt music")
            "browser", "internet" -> listOf("chrome", "browser", "firefox", "edge")
            "call", "dialer", "phone" -> return openDialer("")
            "camera", "photo" -> return openCamera()
            "whatsapp", "wp", "wa" -> listOf("whatsapp")
            "youtube", "yt" -> listOf("youtube")
            "insta", "ig" -> listOf("instagram")
            "fb" -> listOf("facebook")
            "msg", "sms", "messages" -> return openSmsComposer("", "")
            else -> listOf(raw)
        }

        val apps = getLaunchableApps()
        for (candidate in aliasCandidates) {
            val match = apps.firstOrNull { it.label.lowercase() == candidate }
                ?: apps.firstOrNull {
                    it.label.lowercase().contains(candidate) ||
                        it.packageName.lowercase().contains(candidate)
                }
            if (match != null) {
                return launchAppByPackage(match.packageName).map { "Opening ${match.label}" }
            }
        }
        return Result.failure(NoSuchElementException("Couldn't find an installed app matching \"$query\"."))
    }

    fun setTorch(enable: Boolean): Result<Boolean> {
        return try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return Result.failure(IllegalStateException("Camera/Torch service is unavailable."))
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return Result.failure(IllegalStateException("Is device par flashlight available nahi hai."))

            cameraManager.setTorchMode(cameraId, enable)
            lastTorchState = enable
            Result.success(enable)
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException("Flashlight control nahi ho saki: ${e.localizedMessage ?: "busy/unavailable"}")
            )
        }
    }

    fun isTorchOn(): Boolean = lastTorchState

    fun openCamera(): Result<String> {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Camera opened!")
        } catch (_: Exception) {
            try {
                val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                Result.success("Camera opened!")
            } catch (e: Exception) {
                Result.failure(IllegalStateException("Camera app open nahi ho saki."))
            }
        }
    }

    fun openDialer(phoneNumber: String): Result<String> {
        return try {
            val cleaned = phoneNumber.replace(Regex("[^+0-9*#]"), "")
            val uri = if (cleaned.isNotBlank()) Uri.parse("tel:$cleaned") else Uri.parse("tel:")
            val intent = Intent(Intent.ACTION_DIAL, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success(if (cleaned.isNotBlank()) "Dialer opened with $cleaned" else "Dialer opened")
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Phone dialer open nahi ho saka."))
        }
    }

    fun openSmsComposer(phoneNumber: String, message: String): Result<String> {
        return try {
            val cleaned = phoneNumber.replace(Regex("[^+0-9]"), "")
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$cleaned")).apply {
                if (message.isNotBlank()) putExtra("sms_body", message)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Messages app ready hai!")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Messages app open nahi ho saki."))
        }
    }

    fun openWhatsAppChat(phoneOrEmpty: String, message: String): Result<String> {
        return try {
            val digits = phoneOrEmpty.replace(Regex("[^0-9]"), "")
            val encoded = URLEncoder.encode(message, "UTF-8")
            val url = if (digits.isNotBlank()) {
                "https://wa.me/$digits?text=$encoded"
            } else {
                "https://api.whatsapp.com/send?text=$encoded"
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("WhatsApp chat ready hai!")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("WhatsApp ya browser open nahi ho saka."))
        }
    }

    fun openWebSearch(query: String): Result<String> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=$encoded")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Browser mein search khol di: $query")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No browser found to search."))
        }
    }

    fun openYouTubeSearch(query: String): Result<String> {
        return try {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val intent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.youtube.com/results?search_query=$encoded")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("YouTube par \"$query\" search khol diya!")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("YouTube ya browser available nahi hai."))
        }
    }

    fun openMapsSearch(place: String): Result<String> {
        val encoded = URLEncoder.encode(place.trim(), "UTF-8")
        return try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Maps mein \"$place\" khol diya!")
        } catch (_: Exception) {
            try {
                val web = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(web)
                Result.success("Maps search browser mein khol di!")
            } catch (_: Exception) {
                Result.failure(IllegalStateException("Maps app available nahi hai."))
            }
        }
    }

    fun setTimer(seconds: Int, label: String): Result<String> {
        return try {
            val safeSeconds = seconds.coerceIn(5, 86400)
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, safeSeconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Baby AI Timer" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val formatted = when {
                safeSeconds >= 3600 -> "${safeSeconds / 3600} hr ${(safeSeconds % 3600) / 60} min"
                safeSeconds >= 60 -> "${safeSeconds / 60} min${if (safeSeconds % 60 > 0) " ${safeSeconds % 60} sec" else ""}"
                else -> "$safeSeconds sec"
            }
            Result.success("Timer set for $formatted")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No compatible Clock app found for timer."))
        }
    }

    fun setAlarm(hour24: Int, minute: Int, label: String): Result<String> {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour24.coerceIn(0, 23))
                putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
                putExtra(AlarmClock.EXTRA_MESSAGE, label.ifBlank { "Baby AI Alarm" })
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val formatted = String.format(java.util.Locale.US, "%02d:%02d", hour24.coerceIn(0, 23), minute.coerceIn(0, 59))
            Result.success("Alarm prepared for $formatted ($label)")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("No compatible Clock app found to set alarm."))
        }
    }

    fun addCalendarReminder(title: String, note: String, dueAtMillis: Long): Result<String> {
        return try {
            val intent = Intent(Intent.ACTION_INSERT).apply {
                data = CalendarContract.Events.CONTENT_URI
                putExtra(CalendarContract.Events.TITLE, title.ifBlank { "Baby AI Reminder" })
                putExtra(CalendarContract.Events.DESCRIPTION, note)
                putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, dueAtMillis)
                putExtra(CalendarContract.EXTRA_EVENT_END_TIME, dueAtMillis + 30 * 60 * 1000L)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Calendar reminder opened for \"$title\"")
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Saved locally; no Calendar app available to export."))
        }
    }

    fun openSettings(action: String, friendlyName: String): Result<String> {
        return try {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            Result.success("Opened $friendlyName settings.")
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                Result.success("Opened general Settings.")
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun getDeviceDiagnostics(): DeviceDiagnostics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)

        val stat = StatFs(context.filesDir.absolutePath)
        val availStorageMb = stat.availableBytes / (1024L * 1024L)
        val totalStorageMb = stat.totalBytes / (1024L * 1024L)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        return DeviceDiagnostics(
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
            model = Build.MODEL,
            androidVersion = Build.VERSION.RELEASE ?: "Unknown",
            apiLevel = Build.VERSION.SDK_INT,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            primaryAbi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown",
            availableRamMb = memInfo.availMem / (1024L * 1024L),
            totalRamMb = memInfo.totalMem / (1024L * 1024L),
            availableStorageMb = availStorageMb,
            totalStorageMb = totalStorageMb,
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isLowRamDevice = am.isLowRamDevice
        )
    }

    fun formatCurrentTimeAndDate(lang: String): String {
        val cal = Calendar.getInstance()
        val time = android.text.format.DateFormat.format("hh:mm a", cal).toString()
        val date = android.text.format.DateFormat.format("EEEE, d MMMM yyyy", cal).toString()
        return when (lang) {
            "ur" -> "ابھی وقت $time ہے اور آج $date ہے۔"
            "roman_ur" -> "Yaar abhi waqt $time hai, aur aaj $date hai!"
            else -> "It's $time right now — today is $date."
        }
    }
}
