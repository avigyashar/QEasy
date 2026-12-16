package com.example.qeasy.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SignUpValidatorTest {

    @Test
    fun validInputHasNoErrors() {
        val errors = SignUpValidator.validate("Avigya Sharma", "avigya@example.com", "password1")
        assertFalse(errors.hasErrors)
    }

    @Test
    fun emptyFieldsAreAllReported() {
        val errors = SignUpValidator.validate("", "", "")
        assertNotNull(errors.name)
        assertNotNull(errors.email)
        assertNotNull(errors.password)
    }

    @Test
    fun badEmailsAreRejected() {
        for (bad in listOf("avigya", "avigya@", "@example.com", "a@b", "a b@example.com", "a@@example.com")) {
            assertNotNull("should reject $bad", SignUpValidator.validate("Avigya", bad, "password1").email)
        }
    }

    @Test
    fun goodEmailsAreAccepted() {
        for (ok in listOf("a@b.co", "first.last+tag@mail.example.com", "  Mixed@Case.COM  ")) {
            assertNull("should accept $ok", SignUpValidator.validate("Avigya", ok, "password1").email)
        }
    }

    @Test
    fun passwordNeedsEightCharacters() {
        assertNotNull(SignUpValidator.validate("Avigya", "a@b.co", "1234567").password)
        assertNull(SignUpValidator.validate("Avigya", "a@b.co", "12345678").password)
        assertNotNull(SignUpValidator.validate("Avigya", "a@b.co", "        ").password)
    }

    @Test
    fun nameRules() {
        assertNotNull(SignUpValidator.validate("A", "a@b.co", "12345678").name)
        assertNotNull(SignUpValidator.validate("12345", "a@b.co", "12345678").name)
        assertNotNull(SignUpValidator.validate("x".repeat(81), "a@b.co", "12345678").name)
        assertNull(SignUpValidator.validate("Anju Rai", "a@b.co", "12345678").name)
    }

    @Test
    fun normalizing() {
        assertEquals("Avigya Sharma", SignUpValidator.normalizeName("  Avigya    Sharma "))
        assertEquals("avigya@example.com", SignUpValidator.normalizeEmail("  Avigya@Example.COM "))
    }

    @Test
    fun roleParsingDefaultsToCustomer() {
        assertEquals(UserRole.CUSTOMER, UserRole.fromValue(null))
        assertEquals(UserRole.CUSTOMER, UserRole.fromValue("hacker"))
        assertEquals(UserRole.STAFF, UserRole.fromValue("staff"))
        assertTrue(UserRole.ADMIN.canAddWalkIns)
        assertFalse(UserRole.CUSTOMER.canAddWalkIns)
    }
}
