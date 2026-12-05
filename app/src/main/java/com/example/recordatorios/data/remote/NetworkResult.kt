package com.example.recordatorios.data.remote

import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T) : NetworkResult<T>()
    data class ClientError(val code: Int, val message: String) : NetworkResult<Nothing>()
    data class ServerError(val code: Int, val message: String) : NetworkResult<Nothing>()
    data object Timeout : NetworkResult<Nothing>()
    data object NoConnection : NetworkResult<Nothing>()
    data class UnknownError(val message: String) : NetworkResult<Nothing>()
}

suspend fun <T> safeApiCall(apiCall: suspend () -> Response<T>): NetworkResult<T> {
    return try {
        val response = apiCall()
        if (response.isSuccessful) {
            val body = response.body()
            if (body != null) {
                NetworkResult.Success(body)
            } else {
                @Suppress("UNCHECKED_CAST")
                NetworkResult.Success(Unit as T)
            }
        } else {
            when (response.code()) {
                in 400..499 -> NetworkResult.ClientError(
                    code = response.code(),
                    message = "Solicitud inválida (${response.code()})"
                )
                in 500..599 -> NetworkResult.ServerError(
                    code = response.code(),
                    message = "Error del servidor (${response.code()})"
                )
                else -> NetworkResult.UnknownError("Error HTTP ${response.code()}")
            }
        }
    } catch (e: SocketTimeoutException) {
        NetworkResult.Timeout
    } catch (e: UnknownHostException) {
        NetworkResult.NoConnection
    } catch (e: IOException) {
        NetworkResult.NoConnection
    } catch (e: Exception) {
        NetworkResult.UnknownError(e.localizedMessage ?: "Error desconocido")
    }
}

