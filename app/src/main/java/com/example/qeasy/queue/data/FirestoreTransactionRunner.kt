package com.example.qeasy.queue.data

import com.example.qeasy.queue.domain.QueueException
import com.example.qeasy.queue.domain.QueueTransaction
import com.example.qeasy.queue.domain.QueueTransactionRunner
import com.example.qeasy.queue.model.NewToken
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.Service
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Transaction
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

/**
 * Runs the join logic inside a real Firestore transaction.
 *
 * Firestore already retries a transaction a few times when another device changed the same
 * documents. On a very busy counter it can give up with ABORTED, so we retry a couple more times
 * with a small random pause before showing an error.
 */
class FirestoreTransactionRunner(private val db: FirebaseFirestore) : QueueTransactionRunner {

    override suspend fun <T> run(block: (QueueTransaction) -> T): T {
        var attempt = 0
        while (true) {
            try {
                return db.runTransaction { tx -> block(FirestoreQueueTransaction(FirestorePaths(db), tx)) }.await()
            } catch (e: Exception) {
                // A QueueException thrown inside the block may come back wrapped; hand it back as-is.
                generateSequence<Throwable>(e) { it.cause }.filterIsInstance<QueueException>().firstOrNull()
                    ?.let { throw it }

                attempt++
                val busy = e is FirebaseFirestoreException && e.code == FirebaseFirestoreException.Code.ABORTED
                if (!busy || attempt >= MAX_EXTRA_ATTEMPTS) throw e
                delay(60L * attempt + Random.nextLong(0L, 60L))
            }
        }
    }

    private companion object {
        const val MAX_EXTRA_ATTEMPTS = 3
    }
}

/** Maps the domain's reads and writes onto Firestore documents. */
internal class FirestoreQueueTransaction(
    private val paths: FirestorePaths,
    private val tx: Transaction,
) : QueueTransaction {

    override fun readService(serviceId: String): Service? =
        tx.get(paths.service(serviceId)).toService()

    override fun readLastNumber(serviceId: String, date: String): Int {
        val day = tx.get(paths.day(serviceId, date))
        return day.getLong("lastNumber")?.toInt() ?: 0
    }

    override fun readToken(serviceId: String, date: String, tokenId: String): QueueToken? =
        tx.get(paths.token(serviceId, date, tokenId)).toToken()

    override fun writeLastNumber(serviceId: String, date: String, lastNumber: Int) {
        tx.set(paths.day(serviceId, date), mapOf("lastNumber" to lastNumber), SetOptions.merge())
    }

    override fun writeToken(serviceId: String, date: String, token: NewToken) {
        val data: Map<String, Any?> = mapOf(
            "uid" to token.uid,
            "number" to token.number,
            "channel" to token.channel.name,
            "status" to "WAITING",
            "priority" to token.priority,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        tx.set(paths.token(serviceId, date, token.id), data)
    }
}
