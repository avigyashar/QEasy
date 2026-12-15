package com.example.qeasy.queue.domain

import com.example.qeasy.queue.model.Channel
import com.example.qeasy.queue.model.NewToken
import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.TokenStatus

data class JoinResult(
    val token: QueueToken,
    val serviceName: String,
    /** yyyy-MM-dd of the queue the token belongs to. */
    val date: String,
    /** True when the person already had a token today and we returned it instead of creating a new one. */
    val alreadyJoined: Boolean,
)

/**
 * Issues tokens. Remote, QR and walk-in tokens all go through here, so they share ONE number
 * sequence per service per day (services/{sid}/days/{date}.lastNumber).
 *
 * Why a transaction: two people joining at the same moment both read lastNumber = 7. Without a
 * transaction both would write 8. With one, the database lets the first commit and makes the
 * second one re-run, so it reads 8 and writes 9. Numbers stay unique and sequential.
 */
class JoinQueue(
    private val runner: QueueTransactionRunner,
    private val today: () -> String = { QueueDay.today() },
) {

    /** A signed-in customer joins by app (REMOTE) or by scanning the service QR (QR). */
    suspend fun joinAsUser(serviceId: String, uid: String?, channel: Channel): JoinResult {
        if (uid.isNullOrBlank()) throw QueueException.NotSignedIn()
        require(channel == Channel.REMOTE || channel == Channel.QR) {
            "Customers can only join with REMOTE or QR, not $channel"
        }
        requireValidServiceId(serviceId)
        val date = today()
        return runner.run { tx ->
            // ---- reads ----
            val service = tx.readService(serviceId) ?: throw QueueException.ServiceNotFound()
            val existing = tx.readToken(serviceId, date, uid)
            val lastNumber = tx.readLastNumber(serviceId, date)

            // Joining twice returns the same token (token id = uid), even if the service closed since.
            if (existing != null) {
                return@run JoinResult(existing, service.name, date, alreadyJoined = true)
            }
            if (!service.open) throw QueueException.ServiceClosed(service.name)

            // ---- writes ----
            val number = lastNumber + 1
            val token = NewToken(id = uid, uid = uid, number = number, channel = channel, priority = 0)
            tx.writeLastNumber(serviceId, date, number)
            tx.writeToken(serviceId, date, token)
            JoinResult(token.toQueueToken(), service.name, date, alreadyJoined = false)
        }
    }

    /** Staff add a physical token for someone standing at the counter. They have no account (uid = null). */
    suspend fun addWalkIn(serviceId: String, priority: Int = 0): JoinResult {
        requireValidServiceId(serviceId)
        val date = today()
        val safePriority = priority.coerceAtLeast(0)
        return runner.run { tx ->
            val service = tx.readService(serviceId) ?: throw QueueException.ServiceNotFound()
            val lastNumber = tx.readLastNumber(serviceId, date)
            if (!service.open) throw QueueException.ServiceClosed(service.name)

            val number = lastNumber + 1
            val token = NewToken(
                id = walkInId(number),
                uid = null,
                number = number,
                channel = Channel.PHYSICAL,
                priority = safePriority,
            )
            tx.writeLastNumber(serviceId, date, number)
            tx.writeToken(serviceId, date, token)
            JoinResult(token.toQueueToken(), service.name, date, alreadyJoined = false)
        }
    }

    private fun requireValidServiceId(serviceId: String) {
        if (!ServiceIds.isValid(serviceId)) throw QueueException.InvalidCode()
    }

    companion object {
        /** Document id of a walk-in token: walkin-<number>. */
        fun walkInId(number: Int) = "walkin-$number"
    }
}

private fun NewToken.toQueueToken() = QueueToken(
    id = id,
    uid = uid,
    number = number,
    channel = channel,
    status = TokenStatus.WAITING,
    priority = priority,
    createdAtMillis = null,
)
