package com.example.recordatorios.data.preferences

enum class SortOrder {
    DATE_DESC,
    PRIORITY_DESC,
    TITLE_ASC;

    companion object {
        fun fromString(value: String?): SortOrder {
            return entries.firstOrNull { it.name == value } ?: DATE_DESC
        }
    }
}

data class UserPreferences(
    val isDarkMode: Boolean = false,
    val showCompleted: Boolean = true,
    val sortOrder: SortOrder = SortOrder.DATE_DESC
)

