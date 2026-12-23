
package com.qeasy

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FakeQueueRepo : QueueRepository {
    var queue = QueueInfo("q1", "City Clinic", 5.0, 1, 0)
    val tokens = mutableMapOf<String, TokenInfo>()
    private val served = mutableMapOf<String, Long>()
    private var next = 0L

    override fun getQueue(queueId: String) =
        queue.takeIf { it.id == queueId }

    override fun ensureQueue(queue: QueueInfo) {
        this.queue = queue
    }

    override fun join(queueId: String, userId: String, now: Long): TokenInfo {
        tokens.values.firstOrNull {
            it.userId == userId &&
                    it.status in listOf(TokenStatus.WAITING, TokenStatus.SERVING)
        }?.let { return it }

        next++
        return TokenInfo(
            "t$next",
            queueId,
            userId,
            next,
            TokenStatus.WAITING
        ).also { tokens[it.id] = it }
    }

    override fun getToken(queueId: String, tokenId: String) =
        tokens[tokenId]

    override fun waitingNumbers(queueId: String) =
        tokens.values
            .filter { it.status == TokenStatus.WAITING }
            .map { it.number }

    override fun servingCount(queueId: String) =
        tokens.values.count { it.status == TokenStatus.SERVING }

    override fun callNext(queueId: String, now: Long): TokenInfo? {
        tokens.values
            .filter { it.status == TokenStatus.SERVING }
            .forEach {
                queue = queue.copy(
                    avgServiceMinutes = WaitTime.updatedAverage(
                        queue.avgServiceMinutes,
                        (now - served.getValue(it.id)) / 60_000.0
                    )
                )
                tokens[it.id] = it.copy(status = TokenStatus.DONE)
            }

        val n = tokens.values
            .filter { it.status == TokenStatus.WAITING }
            .minByOrNull { it.number }

        if (n == null) {
            queue = queue.copy(nowServing = 0)
            return null
        }

        val serving = n.copy(status = TokenStatus.SERVING)
        tokens[n.id] = serving
        served[n.id] = now
        queue = queue.copy(nowServing = n.number)

        return serving
    }

    override fun cancel(
        queueId: String,
        tokenId: String,
        userId: String
    ): CancelResult {
        val token = tokens[tokenId]
            ?: return CancelResult.NOT_FOUND

        // Do not reveal another user's token.
        if (token.userId != userId) {
            return CancelResult.NOT_FOUND
        }

        if (token.status != TokenStatus.WAITING) {
            return CancelResult.NOT_CANCELLABLE
        }

        tokens[tokenId] = token.copy(
            status = TokenStatus.CANCELLED
        )

        return CancelResult.CANCELLED
    }
}

class WaitTimeTest {

    @Test
    fun nobodyAheadMeansNoWait() =
        assertEquals(0, WaitTime.estimateMinutes(0, 5.0, 1))

    @Test
    fun waitGrowsWithPeopleAhead() =
        assertEquals(15, WaitTime.estimateMinutes(3, 5.0, 1))

    @Test
    fun moreCountersShortenTheWait() =
        assertEquals(10, WaitTime.estimateMinutes(4, 5.0, 2))

    @Test
    fun roundsUpNeverDown() =
        assertEquals(8, WaitTime.estimateMinutes(1, 7.2, 1))

    @Test
    fun zeroCountersDoesNotCrash() =
        assertEquals(5, WaitTime.estimateMinutes(1, 5.0, 0))

    @Test
    fun averageMovesTowardObservedTime() {
        val avg = WaitTime.updatedAverage(5.0, 10.0)
        assertTrue(avg > 5.0 && avg < 10.0)
    }

    @Test
    fun absurdObservationsAreClamped() {
        assertEquals(60.0, WaitTime.updatedAverage(60.0, 100000.0))
        assertTrue(WaitTime.updatedAverage(1.0, 0.0) >= 1.0)
    }
}

class QueueServiceTest {

    private val clock = TestClock()
    private val repo = FakeQueueRepo()
    private val service = QueueService(repo, clock)

