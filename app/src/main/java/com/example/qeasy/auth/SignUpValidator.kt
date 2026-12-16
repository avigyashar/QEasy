package com.example.qeasy.auth

data class SignUpFieldErrors(
    val name: String? = null,
    val email: String? = null,
    val password: String? = null,
) {
    val hasErrors: Boolean get() = name != null || email != null || password != null
}

/** Checks the register form before anything is sent to Firebase. Pure Kotlin so it is easy to unit test. */
object SignUpValidator {
    const val MIN_PASSWORD_LENGTH = 8
    private const val MAX_NAME_LENGTH = 80

    private val EMAIL = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9\\-]+(\\.[A-Za-z0-9\\-]+)*\\.[A-Za-z]{2,}$")

    /** Trims and collapses repeated spaces: "  Avigya   Sharma " -> "Avigya Sharma". */
    fun normalizeName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ")

    /** Firebase treats emails case-insensitively; we store them lowercase. */
    fun normalizeEmail(raw: String): String = raw.trim().lowercase()

    fun validate(name: String, email: String, password: String): SignUpFieldErrors {
        val cleanName = normalizeName(name)
        val cleanEmail = normalizeEmail(email)

        val nameError = when {
            cleanName.isEmpty() -> "Enter your full name."
            cleanName.length < 2 -> "Your name is too short."
            cleanName.length > MAX_NAME_LENGTH -> "Your name is too long (max $MAX_NAME_LENGTH characters)."
            cleanName.none { it.isLetter() } -> "Your name must contain letters."
            else -> null
        }
        val emailError = when {
            cleanEmail.isEmpty() -> "Enter your email address."
            !EMAIL.matches(cleanEmail) -> "Enter a valid email like name@example.com."
            else -> null
        }
        val passwordError = when {
            password.isBlank() -> "Enter a password."
            password.length < MIN_PASSWORD_LENGTH -> "Use at least $MIN_PASSWORD_LENGTH characters."
            else -> null
        }
        return SignUpFieldErrors(nameError, emailError, passwordError)
    }
}
