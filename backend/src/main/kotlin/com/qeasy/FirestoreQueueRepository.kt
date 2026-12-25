package com.qeasy

import com.google.cloud.firestore.Firestore
import com.google.cloud.firestore.Transaction

// queues/{queueId}                     name, avgServiceMinutes, counters, nextNumber, nowServing
// queues/{queueId}/tokens/{tokenId}    userId, number, status, joinedAt, servedAt, finishedAt
internal fun countPeopleAheadAfterCallingNext(
    waitingNumbers: List<Long>,
    nextNumber: Long,
    candidateNumber: Long
): Int = waitingNumbers.count {
    it != nextNumber && it < candidateNumber
}

internal fun shouldSendThreeTurnNotice(
    peopleAhead: Int,
    alreadySent: Boolean,
    uid: String?
): Boolean = peopleAhead == 3 && !alreadySent && !uid.isNullOrBlank()

internal fun shouldAttemptThreeTurnNotice(
    peopleAhead: Int,
    status: String?,
    alreadySent: Boolean,
    claimedAt: Long,
    now: Long,
    uid: String?
): Boolean {
    if (uid.isNullOrBlank() || alreadySent || status == "SENT") return false

    return when (status) {
        "SENDING" -> now - claimedAt >= 60_000L
        "PENDING" -> true
        else -> peopleAhead == 3
    }
}

private data class PendingQueueNotice(
    val uid: String,
    val queueId: String,
    val tokenId: String,
    val tokenNumber: Long
)

class FirestoreQueueRepository(
    private val db: Firestore,
    private val notificationSender: QueueNotificationSender? = null
) : QueueRepository {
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

    override fun callNext(queueId: String, now: Long): TokenInfo? {
        val result = db.runTransaction { tx: Transaction ->
            val qRef = queues.document(queueId)
            val q = tx.get(qRef).get()
            check(q.exists()) { "Queue not found" }

            var avg = q.getDouble("avgServiceMinutes") ?: WaitTime.DEFAULT_MINUTES
            val serving =
                tx.get(tokens(queueId).whereEqualTo("status", TokenStatus.SERVING)).get().documents
            val waiting =
                tx.get(tokens(queueId).whereEqualTo("status", TokenStatus.WAITING)).get().documents

            val next = waiting.minByOrNull {
                it.getLong("number") ?: Long.MAX_VALUE
            }

            // All transaction reads happen before any writes.
            for (s in serving) {
                val started = s.getLong("servedAt")
                if (started != null) {
                    avg = WaitTime.updatedAverage(avg, (now - started) / 60_000.0)
                }
                tx.update(s.reference, mapOf("status" to TokenStatus.DONE, "finishedAt" to now))
            }

            if (next == null) {
                tx.update(qRef, mapOf("avgServiceMinutes" to avg, "nowServing" to 0L))
                return@runTransaction null to emptyList<PendingQueueNotice>()
            }

            tx.update(next.reference, mapOf("status" to TokenStatus.SERVING, "servedAt" to now))
            val number = next.getLong("number")!!
            tx.update(qRef, mapOf("avgServiceMinutes" to avg, "nowServing" to number))

            val notices = waiting.mapNotNull { candidate ->
                if (candidate.id == next.id) return@mapNotNull null

                val candidateNumber = candidate.getLong("number") ?: return@mapNotNull null
                val peopleAhead = countPeopleAheadAfterCallingNext(
                    waiting.mapNotNull { it.getLong("number") },
                    number,
                    candidateNumber
                )

                val uid = candidate.getString("userId")
                val noticeStatus = candidate.getString("threeTurnNoticeStatus")
                val alreadySent =
                    noticeStatus == "SENT" ||
                    candidate.getBoolean("threeTurnNoticeSent") == true

                val claimedAt =
                    candidate.getLong("threeTurnNoticeClaimedAt") ?: 0L
                val needsNotice = shouldAttemptThreeTurnNotice(
                    peopleAhead = peopleAhead,
                    status = noticeStatus,
                    alreadySent = alreadySent,
                    claimedAt = claimedAt,
                    now = now,
                    uid = uid
                )

                if (needsNotice) {
                    // Claim atomically; stale claims can be recovered after 60 seconds.
                    tx.update(
                        candidate.reference,
                        mapOf(
                            "threeTurnNoticeStatus" to "SENDING",
                            "threeTurnNoticeClaimedAt" to now
                        )
                    )

                    PendingQueueNotice(
                        uid = uid!!,
                        queueId = queueId,
                        tokenId = candidate.id,
                        tokenNumber = candidateNumber
                    )
                } else {
                    null
                }
            }

            TokenInfo(
                next.id,
                queueId,
                next.getString("userId") ?: "",
                number,
                TokenStatus.SERVING
            ) to notices
        }.get()

        // Send only after Firestore has successfully committed the transaction.
        result.second.forEach { notice ->
            var sent = false

            try {
                sent = notificationSender?.sendThreeTurnsRemaining(
                    notice.uid,
                    notice.queueId,
                    notice.tokenNumber
                ) ?: false
            } catch (e: Exception) {
                println("Queue notification failed: ${e.message}")
            }

            try {
                val tokenRef = tokens(notice.queueId).document(notice.tokenId)

                if (sent) {
                    tokenRef.update(
                        mapOf(
                            "threeTurnNoticeStatus" to "SENT",
                            "threeTurnNoticeSent" to true,
                            "threeTurnNoticeClaimedAt" to null
                        )
                    ).get()
                } else {
                    tokenRef.update(
                        mapOf(
                            "threeTurnNoticeStatus" to "PENDING",
                            "threeTurnNoticeClaimedAt" to null
                        )
                    ).get()
                    println(
                        "Queue notification remains PENDING for token ${notice.tokenNumber}."
                    )
                }
            } catch (e: Exception) {
                println("Could not update notification state: ${e.message}")
            }
        }

        return result.first
    }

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
