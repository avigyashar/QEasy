package com.qeasy

import io.ktor.http.HttpStatusCode
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable

@Serializable
data class ForgotPasswordRequest(val email: String)

@Serializable
data class VerifyOtpRequest(val email: String, val otp: String)

@Serializable
data class VerifyOtpResponse(val resetToken: String)

@Serializable
data class ResetPasswordRequest(val email: String, val resetToken: String, val newPassword: String)

@Serializable
data class MessageResponse(val message: String)

private suspend inline fun <reified T : Any> ApplicationCall.receiveOrBadRequest(): T? =
    try {
        receive<T>()
    } catch (e: Exception) {
        respond(HttpStatusCode.BadRequest, MessageResponse("Invalid request"))
        null
    }

fun Route.passwordResetRoutes(resets: PasswordResetService) {
    // Step 1: send a 6-digit code to the email. The answer is the same whether or not the email exists.
    post("/auth/forgot-password") {
        val body = call.receiveOrBadRequest<ForgotPasswordRequest>() ?: return@post
        withContext(Dispatchers.IO) { resets.requestOtp(body.email) }
        call.respond(MessageResponse("If that email is registered, a code has been sent."))
    }

    // Step 2: check the code. Gives back a one-time token for step 3.
    post("/auth/verify-reset-otp") {
        val body = call.receiveOrBadRequest<VerifyOtpRequest>() ?: return@post
        if (!Regex("\\d{6}").matches(body.otp)) {
            call.respond(HttpStatusCode.BadRequest, MessageResponse("Enter the 6-digit code"))
            return@post
        }
        val token = withContext(Dispatchers.IO) { resets.verifyOtp(body.email, body.otp) }
        if (token == null) {
            call.respond(HttpStatusCode.BadRequest, MessageResponse("Wrong or expired code"))
        } else {
            call.respond(VerifyOtpResponse(token))
        }
    }

    // Step 3: set the new password.
    post("/auth/reset-password") {
        val body = call.receiveOrBadRequest<ResetPasswordRequest>() ?: return@post
        if (!PasswordResetService.isValidPassword(body.newPassword)) {
            call.respond(
                HttpStatusCode.BadRequest,
                MessageResponse(
                    "Password must be ${PasswordResetService.MIN_PASSWORD} to " +
                        "${PasswordResetService.MAX_PASSWORD} characters"
                )
            )
            return@post
        }
        val done = withContext(Dispatchers.IO) {
            resets.resetPassword(body.email, body.resetToken, body.newPassword)
        }
        if (done) {
            call.respond(MessageResponse("Password updated"))
        } else {
            call.respond(HttpStatusCode.BadRequest, MessageResponse("This reset has expired. Please start again."))
        }
    }
}
