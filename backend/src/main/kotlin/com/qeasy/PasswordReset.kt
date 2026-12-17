package com.qeasy

import at.favre.lib.crypto.bcrypt.BCrypt
import com.google.cloud.firestore.FieldValue
import com.google.cloud.firestore.Firestore
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Duration
import java.time.Instant

data class ResetRecord(
    val userId: String,
    val otpSalt: String?,
    val otpHash: String?,
    val otpExpiresAt: Instant,
    val attempts: Int,
    val createdAt: Instant,
    val tokenHash: String?,
    val tokenExpiresAt: Instant?,
)

interface PasswordResetRepository {
    fun findUserIdByEmail(email: String): String?
    // Replaces any earlier code for this user and clears any earlier reset token.
    fun saveOtp(userId: String, salt: String, hash: String, expiresAt: Instant, now: Instant)
    fun find(userId: String): ResetRecord?
    fun recordFailedAttempt(userId: String)
    // Stores the reset token and makes the code unusable, so a code works only once.
    fun saveResetToken(userId: String, tokenHash: String, expiresAt: Instant)
    // Saves the new password hash and deletes the reset row, in one transaction.
    fun updatePassword(userId: String, passwordHash: String)
}

class PasswordResetService(
    private val repo: PasswordResetRepository,
    private val mailer: EmailSender,
    private val clock: Clock = Clock.systemUTC(),
    private val random: SecureRandom = SecureRandom(),
) {
    companion object {
        val OTP_LIFETIME: Duration = Duration.ofMinutes(10)
        val TOKEN_LIFETIME: Duration = Duration.ofMinutes(10)
        val RESEND_AFTER: Duration = Duration.ofSeconds(60)
        const val MAX_ATTEMPTS = 5
        const val MIN_PASSWORD = 8
        const val MAX_PASSWORD = 72 // bcrypt ignores everything after 72 bytes

        fun isValidPassword(password: String) = password.length in MIN_PASSWORD..MAX_PASSWORD
    }

    // Always looks the same from outside, so nobody can use this to find out who has an account.
    fun requestOtp(email: String) {
        val address = normalize(email)
        val userId = repo.findUserIdByEmail(address) ?: return
        val now = clock.instant()
        val previous = repo.find(userId)
        if (previous != null && now.isBefore(previous.createdAt.plus(RESEND_AFTER))) return

        val otp = "%06d".format(random.nextInt(1_000_000))
        val salt = randomHex(16)
        repo.saveOtp(userId, salt, sha256(salt + otp), now.plus(OTP_LIFETIME), now)
        try {
            mailer.send(
                to = address,
                subject = "Your QEasy password reset code",
                body = "Your QEasy code is $otp.\n\n" +
                    "It expires in ${OTP_LIFETIME.toMinutes()} minutes. " +
                    "If you did not ask for this, you can ignore this email."
            )
        } catch (e: Exception) {
            println("Could not send reset email: ${e.message}")
        }
    }

    // Returns a one-time reset token if the code is right, otherwise null.
    fun verifyOtp(email: String, otp: String): String? {
        val userId = repo.findUserIdByEmail(normalize(email)) ?: return null
        val record = repo.find(userId) ?: return null
        val salt = record.otpSalt ?: return null
        val expected = record.otpHash ?: return null
        val now = clock.instant()
        if (now.isAfter(record.otpExpiresAt) || record.attempts >= MAX_ATTEMPTS) return null
        if (!sameHash(sha256(salt + otp), expected)) {
            repo.recordFailedAttempt(userId)
            return null
        }
        val token = randomHex(32)
        repo.saveResetToken(userId, sha256(token), now.plus(TOKEN_LIFETIME))
        return token
    }

    fun resetPassword(email: String, resetToken: String, newPassword: String): Boolean {
        if (!isValidPassword(newPassword)) return false
        val userId = repo.findUserIdByEmail(normalize(email)) ?: return false
        val record = repo.find(userId) ?: return false
        val expected = record.tokenHash ?: return false
        val expiresAt = record.tokenExpiresAt ?: return false
        if (clock.instant().isAfter(expiresAt) || !sameHash(sha256(resetToken), expected)) return false
        val hash = BCrypt.withDefaults().hashToString(12, newPassword.toCharArray())
        repo.updatePassword(userId, hash)
        return true
    }

    private fun normalize(email: String) = email.trim().lowercase()

    private fun randomHex(bytes: Int): String {
        val data = ByteArray(bytes)
        random.nextBytes(data)
        return data.joinToString("") { "%02x".format(it) }
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }

    // Compares without stopping at the first different character.
    private fun sameHash(a: String, b: String) = MessageDigest.isEqual(a.toByteArray(), b.toByteArray())
}

// Reset data lives in the Firestore collection "passwordResets" (one document per user id).
// Times are stored as milliseconds since 1970. Users are in the "users" collection.
class FirestorePasswordResetRepository(private val db: Firestore) : PasswordResetRepository {
    private val users = db.collection("users")
    private val resets = db.collection("passwordResets")

    // Emails are saved in lower case, so this is an exact match.
    override fun findUserIdByEmail(email: String): String? =
        users.whereEqualTo("email", email).limit(1).get().get().documents.firstOrNull()?.id

    override fun saveOtp(userId: String, salt: String, hash: String, expiresAt: Instant, now: Instant) {
        // set() replaces the whole document, which also clears any old reset token.
        resets.document(userId).set(
            mapOf(
                "otpSalt" to salt,
                "otpHash" to hash,
                "otpExpiresAt" to expiresAt.toEpochMilli(),
                "attempts" to 0L,
                "createdAt" to now.toEpochMilli(),
            )
        ).get()
    }

    override fun find(userId: String): ResetRecord? {
        val snap = resets.document(userId).get().get()
        if (!snap.exists()) return null
        return ResetRecord(
            userId = userId,
            otpSalt = snap.getString("otpSalt"),
            otpHash = snap.getString("otpHash"),
            otpExpiresAt = Instant.ofEpochMilli(snap.getLong("otpExpiresAt") ?: 0L),
            attempts = (snap.getLong("attempts") ?: 0L).toInt(),
            createdAt = Instant.ofEpochMilli(snap.getLong("createdAt") ?: 0L),
            tokenHash = snap.getString("tokenHash"),
            tokenExpiresAt = snap.getLong("tokenExpiresAt")?.let { Instant.ofEpochMilli(it) },
        )
    }

    override fun recordFailedAttempt(userId: String) {
        resets.document(userId).update("attempts", FieldValue.increment(1L)).get()
    }

    override fun saveResetToken(userId: String, tokenHash: String, expiresAt: Instant) {
        resets.document(userId).update(
            mapOf(
                "tokenHash" to tokenHash,
                "tokenExpiresAt" to expiresAt.toEpochMilli(),
                "otpHash" to FieldValue.delete(),
                "otpSalt" to FieldValue.delete(),
            )
        ).get()
    }

    override fun updatePassword(userId: String, passwordHash: String) {
        // One batch: the password is saved and the reset document is deleted together, or neither.
        val batch = db.batch()
        batch.update(users.document(userId), "passwordHash", passwordHash)
        batch.delete(resets.document(userId))
        batch.commit().get()
    }
}
