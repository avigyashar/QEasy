package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.NewToken
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.Service

/**
 * The few reads and writes the join logic needs inside ONE database transaction.
 *
 * Rule from Firestore: do all reads first, then all writes. [JoinQueue] follows that rule.
 * The real implementation wraps a Firestore Transaction; tests use an in-memory fake.
 */
interface QueueTransaction {
    /** Returns null when the service does not exist. */
    fun readService(serviceId: String): Service?

    /** services/{sid}/days/{date}.lastNumber, or 0 when the day document does not exist yet. */
    fun readLastNumber(serviceId: String, date: String): Int

    fun readToken(serviceId: String, date: String, tokenId: String): QueueToken?

    fun writeLastNumber(serviceId: String, date: String, lastNumber: Int)

    fun writeToken(serviceId: String, date: String, token: NewToken)
}

/**
 * Runs [block] atomically. The block may run more than once (the database retries on conflict),
 * so it must not have side effects outside the [QueueTransaction].
 */
interface QueueTransactionRunner {
    suspend fun <T> run(block: (QueueTransaction) -> T): T
}
