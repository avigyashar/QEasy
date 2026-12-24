package com.qeasy

import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class FakeDeviceTokenRepository : DeviceTokenRepository {
    val saved = mutableListOf<Pair<String, String>>()

    override fun save(uid: String, token: String) {
        saved += uid to token
    }
}

class NotificationRoutesTest {

    private fun resetService() =
        PasswordResetService(FakeResetRepo(emptyMap()), FakeMailer())

    @Test
    fun validTokenIsSavedForAuthenticatedUser() = testApplication {
        val repository = FakeDeviceTokenRepository()

        application {
            module(fakeUsers, fakeVerifier, resetService(), deviceTokens = repository)
        }

        val response = client.post("/notifications/device-token") {
            header(HttpHeaders.Authorization, "Bearer good")
            contentType(ContentType.Application.Json)
            setBody("""{"token":"fcm-test-token"}""")
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
        assertEquals(listOf("uid-1" to "fcm-test-token"), repository.saved)
    }

    @Test
    fun missingOrInvalidAuthenticationIsRejected() = testApplication {
        val repository = FakeDeviceTokenRepository()

        application {
            module(fakeUsers, fakeVerifier, resetService(), deviceTokens = repository)
        }

        val missing = client.post("/notifications/device-token") {
            contentType(ContentType.Application.Json)
            setBody("""{"token":"fcm-test-token"}""")
        }

        val invalid = client.post("/notifications/device-token") {
            header(HttpHeaders.Authorization, "Bearer invalid")
            contentType(ContentType.Application.Json)
            setBody("""{"token":"fcm-test-token"}""")
        }

        assertEquals(HttpStatusCode.Unauthorized, missing.status)
        assertEquals(HttpStatusCode.Unauthorized, invalid.status)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun blankTokenIsRejected() = testApplication {
        val repository = FakeDeviceTokenRepository()

        application {
            module(fakeUsers, fakeVerifier, resetService(), deviceTokens = repository)
        }

        val response = client.post("/notifications/device-token") {
            header(HttpHeaders.Authorization, "Bearer good")
            contentType(ContentType.Application.Json)
            setBody("""{"token":" "}""")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertTrue(repository.saved.isEmpty())
    }
}
