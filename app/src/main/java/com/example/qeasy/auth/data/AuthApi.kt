package com.example.qeasy.auth.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppUser(val id: String, val name: String?, val mobile: String, val role: String)

object AuthApi {
    // 10.0.2.2 means "my computer" from the Android emulator.
    // On a real phone, use your computer's Wi-Fi IP address. Use https:// when deployed.
    private const val BASE_URL = "http://127.0.0.1:8080"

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
