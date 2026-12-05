package com.example.recordatorios.data.repository

import com.example.recordatorios.CategoriaRecordatorio
import com.example.recordatorios.PrioridadRecordatorio
import com.example.recordatorios.ReminderItem
import com.example.recordatorios.data.local.ReminderEntity
import com.example.recordatorios.data.local.SyncStatus
import com.example.recordatorios.data.remote.ReminderDto

private data class SpanishSample(
    val title: String,
    val description: String,
    val category: CategoriaRecordatorio,
    val priority: PrioridadRecordatorio
)

private val spanishRemoteSamples = mapOf(
    1 to SpanishSample(
        "Revisar avance de Programación Mobile",
        "Verificar persistencia con Room, DataStore y sincronización Retrofit.",
        CategoriaRecordatorio.ESTUDIO,
        PrioridadRecordatorio.ALTA
    ),
    2 to SpanishSample(
        "Comprar insumos para la semana",
        "Ir al supermercado por café, fruta y artículos de aseo.",
        CategoriaRecordatorio.HOGAR,
        PrioridadRecordatorio.MEDIA
    ),
    3 to SpanishSample(
        "Respaldar archivos en disco externo",
        "Copiar fotos, documentos y proyectos importantes.",
        CategoriaRecordatorio.PERSONAL,
        PrioridadRecordatorio.ALTA
    ),
    4 to SpanishSample(
        "Preparar informe técnico Actividad 3",
        "Revisar capturas de pantalla y conclusiones antes de entregar.",
        CategoriaRecordatorio.ESTUDIO,
        PrioridadRecordatorio.ALTA
    ),
    5 to SpanishSample(
        "Pagar cuentas de servicios básicos",
        "Revisar boletas mensuales de luz, agua e internet.",
        CategoriaRecordatorio.HOGAR,
        PrioridadRecordatorio.ALTA
    ),
    6 to SpanishSample(
        "Actualizar repositorio en GitHub",
        "Subir los últimos cambios de la app con commit descriptivo.",
        CategoriaRecordatorio.TRABAJO,
        PrioridadRecordatorio.MEDIA
    ),
    7 to SpanishSample(
        "Organizar horario de estudio",
        "Planificar bloques de repaso para las evaluaciones de la semana.",
        CategoriaRecordatorio.ESTUDIO,
        PrioridadRecordatorio.MEDIA
    ),
    8 to SpanishSample(
        "Revisar mantenimiento del notebook",
        "Limpiar archivos temporales y verificar actualizaciones del sistema.",
        CategoriaRecordatorio.TRABAJO,
        PrioridadRecordatorio.BAJA
    ),
    9 to SpanishSample(
        "Coordinar reunión familiar",
        "Confirmar día y hora para juntarse el fin de semana.",
        CategoriaRecordatorio.PERSONAL,
        PrioridadRecordatorio.BAJA
    ),
    10 to SpanishSample(
        "Probar modo offline en el teléfono",
        "Activar modo avión, crear un recordatorio y sincronizar al reconectar.",
        CategoriaRecordatorio.ESTUDIO,
        PrioridadRecordatorio.MEDIA
    )
)

fun ReminderEntity.toDomain(): ReminderItem {
    return ReminderItem(
        id = id,
        title = title,
        description = description,
        categoria = CategoriaRecordatorio.fromString(category),
        prioridad = PrioridadRecordatorio.fromString(priority),
        isCompleted = isCompleted,
        createdAt = createdAt,
        syncStatus = syncStatus
    )
}

fun ReminderItem.toEntity(syncStatus: SyncStatus = SyncStatus.SYNCED): ReminderEntity {
    return ReminderEntity(
        id = id,
        title = title,
        description = description,
        category = categoria.name,
        priority = prioridad.name,
        isCompleted = isCompleted,
        createdAt = createdAt,
        syncStatus = syncStatus.name
    )
}

fun ReminderEntity.toDto(): ReminderDto {
    return ReminderDto(
        remoteId = id.toIntOrNull(),
        title = title,
        completed = isCompleted,
        localId = id,
        description = description,
        category = category,
        priority = priority
    )
}

fun ReminderDto.toEntity(): ReminderEntity {
    val resolvedId = localId ?: "remote_${remoteId ?: System.currentTimeMillis()}"
    val translated = remoteId?.let { spanishRemoteSamples[it] }

    return ReminderEntity(
        id = resolvedId,
        title = translated?.title ?: title,
        description = translated?.description ?: (description ?: "Sincronizado desde el servidor"),
        category = translated?.category?.name ?: (category ?: CategoriaRecordatorio.PERSONAL.name),
        priority = translated?.priority?.name ?: (priority ?: PrioridadRecordatorio.MEDIA.name),
        isCompleted = completed,
        createdAt = System.currentTimeMillis() - ((remoteId ?: 0) * 1000L),
        syncStatus = SyncStatus.SYNCED.name
    )
}