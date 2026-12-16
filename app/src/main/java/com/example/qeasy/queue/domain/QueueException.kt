package com.example.qeasy.queue.domain

/** Expected, user-facing failures. The message is safe to show on screen. */
sealed class QueueException(message: String) : Exception(message) {
    class NotSignedIn : QueueException("Log in or create an account to join a queue.")
    class InvalidCode : QueueException("That isn't a QEasy queue code. Check the QR code or ask staff.")
    class ServiceNotFound : QueueException("We couldn't find that service. Check the code or ask staff.")
    class ServiceClosed(val serviceName: String) :
        QueueException("$serviceName is closed right now, so no new tokens can be issued.")
}
