package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.TokenStatus

/** What the confirmation screen shows about one person's place in the line. */
data class QueueProgress(
    val myToken: QueueToken,
    val peopleAhead: Int,
    val etaMinutes: Int,
    /** Lowest-numbered token currently being served, or null if nobody has been called yet. */
    val nowServing: QueueToken?,
    /** 0f..1f for the progress bar. */
    val fraction: Float,
)

/**
 * Queue order = priority first (higher number is served first), then token number.
 * "priority" is 0 for everybody until teammates implement the elderly/pregnant rules.
 */
object QueueOrdering {
    val order: Comparator<QueueToken> =
        compareByDescending<QueueToken> { it.priority }.thenBy { it.number }

    /** Tokens still waiting, in the order staff should call them. */
    fun waitingInOrder(tokens: List<QueueToken>): List<QueueToken> =
        tokens.filter { it.status == TokenStatus.WAITING }.sortedWith(order)

    /** People who are not finished yet (waiting or being called). */
    fun activeCount(tokens: List<QueueToken>): Int =
        tokens.count { it.status == TokenStatus.WAITING || it.status == TokenStatus.CALLED }

    fun etaMinutes(peopleAhead: Int, avgServiceMinutes: Int): Int =
        peopleAhead.coerceAtLeast(0) * avgServiceMinutes.coerceAtLeast(1)

    /** Returns null if [myTokenId] is not in [tokens] (for example it was not loaded yet). */
    fun progressFor(tokens: List<QueueToken>, myTokenId: String, avgServiceMinutes: Int): QueueProgress? {
        val mine = tokens.firstOrNull { it.id == myTokenId } ?: return null
        val others = tokens.filter { it.id != mine.id }

        val ahead = if (mine.status == TokenStatus.WAITING) {
            val calledNow = others.count { it.status == TokenStatus.CALLED }
            val waitingBeforeMe = others.count {
                it.status == TokenStatus.WAITING && order.compare(it, mine) < 0
            }
            calledNow + waitingBeforeMe
        } else {
            0
        }

        val passed = tokens.count { it.status == TokenStatus.SERVED || it.status == TokenStatus.SKIPPED }
        val fraction = when (mine.status) {
            TokenStatus.WAITING -> passed.toFloat() / (passed + ahead + 1)
            TokenStatus.CALLED, TokenStatus.SERVED -> 1f
            TokenStatus.SKIPPED -> 0f
        }

        return QueueProgress(
            myToken = mine,
            peopleAhead = ahead,
            etaMinutes = etaMinutes(ahead, avgServiceMinutes),
            nowServing = tokens.filter { it.status == TokenStatus.CALLED }.minByOrNull { it.number },
            fraction = fraction,
        )
    }
}
