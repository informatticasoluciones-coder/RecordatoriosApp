package com.example.recordatorios.data.remote

import com.example.recordatorios.data.local.ReminderEntity
import com.example.recordatorios.data.local.SyncStatus
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class FirestoreReminderService(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private fun userRemindersCollection(userId: String) =
        firestore.collection("users")
            .document(userId)
            .collection("reminders")

    suspend fun upsertReminder(userId: String, reminder: ReminderEntity) {
        val data = hashMapOf(
            "id" to reminder.id,
            "userId" to userId,
            "title" to reminder.title,
            "description" to reminder.description,
            "category" to reminder.category,
            "priority" to reminder.priority,
            "isCompleted" to reminder.isCompleted,
            "createdAt" to reminder.createdAt,
            "updatedAt" to reminder.updatedAt
        )
        userRemindersCollection(userId)
            .document(reminder.id)
            .set(data)
            .await()
    }

    suspend fun deleteReminder(userId: String, reminderId: String) {
        userRemindersCollection(userId)
            .document(reminderId)
            .delete()
            .await()
    }

    suspend fun fetchAllReminders(userId: String): List<ReminderEntity> {
        val snapshot = userRemindersCollection(userId).get().await()
        return snapshot.documents.mapNotNull { doc ->
            val id = doc.getString("id") ?: doc.id
            val title = doc.getString("title") ?: return@mapNotNull null
            ReminderEntity(
                id = id,
                userId = userId,
                title = title,
                description = doc.getString("description") ?: "",
                category = doc.getString("category") ?: "General",
                priority = doc.getString("priority") ?: "Media",
                isCompleted = doc.getBoolean("isCompleted") ?: false,
                createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis(),
                updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis(),
                syncStatus = SyncStatus.SYNCED.name
            )
        }
    }
}