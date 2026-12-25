package com.example.qeasy

/**
 * Pure validation and access rules shared by the QEasy admin screens.
 * Keeping these functions free of Android/Firebase dependencies allows local JUnit tests.
 */
object QEasyValidation {
    private val e164PhoneRegex = Regex("^\\+[1-9]\\d{7,14}$")

    fun normalizePhoneNumber(phoneNumber: String): String =
        phoneNumber.trim().replace(Regex("\\s+"), "")

    fun isValidPhoneNumber(phoneNumber: String): Boolean =
        e164PhoneRegex.matches(normalizePhoneNumber(phoneNumber))

    fun isValidOtp(code: String): Boolean =
        code.length == 6 && code.all { it in '0'..'9' }

    fun isAdminRole(role: String?): Boolean =
        role?.trim()?.equals("admin", ignoreCase = true) == true

    fun canCancelToken(status: String?): Boolean =
        status?.trim()?.equals("WAITING", ignoreCase = true) == true
}

