package com.example.qeasy

import org.junit.Assert.*
import org.junit.Test

class QueueLogicTest {
    private val start = seedQueue("Clinic", "OPD", "Healthcare", "A-042", 18)

    @Test fun serveNextCallsFollowingToken() {
        val q = start.serveNext()
        assertEquals(43, q.serving?.number)
        assertEquals(TokenStatus.SERVED, q.tokens.first().status)
    }

    @Test fun skipThenRecallPutsTokenAtFront() {
        val q = start.skip()
        assertEquals(42, q.skipped.single().number)
        assertEquals(42, q.recall(42).waiting.first().number)
    }

    @Test fun cannotJoinTwiceOrWhenPaused() {
        val once = start.join(true)
        assertSame(once, once.join(true))
        val paused = start.copy(open = false)
        assertSame(paused, paused.join(true))
    }

    @Test fun emptyQueueIsSafe() {
        var q = start
        repeat(10) { q = q.serveNext() }
        assertNull(q.serving)
        assertSame(q, q.skip())
    }

    @Test fun customerIsNotified() {
        var q = start.join(true)
        val messages = mutableListOf<String>()
        repeat(7) { val n = q.serveNext(); notificationFor(q, n)?.let(messages::add); q = n }
        assertTrue(messages.first().startsWith("Almost your turn"))
        assertTrue(messages.last().startsWith("It's your turn"))
        assertEquals(2, messages.size)
    }

    @Test fun cancelLeavesWaitingList() {
        val q = start.join(true).cancelMine()
        assertEquals(TokenStatus.CANCELLED, q.myToken?.status)
        assertEquals(6, q.waiting.size)
    }
}
