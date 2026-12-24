package com.qeasy

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QueueNotificationTest {

    @Test
    fun countsExactlyThreePeopleAheadAfterNextTokenIsCalled() {
        val waitingNumbers = listOf(1L, 2L, 3L, 4L, 5L)

        val result = countPeopleAheadAfterCallingNext(
            waitingNumbers = waitingNumbers,
            nextNumber = 1L,
            candidateNumber = 5L
        )

        assertEquals(3, result)
    }

    @Test
    fun doesNotCountTheTokenThatWasJustCalled() {
        val result = countPeopleAheadAfterCallingNext(
            waitingNumbers = listOf(1L, 2L, 3L, 4L),
            nextNumber = 1L,
            candidateNumber = 4L
        )

        assertEquals(2, result)
    }

    @Test
    fun doesNotNotifyWhenMoreThanThreePeopleAreAhead() {
        assertFalse(
            shouldSendThreeTurnNotice(
                peopleAhead = 4,
                alreadySent = false,
                uid = "user123"
            )
        )
    }

    @Test
    fun doesNotNotifyWhenNoticeWasAlreadySent() {
        assertFalse(
            shouldSendThreeTurnNotice(
                peopleAhead = 3,
                alreadySent = true,
                uid = "user123"
            )
        )
    }

    @Test
    fun doesNotNotifyWithoutValidUserId() {
        assertFalse(
            shouldSendThreeTurnNotice(
                peopleAhead = 3,
                alreadySent = false,
                uid = " "
            )
        )
    }

    @Test
    fun notifiesWhenExactlyThreePeopleRemainAhead() {
        assertTrue(
            shouldSendThreeTurnNotice(
                peopleAhead = 3,
                alreadySent = false,
                uid = "user123"
            )
        )
    }
}