    @Test
    fun firstPersonIsPositionOneWithNoWait() {
        val s = assertNotNull(service.join("q1", "alice"))

        assertEquals(1, s.position)
        assertEquals(0, s.peopleAhead)
        assertEquals(0, s.estimatedWaitMinutes)
        assertEquals("A-001", s.tokenLabel)
    }

    @Test
    fun positionAndWaitReflectPeopleAhead() {
        service.join("q1", "alice")
        service.join("q1", "bob")

        val c = assertNotNull(service.join("q1", "carol"))

        assertEquals(3, c.position)
        assertEquals(2, c.peopleAhead)
        assertEquals(10, c.estimatedWaitMinutes)
    }

    @Test
    fun joiningTwiceKeepsTheSameToken() {
        val a = assertNotNull(service.join("q1", "alice"))

        assertEquals(
            a.tokenId,
            assertNotNull(service.join("q1", "alice")).tokenId
        )
    }

    @Test
    fun callingNextMovesEveryoneUp() {
        val a = assertNotNull(service.join("q1", "alice"))
        val b = assertNotNull(service.join("q1", "bob"))
        val c = assertNotNull(service.join("q1", "carol"))

        service.callNext("q1")

        val aNow = assertNotNull(
            service.status("q1", a.tokenId, "alice")
        )

        assertEquals(TokenStatus.SERVING, aNow.status)
        assertNull(aNow.position)
        assertEquals("A-001", aNow.nowServing)

        assertEquals(
            1,
            assertNotNull(
                service.status("q1", b.tokenId, "bob")
            ).position
        )

        assertEquals(
            2,
            assertNotNull(
                service.status("q1", c.tokenId, "carol")
            ).position
        )
    }

    @Test
    fun estimateLearnsFromRealServiceTimes() {
        service.join("q1", "alice")
        service.join("q1", "bob")

        val c = assertNotNull(service.join("q1", "carol"))

        service.callNext("q1")
        clock.advance(Duration.ofMinutes(15))
        service.callNext("q1")

        val after = assertNotNull(
            service.status("q1", c.tokenId, "carol")
        )

        assertTrue(
            after.estimatedWaitMinutes > 5,
            "one person ahead should now cost more than the old 5 minutes"
        )
    }

    @Test
    fun cancelledTokensLeaveTheLine() {
        val a = assertNotNull(service.join("q1", "alice"))
        val b = assertNotNull(service.join("q1", "bob"))

        assertEquals(
            CancelResult.CANCELLED,
            service.cancel("q1", a.tokenId, "alice")
        )

        assertEquals(
            1,
            assertNotNull(
                service.status("q1", b.tokenId, "bob")
            ).position
        )
    }

    @Test
    fun cannotCancelTokenThatIsAlreadyCancelled() {
        val a = assertNotNull(service.join("q1", "alice"))

        assertEquals(
            CancelResult.CANCELLED,
            service.cancel("q1", a.tokenId, "alice")
        )

        assertEquals(
            CancelResult.NOT_CANCELLABLE,
            service.cancel("q1", a.tokenId, "alice")
        )
    }

    @Test
    fun cannotCancelTokenThatIsAlreadyServing() {
        val a = assertNotNull(service.join("q1", "alice"))

        service.callNext("q1")

        assertEquals(
            CancelResult.NOT_CANCELLABLE,
            service.cancel("q1", a.tokenId, "alice")
        )

        assertEquals(
            TokenStatus.SERVING,
            assertNotNull(
                service.status("q1", a.tokenId, "alice")
            ).status
        )
    }

    @Test
    fun cannotCancelUnknownToken() {
        assertEquals(
            CancelResult.NOT_FOUND,
            service.cancel("q1", "unknown-token", "alice")
        )
    }

    @Test
    fun anotherUserCannotCancelSomeoneElsesToken() {
        val a = assertNotNull(service.join("q1", "alice"))

        assertEquals(
            CancelResult.NOT_FOUND,
            service.cancel("q1", a.tokenId, "bob")
        )

        assertEquals(
            TokenStatus.WAITING,
            assertNotNull(
                service.status("q1", a.tokenId, "alice")
            ).status
        )
    }

