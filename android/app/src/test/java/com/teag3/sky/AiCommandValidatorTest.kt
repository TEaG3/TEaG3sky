package com.teag3.sky

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCommandValidatorTest {
    @Test fun acceptsOnlySupportedActions() {
        listOf("OPEN", "TYPE", "CLICK", "SCROLL_UP", "SCROLL_DOWN", "BACK", "HOME", "NOTIFICATIONS", "RECENTS", "STOP")
            .forEach { action ->
                val value = if (action in setOf("OPEN", "TYPE", "CLICK")) "قيمة" else ""
                assertTrue("$action should be accepted", AiCommandValidator.isValid(action, value))
            }
        assertFalse(AiCommandValidator.isValid("DELETE", "ملف"))
        assertFalse(AiCommandValidator.isValid("UNKNOWN", ""))
    }

    @Test fun requiresValuesForTargetedActions() {
        assertFalse(AiCommandValidator.isValid("OPEN", " "))
        assertFalse(AiCommandValidator.isValid("TYPE", ""))
        assertFalse(AiCommandValidator.isValid("CLICK", ""))
        assertTrue(AiCommandValidator.isValid("BACK", ""))
    }

    @Test fun rejectsOversizedValues() {
        val oversized = "x".repeat(AiCommandValidator.MAX_VALUE_LENGTH + 1)
        assertFalse(AiCommandValidator.isValid("TYPE", oversized))
    }

    @Test fun normalizesActionName() {
        assertTrue(AiCommandValidator.isValid(" back ", ""))
    }
}
