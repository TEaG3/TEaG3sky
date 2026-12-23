package com.teag3.sky

import org.junit.Assert.assertEquals
import org.junit.Test

class CommandParserTest {
    @Test fun recognizesArabicOpenCommand() {
        assertEquals(VoiceCommand(Action.OPEN, "واتساب"), CommandParser.parse("افتح واتساب"))
        assertEquals(VoiceCommand(Action.OPEN, "اليوتيوب"), CommandParser.parse("افتحلي اليوتيوب"))
        assertEquals(VoiceCommand(Action.OPEN, "الكاميرا"), CommandParser.parse("روح على الكاميرا"))
    }

    @Test fun recognizesIraqiScrollDown() {
        listOf("انزل شوي", "جوه", "انزل جوه", "لتحت شوي").forEach {
            assertEquals(it, Action.SCROLL_DOWN, CommandParser.parse(it).action)
        }
    }

    @Test fun recognizesIraqiScrollUp() {
        listOf("لفوك", "اصعد شوي", "اصعد فوك").forEach {
            assertEquals(it, Action.SCROLL_UP, CommandParser.parse(it).action)
        }
    }

    @Test fun preservesTextAfterWriteCommand() {
        assertEquals(VoiceCommand(Action.TYPE, "السلام عليكم"), CommandParser.parse("اكتب السلام عليكم"))
        assertEquals(VoiceCommand(Action.TYPE, "شلونك حبيبي"), CommandParser.parse("دزلي شلونك حبيبي"))
    }

    @Test fun recognizesClickAliases() {
        assertEquals(VoiceCommand(Action.CLICK, "بحث"), CommandParser.parse("دوس على بحث"))
        assertEquals(VoiceCommand(Action.CLICK, "موافق"), CommandParser.parse("اضغط على موافق"))
    }

    @Test fun recognizesNavigationCommands() {
        assertEquals(Action.BACK, CommandParser.parse("ارجع ورا").action)
        assertEquals(Action.HOME, CommandParser.parse("الرئيسية").action)
        assertEquals(Action.NOTIFICATIONS, CommandParser.parse("نزل الاشعارات").action)
        assertEquals(Action.RECENTS, CommandParser.parse("التطبيقات المفتوحة").action)
    }

    @Test fun rejectsUnsafeOrAmbiguousPhrases() {
        assertEquals(Action.UNKNOWN, CommandParser.parse("احذف كل شيء").action)
        assertEquals(Action.UNKNOWN, CommandParser.parse("اضغط").action)
        assertEquals(Action.UNKNOWN, CommandParser.parse("اشتر هذا").action)
    }

    @Test fun appNamesMatchWithAndWithoutArabicDefiniteArticle() {
        assertEquals(setOf("المتصفح", "متصفح"), CommandParser.appNameCandidates("المتصفح"))
        assertEquals(setOf("واتساب", "واتساب"), CommandParser.appNameCandidates("واتساب"))
    }

    @Test fun normalizesArabicDiacriticsAndAlef() {
        assertEquals("افتح الحاسبه", CommandParser.normalize("إِفْتَحْ الحاسبة"))
    }
}
