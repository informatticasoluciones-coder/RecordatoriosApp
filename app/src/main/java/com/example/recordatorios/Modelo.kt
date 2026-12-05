package com.example.recordatorios

enum class CategoriaRecordatorio(val descripcion: String) {
    TRABAJO("Trabajo"),
    ESTUDIO("Estudio"),
    PERSONAL("Personal"),
    HOGAR("Hogar");

    companion object {
        fun fromString(value: String?): CategoriaRecordatorio {
            return entries.firstOrNull { it.name == value } ?: PERSONAL
        }
    }
}

enum class PrioridadRecordatorio(val descripcion: String) {
    BAJA("Baja"),
    MEDIA("Media"),
    ALTA("Alta");

    companion object {
        fun fromString(value: String?): PrioridadRecordatorio {
            return entries.firstOrNull { it.name == value } ?: MEDIA
        }
    }
}

data class ReminderItem(
    val id: String,
    val title: String,
    val description: String,
    val categoria: CategoriaRecordatorio,
    val prioridad: PrioridadRecordatorio,
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "SYNCED"
)