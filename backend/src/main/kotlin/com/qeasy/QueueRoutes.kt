package com.qeasy

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private suspend fun ApplicationCall.verified(verifier: TokenVerifier): VerifiedPhone? {
    val token = request.header("Authorization")?.takeIf { it.startsWith("Bearer ") }?.removePrefix("Bearer ")
    return token?.let { withContext(Dispatchers.IO) { verifier.verify(it) } }
}

fun Route.queueRoutes(queues: QueueService, users: UserRepository, verifier: TokenVerifier) {
    route("/queues/{queueId}") {
        // Queue card: how many are waiting and how long a new joiner would wait.
        get {
            call.verified(verifier) ?: return@get call.respond(HttpStatusCode.Unauthorized)
            val s = withContext(Dispatchers.IO) { queues.summary(call.parameters["queueId"]!!) }
            if (s == null) call.respond(HttpStatusCode.NotFound) else call.respond(s)
        }
        post("join") {
            val who = call.verified(verifier) ?: return@post call.respond(HttpStatusCode.Unauthorized)
            val s = withContext(Dispatchers.IO) { queues.join(call.parameters["queueId"]!!, who.uid) }
            if (s == null) call.respond(HttpStatusCode.NotFound) else call.respond(s)
        }
        // The app polls this every few seconds to keep the live position and wait time fresh.
        get("tokens/{tokenId}") {
            val who = call.verified(verifier) ?: return@get call.respond(HttpStatusCode.Unauthorized)
            val s = withContext(Dispatchers.IO) {
                queues.status(call.parameters["queueId"]!!, call.parameters["tokenId"]!!, who.uid)
            }
            if (s == null) call.respond(HttpStatusCode.NotFound) else call.respond(s)
        }
        post("tokens/{tokenId}/cancel") {
            val who = call.verified(verifier)
                ?: return@post call.respond(HttpStatusCode.Unauthorized)

            val result = withContext(Dispatchers.IO) {
                queues.cancel(
                    call.parameters["queueId"]!!,
                    call.parameters["tokenId"]!!,
                    who.uid
                )
            }

            val status = when (result) {
                CancelResult.CANCELLED -> HttpStatusCode.NoContent
                CancelResult.NOT_FOUND -> HttpStatusCode.NotFound
                CancelResult.NOT_CANCELLABLE -> HttpStatusCode.Conflict
            }

            call.respond(status)
        }
        // Staff only: call the next person.
        post("next") {
            val who = call.verified(verifier) ?: return@post call.respond(HttpStatusCode.Unauthorized)
            val role = withContext(Dispatchers.IO) { users.findOrCreate(who.uid, who.mobile).role }
            if (role != "staff" && role != "admin") return@post call.respond(HttpStatusCode.Forbidden)
            val s = withContext(Dispatchers.IO) { queues.callNext(call.parameters["queueId"]!!) }
            if (s == null) call.respond(HttpStatusCode.NotFound) else call.respond(s)
        }
    }
}
