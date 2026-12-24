package com.example.qeasy.auth.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiException(message: String) : Exception(message)

// Calls the three "forgot password" endpoints on the backend.
object PasswordResetApi {
    // 10.0.2.2 refers to the host computer localhost when running in the Android emulator.
    private const val BASE_URL = "http://10.0.2.2:8080"

    suspend fun requestCode(email: String) {
        post("/auth/forgot-password", JSONObject().put("email", email))
    }

    // Returns a one-time token that allows exactly one password change.
    suspend fun verifyCode(email: String, otp: String): String {
        val reply = post("/auth/verify-reset-otp", JSONObject().put("email", email).put("otp", otp))
        return reply.getString("resetToken")
    }

    suspend fun resetPassword(email: String, resetToken: String, newPassword: String) {
        post(
            "/auth/reset-password",
            JSONObject().put("email", email).put("resetToken", resetToken).put("newPassword", newPassword)
        )
    }

    private suspend fun post(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL("$BASE_URL$path").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.outputStream.use { it.write(body.toString().toByteArray()) }

            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = try { JSONObject(text) } catch (e: Exception) { JSONObject() }
            if (status !in 200..299) {
                throw ApiException(json.optString("message", "Something went wrong (code $status)"))
            }
            json
        } finally {
            connection.disconnect()
        }
    }
}
