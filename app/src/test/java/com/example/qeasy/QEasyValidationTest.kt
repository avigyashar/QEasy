package com.example.qeasy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QEasyValidationTest {

    @Test
    fun acceptsValidE164PhoneNumbers() {
        assertTrue(QEasyValidation.isValidPhoneNumber("+12025550147"))
        assertTrue(QEasyValidation.isValidPhoneNumber("+9779812345678"))
        assertTrue(QEasyValidation.isValidPhoneNumber("  +12025550147  "))
    }

    @Test
    fun rejectsInvalidPhoneNumbers() {
        assertFalse(QEasyValidation.isValidPhoneNumber("12025550147"))
        assertFalse(QEasyValidation.isValidPhoneNumber("+02025550147"))
        assertFalse(QEasyValidation.isValidPhoneNumber("+12345"))
        assertFalse(QEasyValidation.isValidPhoneNumber("+12345678901234567"))
        assertFalse(QEasyValidation.isValidPhoneNumber(""))
    }

    @Test
    fun acceptsOnlySixAsciiDigitOtpCodes() {
        assertTrue(QEasyValidation.isValidOtp("739184"))
        assertTrue(QEasyValidation.isValidOtp("000001"))
    }

    @Test
    fun rejectsIncompleteOrNonNumericOtpCodes() {
        assertFalse(QEasyValidation.isValidOtp(""))
        assertFalse(QEasyValidation.isValidOtp("12345"))
        assertFalse(QEasyValidation.isValidOtp("1234567"))
        assertFalse(QEasyValidation.isValidOtp("12A456"))
        assertFalse(QEasyValidation.isValidOtp("１２３４５６"))
    }

    @Test
    fun allowsOnlyAdminRoleToPassAdminRoleCheck() {
        assertTrue(QEasyValidation.isAdminRole("admin"))
        assertTrue(QEasyValidation.isAdminRole(" ADMIN "))
        assertFalse(QEasyValidation.isAdminRole("customer"))
        assertFalse(QEasyValidation.isAdminRole("user"))
        assertFalse(QEasyValidation.isAdminRole(null))
    }

    @Test
    fun allowsCancellationOnlyForWaitingTokens() {
        assertTrue(QEasyValidation.canCancelToken("WAITING"))
        assertTrue(QEasyValidation.canCancelToken("waiting"))
        assertFalse(QEasyValidation.canCancelToken("CANCELLED"))
        assertFalse(QEasyValidation.canCancelToken("COMPLETED"))
        assertFalse(QEasyValidation.canCancelToken(null))
    }
}

