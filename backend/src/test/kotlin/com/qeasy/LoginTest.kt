package com.qeasy

import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

class LoginTest {
    private val users = object : UserRepository {
        override fun findOrCreate(mobile: String) = User(1, null, mobile, "customer", "none")
    }
    private val verifier = TokenVerifier { if (it == "good") "+9779812345678" else null }

    @Test
    fun missingTokenIsRejected() = testApplication {
        application { module(users, verifier) }
        assertEquals(HttpStatusCode.Unauthorized, client.post("/auth/login").status)
    }

    @Test
    fun badTokenIsRejected() = testApplication {
        application { module(users, verifier) }
        val response = client.post("/auth/login") { header("Authorization", "Bearer bad") }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun goodTokenLogsIn() = testApplication {
        application { module(users, verifier) }
        val response = client.post("/auth/login") { header("Authorization", "Bearer good") }
        assertEquals(HttpStatusCode.OK, response.status)
        assertContains(response.bodyAsText(), "+9779812345678")
    }
}
