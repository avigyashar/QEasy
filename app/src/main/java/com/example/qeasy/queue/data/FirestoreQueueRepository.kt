package com.example.qeasy.queue.data

import com.example.qeasy.queue.model.QueueToken
import com.example.qeasy.queue.model.QueueTokenParser
import com.example.qeasy.queue.model.Service
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class FirestoreQueueRepository(db: FirebaseFirestore) : QueueRepository {
    private val paths = FirestorePaths(db)

    override fun observeServices(): Flow<List<Service>> = callbackFlow {
        val registration = paths.services().addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents.orEmpty().mapNotNull { it.toService() })
        }
        awaitClose { registration.remove() }
    }

    override fun observeService(serviceId: String): Flow<Service?> = callbackFlow {
        val registration = paths.service(serviceId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toService())
        }
        awaitClose { registration.remove() }
    }

    override fun observeDayTokens(serviceId: String, date: String): Flow<List<QueueToken>> = callbackFlow {
        val registration = paths.tokens(serviceId, date).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents.orEmpty().mapNotNull { it.toToken() })
        }
        awaitClose { registration.remove() }
    }
}

internal fun DocumentSnapshot.toService(): Service? {
    if (!exists()) return null
    val avg = getLong("avgServiceMinutes")?.toInt()?.takeIf { it in 1..240 }
    return Service(
        id = id,
        name = getString("name").orEmpty(),
        address = getString("address").orEmpty(),
        open = getBoolean("open") ?: false,
        avgServiceMinutes = avg ?: Service.DEFAULT_AVG_SERVICE_MINUTES,
    )
}

internal fun DocumentSnapshot.toToken(): QueueToken? {
    if (!exists()) return null
    return QueueTokenParser.parse(
        id = id,
        uid = getString("uid"),
        number = getLong("number"),
        channel = getString("channel"),
        status = getString("status"),
        priority = getLong("priority"),
        createdAtMillis = getTimestamp("createdAt")?.toDate()?.time,
    )
}
