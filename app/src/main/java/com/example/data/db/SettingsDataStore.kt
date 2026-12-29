package com.example.data.db

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.babyAiDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "baby_ai_preferences"
)

enum class AssistantLanguage(val code: String, val displayName: String, val nativeLabel: String) {
    AUTO("auto", "Auto", "Auto"),
    ENGLISH("en", "English", "EN"),
    ROMAN_URDU("roman_ur", "Roman Urdu", "Roman UR"),
    URDU("ur", "Urdu", "اردو");

    companion object {
        fun fromCode(code: String): AssistantLanguage =
            entries.firstOrNull { it.code == code } ?: AUTO
    }
}

enum class NetworkModePreference(val code: String, val label: String) {
    OFFLINE_ONLY("offline", "Offline Only"),
    AUTO_SWITCH("auto", "Auto Switch"),
    ONLINE_PREFERRED("online", "Online Mode");

    companion object {
        fun fromCode(code: String): NetworkModePreference =
            entries.firstOrNull { it.code == code } ?: OFFLINE_ONLY
    }
}

enum class AppThemeMode(val code: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromCode(code: String): AppThemeMode =
            entries.firstOrNull { it.code == code } ?: DARK
    }
}

data class BabyAiPreferences(
    val language: AssistantLanguage = AssistantLanguage.AUTO,
    val networkMode: NetworkModePreference = NetworkModePreference.OFFLINE_ONLY,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val autoSpeakReplies: Boolean = true,
    val speechRate: Float = 0.96f,
    val speechPitch: Float = 1.08f,
    val speechVolume: Float = 0.95f,
    val selectedVoiceName: String = "",
    val lowEndOptimization: Boolean = false,
    val preferOfflineStt: Boolean = true,
    val userName: String = "Rehman",
    val activeGgufPath: String = "",
    val activeGgufName: String = ""
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val NETWORK_MODE = stringPreferencesKey("network_mode")
        val THEME_MODE = stringPreferencesKey("app_theme_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val SPEECH_VOLUME = floatPreferencesKey("speech_volume")
        val VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val LOW_END_OPT = booleanPreferencesKey("low_end_optimization")
        val PREFER_OFFLINE_STT = booleanPreferencesKey("prefer_offline_stt")
        val USER_NAME = stringPreferencesKey("remembered_user_name")
        val GGUF_PATH = stringPreferencesKey("active_gguf_path")
        val GGUF_NAME = stringPreferencesKey("active_gguf_name")
    }

    val preferences: Flow<BabyAiPreferences> = context.babyAiDataStore.data.map { prefs ->
        BabyAiPreferences(
            language = AssistantLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "auto"),
            networkMode = NetworkModePreference.fromCode(prefs[Keys.NETWORK_MODE] ?: "offline"),
            themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE] ?: "dark"),
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            speechRate = prefs[Keys.SPEECH_RATE] ?: 0.96f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.08f,
            speechVolume = prefs[Keys.SPEECH_VOLUME] ?: 0.95f,
            selectedVoiceName = prefs[Keys.VOICE_NAME] ?: "",
            lowEndOptimization = prefs[Keys.LOW_END_OPT] ?: false,
            preferOfflineStt = prefs[Keys.PREFER_OFFLINE_STT] ?: true,
            userName = prefs[Keys.USER_NAME]?.takeIf { it.isNotBlank() } ?: "Rehman",
            activeGgufPath = prefs[Keys.GGUF_PATH] ?: "",
            activeGgufName = prefs[Keys.GGUF_NAME] ?: ""
        )
    }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.babyAiDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setNetworkMode(mode: NetworkModePreference) {
        context.babyAiDataStore.edit { it[Keys.NETWORK_MODE] = mode.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.babyAiDataStore.edit { it[Keys.THEME_MODE] = mode.code }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.babyAiDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.babyAiDataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.5f, 1.8f) }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.babyAiDataStore.edit { it[Keys.SPEECH_PITCH] = pitch.coerceIn(0.7f, 1.5f) }
    }

    suspend fun setSpeechVolume(volume: Float) {
        context.babyAiDataStore.edit { it[Keys.SPEECH_VOLUME] = volume.coerceIn(0.1f, 1.0f) }
    }

    suspend fun setSelectedVoiceName(voiceName: String) {
        context.babyAiDataStore.edit { it[Keys.VOICE_NAME] = voiceName }
    }

    suspend fun setLowEndOptimization(enabled: Boolean) {
        context.babyAiDataStore.edit { it[Keys.LOW_END_OPT] = enabled }
    }

    suspend fun setPreferOfflineStt(enabled: Boolean) {
        context.babyAiDataStore.edit { it[Keys.PREFER_OFFLINE_STT] = enabled }
    }

    suspend fun setUserName(name: String) {
        context.babyAiDataStore.edit { it[Keys.USER_NAME] = name.trim().take(40) }
    }

    suspend fun setActiveGguf(path: String, name: String) {
        context.babyAiDataStore.edit {
            it[Keys.GGUF_PATH] = path
            it[Keys.GGUF_NAME] = name
        }
    }

    suspend fun clearActiveGguf() {
        context.babyAiDataStore.edit {
            it[Keys.GGUF_PATH] = ""
            it[Keys.GGUF_NAME] = ""
        }
    }
}
