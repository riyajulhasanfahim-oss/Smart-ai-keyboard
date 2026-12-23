package com.example.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class KeyboardLanguage(val code: String, val label: String, val nativeLabel: String) {
    BANGLA("bn", "Bangla", "বাংলা"),
    ENGLISH("en", "English", "English")
}

enum class BanglaLayoutType(val id: String, val label: String, val subtitle: String) {
    ALPHABETICAL("alphabetical", "Alphabetical", "বর্ণমালা · স্বরবর্ণ ও ব্যঞ্জনবর্ণ"),
    PHONETIC("phonetic", "Phonetic", "Avro-style · ami → আমি"),
    PROBHAT("probhat", "Probhat", "প্রভাত · দ্রুত টাইপিং")
}

data class KeyboardSettings(
    val themeId: String = "obsidian_teal",
    val banglaLayout: BanglaLayoutType = BanglaLayoutType.ALPHABETICAL,
    val defaultLanguage: KeyboardLanguage = KeyboardLanguage.BANGLA,
    val vibrateOnKey: Boolean = true,
    val soundOnKey: Boolean = false,
    val showNumberRow: Boolean = false,
    val autoCapitalize: Boolean = true,
    val clipboardEnabled: Boolean = true,
    val keyHeightScale: Float = 1.0f,
    val onboardingCompleted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val enabledLanguages: Set<String> = setOf("bn", "en"),
    val charactersTypedToday: Int = 0,
    val aiTasksUsedLocal: Int = 0,
    val voiceLanguage: KeyboardLanguage = KeyboardLanguage.BANGLA
)

class KeyboardPreferences private constructor(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSnapshot())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSnapshot()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun readSnapshot(): KeyboardSettings {
        val storedDate = prefs.getString(KEY_COUNT_DATE, "")
        val today = todayKey()
        val typedToday = if (storedDate == today) prefs.getInt(KEY_CHARS_TODAY, 0) else 0
        val layoutId = prefs.getString(KEY_BANGLA_LAYOUT, BanglaLayoutType.ALPHABETICAL.id)
        val layout = BanglaLayoutType.entries.firstOrNull { it.id == layoutId }
            ?: BanglaLayoutType.ALPHABETICAL
        val langCode = prefs.getString(KEY_DEFAULT_LANG, KeyboardLanguage.BANGLA.code)
        val lang = KeyboardLanguage.entries.firstOrNull { it.code == langCode }
            ?: KeyboardLanguage.BANGLA
        val voiceCode = prefs.getString(KEY_VOICE_LANG, KeyboardLanguage.BANGLA.code)
        val voiceLang = KeyboardLanguage.entries.firstOrNull { it.code == voiceCode }
            ?: KeyboardLanguage.BANGLA
        val langs = prefs.getStringSet(KEY_ENABLED_LANGS, setOf("bn", "en"))?.toSet()
            ?: setOf("bn", "en")

