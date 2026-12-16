package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.NewToken
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.Service
import com.example.qeasy.queue.model.TokenStatus
import java.util.concurrent.atomic.AtomicInteger

/**
 * In-memory stand-in for Firestore that behaves like its transactions: every document has a
 * version, a transaction remembers the version of each document it reads, and the commit only
 * succeeds if none of those documents changed. Otherwise the block is run again (a "retry").
 */
class FakeQueueStore : QueueTransactionRunner {
    private val lock = Any()
    private val services = HashMap<String, Service>()
    private val lastNumbers = HashMap<String, Int>()
    private val tokens = HashMap<String, QueueToken>()
    private val versions = HashMap<String, Long>()

    val retries = AtomicInteger(0)
    val commits = AtomicInteger(0)

    fun addService(service: Service) = synchronized(lock) { services[service.id] = service }

    fun setOpen(serviceId: String, open: Boolean) = synchronized(lock) {
        services[serviceId] = services.getValue(serviceId).copy(open = open)
    }

    fun lastNumber(serviceId: String, date: String): Int =
        synchronized(lock) { lastNumbers["$serviceId/$date"] ?: 0 }

    fun tokensOf(serviceId: String, date: String): List<QueueToken> = synchronized(lock) {
        tokens.filterKeys { it.startsWith("$serviceId/$date/") }.values.sortedBy { it.number }
    }

    override suspend fun <T> run(block: (QueueTransaction) -> T): T {
        while (true) {
            val tx = FakeTx()
            val result = block(tx) // exceptions (e.g. ServiceClosed) abort without committing
            if (tx.tryCommit()) {
                commits.incrementAndGet()
                return result
            }
            retries.incrementAndGet()
        }
    }

    private inner class FakeTx : QueueTransaction {
        private val readVersions = HashMap<String, Long>()
        private var lastNumberWrite: Triple<String, String, Int>? = null
        private val tokenWrites = ArrayList<Triple<String, String, NewToken>>()

        private fun noteRead(path: String) {
            check(lastNumberWrite == null && tokenWrites.isEmpty()) { "Firestore requires all reads before writes" }
            readVersions[path] = versions[path] ?: 0L
        }

        override fun readService(serviceId: String): Service? = synchronized(lock) {
            noteRead("service/$serviceId")
            services[serviceId]
        }

        override fun readLastNumber(serviceId: String, date: String): Int {
            val value = synchronized(lock) {
                noteRead("day/$serviceId/$date")
                lastNumbers["$serviceId/$date"] ?: 0
            }
            Thread.yield() // widen the race window so concurrent joins really collide in tests
            return value
        }

        override fun readToken(serviceId: String, date: String, tokenId: String): QueueToken? = synchronized(lock) {
            noteRead("token/$serviceId/$date/$tokenId")
            tokens["$serviceId/$date/$tokenId"]
        }

        override fun writeLastNumber(serviceId: String, date: String, lastNumber: Int) {
            lastNumberWrite = Triple(serviceId, date, lastNumber)
        }

        override fun writeToken(serviceId: String, date: String, token: NewToken) {
            tokenWrites += Triple(serviceId, date, token)
        }

        fun tryCommit(): Boolean = synchronized(lock) {
            if (readVersions.any { (path, v) -> (versions[path] ?: 0L) != v }) return false
            lastNumberWrite?.let { (sid, date, n) ->
                lastNumbers["$sid/$date"] = n
                versions.merge("day/$sid/$date", 1L, Long::plus)
            }
            for ((sid, date, t) in tokenWrites) {
                val key = "$sid/$date/${t.id}"
                check(!tokens.containsKey(key)) { "Token document $key written twice" }
                tokens[key] = QueueToken(t.id, t.uid, t.number, t.channel, TokenStatus.WAITING, t.priority, null)
                versions.merge("token/$key", 1L, Long::plus)
            }
            true
        }
    }
}
