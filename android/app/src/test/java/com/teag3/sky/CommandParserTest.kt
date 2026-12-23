package com.teag3.sky

import org.junit.Assert.assertEquals
import org.junit.Test

class CommandParserTest {
    @Test fun recognizesArabicOpenCommand() {
        assertEquals(VoiceCommand(Action.OPEN, "واتساب"), CommandParser.parse("افتح واتساب"))
    }

    @Test fun recognizesIraqiScrollDown() {
        assertEquals(Action.SCROLL_DOWN, CommandParser.parse("انزل شوي").action)
        assertEquals(Action.SCROLL_DOWN, CommandParser.parse("جوه").action)
    }

    @Test fun recognizesIraqiScrollUp() {
        assertEquals(Action.SCROLL_UP, CommandParser.parse("لفوك").action)
        assertEquals(Action.SCROLL_UP, CommandParser.parse("اصعد شوي").action)
    }

    @Test fun preservesTextAfterWriteCommand() {
        assertEquals(VoiceCommand(Action.TYPE, "السلام عليكم"), CommandParser.parse("اكتب السلام عليكم"))
    }

    @Test fun rejectsUnknownOrAmbiguousPhrases() {
        assertEquals(Action.UNKNOWN, CommandParser.parse("احذف كل شيء").action)
        assertEquals(Action.UNKNOWN, CommandParser.parse("اضغط").action)
    }

    @Test fun normalizesArabicDiacriticsAndAlef() {
        assertEquals("افتح الحاسبه", CommandParser.normalize("إِفْتَحْ الحاسبة"))
    }
}
