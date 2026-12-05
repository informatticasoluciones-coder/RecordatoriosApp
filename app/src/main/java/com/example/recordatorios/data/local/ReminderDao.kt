package com.example.recordatorios.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Query("SELECT * FROM reminders WHERE userId = :userId AND syncStatus != 'PENDING_DELETE' ORDER BY createdAt DESC")
    fun getAllReminders(userId: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE id = :id AND userId = :userId LIMIT 1")
    fun getReminderById(id: String, userId: String): Flow<ReminderEntity?>

    @Query("SELECT * FROM reminders WHERE userId = :userId AND category = :category AND syncStatus != 'PENDING_DELETE' ORDER BY createdAt DESC")
    fun getRemindersByCategory(userId: String, category: String): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE userId = :userId AND isCompleted = :completed AND syncStatus != 'PENDING_DELETE' ORDER BY createdAt DESC")
    fun getRemindersByStatus(userId: String, completed: Boolean): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE userId = :userId AND syncStatus != 'SYNCED'")
    suspend fun getPendingSyncReminders(userId: String): List<ReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(reminders: List<ReminderEntity>)

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id AND userId = :userId")
    suspend fun deleteById(id: String, userId: String)

    @Query("DELETE FROM reminders WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)
}