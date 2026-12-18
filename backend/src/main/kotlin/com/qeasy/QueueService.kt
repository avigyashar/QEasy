package com.qeasy

import java.time.Clock

interface QueueRepository {
    fun getQueue(queueId: String): QueueInfo?
    // Creates the queue if it does not exist yet (used for the demo clinic).
    fun ensureQueue(queue: QueueInfo)
    // Gives the next number. Returns the person's existing active token if they already joined.
    fun join(queueId: String, userId: String, now: Long): TokenInfo
    fun getToken(queueId: String, tokenId: String): TokenInfo?
    // Numbers of everyone still waiting.
    fun waitingNumbers(queueId: String): List<Long>
    // How many people are being served right now. They still take up a counter, so they count toward the wait.
    fun servingCount(queueId: String): Int
    // Finishes whoever is being served and serves the lowest waiting number. Null if nobody is waiting.
    fun callNext(queueId: String, now: Long): TokenInfo?
    fun cancel(queueId: String, tokenId: String)
}

class QueueService(
    private val repo: QueueRepository,
    private val clock: Clock = Clock.systemUTC(),
) {
    fun summary(queueId: String): QueueSummary? {
        val q = repo.getQueue(queueId) ?: return null
        val waiting = repo.waitingNumbers(queueId).size
        return QueueSummary(
            queueId = q.id,
            name = q.name,
            waiting = waiting,
            // A new joiner would stand behind everyone who is waiting now.
            estimatedWaitMinutes = WaitTime.estimateMinutes(waiting + repo.servingCount(queueId), q.avgServiceMinutes, q.counters),
            nowServing = q.nowServing.takeIf { it > 0 }?.let(::tokenLabel),
        )
    }

    fun join(queueId: String, userId: String): TokenStatusResponse? {
        repo.getQueue(queueId) ?: return null
        val token = repo.join(queueId, userId, clock.millis())
        return status(queueId, token.id, userId)
    }

    // Only the owner of a token can see it. Anyone else gets null, same as a token that does not exist.
    fun status(queueId: String, tokenId: String, userId: String): TokenStatusResponse? {
        val q = repo.getQueue(queueId) ?: return null
        val t = repo.getToken(queueId, tokenId)?.takeIf { it.userId == userId } ?: return null
        val ahead = if (t.status == TokenStatus.WAITING) repo.waitingNumbers(queueId).count { it < t.number } else 0
        val waiting = t.status == TokenStatus.WAITING
        return TokenStatusResponse(
            tokenId = t.id,
            queueId = q.id,
            queueName = q.name,
            tokenLabel = tokenLabel(t.number),
            status = t.status,
            position = if (waiting) ahead + 1 else null,
            peopleAhead = ahead,
            // Whoever is at a counter right now is still ahead of you in time, so they count toward the wait.
            estimatedWaitMinutes = if (waiting) WaitTime.estimateMinutes(ahead + repo.servingCount(queueId), q.avgServiceMinutes, q.counters) else 0,
            nowServing = q.nowServing.takeIf { it > 0 }?.let(::tokenLabel),
            updatedAt = clock.millis(),
        )
    }

    fun callNext(queueId: String): QueueSummary? {
        repo.getQueue(queueId) ?: return null
        repo.callNext(queueId, clock.millis())
        return summary(queueId)
    }

    fun cancel(queueId: String, tokenId: String, userId: String): Boolean {
        val t = repo.getToken(queueId, tokenId)?.takeIf { it.userId == userId } ?: return false
        if (t.status == TokenStatus.WAITING) repo.cancel(queueId, tokenId)
        return true
    }
}
