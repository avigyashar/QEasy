package com.example.qeasy

enum class TokenStatus { WAITING, SERVING, SERVED, SKIPPED, CANCELLED }

data class Token(val number: Int, val status: TokenStatus, val mine: Boolean = false)

data class ServiceQueue(
    val name: String,
    val service: String,
    val category: String,
    val prefix: String,
    val minutesPerPerson: Int,
    val tokens: List<Token>,
    val open: Boolean = true
) {
    val serving get() = tokens.firstOrNull { it.status == TokenStatus.SERVING }
    val waiting get() = tokens.filter { it.status == TokenStatus.WAITING }
    val skipped get() = tokens.filter { it.status == TokenStatus.SKIPPED }
    val myToken get() = tokens.lastOrNull { it.mine }
    val newWaitMinutes get() = (waiting.size + 1) * minutesPerPerson

    fun label(number: Int) = "$prefix-" + number.toString().padStart(3, '0')

    fun peopleAhead(t: Token): Int =
        if (t.status != TokenStatus.WAITING) 0
        else waiting.indexOfFirst { it.number == t.number } + if (serving != null) 1 else 0

    private fun hasActiveMine() =
        myToken?.status in listOf(TokenStatus.WAITING, TokenStatus.SERVING, TokenStatus.SKIPPED)

    fun join(mine: Boolean): ServiceQueue {
        if (!open || (mine && hasActiveMine())) return this
        val next = (tokens.maxOfOrNull { it.number } ?: 0) + 1
        return copy(tokens = tokens + Token(next, TokenStatus.WAITING, mine))
    }

    /** Finishes the current token (served or skipped) and calls the next one. */
    private fun advance(result: TokenStatus): ServiceQueue {
        val current = serving?.number
        val next = waiting.firstOrNull()?.number
        return copy(tokens = tokens.map {
            when (it.number) {
                current -> it.copy(status = result)
                next -> it.copy(status = TokenStatus.SERVING)
                else -> it
            }
        })
    }

    fun serveNext() = advance(TokenStatus.SERVED)

    fun skip() = if (serving == null) this else advance(TokenStatus.SKIPPED)

    /** A skipped person returns to the front of the waiting line. */
    fun recall(number: Int): ServiceQueue {
        val t = skipped.firstOrNull { it.number == number } ?: return this
        val rest = tokens - t
        val front = rest.indexOfFirst { it.status == TokenStatus.WAITING }.let { if (it < 0) rest.size else it }
        return copy(tokens = rest.toMutableList().apply { add(front, t.copy(status = TokenStatus.WAITING)) })
    }

    fun cancelMine() = copy(tokens = tokens.map {
        if (it.mine && (it.status == TokenStatus.WAITING || it.status == TokenStatus.SKIPPED))
            it.copy(status = TokenStatus.CANCELLED) else it
    })
}

/** The message the customer should get after a change, or null. */
fun notificationFor(before: ServiceQueue, after: ServiceQueue): String? {
    val new = after.myToken ?: return null
    val old = before.myToken?.takeIf { it.number == new.number }
    val id = after.label(new.number)
    val ahead = after.peopleAhead(new)
    return when {
        old == null -> "You joined the queue. Your token is $id."
        old.status != new.status -> when (new.status) {
            TokenStatus.SERVING -> "It's your turn! Token $id, please go to the counter."
            TokenStatus.SKIPPED -> "Token $id was skipped. Please speak to the staff."
            TokenStatus.WAITING -> "Token $id is back in the queue."
            TokenStatus.SERVED -> "Token $id has been served. Thank you."
            TokenStatus.CANCELLED -> "You left the queue (token $id)."
        }
        new.status == TokenStatus.WAITING && ahead <= 2 && before.peopleAhead(old) > 2 ->
            "Almost your turn: $ahead ahead of token $id."
        else -> null
    }
}

fun seedQueue(name: String, service: String, category: String, nowServing: String, wait: Int): ServiceQueue {
    val first = nowServing.substringAfter('-').toInt()
    val tokens = (0..6).map {
        Token(first + it, if (it == 0) TokenStatus.SERVING else TokenStatus.WAITING)
    }
    return ServiceQueue(name, service, category, nowServing.substringBefore('-'), maxOf(1, wait / 6), tokens)
}
// Queue data model added
enum class TokenStatus { WAITING, SERVING, SERVED, SKIPPED, CANCELLED }
data class ServiceQueue(
val serving get() = tokens.firstOrNull { it.status == TokenStatus.SERVING }
val waiting get() = tokens.filter { it.status == TokenStatus.WAITING }
val skipped get() = tokens.filter { it.status == TokenStatus.SKIPPED }
val myToken get() = tokens.lastOrNull { it.mine }
val newWaitMinutes get() = (waiting.size + 1) * minutesPerPerson
fun label(number: Int) = " -\ + number.toString().padStart(3, \0\)
fun peopleAhead(t: Token): Int = if (t.status != TokenStatus.WAITING) 0 else waiting.indexOfFirst { it.number == t.number } + if (serving != null) 1 else 0
private fun hasActiveMine() = myToken?.status in listOf(TokenStatus.WAITING, TokenStatus.SERVING, TokenStatus.SKIPPED)
fun join(mine: Boolean): ServiceQueue { if (!open || (mine && hasActiveMine())) return this; val next = (tokens.maxOfOrNull { it.number } ?: 0) + 1; return copy(tokens = tokens + Token(next, TokenStatus.WAITING, mine)) }
fun advance(result: TokenStatus): ServiceQueue { val current = serving?.number; val next = waiting.firstOrNull()?.number; return copy(tokens = tokens.map { when (it.number) { current -> it.copy(status = result); next -> it.copy(status = TokenStatus.SERVING); else -> it } } }
fun serveNext() = advance(TokenStatus.SERVED)
fun skip() = if (serving == null) this else advance(TokenStatus.SKIPPED)
fun recall(number: Int): ServiceQueue { val t = skipped.firstOrNull { it.number == number } ?: return this; val rest = tokens - t; val front = rest.indexOfFirst { it.status == TokenStatus.WAITING }.let { if (it < 0) rest.size else it }; return copy(tokens = rest.toMutableList().apply { add(front, t.copy(status = TokenStatus.WAITING)) } }
fun cancelMine() = copy(tokens = tokens.map { if (it.mine && (it.status == TokenStatus.WAITING || it.status == TokenStatus.SKIPPED)) it.copy(status = TokenStatus.CANCELLED) else it } )
fun notificationFor(before: ServiceQueue, after: ServiceQueue): String? { return " test\; }
fun seedQueue(name: String, service: String, category: String, nowServing: String, wait: Int): ServiceQueue { return null; }
