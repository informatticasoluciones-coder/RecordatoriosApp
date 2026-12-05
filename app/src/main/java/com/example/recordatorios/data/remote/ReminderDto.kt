package com.example.recordatorios.data.remote

import com.google.gson.annotations.SerializedName

data class ReminderDto(
    @SerializedName("id")
    val remoteId: Int? = null,
    @SerializedName("userId")
    val userId: Int = 1,
    @SerializedName("title")
    val title: String,
    @SerializedName("completed")
    val completed: Boolean = false,
    // Metadatos adicionales enviados al servicio
    val localId: String? = null,
    val description: String? = null,
    val category: String? = null,
    val priority: String? = null
)

