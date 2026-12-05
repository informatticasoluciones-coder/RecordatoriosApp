package com.example.recordatorios.data.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface ReminderApiService {

    @GET("todos")
    suspend fun getReminders(): Response<List<ReminderDto>>

    @POST("todos")
    suspend fun createReminder(@Body reminder: ReminderDto): Response<ReminderDto>

    @PUT("todos/{id}")
    suspend fun updateReminder(
        @Path("id") id: Int,
        @Body reminder: ReminderDto
    ): Response<ReminderDto>

    @DELETE("todos/{id}")
    suspend fun deleteReminder(@Path("id") id: Int): Response<Unit>
}

