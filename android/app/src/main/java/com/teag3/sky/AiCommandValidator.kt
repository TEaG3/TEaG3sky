package com.teag3.sky

object AiCommandValidator {
    private val allowedActions = setOf(
        "OPEN", "TYPE", "CLICK", "SCROLL_UP", "SCROLL_DOWN",
        "BACK", "HOME", "NOTIFICATIONS", "RECENTS", "STOP"
    )
    private val valueRequired = setOf("OPEN", "TYPE", "CLICK")
    const val MAX_VALUE_LENGTH = 2_000

    fun isValid(action: String, value: String): Boolean {
        val normalized = action.trim().uppercase()
        if (normalized !in allowedActions || value.length > MAX_VALUE_LENGTH) return false
        if (valueRequired.contains(normalized) && value.isBlank()) return false
        return true
    }
}
