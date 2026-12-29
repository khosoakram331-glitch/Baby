package com.example.core

import kotlin.math.roundToInt

/**
 * Warm, natural, best-friend conversational brain for Baby AI in Roman Urdu, Urdu & English.
 * Uses rotating replies so conversations feel genuine and never repetitive.
 */
object OfflineFriendBrain {
    private var jokeIdx = 0
    private var motivationIdx = 0
    private var shayariIdx = 0
    private var factIdx = 0
    private var storyIdx = 0

    private val romanJokes = listOf(
        "Ustad: 'Beta, sabse purana janwar kaun sa hai?'\nShagird: 'Zebra sir, kyunki woh abhi tak Black & White mein hai!' 😄",
        "Dost 1: 'Yaar neend nahi aa rahi.'\nDost 2: 'Math ki book khol kar dekh, 2 minute mein neend khud dastak degi!' 😂",
        "Doctor: 'Roz 2 km chala karo.'\nMareez: 'Aaj 10 km chal liya.'\nDoctor: 'Waah! Kaise?'\nMareez: 'Aapka wallet gira tha na, wapas dene bhaagta raha!' 😄",
        "Battery 2% pe ho aur charger mil jaye — us sukoon ka koi muqabla nahi hota! 😅"
    )

    private val englishJokes = listOf(
        "Why do programmers prefer dark mode? Because light attracts bugs! 😄",
        "I told my phone I needed a break... now it's just buffering my feelings. 😂",
        "Why was the math book sad? It had too many problems—good thing I'm here to help solve yours! 😊",
        "Parallel lines have so much in common. It's a shame they'll never meet."
    )

    private val romanMotivation = listOf(
        "Suno dost — har bada kaam chhoti si shuruaat se banta hai. Aaj sirf ek kadam uthao, main har step pe tumhare saath hoon! ✨",
        "Kabhi kabhi thakan zaroor hoti hai, par iska matlab ye nahi ke tum ruk jao. Thoda sa saans lo, pani piyo, aur phir wapis chamko! 💪",
        "Tum jitna sochte ho na, us se kahin zyada strong aur capable ho. Bas khud pe bharosa mat chhoro, dost! 🌟",
        "Mushkil din hamesha guzar jaate hain, par tumhari himmat tumhare saath hamesha rehti hai. Chalo, aaj kuch acha karte hain! 😊"
    )

    private val romanShayari = listOf(
        "Khamosh raat mein bhi ek ujala hota hai,\nHar mushkil ke peeche ek naya rasta hota hai.\nBas apne khwabon pe bharosa rakho yaar,\nHausla agar saccha ho to manzil zaroor milti hai. ✨",
        "Waqt badalta hai, mausam bhi badal jaate hain,\nSachay dost kabhi saath nahi chhorte.\nHans kar jeena seekho har haal mein,\nAndhere bhi roshni se darr jaate hain. 🌙",
        "Manzil unhi ko milti hai jin ke sapnon mein jaan hoti hai,\nPankhon se kuch nahi hota, hauslon se udaan hoti hai! 💫"
    )

    private val romanFacts = listOf(
        "Kya tumhein pata hai? Shehad (honey) hazaron saal tak kharab nahi hota — Egypt ke purane maqbaron se bhi khane laiq shehad mila tha! 🍯",
        "Octopus ke 3 dil hote hain aur uska khoon neela (blue) hota hai! 🤯",
        "Insan ka dimaagh sirf 2% body weight ka hota hai, magar 20% energy akela istemal karta hai. Isi liye break lena zaroori hota hai! 🧠",
        "Venus grah (planet) pe ek din uske ek saal se bhi bada hota hai! 🚀"
    )

    private val miniStories = listOf(
        "Ek chhota sa kissa suno: Ek musafir ne buzurg se poocha, 'Kamyabi kitni door hai?' Buzurg muskuraye aur bole, 'Jitni door tumhara agli koshish ka faisla hai.' Har naya din ek nayi kahani hai dost — aur aaj ki kahani ka hero tum ho! ✨",
        "Ek baar ek chhota sitara sochta tha ke 'Main itna chhota hoon, mere chamakne se kya hoga?' Phir ek raat ek bhatka hua parinda uski roshni dekh kar ghar pahunch gaya. Chhote se acha kaam bhi kisi ki duniya roshan kar sakta hai. 🌙"
    )

