package com.qeasy

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class TestClock(private var now: Instant = Instant.parse("2026-12-17T00:00:00Z")) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC
    override fun withZone(zone: ZoneId): Clock = this
    override fun instant(): Instant = now
    fun advance(by: Duration) {
        now = now.plus(by)
    }
}

class FakeMailer : EmailSender {
    val sent = mutableListOf<Triple<String, String, String>>()
    override fun send(to: String, subject: String, body: String) {
        sent += Triple(to, subject, body)
    }
    fun lastCode(): String = Regex("\\d{6}").find(sent.last().third)!!.value
}

class FakeResetRepo(private val emailToUser: Map<String, String>) : PasswordResetRepository {
    val rows = mutableMapOf<String, ResetRecord>()
    val passwordHashes = mutableMapOf<String, String>()

    override fun findUserIdByEmail(email: String) = emailToUser[email]

    override fun saveOtp(userId: String, salt: String, hash: String, expiresAt: Instant, now: Instant) {
        rows[userId] = ResetRecord(userId, salt, hash, expiresAt, 0, now, null, null)
    }

    override fun find(userId: String) = rows[userId]

    override fun recordFailedAttempt(userId: String) {
        rows[userId] = rows.getValue(userId).let { it.copy(attempts = it.attempts + 1) }
    }

    override fun saveResetToken(userId: String, tokenHash: String, expiresAt: Instant) {
        rows[userId] = rows.getValue(userId).copy(
            otpSalt = null, otpHash = null, tokenHash = tokenHash, tokenExpiresAt = expiresAt
        )
    }

    override fun updatePassword(userId: String, passwordHash: String) {
        passwordHashes[userId] = passwordHash
        rows.remove(userId)
    }
}

val fakeUsers = object : UserRepository {
    override fun findOrCreate(uid: String, mobile: String) = User(uid, null, mobile, "customer", "none")
}
val fakeVerifier = TokenVerifier { if (it == "good") VerifiedPhone("uid-1", "+9779812345678") else null }
