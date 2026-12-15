package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.Channel
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.QueueTokenParser
import com.example.qeasy.queue.model.TokenStatus
import com.example.qeasy.queue.model.tokenLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueOrderingTest {

    private fun token(
        number: Int,
        priority: Int = 0,
        status: TokenStatus = TokenStatus.WAITING,
        channel: Channel = Channel.REMOTE,
    ) = QueueToken(
        id = if (channel == Channel.PHYSICAL) "walkin-$number" else "u$number",
        uid = if (channel == Channel.PHYSICAL) null else "u$number",
        number = number,
        channel = channel,
        status = status,
        priority = priority,
        createdAtMillis = null,
    )

    @Test
    fun priorityComesFirstThenNumber() {
        val tokens = listOf(token(1), token(2, priority = 1), token(3), token(4, priority = 1))
        assertEquals(listOf(2, 4, 1, 3), QueueOrdering.waitingInOrder(tokens).map { it.number })
    }

    @Test
    fun withEqualPriorityTheOrderIsPurelyByNumberAcrossChannels() {
        val tokens = listOf(
            token(3, channel = Channel.PHYSICAL),
            token(1, channel = Channel.QR),
            token(2, channel = Channel.REMOTE),
        )
        assertEquals(listOf(1, 2, 3), QueueOrdering.waitingInOrder(tokens).map { it.number })
    }

    @Test
    fun finishedTokensAreNotWaiting() {
        val tokens = listOf(
            token(1, status = TokenStatus.SERVED),
            token(2, status = TokenStatus.SKIPPED),
            token(3, status = TokenStatus.CALLED),
            token(4),
        )
        assertEquals(listOf(4), QueueOrdering.waitingInOrder(tokens).map { it.number })
        assertEquals(2, QueueOrdering.activeCount(tokens))
    }

    @Test
    fun peopleAheadCountsWaitingBeforeMeAndCalledOnes() {
        val tokens = listOf(
            token(1, status = TokenStatus.SERVED),
            token(2, status = TokenStatus.CALLED),
            token(3),
            token(4),
            token(5), // me
            token(6),
        )
        val p = QueueOrdering.progressFor(tokens, "u5", avgServiceMinutes = 5)!!
        assertEquals(3, p.peopleAhead) // called #2 + waiting #3, #4
        assertEquals(15, p.etaMinutes)
        assertEquals(2, p.nowServing!!.number)
        assertEquals(1f / 5f, p.fraction, 0.0001f) // 1 served / (1 served + 3 ahead + me)
    }

    @Test
    fun aPriorityTokenJumpsAhead() {
        val tokens = listOf(token(1), token(2), token(3, priority = 1))
        assertEquals(0, QueueOrdering.progressFor(tokens, "u3", 5)!!.peopleAhead)
        assertEquals(2, QueueOrdering.progressFor(tokens, "u2", 5)!!.peopleAhead)
    }

    @Test
    fun walkInsAreCountedLikeEveryoneElse() {
        val tokens = listOf(token(1), token(2, channel = Channel.PHYSICAL), token(3))
        assertEquals(2, QueueOrdering.progressFor(tokens, "u3", 4)!!.peopleAhead)
    }

    @Test
    fun calledOrServedTokenHasNobodyAhead() {
        val tokens = listOf(token(1), token(2, status = TokenStatus.CALLED))
        val p = QueueOrdering.progressFor(tokens, "u2", 5)!!
        assertEquals(0, p.peopleAhead)
        assertEquals(0, p.etaMinutes)
        assertEquals(1f, p.fraction, 0f)
    }

    @Test
    fun unknownTokenGivesNull() {
        assertNull(QueueOrdering.progressFor(listOf(token(1)), "nope", 5))
    }

    @Test
    fun parserAcceptsGoodDocumentsAndRejectsBadOnes() {
        val ok = QueueTokenParser.parse("u1", "u1", 7L, "QR", "WAITING", null, 123L)
        assertNotNull(ok)
        assertEquals(Channel.QR, ok!!.channel)
        assertEquals(0, ok.priority)
        assertNull(QueueTokenParser.parse("u1", "u1", null, "QR", "WAITING", 0L, null))
        assertNull(QueueTokenParser.parse("u1", "u1", 0L, "QR", "WAITING", 0L, null))
        assertNull(QueueTokenParser.parse("u1", "u1", 1L, "FAX", "WAITING", 0L, null))
        assertNull(QueueTokenParser.parse("u1", "u1", 1L, "QR", "DONE", 0L, null))
        val walkIn = QueueTokenParser.parse("walkin-3", null, 3L, "PHYSICAL", "WAITING", 0L, null)!!
        assertNull(walkIn.uid)
    }

    @Test
    fun tokenLabelIsPaddedToThreeDigits() {
        assertEquals("A-007", tokenLabel(7))
        assertEquals("A-057", tokenLabel(57))
        assertEquals("A-1000", tokenLabel(1000))
        assertTrue(tokenLabel(1).startsWith("A-"))
    }
}
