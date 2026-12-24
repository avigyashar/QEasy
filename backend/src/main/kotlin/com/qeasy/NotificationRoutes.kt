package com.qeasy

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.call
import io.ktor.server.request.header
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class RegisterDeviceTokenRequest(val token: String)

fun Route.notificationRoutes(
    verifier: TokenVerifier,
    deviceTokens: DeviceTokenRepository
) {
    post("/notifications/device-token") {
        val bearer = call.request.header("Authorization")
            ?.takeIf { it.startsWith("Bearer ") }
            ?.removePrefix("Bearer ")

        val verified = bearer?.let {
            withContext(Dispatchers.IO) { verifier.verify(it) }
        }

        if (verified == null) {
            call.respond(HttpStatusCode.Unauthorized)
            return@post
        }

        val request = try {
            call.receive<RegisterDeviceTokenRequest>()
        } catch (_: Exception) {
            call.respond(HttpStatusCode.BadRequest)
            return@post
        }

        if (request.token.isBlank() || request.token.length > 4096) {
            call.respond(HttpStatusCode.BadRequest)
            return@post
        }

        withContext(Dispatchers.IO) {
            deviceTokens.save(verified.uid, request.token)
        }

        call.respond(HttpStatusCode.NoContent)
    }
}
