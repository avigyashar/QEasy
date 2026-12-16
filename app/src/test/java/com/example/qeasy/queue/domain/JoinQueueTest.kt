package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.Channel
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class JoinQueueTest {

    private val date = "2026-12-15"
    private val sid = "clinic1"

    private fun newStore(open: Boolean = true) = FakeQueueStore().apply {
        addService(Service(id = sid, name = "City Clinic", address = "Main Road", open = open))
    }

    private fun queueFor(store: FakeQueueStore) = JoinQueue(store, today = { date })

    private inline fun <reified E : Throwable> assertThrowsA(block: () -> Unit) {
        try {
            block()
        } catch (e: Throwable) {
            if (e is E) return
            fail("Expected ${E::class.simpleName} but got $e")
        }
        fail("Expected ${E::class.simpleName} but nothing was thrown")
    }

    @Test
    fun numbersAreSequentialStartingAtOne() = runBlocking<Unit> {
        val store = newStore()
        val join = queueFor(store)
        val numbers = (1..3).map { join.joinAsUser(sid, "user$it", Channel.REMOTE).token.number }
        assertEquals(listOf(1, 2, 3), numbers)
        assertEquals(3, store.lastNumber(sid, date))
    }

    @Test
    fun remoteQrAndWalkInShareOneSequence() = runBlocking<Unit> {
        val store = newStore()
        val join = queueFor(store)
        val remote = join.joinAsUser(sid, "u1", Channel.REMOTE).token
        val qr = join.joinAsUser(sid, "u2", Channel.QR).token
        val walkIn = join.addWalkIn(sid).token
        val remote2 = join.joinAsUser(sid, "u3", Channel.REMOTE).token

        assertEquals(listOf(1, 2, 3, 4), listOf(remote, qr, walkIn, remote2).map { it.number })
        assertEquals(Channel.QR, qr.channel)
        assertEquals(Channel.PHYSICAL, walkIn.channel)
        assertEquals("walkin-3", walkIn.id)
        assertNull(walkIn.uid)
        assertEquals("u1", remote.id) // remote/QR token id is the user's uid
    }

    @Test
    fun joiningTwiceReturnsTheSameToken() = runBlocking<Unit> {
        val store = newStore()
        val join = queueFor(store)
        val first = join.joinAsUser(sid, "u1", Channel.REMOTE)
        join.joinAsUser(sid, "u2", Channel.REMOTE)
        val again = join.joinAsUser(sid, "u1", Channel.QR) // same person, different channel

        assertFalse(first.alreadyJoined)
        assertTrue(again.alreadyJoined)
        assertEquals(first.token.number, again.token.number)
        assertEquals(Channel.REMOTE, again.token.channel) // the original token is returned unchanged
        assertEquals(2, store.lastNumber(sid, date)) // no number was wasted
        assertEquals(2, store.tokensOf(sid, date).size)
    }

    @Test
    fun manySimultaneousJoinsGetUniqueSequentialNumbers() {
        val store = newStore()
        val join = queueFor(store)
        val users = 40
        val walkIns = 8

        val numbers = runBlocking {
            val remote = (1..users).map { i ->
                async(Dispatchers.Default) {
                    join.joinAsUser(sid, "user$i", if (i % 2 == 0) Channel.QR else Channel.REMOTE).token.number
                }
            }
            val staff = (1..walkIns).map { async(Dispatchers.Default) { join.addWalkIn(sid).token.number } }
            (remote + staff).awaitAll()
        }

        val total = users + walkIns
        assertEquals("every number is unique", total, numbers.toSet().size)
        assertEquals("numbers are 1..N with no gaps", (1..total).toList(), numbers.sorted())
        assertEquals(total, store.lastNumber(sid, date))
        assertEquals(total, store.tokensOf(sid, date).size)
        println("simultaneous joins: $total tokens, ${store.retries.get()} transaction retries")
    }

    @Test
    fun theSamePersonTappingManyTimesStillGetsOneToken() {
        val store = newStore()
        val join = queueFor(store)
        val results = runBlocking {
            (1..12).map { async(Dispatchers.Default) { join.joinAsUser(sid, "u1", Channel.REMOTE) } }.awaitAll()
        }
        assertEquals(setOf(1), results.map { it.token.number }.toSet())
        assertEquals(1, store.lastNumber(sid, date))
        assertEquals(1, store.tokensOf(sid, date).size)
        assertEquals(11, results.count { it.alreadyJoined })
    }

    @Test
    fun closedServiceRefusesNewTokensAndKeepsTheSequenceIntact() = runBlocking<Unit> {
        val store = newStore(open = false)
        val join = queueFor(store)
        assertThrowsA<QueueException.ServiceClosed> { runBlocking { join.joinAsUser(sid, "u1", Channel.QR) } }
        assertThrowsA<QueueException.ServiceClosed> { runBlocking { join.addWalkIn(sid) } }
        assertEquals(0, store.lastNumber(sid, date))

        store.setOpen(sid, true)
        assertEquals(1, join.joinAsUser(sid, "u1", Channel.QR).token.number)
    }

    @Test
    fun somebodyAlreadyInTheQueueStillSeesTheirTokenAfterClosing() = runBlocking<Unit> {
        val store = newStore()
        val join = queueFor(store)
        join.joinAsUser(sid, "u1", Channel.REMOTE)
        store.setOpen(sid, false)
        val again = join.joinAsUser(sid, "u1", Channel.REMOTE)
        assertTrue(again.alreadyJoined)
        assertEquals(1, again.token.number)
    }

    @Test
    fun unknownServiceNotSignedInAndBadCodesAreRejected() = runBlocking<Unit> {
        val join = queueFor(newStore())
        assertThrowsA<QueueException.ServiceNotFound> { runBlocking { join.joinAsUser("nope", "u1", Channel.QR) } }
        assertThrowsA<QueueException.NotSignedIn> { runBlocking { join.joinAsUser(sid, null, Channel.QR) } }
        assertThrowsA<QueueException.NotSignedIn> { runBlocking { join.joinAsUser(sid, "  ", Channel.QR) } }
        assertThrowsA<QueueException.InvalidCode> { runBlocking { join.joinAsUser("a/b", "u1", Channel.QR) } }
        assertThrowsA<QueueException.InvalidCode> { runBlocking { join.addWalkIn("") } }
        assertThrowsA<QueueException.ServiceNotFound> { runBlocking { join.addWalkIn("nope") } }
    }

    @Test
    fun customersCannotCreatePhysicalTokensThroughTheUserPath() {
        val join = queueFor(newStore())
        assertThrowsA<IllegalArgumentException> { runBlocking { join.joinAsUser(sid, "u1", Channel.PHYSICAL) } }
    }

    @Test
    fun theSequenceRestartsEachDayAndServicesAreIndependent() = runBlocking<Unit> {
        val store = newStore()
        store.addService(Service(id = "bank1", name = "Everest Bank", address = "Mall Road", open = true))
        var today = "2026-12-15"
        val join = JoinQueue(store, today = { today })

        assertEquals(1, join.joinAsUser(sid, "u1", Channel.REMOTE).token.number)
        assertEquals(2, join.joinAsUser(sid, "u2", Channel.REMOTE).token.number)
        assertEquals(1, join.joinAsUser("bank1", "u1", Channel.REMOTE).token.number) // other service

        today = "2026-12-16"
        val nextDay = join.joinAsUser(sid, "u1", Channel.REMOTE)
        assertEquals(1, nextDay.token.number) // new day, fresh sequence, u1 may join again
        assertFalse(nextDay.alreadyJoined)
        assertEquals("2026-12-16", nextDay.date)
    }

    @Test
    fun walkInPriorityIsNeverNegative() = runBlocking<Unit> {
        val join = queueFor(newStore())
        assertEquals(0, join.addWalkIn(sid, priority = -5).token.priority)
        assertEquals(2, join.addWalkIn(sid, priority = 2).token.priority)
    }
}
