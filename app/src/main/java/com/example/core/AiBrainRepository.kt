package com.example.core

import com.example.data.db.ChatMessageEntity
import com.example.data.db.NetworkModePreference

/**
 * Single AI gateway interface for Baby AI.
 * Routes offline mode to LocalOfflineBrain (100% local) and online mode to a clearly
 * labeled placeholder notice since Firebase AI Logic setup was declined.
 */
interface AiBrainRepository {
    suspend fun generateReply(
        userText: String,
        languageCode: String,
        history: List<ChatMessageEntity>,
        rememberedUserName: String,
        activeGgufName: String,
        activeGgufPath: String,
        networkMode: NetworkModePreference,
        isInternetConnected: Boolean
    ): AiReplyResult
}

class DefaultAiBrainRepository(
    private val localBrain: LocalOfflineBrain
) : AiBrainRepository {

    override suspend fun generateReply(
        userText: String,
        languageCode: String,
        history: List<ChatMessageEntity>,
        rememberedUserName: String,
        activeGgufName: String,
        activeGgufPath: String,
        networkMode: NetworkModePreference,
        isInternetConnected: Boolean
    ): AiReplyResult {
        val shouldAttemptOnline = isInternetConnected && networkMode == NetworkModePreference.ONLINE_PREFERRED

        if (shouldAttemptOnline) {
            // Firebase AI Logic was declined during setup; never embed API keys or fake cloud calls.
            val localFallback = localBrain.respond(
                userText = userText,
                languageCode = languageCode,
                history = history,
                rememberedUserName = rememberedUserName,
                activeGgufName = activeGgufName,
                activeGgufPath = activeGgufPath,
                isInternetConnected = isInternetConnected
            )
            val notice = when (languageCode) {
                "ur" -> "نوٹ: آن لائن Gemini AI کے لیے Firebase AI Logic سیٹ اپ ضروری ہے (جو مسترد کر دیا گیا تھا)۔ اس لیے میں نے لوکل آف لائن انجن سے جواب دیا ہے:\n\n"
                "roman_ur" -> "Note: Live Online Gemini AI ke liye Firebase AI Logic setup zaroori hai (jo decline kiya gaya tha). Is liye maine aapke local offline engine se jawab diya hai:\n\n"
                else -> "Online AI Notice: Live Gemini responses require Firebase AI Logic setup (declined during setup). Here is my offline local answer instead:\n\n"
            }
            return localFallback.copy(
                text = notice + localFallback.text,
                engineTag = "Offline Fallback",
                isNotice = true
            )
        }

        // Offline Only or Auto Switch (while offline or without Firebase AI Logic enabled)
        return localBrain.respond(
            userText = userText,
            languageCode = languageCode,
            history = history,
            rememberedUserName = rememberedUserName,
            activeGgufName = activeGgufName,
            activeGgufPath = activeGgufPath,
            isInternetConnected = isInternetConnected
        )
    }
}
