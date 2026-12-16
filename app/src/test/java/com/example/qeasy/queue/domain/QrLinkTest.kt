package com.example.qeasy.queue.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrLinkTest {

    @Test
    fun buildThenParseRoundTrips() {
        for (id in listOf("clinic1", "Aq3ZxY9kLm0PoIuYtReW", "city-care_2.main")) {
            assertEquals(id, QrLink.parseScanned(QrLink.build(id)))
        }
    }

    @Test
    fun buildMatchesTheContract() {
        assertEquals("qeasy://join?code=abc123", QrLink.build("abc123"))
    }

    @Test
    fun scannedTextMustBeAQEasyLink() {
        assertNull(QrLink.parseScanned(null))
        assertNull(QrLink.parseScanned(""))
        assertNull(QrLink.parseScanned("https://example.com/?code=abc"))
        assertNull(QrLink.parseScanned("hello world"))
        assertNull(QrLink.parseScanned("qeasy://joinfoo?code=abc"))
        assertNull(QrLink.parseScanned("qeasy://other?code=abc"))
    }

    @Test
    fun missingOrEmptyCodeIsRejected() {
        assertNull(QrLink.parseScanned("qeasy://join"))
        assertNull(QrLink.parseScanned("qeasy://join?"))
        assertNull(QrLink.parseScanned("qeasy://join?code="))
        assertNull(QrLink.parseScanned("qeasy://join?other=abc"))
    }

    @Test
    fun dangerousCodesAreRejected() {
        assertNull(QrLink.parseScanned("qeasy://join?code=../users/abc"))
        assertNull(QrLink.parseScanned("qeasy://join?code=a%2Fb"))
        assertNull(QrLink.parseScanned("qeasy://join?code=.."))
        assertNull(QrLink.parseScanned("qeasy://join?code=%ZZ"))
        assertNull(QrLink.parseScanned("qeasy://join?code=" + "a".repeat(129)))
    }

    @Test
    fun extraParametersAndWhitespaceAreTolerated() {
        assertEquals("abc", QrLink.parseScanned("  qeasy://join?utm=1&code=abc&x=2  "))
        assertEquals("abc", QrLink.parseScanned("QEASY://JOIN?code=abc"))
        assertEquals("abc", QrLink.parseScanned("qeasy://join/?code=abc"))
    }

    @Test
    fun manualEntryAcceptsBareCodeOrLink() {
        assertEquals("abc123", QrLink.parseManual("  abc123 "))
        assertEquals("abc123", QrLink.parseManual("qeasy://join?code=abc123"))
        assertNull(QrLink.parseManual(""))
        assertNull(QrLink.parseManual("not a code!"))
        assertNull(QrLink.parseManual("https://evil.example/?code=abc"))
    }

    @Test
    fun serviceIdValidation() {
        assertTrue(ServiceIds.isValid("clinic_1"))
        assertFalse(ServiceIds.isValid(""))
        assertFalse(ServiceIds.isValid("a/b"))
        assertFalse(ServiceIds.isValid("."))
        assertFalse(ServiceIds.isValid("__reserved__"))
    }
}
