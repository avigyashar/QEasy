package com.example.qeasy.queue.model

/** How a token entered the queue. Stored as the string name in Firestore. */
enum class Channel { REMOTE, QR, PHYSICAL }

/** Lifecycle of a token. Teammates change WAITING -> CALLED -> SERVED/SKIPPED. */
enum class TokenStatus { WAITING, CALLED, SERVED, SKIPPED }

/** services/{id}. `avgServiceMinutes` is an optional extra field used only for the ETA. */
data class Service(
    val id: String,
    val name: String,
    val address: String,
    val open: Boolean,
    val avgServiceMinutes: Int = DEFAULT_AVG_SERVICE_MINUTES,
) {
    companion object {
        const val DEFAULT_AVG_SERVICE_MINUTES = 5
    }
}

/** services/{sid}/days/{date}/tokens/{uid or walkin-N}. `uid` is null for walk-ins. */
data class QueueToken(
    val id: String,
    val uid: String?,
    val number: Int,
    val channel: Channel,
    val status: TokenStatus,
    val priority: Int,
    val createdAtMillis: Long?,
)

/** The fields we ask the data layer to create. Status is always WAITING and createdAt is set by the server. */
data class NewToken(
    val id: String,
    val uid: String?,
    val number: Int,
    val channel: Channel,
    val priority: Int,
)

/** Turns raw Firestore field values into a [QueueToken]; returns null when the document is malformed. */
object QueueTokenParser {
    fun parse(
        id: String,
        uid: String?,
        number: Long?,
        channel: String?,
        status: String?,
        priority: Long?,
        createdAtMillis: Long?,
    ): QueueToken? {
        if (number == null || number < 1 || number > Int.MAX_VALUE) return null
        val parsedChannel = Channel.entries.firstOrNull { it.name == channel } ?: return null
        val parsedStatus = TokenStatus.entries.firstOrNull { it.name == status } ?: return null
        return QueueToken(
            id = id,
            uid = uid,
            number = number.toInt(),
            channel = parsedChannel,
            status = parsedStatus,
            priority = (priority ?: 0L).coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(),
            createdAtMillis = createdAtMillis,
        )
    }
}

/** What people see on screen and on paper, e.g. 57 -> "A-057". One sequence per service per day. */
fun tokenLabel(number: Int): String = "A-" + number.toString().padStart(3, '0')
