package com.example.core

import android.provider.Settings
import com.example.data.db.ChatMessageEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

data class AiReplyResult(
    val text: String,
    val languageCode: String,
    val engineTag: String,
    val actionLabel: String? = null,
    val isNotice: Boolean = false,
    val rememberedName: String? = null,
    val createdReminder: Triple<String, String, Long>? = null,
    val speakTextOverride: String? = null,
    val studioPhotoPrompt: String? = null,
    val studioVideoPrompt: String? = null
)

class LocalOfflineBrain(
    private val phoneActions: PhoneActionController,
    private val modelManager: GgufModelManager
) {

    suspend fun respond(
        userText: String,
        languageCode: String,
        history: List<ChatMessageEntity>,
        rememberedUserName: String,
        activeGgufName: String,
        activeGgufPath: String,
        isInternetConnected: Boolean = false
    ): AiReplyResult = withContext(Dispatchers.Default) {
        val trimmed = userText.trim()
        val lower = trimmed.lowercase()
        val engineTag = when {
            activeGgufName.isNotBlank() && LlamaCppBridge.isNativeLibraryLoaded ->
                "Local GGUF • $activeGgufName"
            activeGgufName.isNotBlank() ->
                "Offline Brain (GGUF verified)"
            else -> "Offline Friend AI"
        }
        val buddy = if (rememberedUserName.isNotBlank()) " $rememberedUserName" else ""

        // 1. Name memory
        extractUserName(trimmed)?.let { newName ->
            val reply = when (languageCode) {
                "ur" -> "بہت خوشی ہوئی $newName! میں نے آپ کا نام یاد رکھ لیا ہے۔ اب ہم پکے دوست ہیں — بتاؤ آج کیا کام کریں؟ 😊"
                "roman_ur" -> "Arey wah $newName, bohat khushi hui! Maine tumhara naam dil mein (locally!) save kar liya hai. Ab hum pakke dost hain — bolo kya madad karoon? 😊"
                else -> "So happy to meet you, $newName! I've saved your name right here on your device. Consider me your loyal offline friend—what should we do first? 😊"
            }
            return@withContext AiReplyResult(
                text = reply,
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = "Saved name locally",
                rememberedName = newName
            )
        }

        if (lower.contains("what is my name") || lower.contains("mera naam kya") ||
            lower.contains("mera name kya") || trimmed.contains("میرا نام کیا")
        ) {
            val reply = if (rememberedUserName.isNotBlank()) {
                when (languageCode) {
                    "ur" -> "آپ کا نام $rememberedUserName ہے، مجھے بالکل یاد ہے! 😊"
                    "roman_ur" -> "Tumhara naam $rememberedUserName hai yaar! Mujhe bilkul yaad hai 😊"
                    else -> "Your name is $rememberedUserName! I always remember my friends. 😊"
                }
            } else {
                when (languageCode) {
                    "ur" -> "ابھی تو آپ نے نام نہیں بتایا۔ بس کہیں: 'میرا نام ... ہے'۔"
                    "roman_ur" -> "Abhi tumne apna naam nahi bataya! Bas kaho: 'Mera naam Ali hai' — phir yaad rakh loongi."
                    else -> "You haven't told me yet! Just say \"My name is ...\" and I'll remember it locally."
                }
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag)
        }

        // 1b. Offline Photo & Video Generation triggers ("photo banao sunset", "video bana do neon city")
        val wantsVideo = Regex("(?:video\\s+(?:banao|bana\\s*do|create|make|generate)|(?:create|make|generate)\\s+(?:a\\s+|an\\s+|ai\\s+)?video)", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower) || (trimmed.contains("ویڈیو") && trimmed.contains("بنا"))
        val wantsPhoto = Regex("(?:(?:photo|tasveer|pic|picture|image|wallpaper|art)\\s+(?:banao|bana\\s*do|create|make|generate)|(?:create|make|generate|draw)\\s+(?:a\\s+|an\\s+|ai\\s+)?(?:photo|pic|picture|image|wallpaper|art))", RegexOption.IGNORE_CASE)
            .containsMatchIn(lower) || (trimmed.contains("تصویر") && trimmed.contains("بنا"))

        if (wantsVideo || wantsPhoto) {
            val cleanedPrompt = trimmed
                .replace(
                    Regex("(?:ai\\s+)?(?:video|photo|tasveer|pic|picture|image|wallpaper|art|banao|bana\\s*do|create|make|generate|draw|ki|ka|ek|free|offline|ma|mein|ویڈیو|تصویر|بناؤ|بنا\\s*دو)", RegexOption.IGNORE_CASE),
                    " "
                )
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { if (wantsVideo) "Neon futuristic city at night" else "Golden sunset over mountains" }

            return@withContext if (wantsVideo) {
                AiReplyResult(
                    text = "Zabardast$buddy! Main Offline Studio mein tumhare liye \"$cleanedPrompt\" ka free MP4 video bana rahi hoon — data OFF ho tab bhi chalega! 🎬",
                    languageCode = languageCode,
                    engineTag = "Offline Studio",
                    actionLabel = "Creating MP4",
                    studioVideoPrompt = cleanedPrompt
                )
            } else {
                AiReplyResult(
                    text = "Done$buddy! Main Offline Studio mein \"$cleanedPrompt\" ka free HD photo bana rahi hoon — zero internet! 🎨",
                    languageCode = languageCode,
                    engineTag = "Offline Studio",
                    actionLabel = "Creating PNG",
                    studioPhotoPrompt = cleanedPrompt
                )
            }
        }

        // 2. Flashlight / Torch ON-OFF
        if (lower.contains("flashlight") || lower.contains("torch") || lower.contains("flash light") ||
            (lower.contains("light") && (lower.contains("on") || lower.contains("off") || lower.contains("jala") || lower.contains("band")))
        ) {
            val turnOff = lower.contains("off") || lower.contains("band") || lower.contains("bujha") || lower.contains("close")
            val turnOn = lower.contains("on") || lower.contains("jala") || lower.contains("khol") || lower.contains("start") || !turnOff
            val targetState = if (turnOff) false else turnOn
            val res = phoneActions.setTorch(targetState)
            val reply = if (res.isSuccess) {
                when (languageCode) {
                    "ur" -> if (targetState) "فلیش لائٹ آن کر دی ہے! 🔦" else "فلیش لائٹ بند کر دی ہے۔"
                    "roman_ur" -> if (targetState) "Lo$buddy, flashlight ON kar di! 🔦" else "Flashlight band kar di$buddy!"
                    else -> if (targetState) "Flashlight is now ON! 🔦" else "Flashlight turned OFF."
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable on this device."
            }
            return@withContext AiReplyResult(
                reply, languageCode, engineTag,
                actionLabel = if (res.isSuccess) (if (targetState) "Torch ON" else "Torch OFF") else null
            )
        }

        // 3. Call / Dialer ("call 03001234567" / "0300... par call karo")
        if (Regex("\\b(call|dial|phone|mila|milao)\\b").containsMatchIn(lower) &&
            !lower.contains("recall")
        ) {
            val number = Regex("\\+?\\d[\\d\\s-]{5,15}").find(trimmed)?.value?.replace(Regex("[\\s-]"), "").orEmpty()
            val res = phoneActions.openDialer(number)
            val reply = if (res.isSuccess) {
                if (number.isNotBlank()) "Dialer khol diya hai $number ke saath — bas call button dabao!$buddy"
                else "Phone dialer khol diya hai$buddy! Number mila lo."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Dialer open nahi ho saka."
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "Opened Dialer")
        }

        // 4. WhatsApp / SMS composer
        if (lower.startsWith("whatsapp ") || lower.contains("whatsapp message") || lower.contains("whatsapp bhejo")) {
            val num = Regex("\\+?\\d[\\d\\s-]{8,15}").find(trimmed)?.value.orEmpty()
            val msg = trimmed
                .replace(Regex("(?:whatsapp\\s*(?:message|bhejo|send)?\\s*(?:to)?|\\+?\\d[\\d\\s-]{8,15}|ke liye|likho|:)", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
                .ifBlank { "Assalam-o-Alaikum!" }
            val res = phoneActions.openWhatsAppChat(num, msg)
            val reply = if (res.isSuccess) {
                "WhatsApp chat tayyar kar di hai message ke saath: \"$msg\" — bas send press kar dena! 😊"
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "WhatsApp open nahi ho saka."
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "WhatsApp ready")
        }

        if (lower.startsWith("sms ") || lower.contains("send message") || lower.contains("message bhejo") || lower.contains("text bhejo")) {
            val num = Regex("\\+?\\d[\\d\\s-]{6,15}").find(trimmed)?.value.orEmpty()
            val msg = trimmed
                .replace(Regex("(?:sms|send message|message bhejo|text bhejo|to|\\+?\\d[\\d\\s-]{6,15}|:)", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            val res = phoneActions.openSmsComposer(num, msg)
            val reply = if (res.isSuccess) "Messages app khol di hai$buddy — bas check karke send kar do!"
            else res.exceptionOrNull()?.localizedMessage ?: "Messages app open nahi ho saki."
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "SMS ready")
        }

        // 5. YouTube / Google / Maps Search (honest data-off handling)
        if (lower.contains("youtube") && (lower.contains("search") || lower.contains("play") || lower.contains("chalao") || lower.contains("dhundo"))) {
            if (!isInternetConnected) {
                return@withContext AiReplyResult(
                    text = "Data abhi OFF hai$buddy, is liye YouTube online load nahi hoga. Lekin agar chaho to main bina internet free **Offline Studio** mein video ya photo bana sakti hoon, ya phone ke saare offline kaam (alarm, timer, flashlight, camera, apps) kar sakti hoon! 😊",
                    languageCode = languageCode,
                    engineTag = engineTag,
                    actionLabel = "Offline safe"
                )
            }
            val query = trimmed
                .replace(Regex("(?:on youtube|youtube par|youtube pe|youtube|search|play|chalao|dhundo)", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ").trim()
            if (query.isNotBlank()) {
                val res = phoneActions.openYouTubeSearch(query)
                val reply = res.getOrElse { it.localizedMessage ?: "YouTube open nahi ho saka." }
                return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "YouTube search")
            }
        }

        if (lower.contains("maps") || lower.contains("direction") || lower.contains("rasta") || lower.contains("location of")) {
            val place = trimmed
                .replace(Regex("(?:open maps|show on maps|maps par|directions? to|rasta batao|location of|maps)", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ").trim()
            if (place.isNotBlank()) {
                val res = phoneActions.openMapsSearch(place)
                val note = if (!isInternetConnected) " (Data off hai — sirf cached/offline maps dikhenge.)" else ""
                return@withContext AiReplyResult(
                    res.getOrElse { it.localizedMessage ?: "Maps open nahi ho saka." } + note,
                    languageCode, engineTag, actionLabel = "Maps opened"
                )
            }
        }

        if (lower.startsWith("search ") || lower.startsWith("google ") || lower.contains("google par")) {
            if (!isInternetConnected) {
                return@withContext AiReplyResult(
                    text = "Abhi data OFF hai$buddy, to Google search load nahi ho sakti. Offline kaam jaise calculation, coding examples, reminders, alarm, flashlight, ya Offline Studio photo/video try karo!",
                    languageCode = languageCode,
                    engineTag = engineTag,
                    actionLabel = "Offline safe"
                )
            }
            val query = trimmed
                .replace(Regex("^(?:search for|search|google par|google)|(?:search karo|dhundo)$", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("\\s+"), " ").trim()
            if (query.isNotBlank()) {
                val res = phoneActions.openWebSearch(query)
                return@withContext AiReplyResult(
                    res.getOrElse { it.localizedMessage ?: "Browser open nahi ho saka." },
                    languageCode, engineTag, actionLabel = "Web search"
                )
            }
        }

        // 6. Camera
        if (lower == "camera" || lower.contains("take photo") || lower.contains("selfie") ||
            lower.contains("tasveer khinch") || lower.contains("camera kholo") || lower.contains("open camera")
        ) {
            val res = phoneActions.openCamera()
            return@withContext AiReplyResult(
                if (res.isSuccess) "Camera khol diya hai$buddy — achi si smile do! 📸" else "Camera open nahi ho saka.",
                languageCode, engineTag, actionLabel = if (res.isSuccess) "Camera opened" else null
            )
        }

        // 7. Timer ("5 min ka timer lagao" / "set timer for 10 minutes")
        if (lower.contains("timer") || trimmed.contains("ٹائمر")) {
            val seconds = parseTimerSeconds(lower)
            if (seconds != null) {
                val res = phoneActions.setTimer(seconds, "Baby AI Timer")
                val reply = res.getOrElse { it.localizedMessage ?: "Clock app timer unavailable." }
                return@withContext AiReplyResult(
                    if (res.isSuccess) "Done$buddy! $reply — waqt poora hone par ghanti baj jayegi! ⏱️" else reply,
                    languageCode, engineTag, actionLabel = if (res.isSuccess) "Timer set" else null
                )
            } else {
                return@withContext AiReplyResult(
                    "Zaroor$buddy! Duration batao — jaise '5 min ka timer lagao' ya 'set timer for 30 seconds'.",
                    languageCode, engineTag
                )
            }
        }

        // 8. Alarm (English & Roman Urdu: sade 7 baje, sawa 8 baje, pone 9 baje, subah, raat)
        if (lower.contains("alarm") || trimmed.contains("الارم")) {
            val parsedTime = parseAlarmTime(lower)
            if (parsedTime != null) {
                val (hour, minute) = parsedTime
                val res = phoneActions.setAlarm(hour, minute, "Baby AI Alarm")
                val timeStr = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
                val reply = if (res.isSuccess) {
                    when (languageCode) {
                        "ur" -> "لو جی! $timeStr کا الارم سیٹ کرنے کے لیے کلاک ایپ کھول دی گئی ہے۔ ⏰"
                        "roman_ur" -> "Lo$buddy, $timeStr ka alarm tayyar kar diya hai! Clock app mein confirm kar lena ⏰"
                        else -> "All set$buddy! I opened your Clock app for a $timeStr alarm. ⏰"
                    }
                } else {
                    res.exceptionOrNull()?.localizedMessage ?: "No Clock app found to set the alarm."
                }
                return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "Alarm $timeStr")
            } else {
                val reply = when (languageCode) {
                    "roman_ur" -> "Zaroor$buddy! Time batao — jaise 'subah 7 baje alarm lagao', 'sade 6 baje alarm', ya 'set alarm for 7:30 am'."
                    "ur" -> "ضرور! وقت بتائیں — مثلاً 'Set alarm for 7:30 am'۔"
                    else -> "Sure! Tell me the time — for example, \"Set alarm for 7:30 am\"."
                }
                return@withContext AiReplyResult(reply, languageCode, engineTag)
            }
        }

        // 9. Reminder / Quick Note
        if (lower.startsWith("remind me") || lower.contains("reminder") || lower.contains("yaad dila") ||
            lower.startsWith("note:") || lower.startsWith("save note")
        ) {
            val (title, dueMillis, friendlyDelay) = parseReminder(trimmed)
            val reply = when (languageCode) {
                "ur" -> "ٹھیک ہے$buddy، میں نے یاد دہانی محفوظ کر لی: \"$title\" ($friendlyDelay)۔"
                "roman_ur" -> "Done$buddy! Yaad rakh liya: \"$title\" ($friendlyDelay). Tools tab mein check kar sakte ho! 📝"
                else -> "Got it$buddy! Saved your reminder: \"$title\" ($friendlyDelay). Check the Tools tab anytime. 📝"
            }
            return@withContext AiReplyResult(
                text = reply,
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = "Reminder saved",
                createdReminder = Triple(title, "Created via Baby AI", dueMillis)
            )
        }

        // 10. Time & Date
        if (lower.contains("what time") || lower.contains("current time") || lower.contains("time now") ||
            lower.contains("waqt") || lower.contains("kitne baje") || lower.contains("today's date") ||
            lower.contains("what date") || lower.contains("aaj ki tareekh") ||
            trimmed.contains("وقت") || trimmed.contains("تاریخ")
        ) {
            return@withContext AiReplyResult(
                text = phoneActions.formatCurrentTimeAndDate(languageCode),
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = "Local clock"
            )
        }

        // 11. Battery & Device Info
        if ((lower.contains("battery") && !lower.contains("setting")) || lower.contains("device info") ||
            lower.contains("phone info") ||
            (lower.contains("ram") && (lower.contains("kitni") || lower.contains("free") || lower.contains("check") || lower.contains("status"))) ||
            (lower.contains("storage") && (lower.contains("kitni") || lower.contains("free") || lower.contains("check") || lower.contains("status"))) ||
            trimmed.contains("بیٹری")
        ) {
            val diag = phoneActions.getDeviceDiagnostics()
            val chargeText = if (diag.isCharging) " (charging ⚡)" else ""
            val reply = when (languageCode) {
                "ur" -> "آپ کے فون کی حالت:\n• ماڈل: ${diag.manufacturer} ${diag.model}\n• بیٹری: ${diag.batteryPercent}%$chargeText\n• RAM خالی: ${diag.availableRamMb} / ${diag.totalRamMb} MB\n• اسٹوریج خالی: ${diag.availableStorageMb / 1024} / ${diag.totalStorageMb / 1024} GB\n• اینڈرائیڈ: ${diag.androidVersion} (API ${diag.apiLevel})"
                "roman_ur" -> "Ye rahi tumhare phone ki live report$buddy:\n• Device: ${diag.manufacturer} ${diag.model}\n• Battery: ${diag.batteryPercent}%$chargeText\n• RAM free: ${diag.availableRamMb} / ${diag.totalRamMb} MB\n• Storage free: ${diag.availableStorageMb / 1024} / ${diag.totalStorageMb / 1024} GB\n• CPU: ${diag.cpuCores} cores (${diag.primaryAbi}) • Android ${diag.androidVersion}"
                else -> "Here's your live device status$buddy:\n• Device: ${diag.manufacturer} ${diag.model}\n• Battery: ${diag.batteryPercent}%$chargeText\n• RAM: ${diag.availableRamMb} / ${diag.totalRamMb} MB free\n• Storage: ${diag.availableStorageMb / 1024} / ${diag.totalStorageMb / 1024} GB free\n• Android ${diag.androidVersion} (API ${diag.apiLevel}) • ${diag.cpuCores} cores (${diag.primaryAbi})"
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "Device report")
        }

        // 12. Open Settings
        matchSettingsCommand(lower)?.let { (action, label) ->
            val res = phoneActions.openSettings(action, label)
            val reply = if (res.isSuccess) {
                when (languageCode) {
                    "ur" -> "$label کی سیٹنگز کھول دی گئی ہیں۔"
                    "roman_ur" -> "$label ki settings khol di hain$buddy!"
                    else -> "Opening $label settings for you now!"
                }
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Couldn't open $label settings."
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "$label Settings")
        }

        // 13. Read user-provided text aloud
        val readMatch = Regex("^(read this aloud|read aloud|say|speak|parho|sunao|bolo)[:\\s]+(.+)", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (readMatch != null && !lower.contains("joke") && !lower.contains("poem") && !lower.contains("shayari") && !lower.contains("kahani")) {
            val toRead = readMatch.groupValues[2].trim()
            return@withContext AiReplyResult(
                text = "Reading aloud: \"$toRead\"",
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = "Read aloud",
                speakTextOverride = toRead
            )
        }

        // 14. Open installed apps (with Roman Urdu aliases)
        extractOpenAppTarget(trimmed)?.let { target ->
            val res = phoneActions.launchAppByQuery(target)
            val reply = if (res.isSuccess) {
                "${res.getOrDefault("Opening $target")}! 😊"
            } else {
                when (languageCode) {
                    "roman_ur" -> "Yaar mujhe \"$target\" app phone mein nahi mili. Tools tab mein saari available apps dikh jayengi!"
                    "ur" -> "مجھے \"$target\" ایپ نہیں ملی۔ آپ Tools ٹیب سے دستیاب ایپس کھول سکتے ہیں۔"
                    else -> "I couldn't find an installed app matching \"$target\". You can browse launchable apps in the Tools tab!"
                }
            }
            return@withContext AiReplyResult(
                text = reply,
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = if (res.isSuccess) "Launched $target" else null
            )
        }

        // 15. Unit Conversion ("10 km to miles", "37 c to f")
        OfflineFriendBrain.matchUnitConversion(lower)?.let { converted ->
            return@withContext AiReplyResult(
                text = when (languageCode) {
                    "roman_ur" -> "Ye lo$buddy: $converted"
                    else -> "Converted: $converted"
                },
                languageCode = languageCode,
                engineTag = engineTag,
                actionLabel = "Unit Converter"
            )
        }

        // 16. Safe Offline Math Calculation
        SafeMathEvaluator.evaluate(trimmed)?.let { value ->
            val formatted = SafeMathEvaluator.format(value)
            val reply = when (languageCode) {
                "ur" -> "جواب ہے: $formatted"
                "roman_ur" -> "Iska jawab hai: **$formatted** 😊"
                else -> "The answer is **$formatted**."
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "Offline Calculator")
        }

        // 17. Greetings & identity
        if (isGreeting(lower, trimmed)) {
            val reply = when (languageCode) {
                "ur" -> "السلام علیکم$buddy! میں بیبی اے آئی ہوں، تمہاری دوست اور آف لائن اسسٹنٹ۔ بتاؤ آج کیا حال ہے اور کیا کام کریں؟ 😊"
                "roman_ur" -> "Assalam-o-Alaikum$buddy! Kaisi/kaise ho yaar? Main Baby AI hoon — tumhari dost aur offline assistant. Bolo aaj kya baat karein ya kaun sa kaam karoon? 😊"
                else -> "Hey$buddy! So good to hear from you! I'm Baby AI, your friendly offline assistant. How's your day going, and what can I do for you? 😊"
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag)
        }

        if (isCreatorQuestion(lower, trimmed)) {
            return@withContext AiReplyResult(
                text = "Mujhe Rehman ne banaya hai.",
                languageCode = "roman_ur",
                engineTag = engineTag,
                actionLabel = "Creator"
            )
        }

        if (lower.contains("who are you") || lower.contains("what is your name") ||
            lower.contains("tum kaun ho") || lower.contains("aap kaun") || trimmed.contains("آپ کون")
        ) {
            val reply = when (languageCode) {
                "ur" -> "میں بیبی اے آئی ہوں — تمہاری وفادار آف لائن دوست اور پرسنل اسسٹنٹ! اردو، رومن اردو اور انگریزی سمجھتی ہوں اور تمہارے روزمرہ کے کام کرتی ہوں۔"
                "roman_ur" -> "Main Baby AI hoon$buddy — tumhari friendly, samajhdar offline dost! Urdu, Roman Urdu aur English mein baat karti hoon, saari chats locally safe rakhti hoon, aur tumhare phone ke saare kaam (alarm, timer, flashlight, call, apps, reminders, coding, writing) karwati hoon! 💜"
                else -> "I'm Baby AI — your friendly, privacy-first offline assistant and digital companion! I speak English, Roman Urdu, and Urdu, keep all chats local, and help handle your daily phone tasks. 💜"
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag)
        }

        if (lower.contains("thank") || lower.contains("shukriya") || lower.contains("meharbani") || lower.contains("jazakallah") || trimmed.contains("شکریہ")) {
            val reply = when (languageCode) {
                "ur" -> "کوئی بات نہیں$buddy! دوستوں میں شکریہ کیسا۔ جب چاہو بلا لینا! 😊"
                "roman_ur" -> "Arre koi baat nahi$buddy! Doston mein shukriya kaisa 😄 Jab bhi zaroorat ho, bas awaaz de dena!"
                else -> "Anytime$buddy! No thanks needed between friends. Just tap the mic whenever you need me! 😊"
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag)
        }

        if (lower.contains("how are you") || lower.contains("kaise ho") || lower.contains("kaisi ho") ||
            lower.contains("kya hal") || lower.contains("kya haal") || trimmed.contains("کیسے ہو") || trimmed.contains("کیا حال")
        ) {
            val reply = when (languageCode) {
                "ur" -> "میں بالکل ٹھیک اور خوش ہوں$buddy! تم سناؤ، آج کا دن کیسا گزر رہا ہے؟"
                "roman_ur" -> "Main bilkul mast aur fit hoon$buddy! Tum sunao, aaj kaisa mood hai aur kya chal raha hai life mein? 😊"
                else -> "I'm doing awesome and ready to hang out or get stuff done! How are *you* doing today$buddy? 😊"
            }
            return@withContext AiReplyResult(reply, languageCode, engineTag)
        }

        // 18. Friend-like chat engine (jokes, mood support, motivation, stories, facts, shayari, daily chat)
        OfflineFriendBrain.matchFriendChat(lower, trimmed, languageCode, rememberedUserName)?.let {
            return@withContext it.copy(engineTag = engineTag)
        }

        // 19. Coding, Writing & General Knowledge
        OfflineKnowledgeBase.matchCodingHelp(lower, languageCode)?.let {
            return@withContext AiReplyResult(it, languageCode, engineTag, actionLabel = "Offline Coding")
        }
        OfflineKnowledgeBase.matchWritingHelp(lower, languageCode)?.let {
            return@withContext AiReplyResult(it, languageCode, engineTag, actionLabel = "Offline Writing")
        }
        OfflineKnowledgeBase.matchTopicExplanation(lower, languageCode)?.let {
            return@withContext AiReplyResult(it, languageCode, engineTag, actionLabel = "Offline Knowledge")
        }

        // 20. Conversation memory recall
        if (lower.contains("what did i just") || lower.contains("previous message") || lower.contains("pichla sawal")) {
            val prev = history.lastOrNull { it.role == "user" }
            val reply = if (prev != null) "Tumne pichli baar ye kaha tha: \"${prev.content}\""
            else "Abhi hamari nayi baat shuru hui hai$buddy!"
            return@withContext AiReplyResult(reply, languageCode, engineTag, actionLabel = "Local memory")
        }

        if (lower.contains("model status") || lower.contains("gguf status")) {
            val hw = modelManager.getDeviceHardwareSummary()
            val status = if (activeGgufPath.isNotBlank()) {
                "Imported GGUF model: $activeGgufName. Native llama.cpp runtime loaded: ${LlamaCppBridge.isNativeLibraryLoaded}."
            } else {
                "No .gguf model imported yet. Go to Settings → Offline AI Model to import one."
            }
            return@withContext AiReplyResult("$status\n\nDevice: $hw", languageCode, engineTag)
        }

        // 21. Friendly warm conversational fallback (never cold/robotic!)
        val warmFallback = when (languageCode) {
            "ur" -> "میں غور سے سن رہی ہوں$buddy! ابھی میں آف لائن ہوں، لیکن تم مجھ سے دوست کی طرح گپ شپ کر سکتے ہو یا کوئی بھی کام کہہ سکتے ہو — جیسے 'flashlight on'، '5 min timer'، 'joke sunao'، 'alarm lagao'، 'battery info' یا کسی ایپ کا نام۔ 😊"
            "roman_ur" -> "Haan$buddy, samajh rahi hoon — abhi offline mode mein mere paas is specific baat ka exact answer nahi hai, par main yahin tumhare saath hoon! Chaaho to thoda aur explain karo, ya bolo kya kaam karoon: 'flashlight on', '5 min timer', 'sade 7 baje alarm', 'camera kholo', 'call 0300...', 'joke sunao', ya 'Python code'! 😊"
            else -> "I hear you$buddy! Since I'm fully offline right now, I don't have a live open-ended answer for \"$trimmed\" yet — but I'd still love to help! Try things like \"flashlight on\", \"timer 5 min\", \"alarm 7:30 am\", \"open WhatsApp\", \"10 km to miles\", \"tell me a joke\", or ask for coding & writing help. 😊"
        }

        AiReplyResult(
            text = warmFallback,
            languageCode = languageCode,
            engineTag = engineTag
        )
    }

    private fun isCreatorQuestion(lower: String, raw: String): Boolean {
        return lower.contains("who created you") ||
            lower.contains("who made you") ||
            lower.contains("who built you") ||
            lower.contains("who developed you") ||
            lower.contains("who is your creator") ||
            lower.contains("who is your developer") ||
            lower.contains("who is your owner") ||
            lower.contains("your creator") ||
            lower.contains("kisne banaya") ||
            lower.contains("kis ne banaya") ||
            lower.contains("kisne bnaya") ||
            lower.contains("kis ne bnaya") ||
            lower.contains("tumhara creator") ||
            lower.contains("tumhara malik") ||
            lower.contains("tumhein kisne") ||
            lower.contains("tumko kisne") ||
            lower.contains("aapko kisne") ||
            lower.contains("kisne tayar kiya") ||
            raw.contains("کس نے بنایا") ||
            raw.contains("تمہیں کس نے") ||
            raw.contains("آپ کو کس نے") ||
            raw.contains("بنانے والا")
    }

    private fun isGreeting(lower: String, raw: String): Boolean {
        val cleaned = lower.replace(Regex("[^a-z\\s]"), "").trim()
        val greetings = setOf("hi", "hello", "hey", "salam", "assalam", "assalamualaikum", "aoa", "hola", "hy", "hlo", "assalam o alaikum", "salam o alaikum")
        return cleaned in greetings ||
            cleaned.startsWith("assalam ") ||
            cleaned.startsWith("salam ") ||
            raw.contains("السلام") ||
            raw.contains("سلام") ||
            raw.contains("ہیلو")
    }

    private fun extractUserName(text: String): String? {
        val patterns = listOf(
            Regex("(?:my name is|call me|i am called)\\s+([A-Za-z][A-Za-z0-9\\s]{1,22})", RegexOption.IGNORE_CASE),
            Regex("(?:mera naam|mera name)\\s+([A-Za-z]{2,20})(?:\\s+hai)?", RegexOption.IGNORE_CASE),
            Regex("میرا نام\\s+([^\\s،.]+)\\s*ہے")
        )
        val blocked = setOf("what", "kya", "not", "batao", "yaad", "tum", "aap", "hai")
        for (p in patterns) {
            val match = p.find(text)
            if (match != null) {
                val candidate = match.groupValues[1].trim().split(" ").take(2).joinToString(" ")
                if (candidate.isNotBlank() && candidate.lowercase() !in blocked) {
                    return candidate.replaceFirstChar { it.uppercase() }
                }
            }
        }
        return null
    }

    private fun extractOpenAppTarget(text: String): String? {
        val enMatch = Regex("^(?:open|launch|start)\\s+([A-Za-z0-9\\s.+_-]{2,30})$", RegexOption.IGNORE_CASE).find(text)
        if (enMatch != null) {
            val target = enMatch.groupValues[1].trim()
            if (!target.lowercase().contains("setting") && !target.lowercase().contains("flashlight") && !target.lowercase().contains("torch")) {
                return target
            }
        }
        val urMatch = Regex("^([A-Za-z0-9\\s]{2,25})\\s+(?:kholo|khol|open karo|chalao)$", RegexOption.IGNORE_CASE).find(text)
        if (urMatch != null) {
            val target = urMatch.groupValues[1].trim()
            if (!target.lowercase().contains("setting") && !target.lowercase().contains("flashlight") && !target.lowercase().contains("torch")) {
                return target
            }
        }
        return null
    }

    private fun matchSettingsCommand(lower: String): Pair<String, String>? = when {
        lower.contains("wifi") || lower.contains("wi-fi") -> Settings.ACTION_WIFI_SETTINGS to "Wi-Fi"
        lower.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS to "Bluetooth"
        lower.contains("airplane") -> Settings.ACTION_AIRPLANE_MODE_SETTINGS to "Airplane Mode"
        lower.contains("battery setting") || lower.contains("battery saver") ->
            Settings.ACTION_BATTERY_SAVER_SETTINGS to "Battery"
        lower.contains("voice setting") || lower.contains("tts") || lower.contains("text to speech") ->
            "com.android.settings.TTS_SETTINGS" to "Text-to-Speech"
        lower.contains("display") || lower.contains("brightness") -> Settings.ACTION_DISPLAY_SETTINGS to "Display"
        lower.contains("sound") || lower.contains("volume") -> Settings.ACTION_SOUND_SETTINGS to "Sound"
        lower.contains("network") || lower.contains("mobile data") -> Settings.ACTION_DATA_ROAMING_SETTINGS to "Network"
        lower.contains("setting") || lower.contains("سیٹنگ") -> Settings.ACTION_SETTINGS to "Phone"
        else -> null
    }

    private fun parseAlarmTime(lower: String): Pair<Int, Int>? {
        val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?").find(lower) ?: return null
        var hour = match.groupValues[1].toIntOrNull() ?: return null
        var minute = match.groupValues[2].toIntOrNull() ?: 0
        val mer = match.groupValues[3]

        // Support natural Roman Urdu time modifiers: sade (half past), sawa (quarter past), pone (quarter to)
        when {
            lower.contains("sade") || lower.contains("sadhe") || lower.contains("saarhe") -> minute = 30
            lower.contains("sawa") -> minute = 15
            lower.contains("pone") || lower.contains("paune") -> {
                hour = if (hour == 1) 12 else hour - 1
                minute = 45
            }
        }

        when {
            mer == "pm" && hour in 1..11 -> hour += 12
            mer == "am" && hour == 12 -> hour = 0
            mer.isEmpty() && (lower.contains("raat") || lower.contains("shaam") || lower.contains("evening") || lower.contains("night")) && hour in 1..11 -> hour += 12
            mer.isEmpty() && lower.contains("dopehar") && hour in 1..5 -> hour += 12
        }
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour to minute
    }

    private fun parseTimerSeconds(lower: String): Int? {
        val numMatch = Regex("(\\d+)\\s*(sec|second|seconds|s|min|minute|minutes|m|hr|hour|hours|ghante|ghanta)").find(lower)
            ?: return null
        val amount = numMatch.groupValues[1].toIntOrNull() ?: return null
        val unit = numMatch.groupValues[2]
        return when {
            unit.startsWith("h") || unit.startsWith("ghant") -> amount * 3600
            unit.startsWith("m") -> amount * 60
            else -> amount
        }.coerceIn(5, 86400)
    }

    private fun parseReminder(text: String): Triple<String, Long, String> {
        val lower = text.lowercase()
        val minutesMatch = Regex("(?:in\\s+)?(\\d+)\\s*(?:min|minute|minutes|m)\\b").find(lower)
        val hoursMatch = Regex("(?:in\\s+)?(\\d+)\\s*(?:hour|hours|hr|hrs|ghante|ghanta)\\b").find(lower)

        val cal = Calendar.getInstance()
        val friendly: String
        when {
            minutesMatch != null -> {
                val mins = minutesMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 1440) ?: 30
                cal.add(Calendar.MINUTE, mins)
                friendly = "in $mins min"
            }
            hoursMatch != null -> {
                val hrs = hoursMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 72) ?: 1
                cal.add(Calendar.HOUR_OF_DAY, hrs)
                friendly = "in $hrs hr"
            }
            else -> {
                cal.add(Calendar.HOUR_OF_DAY, 1)
                friendly = "in 1 hour"
            }
        }

        val title = text
            .replace(Regex("^(?:remind me to|remind me|set a? reminder to|set reminder|yaad dila(?:na|o)?|save note:?|note:)\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s*(?:in\\s+)?\\d+\\s*(?:min|minute|minutes|m|hour|hours|hr|hrs|ghante|ghanta)\\b", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { "Personal reminder" }
            .replaceFirstChar { it.uppercase() }

        return Triple(title, cal.timeInMillis, friendly)
    }
}
