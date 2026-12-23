package com.teag3.sky

data class VoiceCommand(val action: Action, val value: String = "")
enum class Action { OPEN, TYPE, CLICK, SCROLL_UP, SCROLL_DOWN, BACK, HOME, NOTIFICATIONS, RECENTS, STOP, UNKNOWN }

object CommandParser {
    fun normalize(input: String): String = input.lowercase()
        .replace(Regex("[\\u064B-\\u0652\\u0640]"), "")
        .replace(Regex("[أإآٱ]"), "ا")
        .replace('ة', 'ه').replace('ى', 'ي')
        .replace(Regex("[،,.!?؟؛]"), " ")
        .replace(Regex("\\s+"), " ").trim()

    private fun afterPrefix(text: String, prefixes: Set<String>): String? {
        val prefix = prefixes.firstOrNull { text == it || text.startsWith("$it ") } ?: return null
        return text.removePrefix(prefix).trim().removePrefix("علي ").trim()
    }

    fun appNameCandidates(raw: String): Set<String> {
        val normalized = normalize(raw)
        return setOf(normalized, normalized.removePrefix("ال")).filter { it.isNotBlank() }.toSet()
    }

    fun parse(raw: String): VoiceCommand {
        val text = normalize(raw)
        val restOpen = afterPrefix(text, setOf("افتح", "افتحلي", "شغل", "شغللي", "روح", "روح على", "اذهب", "وديني", "ودني"))
        val restType = afterPrefix(text, setOf("اكتب", "اكتبلي", "دون", "دونلي", "دز", "دزلي"))
        val restClick = afterPrefix(text, setOf("اضغط", "دوس", "انقر", "اختار", "اكبس"))
        return when {
            text in setOf("توقف", "ايقاف", "وقف", "وقف الاستماع", "الغاء", "كافي", "بس") -> VoiceCommand(Action.STOP)
            restOpen != null && restOpen.isNotBlank() -> VoiceCommand(Action.OPEN, restOpen)
            restType != null && restType.isNotBlank() -> VoiceCommand(Action.TYPE, raw.substringAfter(' ').trim())
            restClick != null && restClick.isNotBlank() -> VoiceCommand(Action.CLICK, restClick)
            text in setOf(
                "مرر للاسفل", "مرر لاسفل", "مرر الي الاسفل", "انزل للاسفل",
                "انزل", "انزل شوي", "انزل شوية", "لتحت", "جوه", "انزل جوه", "لتحت شوي"
            ) -> VoiceCommand(Action.SCROLL_DOWN)
            text in setOf(
                "مرر للاعلى", "مرر لاعلي", "مرر الي الاعلى", "اصعد للاعلى",
                "اصعد", "اصعد شوي", "اصعد شوية", "لفوك", "فوك", "اصعد فوك", "لفوك شوي"
            ) -> VoiceCommand(Action.SCROLL_UP)
            text in setOf("ارجع", "رجوع", "للخلف", "ارجع ورا", "ورا") -> VoiceCommand(Action.BACK)
            text in setOf("الرئيسيه", "الشاشه الرئيسيه", "روح للرئيسيه", "وديني للرئيسيه") -> VoiceCommand(Action.HOME)
            text in setOf("الاشعارات", "افتح الاشعارات", "نزل الاشعارات") -> VoiceCommand(Action.NOTIFICATIONS)
            text in setOf("التطبيقات الاخيره", "اخر التطبيقات", "التطبيقات المفتوحه") -> VoiceCommand(Action.RECENTS)
            else -> VoiceCommand(Action.UNKNOWN, raw)
        }
    }
}