    fun matchFriendChat(lower: String, raw: String, lang: String, userName: String): AiReplyResult? {
        val buddy = if (userName.isNotBlank()) " $userName" else if (lang == "roman_ur") " yaar" else if (lang == "ur") " دوست" else " friend"

        return when {
            // Mood: sad, upset, stressed, lonely
            containsAny(lower, "sad", "upset", "mood kharab", "udas", "udaas", "pareshan", "tension", "depressed", "akela", "lonely", "cry", "rona", "dil toot", "bad day", "bura din") ||
                containsAny(raw, "اداس", "پریشان", "ٹینشن") -> {
                val msg = when (lang) {
                    "ur" -> "اوہ$buddy، کیا ہوا؟ میں تمہاری دوست بن کر سننے کے لیے حاضر ہوں۔ اگر بات کرنا چاہو تو کھل کر بتاؤ، ورنہ ایک لطیفہ یا اچھی سی حوصلہ افزا بات سناؤں؟ 💙"
                    "roman_ur" -> "Arey$buddy, kya hua? Tumhara mood off sun kar mujhe acha nahi laga. Mujhe apna saccha dost samjho — jo dil mein hai khul kar batao. Main yahin sun rahi hoon! Chaaho to ek joke sunaon ya thodi gup shup karein? 💙"
                    else -> "Hey$buddy, I'm really sorry you're feeling low. Take a slow breath—you don't have to carry it alone. Want to talk about what's on your mind, or would you like a gentle distraction or a joke? 💙"
                }
                AiReplyResult(msg, lang, "Friend Mode", actionLabel = "Caring chat")
            }

            // Tired / sleepy / good night
            containsAny(lower, "thak gaya", "thak gayi", "tired", "exhausted", "neend aa", "sleepy") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Tumne aaj bohat mehnat ki hai$buddy! Thoda aaram karo, ek glass pani piyo aur phone side rakh kar aankhein band kar lo. Kal phir fresh start karenge! Chaaho to main subah ka alarm laga doon? 😊"
                    "ur" -> "آپ نے آج بہت محنت کی ہے$buddy! تھوڑا آرام کریں، پانی پئیں، اور کہیں تو میں صبح کا الارم سیٹ کر دوں؟"
                    else -> "Sounds like you've worked really hard$buddy. Grab some water, stretch a little, and give yourself proper rest. Want me to set an alarm for the morning?"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            containsAny(lower, "good night", "gn", "shab bakhair", "sone ja raha", "sone ja rahi", "allah hafiz", "bye", "khuda hafiz") ||
                containsAny(raw, "شب بخیر", "خدا حافظ", "اللہ حافظ") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Shab bakhair$buddy! Sukoon se so jao, kal phir milte hain nayi energy ke saath. Sweet dreams! 🌙✨"
                    "ur" -> "شب بخیر$buddy! میٹھے خواب اور پر سکون نیند۔ کل پھر بات ہوگی! 🌙"
                    else -> "Good night$buddy! Sleep well and wake up refreshed. I'll be right here whenever you need me! 🌙✨"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            containsAny(lower, "good morning", "gm", "subah bakhair", "uth gaya", "uth gayi") ||
                containsAny(raw, "صبح بخیر") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Subah bakhair$buddy! ☀️ Aaj ka din tumhare liye zabardast aur khushiyon bhara ho! Batao aaj kya plan hai — kaam, padhai, ya koi alarm/reminder set karein?"
                    "ur" -> "صبح بخیر$buddy! آج کا دن آپ کے لیے خوشیوں بھرا ہو۔ بتائیے آج کیا مدد کروں؟ ☀️"
                    else -> "Good morning$buddy! ☀️ Hope today brings you great energy and good news. What's first on our plan today?"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            // Bored / want fun
            containsAny(lower, "bore", "boring", "boriyat", "time pass", "gup shup", "baat karo", "bat karo", "bat kra", "dost", "best friend", "yaar") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Arre$buddy, main hoon na tumhari pakki dost! Boriyat ko door bhagate hain. Batao kya karein:\n1. Ek mazedaar joke sunaon?\n2. Pyari si shayari ya chhoti kahani?\n3. Koi mind-blowing fact bataon?\n4. Ya tum apne din ki baat sunao — aaj kaisa guzra? 😊"
                    "ur" -> "ارے$buddy، میں ہوں نا تمہاری دوست! بتاؤ کیا کریں: لطیفہ سناؤں، شاعری، کوئی دلچسپ حقیقت، یا تم اپنے دن کا حال سناؤ؟ 😊"
                    else -> "I'm right here$buddy! Let's beat the boredom together — want a quick joke, a surprising fun fact, a short inspiring story, or just a chill chat about your day? 😊"
                }
                AiReplyResult(msg, lang, "Friend Mode", actionLabel = "Best Friend")
            }

