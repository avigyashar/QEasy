package com.qeasy

import kotlinx.serialization.Serializable

// Token states. A token moves waiting -> serving -> done, or waiting -> cancelled.
object TokenStatus {
    const val WAITING = "waiting"
    const val SERVING = "serving"
    const val DONE = "done"
    const val CANCELLED = "cancelled"
}

data class QueueInfo(
    val id: String,
    val name: String,
    val avgServiceMinutes: Double,
    val counters: Int,
    val nowServing: Long,
)

data class TokenInfo(
    val id: String,
    val queueId: String,
    val userId: String,
    val number: Long,
    val status: String,
)

// What the app sees for one queue (the "Current waiting / Estimated wait" card).
@Serializable
data class QueueSummary(
    val queueId: String,
    val name: String,
    val waiting: Int,
    val estimatedWaitMinutes: Int,
    val nowServing: String?,
)

// What the app sees for one person's token (the "Live queue" screen).
@Serializable
data class TokenStatusResponse(
    val tokenId: String,
    val queueId: String,
    val queueName: String,
    val tokenLabel: String,
    val status: String,
    val position: Int?,          // 1 = next in line. Null once the token is no longer waiting.
    val peopleAhead: Int,
    val estimatedWaitMinutes: Int,
    val nowServing: String?,
    val updatedAt: Long,
)

fun tokenLabel(number: Long) = "A-%03d".format(number)
