package com.qeasy

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.Transaction

// queues/{queueId}                     name, avgServiceMinutes, counters, nextNumber, nowServing
// queues/{queueId}/tokens/{tokenId}    userId, number, status, joinedAt, servedAt, finishedAt
class FirestoreQueueRepository(private val db: Firestore) : QueueRepository {
    private val queues = db.collection("queues")

    private fun tokens(queueId: String) = queues.document(queueId).collection("tokens")

    override fun getQueue(queueId: String): QueueInfo? {
        val s = queues.document(queueId).get().get()
        if (!s.exists()) return null
        return QueueInfo(
            id = s.id,
            name = s.getString("name") ?: s.id,
            avgServiceMinutes = s.getDouble("avgServiceMinutes") ?: WaitTime.DEFAULT_MINUTES,
            counters = (s.getLong("counters") ?: 1L).toInt(),
            nowServing = s.getLong("nowServing") ?: 0L,
        )
    }

    override fun ensureQueue(queue: QueueInfo) {
        try {
            queues.document(queue.id).create(
                mapOf(
                    "name" to queue.name,
                    "avgServiceMinutes" to queue.avgServiceMinutes,
                    "counters" to queue.counters.toLong(),
                    "nextNumber" to 0L,
                    "nowServing" to 0L,
                )
            ).get()
        } catch (e: java.util.concurrent.ExecutionException) {
            // Already there from an earlier start: fine.
        }
    }

    override fun join(queueId: String, userId: String, now: Long): TokenInfo =
        db.runTransaction { tx: Transaction ->
            val qRef = queues.document(queueId)
            val q = tx.get(qRef).get()
            check(q.exists()) { "Queue not found" }
            // One active token per person per queue.
            val mine = tx.get(tokens(queueId).whereEqualTo("userId", userId)).get().documents
                .firstOrNull {
                    it.getString("status") in listOf(
                        TokenStatus.WAITING,
                        TokenStatus.SERVING
                    )
                }
            if (mine != null) {
                return@runTransaction TokenInfo(
                    mine.id,
                    queueId,
                    userId,
                    mine.getLong("number")!!,
                    mine.getString("status")!!
                )
            }
            val number = (q.getLong("nextNumber") ?: 0L) + 1
            val ref = tokens(queueId).document()
            tx.update(qRef, "nextNumber", number)
            tx.create(
                ref,
                mapOf(
                    "userId" to userId,
                    "number" to number,
                    "status" to TokenStatus.WAITING,
                    "joinedAt" to now
                ),
            )
            TokenInfo(ref.id, queueId, userId, number, TokenStatus.WAITING)
        }.get()

    override fun getToken(queueId: String, tokenId: String): TokenInfo? {
        val s = tokens(queueId).document(tokenId).get().get()
        if (!s.exists()) return null
        return TokenInfo(
            s.id,
            queueId,
            s.getString("userId") ?: "",
            s.getLong("number") ?: 0L,
            s.getString("status") ?: TokenStatus.WAITING
        )
    }

    override fun waitingNumbers(queueId: String): List<Long> =
        tokens(queueId).whereEqualTo("status", TokenStatus.WAITING).get().get().documents
            .mapNotNull { it.getLong("number") }

    override fun servingCount(queueId: String): Int =
        tokens(queueId).whereEqualTo("status", TokenStatus.SERVING).get().get().size()

    override fun callNext(queueId: String, now: Long): TokenInfo? =
        db.runTransaction { tx: Transaction ->
            val qRef = queues.document(queueId)
            val q = tx.get(qRef).get()
            check(q.exists()) { "Queue not found" }
            var avg = q.getDouble("avgServiceMinutes") ?: WaitTime.DEFAULT_MINUTES
            val serving =
                tx.get(tokens(queueId).whereEqualTo("status", TokenStatus.SERVING)).get().documents
            val waiting =
                tx.get(tokens(queueId).whereEqualTo("status", TokenStatus.WAITING)).get().documents
            val next = waiting.minByOrNull { it.getLong("number") ?: Long.MAX_VALUE }
            // Reads are done; now the writes. Finish whoever was being served and learn from how long it took.
            for (s in serving) {
                val started = s.getLong("servedAt")
                if (started != null) avg = WaitTime.updatedAverage(avg, (now - started) / 60_000.0)
                tx.update(s.reference, mapOf("status" to TokenStatus.DONE, "finishedAt" to now))
            }
            if (next == null) {
                tx.update(qRef, mapOf("avgServiceMinutes" to avg, "nowServing" to 0L))
                return@runTransaction null
            }
            tx.update(next.reference, mapOf("status" to TokenStatus.SERVING, "servedAt" to now))
            val number = next.getLong("number")!!
            tx.update(qRef, mapOf("avgServiceMinutes" to avg, "nowServing" to number))
            TokenInfo(next.id, queueId, next.getString("userId") ?: "", number, TokenStatus.SERVING)
        }.get()

    override fun cancel(
        queueId: String,
        tokenId: String,
        userId: String
    ): CancelResult = db.runTransaction { tx ->
        val tokenRef = tokens(queueId).document(tokenId)
        val token = tx.get(tokenRef).get()

        if (!token.exists()) {
            return@runTransaction CancelResult.NOT_FOUND
        }

        if (token.getString("userId") != userId) {
            return@runTransaction CancelResult.NOT_FOUND
        }

        if (token.getString("status") != TokenStatus.WAITING) {
            return@runTransaction CancelResult.NOT_CANCELLABLE
        }

        tx.update(tokenRef, "status", TokenStatus.CANCELLED)
        CancelResult.CANCELLED
    }.get()

}
