package com.example.qeasy.queue.domain

import java.time.Clock
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QueueDayTest {

    @Test
    fun dayKeyUsesNepalTimeNotUtc() {
        // 2026-12-14 19:00 UTC is already 2026-12-15 00:45 in Kathmandu (UTC+5:45).
        val clock = Clock.fixed(Instant.parse("2026-12-14T19:00:00Z"), QueueDay.ZONE)
        assertEquals("2026-12-15", QueueDay.today(clock))
    }

    @Test
    fun dayKeyIsIsoFormatted() {
        val clock = Clock.fixed(Instant.parse("2026-01-05T06:00:00Z"), QueueDay.ZONE)
        val key = QueueDay.today(clock)
        assertEquals("2026-01-05", key)
        assertTrue(QueueDay.isValid(key))
    }

    @Test
    fun validation() {
        assertFalse(QueueDay.isValid("2026-1-5"))
        assertFalse(QueueDay.isValid("tomorrow"))
        assertFalse(QueueDay.isValid("2026-12-15/tokens"))
    }
}
