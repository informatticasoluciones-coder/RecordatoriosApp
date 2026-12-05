package com.example.recordatorios.data.repository

import com.example.recordatorios.CategoriaRecordatorio
import com.example.recordatorios.PrioridadRecordatorio
import com.example.recordatorios.ReminderItem
import com.example.recordatorios.data.local.ReminderDao
import com.example.recordatorios.data.local.ReminderEntity
import com.example.recordatorios.data.local.SyncStatus
import com.example.recordatorios.data.remote.FirestoreReminderService
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.util.UUID

sealed class SyncOutcome {
    data class Success(val message: String) : SyncOutcome()
    data class Offline(val message: String) : SyncOutcome()
    data class Error(val message: String) : SyncOutcome()
}

class LocalFirstReminderRepository(
    private val reminderDao: ReminderDao,
    private val firestoreService: FirestoreReminderService
) {

    // Fuente única de verdad: siempre se lee desde Room filtrado por userId
    fun observeReminders(userId: String): Flow<List<ReminderItem>> {
        return reminderDao.getAllReminders(userId)
            .map { entities -> entities.map { it.toDomain() } }
    }

    fun getReminderById(id: String, userId: String): Flow<ReminderItem?> {
        return reminderDao.getReminderById(id, userId).map { it?.toDomain() }
    }

    suspend fun addReminder(
        userId: String,
        title: String,
        description: String,
        categoria: CategoriaRecordatorio,
        prioridad: PrioridadRecordatorio
    ): SyncOutcome {
        val now = System.currentTimeMillis()
        val entity = ReminderEntity(
            id = UUID.randomUUID().toString(),
            userId = userId,
            title = title,
            description = description,
            category = categoria.name,
            priority = prioridad.name,
            isCompleted = false,
            createdAt = now,
            updatedAt = now,
            syncStatus = SyncStatus.PENDING_INSERT.name
        )

        // 1. Guardar primero en Room (Local-First)
        reminderDao.insert(entity)

        // 2. Intentar sincronizar con Cloud Firestore
        return try {
            firestoreService.upsertReminder(userId, entity)
            reminderDao.update(entity.copy(syncStatus = SyncStatus.SYNCED.name))
            SyncOutcome.Success("Recordatorio guardado y sincronizado en la nube.")
        } catch (e: Exception) {
            mapSyncException(e, "Guardado localmente. Se sincronizará cuando haya conexión.")
        }
    }

    suspend fun toggleCompleted(userId: String, item: ReminderItem): SyncOutcome {
        val updatedEntity = item.copy(isCompleted = !item.isCompleted)
            .toEntity(syncStatus = SyncStatus.PENDING_UPDATE)
            .copy(
                userId = userId,
                updatedAt = System.currentTimeMillis()
            )

        // 1. Actualizar primero en Room
        reminderDao.update(updatedEntity)

        // 2. Intentar sincronizar con Cloud Firestore
        return try {
            firestoreService.upsertReminder(userId, updatedEntity)
            reminderDao.update(updatedEntity.copy(syncStatus = SyncStatus.SYNCED.name))
            SyncOutcome.Success("Estado actualizado y sincronizado.")
        } catch (e: Exception) {
            mapSyncException(e, "Actualizado localmente (pendiente de sincronización).")
        }
    }

    suspend fun deleteReminder(userId: String, item: ReminderItem): SyncOutcome {
        val pendingDelete = item.toEntity(syncStatus = SyncStatus.PENDING_DELETE)
            .copy(
                userId = userId,
                updatedAt = System.currentTimeMillis()
            )
        reminderDao.update(pendingDelete)

        return try {
            firestoreService.deleteReminder(userId, item.id)
            reminderDao.deleteById(item.id, userId)
            SyncOutcome.Success("Recordatorio eliminado de la nube.")
        } catch (e: Exception) {
            mapSyncException(e, "Eliminado localmente. Pendiente de sincronización.")
        }
    }

    suspend fun syncWithRemote(userId: String): SyncOutcome {
        // 1. Subir cambios locales pendientes a Firestore
        val pending = reminderDao.getPendingSyncReminders(userId)
        for (entity in pending) {
            try {
                when (entity.syncStatus) {
                    SyncStatus.PENDING_INSERT.name,
                    SyncStatus.PENDING_UPDATE.name -> {
                        firestoreService.upsertReminder(userId, entity)
                        reminderDao.update(entity.copy(syncStatus = SyncStatus.SYNCED.name))
                    }
                    SyncStatus.PENDING_DELETE.name -> {
                        firestoreService.deleteReminder(userId, entity.id)
                        reminderDao.deleteById(entity.id, userId)
                    }
                }
            } catch (e: Exception) {
                return mapSyncException(e, "Sin conexión. Tus cambios locales siguen seguros.")
            }
        }

        // 2. Descargar recordatorios del usuario desde Firestore y guardarlos en Room
        return try {
            val remoteEntities = firestoreService.fetchAllReminders(userId)
            if (remoteEntities.isNotEmpty()) {
                reminderDao.insertAll(remoteEntities)
            }
            SyncOutcome.Success("Sincronización completada (${remoteEntities.size} en la nube).")
        } catch (e: Exception) {
            mapSyncException(e, "Sin conexión a internet. Mostrando datos locales.")
        }
    }

    private fun mapSyncException(e: Exception, offlineMsg: String): SyncOutcome {
        return when {
            e is IOException -> SyncOutcome.Offline(offlineMsg)
            e is FirebaseFirestoreException &&
                    (e.code == FirebaseFirestoreException.Code.UNAVAILABLE ||
                            e.code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED) -> {
                SyncOutcome.Offline(offlineMsg)
            }
            else -> SyncOutcome.Error("Guardado localmente. Error nube: ${e.localizedMessage ?: "desconocido"}")
        }
    }
}