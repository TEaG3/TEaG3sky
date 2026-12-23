package com.teag3.sky

data class VoiceCommand(val action: Action, val value: String = "")
enum class Action { OPEN, TYPE, CLICK, SCROLL_UP, SCROLL_DOWN, BACK, HOME, NOTIFICATIONS, RECENTS, STOP, UNKNOWN }

object CommandParser {
    fun normalize(input: String): String = input.lowercase()
        .replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace(Regex("[أإآٱ]"), "ا")
        .replace('ة', 'ه').replace('ى', 'ي')
        .replace(Regex("[،,.!?؟]"), " ")
        .replace(Regex("\\s+"), " ").trim()

    fun parse(raw: String): VoiceCommand {
        val text = normalize(raw)
        val first = text.substringBefore(' ')
        val rest = text.substringAfter(' ', "").trim()
        return when {
            text in setOf("توقف", "ايقاف", "وقف الاستماع", "الغاء") -> VoiceCommand(Action.STOP)
            first in setOf("افتح", "شغل", "روح", "اذهب") && rest.isNotBlank() -> VoiceCommand(Action.OPEN, rest)
            first in setOf("اكتب", "دون", "اكتبلي") && rest.isNotBlank() -> VoiceCommand(Action.TYPE, raw.substringAfter(' ').trim())
            first in setOf("اضغط", "انقر", "اختار") && rest.isNotBlank() -> VoiceCommand(Action.CLICK, rest.removePrefix("على ").trim())
            text in setOf("مرر للاسفل", "انزل", "انزل شوي", "لتحت", "جوه") -> VoiceCommand(Action.SCROLL_DOWN)
            text in setOf("مرر للاعلى", "اصعد", "اصعد شوي", "لفوك", "فوك") -> VoiceCommand(Action.SCROLL_UP)
            text in setOf("ارجع", "رجوع", "للخلف") -> VoiceCommand(Action.BACK)
            text in setOf("الرئيسيه", "الشاشه الرئيسيه", "روح للرئيسيه") -> VoiceCommand(Action.HOME)
            text in setOf("الاشعارات", "افتح الاشعارات") -> VoiceCommand(Action.NOTIFICATIONS)
            text in setOf("التطبيقات الاخيره", "اخر التطبيقات") -> VoiceCommand(Action.RECENTS)
            else -> VoiceCommand(Action.UNKNOWN, raw)
        }
    }
}
