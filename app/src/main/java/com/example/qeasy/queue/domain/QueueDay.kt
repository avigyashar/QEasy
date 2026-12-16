package com.example.qeasy.queue.domain

import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * Every service restarts its token sequence each day. All devices must agree on what "today" is,
 * so the day key is computed in one fixed time zone (Nepal) instead of the phone's own zone.
 */
object QueueDay {
    val ZONE: ZoneId = ZoneId.of("Asia/Kathmandu")

    private val FORMAT = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    /** yyyy-MM-dd, the id of the services/{sid}/days/{date} document. */
    fun today(clock: Clock = Clock.system(ZONE)): String = LocalDate.now(clock).toString()

    fun isValid(date: String): Boolean = FORMAT.matches(date)
}