        return KeyboardSettings(
            themeId = prefs.getString(KEY_THEME_ID, "obsidian_teal") ?: "obsidian_teal",
            banglaLayout = layout,
            defaultLanguage = lang,
            vibrateOnKey = prefs.getBoolean(KEY_VIBRATE, true),
            soundOnKey = prefs.getBoolean(KEY_SOUND, false),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false),
            autoCapitalize = prefs.getBoolean(KEY_AUTO_CAP, true),
            clipboardEnabled = prefs.getBoolean(KEY_CLIPBOARD_ENABLED, true),
            keyHeightScale = prefs.getFloat(KEY_HEIGHT_SCALE, 1.0f).coerceIn(0.85f, 1.25f),
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            privacyAccepted = prefs.getBoolean(KEY_PRIVACY_ACCEPTED, false),
            enabledLanguages = langs + "en",
            charactersTypedToday = typedToday,
            aiTasksUsedLocal = prefs.getInt(KEY_AI_TASKS_USED, 0),
            voiceLanguage = voiceLang
        )
    }

    fun snapshot(): KeyboardSettings = readSnapshot()

    fun setThemeId(themeId: String) {
        prefs.edit().putString(KEY_THEME_ID, themeId).apply()
    }

    fun setBanglaLayout(layout: BanglaLayoutType) {
        prefs.edit().putString(KEY_BANGLA_LAYOUT, layout.id).apply()
    }

    fun setDefaultLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_DEFAULT_LANG, language.code).apply()
    }

    fun setVoiceLanguage(language: KeyboardLanguage) {
        prefs.edit().putString(KEY_VOICE_LANG, language.code).apply()
    }

    fun setVibrateOnKey(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VIBRATE, enabled).apply()
    }

    fun setSoundOnKey(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    fun setShowNumberRow(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_NUMBER_ROW, enabled).apply()
    }

    fun setAutoCapitalize(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_CAP, enabled).apply()
    }

    fun setClipboardEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLIPBOARD_ENABLED, enabled).apply()
    }

    fun setKeyHeightScale(scale: Float) {
        prefs.edit().putFloat(KEY_HEIGHT_SCALE, scale.coerceIn(0.85f, 1.25f)).apply()
    }

    fun setOnboardingCompleted(done: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, done).apply()
    }

    fun setPrivacyAccepted(accepted: Boolean) {
        prefs.edit().putBoolean(KEY_PRIVACY_ACCEPTED, accepted).apply()
    }

    fun toggleLanguageEnabled(code: String) {
        if (code == "en") return // English always stays available as fallback
        val current = _settings.value.enabledLanguages.toMutableSet()
        if (current.contains(code)) current.remove(code) else current.add(code)
        prefs.edit().putStringSet(KEY_ENABLED_LANGS, current).apply()
    }

    /**
     * Increments only a privacy-safe integer counter for today's typed characters.
     * Never stores or inspects the actual characters typed.
     */
    fun incrementTypedCount(delta: Int = 1) {
        if (delta <= 0) return
        val today = todayKey()
        val storedDate = prefs.getString(KEY_COUNT_DATE, "")
        val current = if (storedDate == today) prefs.getInt(KEY_CHARS_TODAY, 0) else 0
        prefs.edit()
            .putString(KEY_COUNT_DATE, today)
            .putInt(KEY_CHARS_TODAY, current + delta)
            .apply()
    }

    fun incrementAiTaskCount() {
        val current = prefs.getInt(KEY_AI_TASKS_USED, 0)
        prefs.edit().putInt(KEY_AI_TASKS_USED, current + 1).apply()
    }

    companion object {
        private const val PREFS_NAME = "smart_ai_keyboard_prefs"
        private const val KEY_THEME_ID = "theme_id"
        private const val KEY_BANGLA_LAYOUT = "bangla_layout"
        private const val KEY_DEFAULT_LANG = "default_lang"
        private const val KEY_VOICE_LANG = "voice_lang"
        private const val KEY_VIBRATE = "vibrate_on_key"
        private const val KEY_SOUND = "sound_on_key"
        private const val KEY_NUMBER_ROW = "show_number_row"
        private const val KEY_AUTO_CAP = "auto_capitalize"
        private const val KEY_CLIPBOARD_ENABLED = "clipboard_enabled"
        private const val KEY_HEIGHT_SCALE = "key_height_scale"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_PRIVACY_ACCEPTED = "privacy_accepted"
        private const val KEY_ENABLED_LANGS = "enabled_languages"
        private const val KEY_CHARS_TODAY = "chars_today"
        private const val KEY_COUNT_DATE = "count_date"
        private const val KEY_AI_TASKS_USED = "ai_tasks_used"

        @Volatile
        private var instance: KeyboardPreferences? = null

        fun getInstance(context: Context): KeyboardPreferences {
            return instance ?: synchronized(this) {
                instance ?: KeyboardPreferences(context.applicationContext).also { instance = it }
            }
        }
    }
}
