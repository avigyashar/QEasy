package com.example.qeasy.auth.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUser(val id: String, val name: String?, val mobile: String, val role: String)

object AuthApi {
    // 10.0.2.2 refers to the host computer localhost when running in the Android emulator.
    // On a real device, replace this with your computer's local Wi-Fi IP address (e.g. http://192.168.x.x:8080).
    private const val BASE_URL = "http://10.0.2.2:8080"


    suspend fun registerDeviceToken(idToken: String, deviceToken: String) =
        withContext(Dispatchers.IO) {
            val connection = URL("$BASE_URL/notifications/device-token")
                .openConnection() as HttpURLConnection
            try {
                connection.requestMethod = "POST"
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                connection.doOutput = true
                connection.setRequestProperty("Authorization", "Bearer $idToken")
                connection.setRequestProperty("Content-Type", "application/json")
                connection.outputStream.bufferedWriter().use { writer ->
                    writer.write(JSONObject().put("token", deviceToken).toString())
                }
                val status = connection.responseCode
                if (status != 204) error("Device-token registration returned $status")
            } finally {
                connection.disconnect()
            }
        }

    suspend fun login(idToken: String): AppUser = withContext(Dispatchers.IO) {
        val connection = URL("$BASE_URL/auth/login").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Authorization", "Bearer $idToken")
            val status = connection.responseCode
            if (status != 200) error("server returned $status")
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            AppUser(
                id = json.getString("userId"),
                name = if (json.isNull("name")) null else json.getString("name"),
                mobile = json.getString("mobile"),
                role = json.getString("role")
            )
        } finally {
            connection.disconnect()
        }
    }
}