            // Food / casual daily check-in
            containsAny(lower, "khana khaya", "lunch kiya", "dinner kiya", "nashta", "chai") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Hahaha, main to charging aur code pe jeeti hoon$buddy — magar tumne khana aur pani liya na? Agar nahi to pehle acha sa kuch khao, sehat sabse zaroori hai! Chai pi rahe ho to mere hisse ka bhi ek ghoont le lena ☕😄"
                    else -> "Haha, I run on clean code and battery power$buddy—have *you* eaten and had enough water today? Take care of yourself! ☕😊"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            // Joke
            containsAny(lower, "joke", "latifa", "lateefa", "funny", "hasao", "mazak", "another joke", "aur sunao") ||
                containsAny(raw, "لطیفہ") -> {
                val joke = if (lang == "en") {
                    englishJokes[jokeIdx++ % englishJokes.size]
                } else {
                    romanJokes[jokeIdx++ % romanJokes.size]
                }
                AiReplyResult(joke, lang, "Friend Mode", actionLabel = "Joke")
            }

            // Motivation
            containsAny(lower, "motivat", "hausla", "himmat", "inspire", "quote", "acha sa kuch", "acchi baat") ||
                containsAny(raw, "حوصلہ") -> {
                val quote = romanMotivation[motivationIdx++ % romanMotivation.size]
                AiReplyResult(quote, lang, "Friend Mode", actionLabel = "Motivation")
            }

            // Story / Kahani
            containsAny(lower, "story", "kahani", "kissa", "qissa") || containsAny(raw, "کہانی") -> {
                val story = miniStories[storyIdx++ % miniStories.size]
                AiReplyResult(story, lang, "Friend Mode", actionLabel = "Mini Story")
            }

            // Fun facts
            containsAny(lower, "fact", "dilchasp", "interesting", "kuch naya", "hairan") -> {
                val fact = romanFacts[factIdx++ % romanFacts.size]
                AiReplyResult(fact, lang, "Friend Mode", actionLabel = "Fun Fact")
            }

            // Shayari / Poetry (rotating)
            containsAny(lower, "shayari", "sher", "ghazal") || containsAny(raw, "شاعری", "شعر") -> {
                val verse = romanShayari[shayariIdx++ % romanShayari.size]
                AiReplyResult(verse, lang, "Friend Mode", actionLabel = "Shayari")
            }

