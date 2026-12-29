package com.example.core

import com.example.data.db.AssistantLanguage

object LanguageDetector {
    private val urduScriptRegex = Regex("[\u0600-\u06FF\u0750-\u077F\uFB50-\uFDFF\uFE70-\uFEFF]")

    private val romanUrduTokens = setOf(
        "kya", "kaise", "kaisi", "kaisa", "mera", "meri", "mere", "aap", "aapka", "aapki",
        "tum", "tumhara", "shukriya", "meharbani", "nahi", "nahin", "haan", "han", "ji",
        "batao", "bataiye", "bataye", "kholo", "khol", "lagao", "laga", "waqt", "samay",
        "samajh", "samjhao", "likho", "likh", "madad", "salam", "assalam", "alaikum",
        "walaikum", "theek", "thik", "acha", "accha", "bohat", "bahut", "zaroori", "aaj",
        "kal", "subah", "shaam", "raat", "kitna", "kitni", "kitne", "kahan", "kab", "kyun",
        "kaun", "bhai", "yaar", "dost", "karo", "karein", "karna", "hai", "hain", "hoon",
        "hun", "tha", "thi", "hoga", "hogi", "mujhe", "mujhko", "mera", "hamara", "unka",
        "naam", "baje", "yaad", "dila", "dilao", "parh", "parho", "sunao", "bolo", "kaam",
        "khush", "shabash", "maaf", "mazrat", "pani", "khana", "dawai", "mohabbat", "pyar"
    )

    fun detect(text: String, preferred: AssistantLanguage): String {
        return when (preferred) {
            AssistantLanguage.URDU -> "ur"
            AssistantLanguage.ROMAN_URDU -> "roman_ur"
            AssistantLanguage.ENGLISH -> "en"
            AssistantLanguage.AUTO -> detectAuto(text)
        }
    }

    fun detectAuto(text: String): String {
        if (urduScriptRegex.containsMatchIn(text)) return "ur"
        val words = text.lowercase()
            .replace(Regex("[^a-z\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (words.isEmpty()) return "en"
        val hits = words.count { it in romanUrduTokens }
        return if (hits >= 2 || (words.size <= 3 && hits >= 1)) "roman_ur" else "en"
    }

    fun isRtl(languageCode: String, text: String): Boolean {
        return languageCode == "ur" || urduScriptRegex.containsMatchIn(text)
    }
}
