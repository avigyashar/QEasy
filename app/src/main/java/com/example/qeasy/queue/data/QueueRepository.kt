package com.example.qeasy.queue.data

import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.Service
import kotlinx.coroutines.flow.Flow

/** Live read access to services and the day's tokens. Joining is done by JoinQueue, not here. */
interface QueueRepository {
    fun observeServices(): Flow<List<Service>>

    /** Emits null if the service does not exist (yet). */
    fun observeService(serviceId: String): Flow<Service?>

    /** All tokens of one service for one day (yyyy-MM-dd). Needs a signed-in user. */
    fun observeDayTokens(serviceId: String, date: String): Flow<List<QueueToken>>
}
