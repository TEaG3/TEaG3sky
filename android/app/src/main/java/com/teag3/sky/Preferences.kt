package com.teag3.sky

import android.content.Context

enum class SpeechMode { LOCAL_FIRST, ONLINE, OFFLINE_ONLY }
enum class AiMode { LOCAL_FIRST, CLOUD, LOCAL_ONLY }

object Preferences {
    private const val FILE = "teag3sky_preferences"
    private const val SPEECH = "speech_mode"
    private const val AI = "ai_mode"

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
}
