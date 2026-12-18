package com.example.qeasy.queue.data

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class QueueSummary(
    val queueId: String,
    val name: String,
    val waiting: Int,
    val estimatedWaitMinutes: Int,
    val nowServing: String?,
)

data class TokenStatus(
    val tokenId: String,
    val queueId: String,
    val queueName: String,
    val tokenLabel: String,
    val status: String,          // waiting, serving, done, cancelled
    val position: Int?,          // 1 = next in line, null when not waiting
    val peopleAhead: Int,
    val estimatedWaitMinutes: Int,
    val nowServing: String?,
)

class QueueApiException(message: String, val code: Int = 0) : Exception(message)

object QueueApi {
    // Same address as AuthApi. Emulator: 10.0.2.2, or 127.0.0.1 with `adb reverse tcp:8080 tcp:8080`.
    private const val BASE_URL = "http://127.0.0.1:8080"

    suspend fun summary(queueId: String): QueueSummary = call("GET", "/queues/$queueId") { j ->
        QueueSummary(
            queueId = j.getString("queueId"),
            name = j.getString("name"),
            waiting = j.getInt("waiting"),
            estimatedWaitMinutes = j.getInt("estimatedWaitMinutes"),
            nowServing = j.optStringOrNull("nowServing"),
        )
    }

    suspend fun join(queueId: String): TokenStatus = call("POST", "/queues/$queueId/join", ::parseToken)

    suspend fun status(queueId: String, tokenId: String): TokenStatus =
        call("GET", "/queues/$queueId/tokens/$tokenId", ::parseToken)

    suspend fun cancel(queueId: String, tokenId: String) {
        call("POST", "/queues/$queueId/tokens/$tokenId/cancel") { }
    }

    private fun parseToken(j: JSONObject) = TokenStatus(
        tokenId = j.getString("tokenId"),
        queueId = j.getString("queueId"),
        queueName = j.getString("queueName"),
        tokenLabel = j.getString("tokenLabel"),
        status = j.getString("status"),
        position = if (j.isNull("position")) null else j.getInt("position"),
        peopleAhead = j.getInt("peopleAhead"),
        estimatedWaitMinutes = j.getInt("estimatedWaitMinutes"),
        nowServing = j.optStringOrNull("nowServing"),
    )

    private fun JSONObject.optStringOrNull(key: String): String? = if (isNull(key)) null else getString(key)

    // The backend checks this Firebase token on every request. The SDK refreshes it when it has expired.
    private suspend fun idToken(): String = suspendCancellableCoroutine { cont ->
        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            cont.resumeWithException(QueueApiException("You are signed out", 401))
            return@suspendCancellableCoroutine
        }
        user.getIdToken(false).addOnCompleteListener { task ->
            val token = if (task.isSuccessful) task.result?.token else null
            if (token != null) cont.resume(token)
            else cont.resumeWithException(QueueApiException("Could not confirm your login", 401))
        }
    }

    private suspend fun <T> call(method: String, path: String, parse: (JSONObject) -> T): T {
        val token = idToken()
        return withContext(Dispatchers.IO) {
            val c = URL("$BASE_URL$path").openConnection() as HttpURLConnection
            try {
                c.requestMethod = method
                c.connectTimeout = 8_000
                c.readTimeout = 8_000
                c.setRequestProperty("Authorization", "Bearer $token")
                val code = c.responseCode
                if (code == 204) return@withContext parse(JSONObject())
                if (code != 200) throw QueueApiException("Server returned $code", code)
                parse(JSONObject(c.inputStream.bufferedReader().use { it.readText() }))
            } finally {
                c.disconnect()
            }
        }
    }
}
