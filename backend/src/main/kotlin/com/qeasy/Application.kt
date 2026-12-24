package com.qeasy

import com.google.auth.oauth2.GoogleCredentials
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.cloud.FirestoreClient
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
    val userId: String,
    val name: String?,
    val mobile: String,
    val role: String,
    val priorityStatus: String,
)

data class VerifiedPhone(val uid: String, val mobile: String)

// Returns the Firebase user id and verified mobile number inside an ID token, or null if the token is bad.
fun interface TokenVerifier {
    fun verify(idToken: String): VerifiedPhone?
}

fun Application.module(
    users: UserRepository,
    verifier: TokenVerifier,
    resets: PasswordResetService,
    queues: QueueService? = null,
    deviceTokens: DeviceTokenRepository? = null,
) {
    install(ContentNegotiation) { json() }
    routing {
        passwordResetRoutes(resets)
        if (queues != null) queueRoutes(queues, users, verifier)
        if (deviceTokens != null) notificationRoutes(verifier, deviceTokens)
        post("/auth/login") {
            val token = call.request.header("Authorization")
                ?.takeIf { it.startsWith("Bearer ") }
                ?.removePrefix("Bearer ")
            // The user id and mobile number come from the verified token, never from what the client types.
            val verified = token?.let { withContext(Dispatchers.IO) { verifier.verify(it) } }
            if (verified == null) {
                call.respond(HttpStatusCode.Unauthorized)
                return@post
            }
            call.respond(withContext(Dispatchers.IO) { users.findOrCreate(verified.uid, verified.mobile) })
        }
    }
}

fun main() {
    FirebaseApp.initializeApp(
        FirebaseOptions.builder()
            .setCredentials(GoogleCredentials.getApplicationDefault())
            .setProjectId("qeasy-ad46e")
            .build()
    )
    val verifier = TokenVerifier { idToken ->
        try {
            val decoded = FirebaseAuth.getInstance().verifyIdToken(idToken)
            (decoded.claims["phone_number"] as? String)?.let { VerifiedPhone(decoded.uid, it) }
        } catch (e: Exception) {
            println("Token rejected: ${e.message}")
            null
        }
    }
    // The database is Firestore, in the same Firebase project as the login. No separate database to run.
    val db = FirestoreClient.getFirestore()
    val users = FirestoreUserRepository(db)
    val mailer = createEmailSender()
    val resets = PasswordResetService(FirestorePasswordResetRepository(db), mailer)
    val notificationSender = FirebaseQueueNotificationSender(db)
    val queueRepo = FirestoreQueueRepository(db, notificationSender)
    // One demo queue so the app has something to join (matches the City Clinic in the prototype).
    queueRepo.ensureQueue(QueueInfo("city-clinic", "City Clinic", WaitTime.DEFAULT_MINUTES, 1, 0))
    val queues = QueueService(queueRepo)
    val deviceTokens = FirestoreDeviceTokenRepository(db)
    embeddedServer(Netty, port = 8080, host = "0.0.0.0") {
        module(users, verifier, resets, queues, deviceTokens)
    }.start(wait = true)
}

// Real email when SMTP_USER and SMTP_PASSWORD are set, otherwise the code is printed in this terminal.
private fun createEmailSender(): EmailSender {
    val user = System.getenv("SMTP_USER")
    val password = System.getenv("SMTP_PASSWORD")
    if (user.isNullOrBlank() || password.isNullOrBlank()) {
        println("SMTP_USER / SMTP_PASSWORD not set: reset codes will be printed here, not emailed.")
        return ConsoleEmailSender()
    }
    return SmtpEmailSender(
        host = System.getenv("SMTP_HOST") ?: "smtp.gmail.com",
        port = System.getenv("SMTP_PORT")?.toInt() ?: 587,
        user = user,
        password = password,
        from = System.getenv("SMTP_FROM") ?: user,
    )
}