    @Test
    fun unknownQueueIsNull() {
        assertNull(service.join("nope", "alice"))
        assertNull(service.summary("nope"))
    }

    @Test
    fun summaryShowsWaitForANewJoiner() {
        service.join("q1", "alice")
        service.join("q1", "bob")

        val s = assertNotNull(service.summary("q1"))

        assertEquals(2, s.waiting)
        assertEquals(10, s.estimatedWaitMinutes)
    }
}

class QueueRoutesTest {

    private val resets =
        PasswordResetService(FakeResetRepo(emptyMap()), FakeMailer())

    @Test
    fun queueNeedsLogin() = testApplication {
        application {
            module(
                fakeUsers,
                fakeVerifier,
                resets,
                QueueService(FakeQueueRepo())
            )
        }

        assertEquals(
            HttpStatusCode.Unauthorized,
            client.get("/queues/q1").status
        )

        assertEquals(
            HttpStatusCode.Unauthorized,
            client.post("/queues/q1/join").status
        )
    }

    @Test
    fun joinThenReadLiveStatus() = testApplication {
        application {
            module(
                fakeUsers,
                fakeVerifier,
                resets,
                QueueService(FakeQueueRepo())
            )
        }

        val joined = client.post("/queues/q1/join") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.OK, joined.status)

        val id = Regex("\"tokenId\":\"([^\"]+)\"")
            .find(joined.bodyAsText())!!
            .groupValues[1]

        val live = client.get("/queues/q1/tokens/$id") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.OK, live.status)
        assertContains(live.bodyAsText(), "\"position\":1")
    }

    @Test
    fun customersCannotCallNext() = testApplication {
        application {
            module(
                fakeUsers,
                fakeVerifier,
                resets,
                QueueService(FakeQueueRepo())
            )
        }

        assertEquals(
            HttpStatusCode.Forbidden,
            client.post("/queues/q1/next") {
                header("Authorization", "Bearer good")
            }.status
        )
    }

    @Test
    fun staffCanCallNext() = testApplication {
        val staff = object : UserRepository {
            override fun findOrCreate(uid: String, mobile: String) =
                User(uid, null, mobile, "staff", "none")
        }

        val svc = QueueService(FakeQueueRepo())

        application {
            module(staff, fakeVerifier, resets, svc)
        }

        svc.join("q1", "someone")

        val r = client.post("/queues/q1/next") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.OK, r.status)
        assertContains(r.bodyAsText(), "\"nowServing\":\"A-001\"")
    }

    @Test
    fun unknownQueueIs404() = testApplication {
        application {
            module(
                fakeUsers,
                fakeVerifier,
                resets,
                QueueService(FakeQueueRepo())
            )
        }

        assertEquals(
            HttpStatusCode.NotFound,
            client.get("/queues/nope") {
                header("Authorization", "Bearer good")
            }.status
        )
    }

    @Test
    fun userCanCancelTheirOwnToken() = testApplication {
        application {
            module(
                fakeUsers,
                fakeVerifier,
                resets,
                QueueService(FakeQueueRepo())
            )
        }

        val joined = client.post("/queues/q1/join") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.OK, joined.status)

        val id = Regex("\"tokenId\":\"([^\"]+)\"")
            .find(joined.bodyAsText())!!
            .groupValues[1]

        val cancelled = client.post("/queues/q1/tokens/$id/cancel") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.NoContent, cancelled.status)
    }

    @Test
    fun cannotCancelAlreadyServingToken() = testApplication {
        val svc = QueueService(FakeQueueRepo())

        application {
            module(fakeUsers, fakeVerifier, resets, svc)
        }

        val joined = client.post("/queues/q1/join") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.OK, joined.status)

        val id = Regex("\"tokenId\":\"([^\"]+)\"")
            .find(joined.bodyAsText())!!
            .groupValues[1]

        svc.callNext("q1")

        val cancelled = client.post("/queues/q1/tokens/$id/cancel") {
            header("Authorization", "Bearer good")
        }

        assertEquals(HttpStatusCode.Conflict, cancelled.status)
    }
}
