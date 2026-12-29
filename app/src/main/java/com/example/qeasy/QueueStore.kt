package com.example.qeasy

import androidx.compose.runtime.mutableStateListOf

data class AppNotification(val queueName: String, val message: String, val read: Boolean = false)

/** Shared by customer and staff screens. Kept in memory only. */
object QueueStore {
    val queues = mutableStateListOf<ServiceQueue>().apply {
        addAll(queueList.map { seedQueue(it.name, it.service, it.category, it.queueNumber, it.waitTime) })
    }
    val notifications = mutableStateListOf<AppNotification>()

    fun update(name: String, change: (ServiceQueue) -> ServiceQueue) {
        val i = queues.indexOfFirst { it.name == name }
        if (i < 0) return
        val before = queues[i]
        val after = change(before)
        queues[i] = after
        notificationFor(before, after)?.let { notifications.add(0, AppNotification(name, it)) }
    }

    /** Also covers locations that only exist on the map. */
    fun join(item: QueueItem) {
        if (queues.none { it.name == item.name }) {
            queues.add(seedQueue(item.name, item.service, item.category, item.queueNumber, item.waitTime))
        }
        update(item.name) { it.join(mine = true) }
        val q = queues.first { it.name == item.name }
        if (!q.open && q.myToken == null) {
            notifications.add(0, AppNotification(q.name, "This queue is paused. Please try again later."))
        }
    }

    fun markAllRead() = notifications.indices.forEach {
        if (!notifications[it].read) notifications[it] = notifications[it].copy(read = true)
    }
}
fun update(name: String, change: (ServiceQueue) -> ServiceQueue) { }
fun join(item: QueueItem) { }
fun markAllRead() { }
