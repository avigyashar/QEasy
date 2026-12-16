package com.qeasy

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.header
import io.ktor.server.response.respond
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class User(
    val userId: Int,
    val name: String?,
    val mobile: String,
    val role: String,
    val priorityStatus: String,
)

// Returns the verified mobile number inside a Firebase ID token, or null if the token is bad.
fun interface TokenVerifier {
    fun verifiedMobile(idToken: String): String?
}

fun Application.module(users: UserRepository, verifier: TokenVerifier) {
    install(ContentNegotiation) { json() }
    routing {
        post("/auth/login") {
            val token = call.request.header("Authorization")
                ?.takeIf { it.startsWith("Bearer ") }
                ?.removePrefix("Bearer ")
            // The mobile number comes from the verified token, never from what the client types.
            val mobile = token?.let { withContext(Dispatchers.IO) { verifier.verifiedMobile(it) } }
            if (mobile == null) {
                call.respond(HttpStatusCode.Unauthorized)
                return@post
            }
            call.respond(withContext(Dispatchers.IO) { users.findOrCreate(mobile) })
        }
    }
}

fun main() {
    FirebaseApp.initializeApp(
        FirebaseOptions.builder()
            .setCredentials(GoogleCredentials.getApplicationDefault())
            .build()
    )
    val verifier = TokenVerifier { idToken ->
        try {
            FirebaseAuth.getInstance().verifyIdToken(idToken).claims["phone_number"] as? String
        } catch (e: Exception) {
            println("Token rejected: ${e.message}")
            null
        }
    }
    val users = PostgresUserRepository.connect(
        url = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:5432/qeasy",
        user = System.getenv("DB_USER") ?: "postgres",
        password = System.getenv("DB_PASSWORD") ?: error("Set the DB_PASSWORD environment variable"),
    )
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") { module(users, verifier) }.start(wait = true)
}
