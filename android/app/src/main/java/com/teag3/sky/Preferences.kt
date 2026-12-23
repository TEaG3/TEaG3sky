package com.teag3.sky

import android.content.Context

enum class SpeechMode { LOCAL_FIRST, ONLINE, OFFLINE_ONLY }
enum class AiMode { LOCAL_FIRST, CLOUD, LOCAL_ONLY }
enum class ArabicLocale(val tag: String, val label: String) {
    IRAQI("ar-IQ", "العربية العراقية"),
    STANDARD("ar", "العربية الفصحى"),
    SAUDI("ar-SA", "العربية - السعودية")
}

object Preferences {
    private const val FILE = "teag3sky_preferences"
    private const val SPEECH = "speech_mode"
    private const val AI = "ai_mode"
    private const val ARABIC_LOCALE = "arabic_locale"

    fun speechMode(context: Context): SpeechMode =
        runCatching { SpeechMode.valueOf(context.getSharedPreferences(FILE, 0).getString(SPEECH, null) ?: "") }
            .getOrDefault(SpeechMode.LOCAL_FIRST)

    fun setSpeechMode(context: Context, mode: SpeechMode) {
        context.getSharedPreferences(FILE, 0).edit().putString(SPEECH, mode.name).apply()
    }

    fun aiMode(context: Context): AiMode =
        runCatching { AiMode.valueOf(context.getSharedPreferences(FILE, 0).getString(AI, null) ?: "") }
            .getOrDefault(AiMode.LOCAL_FIRST)

    fun setAiMode(context: Context, mode: AiMode) {
        context.getSharedPreferences(FILE, 0).edit().putString(AI, mode.name).apply()
    }

    fun arabicLocale(context: Context): ArabicLocale =
        runCatching { ArabicLocale.valueOf(context.getSharedPreferences(FILE, 0).getString(ARABIC_LOCALE, null) ?: "") }
            .getOrDefault(ArabicLocale.IRAQI)

    fun setArabicLocale(context: Context, locale: ArabicLocale) {
        context.getSharedPreferences(FILE, 0).edit().putString(ARABIC_LOCALE, locale.name).apply()
    }
}
