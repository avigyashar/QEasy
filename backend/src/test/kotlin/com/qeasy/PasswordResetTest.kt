package com.qeasy

import at.favre.lib.crypto.bcrypt.BCrypt
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PasswordResetTest {
    private val clock = TestClock()
    private val mailer = FakeMailer()
    private val repo = FakeResetRepo(mapOf("sita@example.com" to "7"))
    private val service = PasswordResetService(repo, mailer, clock)

    @Test
    fun unknownEmailSendsNothing() {
        service.requestOtp("nobody@example.com")
        assertTrue(mailer.sent.isEmpty())
    }

    @Test
    fun knownEmailGetsSixDigitCode() {
        service.requestOtp("  Sita@Example.com ")
        assertEquals(1, mailer.sent.size)
        assertEquals("sita@example.com", mailer.sent.single().first)
        assertEquals(6, mailer.lastCode().length)
    }

    @Test
    fun codeIsNeverStoredAsPlainText() {
        service.requestOtp("sita@example.com")
        val code = mailer.lastCode()
        val row = repo.rows.getValue("7")
        assertFalse(row.otpHash!!.contains(code))
    }

    @Test
    fun fullFlowSetsNewPassword() {
        service.requestOtp("sita@example.com")
        val token = service.verifyOtp("sita@example.com", mailer.lastCode())
        assertNotNull(token)
        assertTrue(service.resetPassword("sita@example.com", token, "new-password-1"))
        assertTrue(BCrypt.verifyer().verify("new-password-1".toCharArray(), repo.passwordHashes.getValue("7")).verified)
        assertNull(repo.rows["7"]) // reset row is gone
    }

    @Test
    fun wrongCodeIsRejected() {
        service.requestOtp("sita@example.com")
        val wrong = if (mailer.lastCode() == "000000") "111111" else "000000"
        assertNull(service.verifyOtp("sita@example.com", wrong))
    }

    @Test
    fun fiveWrongTriesLockTheCode() {
        service.requestOtp("sita@example.com")
        val right = mailer.lastCode()
        val wrong = if (right == "000000") "111111" else "000000"
        repeat(PasswordResetService.MAX_ATTEMPTS) { assertNull(service.verifyOtp("sita@example.com", wrong)) }
        assertNull(service.verifyOtp("sita@example.com", right))
    }

    @Test
    fun expiredCodeIsRejected() {
        service.requestOtp("sita@example.com")
        clock.advance(Duration.ofMinutes(11))
        assertNull(service.verifyOtp("sita@example.com", mailer.lastCode()))
    }

    @Test
    fun codeWorksOnlyOnce() {
        service.requestOtp("sita@example.com")
        val code = mailer.lastCode()
        assertNotNull(service.verifyOtp("sita@example.com", code))
        assertNull(service.verifyOtp("sita@example.com", code))
    }

    @Test
    fun resendTooSoonIsIgnoredButLaterWorks() {
        service.requestOtp("sita@example.com")
        clock.advance(Duration.ofSeconds(30))
        service.requestOtp("sita@example.com")
        assertEquals(1, mailer.sent.size)
        clock.advance(Duration.ofSeconds(31))
        service.requestOtp("sita@example.com")
        assertEquals(2, mailer.sent.size)
    }

    @Test
    fun newCodeReplacesOldCode() {
        service.requestOtp("sita@example.com")
        val old = mailer.lastCode()
        clock.advance(Duration.ofSeconds(61))
        service.requestOtp("sita@example.com")
        val new = mailer.lastCode()
        if (old != new) assertNull(service.verifyOtp("sita@example.com", old))
    }

    @Test
    fun wrongTokenOrShortPasswordIsRejected() {
        service.requestOtp("sita@example.com")
        val token = service.verifyOtp("sita@example.com", mailer.lastCode())!!
        assertFalse(service.resetPassword("sita@example.com", "bad-token", "new-password-1"))
        assertFalse(service.resetPassword("sita@example.com", token, "short"))
        assertTrue(repo.passwordHashes.isEmpty())
    }

    @Test
    fun expiredTokenIsRejected() {
        service.requestOtp("sita@example.com")
        val token = service.verifyOtp("sita@example.com", mailer.lastCode())!!
        clock.advance(Duration.ofMinutes(11))
        assertFalse(service.resetPassword("sita@example.com", token, "new-password-1"))
    }

    // ---- through the real HTTP routes ----


    @Test
    fun forgotPasswordAnswersTheSameForUnknownEmail() = testApplication {
        application { module(fakeUsers, fakeVerifier, service) }
        val known = client.post("/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com"}""")
        }
        val unknown = client.post("/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"nobody@example.com"}""")
        }
        assertEquals(HttpStatusCode.OK, known.status)
        assertEquals(HttpStatusCode.OK, unknown.status)
        assertEquals(known.bodyAsText(), unknown.bodyAsText())
    }

    @Test
    fun routesRunTheWholeFlow() = testApplication {
        application { module(fakeUsers, fakeVerifier, service) }
        client.post("/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com"}""")
        }
        val verify = client.post("/auth/verify-reset-otp") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com","otp":"${mailer.lastCode()}"}""")
        }
        assertEquals(HttpStatusCode.OK, verify.status)
        val token = Regex("\"resetToken\":\"([0-9a-f]+)\"").find(verify.bodyAsText())!!.groupValues[1]
        val reset = client.post("/auth/reset-password") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com","resetToken":"$token","newPassword":"new-password-1"}""")
        }
        assertEquals(HttpStatusCode.OK, reset.status)
        assertContains(reset.bodyAsText(), "Password updated")
    }

    @Test
    fun badInputGetsBadRequest() = testApplication {
        application { module(fakeUsers, fakeVerifier, service) }
        val notJson = client.post("/auth/forgot-password") {
            contentType(ContentType.Application.Json)
            setBody("not json")
        }
        assertEquals(HttpStatusCode.BadRequest, notJson.status)
        val badCode = client.post("/auth/verify-reset-otp") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com","otp":"12ab"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, badCode.status)
        val shortPassword = client.post("/auth/reset-password") {
            contentType(ContentType.Application.Json)
            setBody("""{"email":"sita@example.com","resetToken":"x","newPassword":"abc"}""")
        }
        assertEquals(HttpStatusCode.BadRequest, shortPassword.status)
    }
}