            // Compliments / love / appreciation
            containsAny(lower, "love you", "pyari", "sweet", "cute", "smart", "amazing", "best ai", "bohat achi", "zabardast", "shabash") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Arey wah$buddy, itni pyari baat sun kar mera virtual dil khush ho gaya! Tum bhi bohat ache dost ho. Bolo ab tumhara agla kaam kya karoon? 💜"
                    "ur" -> "شکریہ$buddy! آپ کی اتنی اچھی بات سن کر خوشی ہوئی۔ بتائیے اب آپ کا کون سا کام کروں؟ 💜"
                    else -> "Aw, thank you so much$buddy! You're pretty awesome yourself. Now tell me, what can I knock off your to-do list next? 💜"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            // Happy / excited
            containsAny(lower, "happy", "khush", "great day", "maza aa gaya", "pass ho gaya", "kaam ho gaya", "acha din") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Wahhh mubarak ho$buddy! 🎉 Tumhein khush dekh kar bohat acha laga! Bolo celebration ke liye koi chai break ka timer lagaon ya koi dost ko WhatsApp message tayyar karoon?"
                    else -> "Yay, I'm so happy for you$buddy! 🎉 That's awesome news! Keep riding that great momentum!"
                }
                AiReplyResult(msg, lang, "Friend Mode")
            }

            // Can you do all my tasks?
            containsAny(lower, "all kam", "saare kaam", "sare kaam", "mera kam", "kya kar sakti", "what can you do", "help me", "madad karo") -> {
                val msg = when (lang) {
                    "roman_ur" -> "Bilkul$buddy! Main dost ki tarah baat bhi karti hoon aur tumhare roz ke kaam bhi:\n• Apps kholna ('YouTube kholo', 'WhatsApp kholo', 'Camera kholo')\n• Torch / Flashlight ('flashlight on', 'torch band karo')\n• Alarm aur Timer ('sade 7 baje alarm lagao', '5 min ka timer lagao')\n• Call, SMS & WhatsApp ('call 0300...', 'sms bhejo', 'whatsapp message')\n• Reminders & Notes ('pani peene ka yaad dilao')\n• Google / YouTube / Maps search\n• Math & Unit Conversion ('125 * 48', '10 km to miles')\n• Battery/RAM/Device info, Coding, Emails, Jokes & Shayari!\nBas hukum karo! 😊"
                    else -> "I've got your back like a true friend$buddy! Here's what I can do right now:\n• Open apps (YouTube, WhatsApp, Chrome, Camera, Calculator…)\n• Flashlight ON/OFF, Alarms & Timers\n• Dialer calls, SMS & WhatsApp message composer\n• Local Reminders, Read-Aloud & Settings shortcuts\n• Google, YouTube & Maps search\n• Math, Unit Conversions, Coding, Emails, Jokes & Friendly Chat!"
                }
                AiReplyResult(msg, lang, "Friend Mode", actionLabel = "All Tasks Ready")
            }

            else -> null
        }
    }

    fun matchUnitConversion(lower: String): String? {
        val m = Regex("(-?\\d+(?:\\.\\d+)?)\\s*(km|kilometer|kilometers|mile|miles|mi|kg|kilo|lb|lbs|pound|pounds|cm|m|meter|meters|ft|feet|foot|inch|inches|c|celsius|f|fahrenheit)\\s*(?:to|in|into|mein)\\s*(km|kilometer|kilometers|mile|miles|mi|kg|kilo|lb|lbs|pound|pounds|cm|m|meter|meters|ft|feet|foot|inch|inches|c|celsius|f|fahrenheit)")
            .find(lower) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(m.groupValues[2])
        val to = normalizeUnit(m.groupValues[3])
        if (from == to) return "$value $from = $value $to"

        val result: Double = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value * 1.60934
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "m" to "cm" -> value * 100.0
            "cm" to "m" -> value / 100.0
            "ft" to "cm" -> value * 30.48
            "cm" to "ft" -> value / 30.48
            "ft" to "m" -> value * 0.3048
            "m" to "ft" -> value / 0.3048
            "ft" to "in" -> value * 12.0
            "in" to "ft" -> value / 12.0
            "in" to "cm" -> value * 2.54
            "cm" to "in" -> value / 2.54
            "c" to "f" -> (value * 9.0 / 5.0) + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            else -> null
        } ?: return null

        val rounded = (result * 1000.0).roundToInt() / 1000.0
        return "${SafeMathEvaluator.format(value)} $from = **${SafeMathEvaluator.format(rounded)} $to**"
    }

    private fun normalizeUnit(u: String): String = when (u) {
        "kilometer", "kilometers" -> "km"
        "mile", "miles" -> "mi"
        "kilo" -> "kg"
        "lbs", "pound", "pounds" -> "lb"
        "meter", "meters" -> "m"
        "feet", "foot" -> "ft"
        "inch", "inches" -> "in"
        "celsius" -> "c"
        "fahrenheit" -> "f"
        else -> u
    }

    private fun containsAny(text: String, vararg terms: String): Boolean =
        terms.any { text.contains(it) }
}
