package com.example.qeasy.queue.domain

import java.net.URLDecoder
import java.net.URLEncoder

/** Firestore document ids we accept as a service id. Keeps odd input out of database paths. */
object ServiceIds {
    private val ALLOWED = Regex("^[A-Za-z0-9_.\\-]{1,128}$")

    fun isValid(id: String): Boolean =
        ALLOWED.matches(id) && id != "." && id != ".." && !(id.startsWith("__") && id.endsWith("__"))
}

/**
 * Each service has a QR code containing  qeasy://join?code=<serviceId>
 * The same link also works as a deep link: scanning it with the phone camera opens the app.
 */
object QrLink {
    private const val PREFIX = "qeasy://join"

    fun build(serviceId: String): String = "$PREFIX?code=" + URLEncoder.encode(serviceId, "UTF-8")

    /** For scanned QR text: must be a qeasy://join link with a valid code. Returns the service id or null. */
    fun parseScanned(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (!text.startsWith(PREFIX, ignoreCase = true)) return null
        val rest = text.substring(PREFIX.length)
        if (rest.isNotEmpty() && rest[0] != '?' && rest[0] != '/') return null // e.g. qeasy://joinfoo
        val query = rest.substringAfter('?', missingDelimiterValue = "").substringBefore('#')
        if (query.isEmpty()) return null
        for (pair in query.split('&')) {
            if (pair.substringBefore('=') != "code") continue
            val decoded = try {
                URLDecoder.decode(pair.substringAfter('=', missingDelimiterValue = ""), "UTF-8")
            } catch (e: IllegalArgumentException) {
                return null
            }
            return decoded.takeIf { ServiceIds.isValid(it) }
        }
        return null
    }

    /** For typed input: accepts the full link or just the bare code printed at reception. */
    fun parseManual(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null
        if (text.contains("://")) return parseScanned(text)
        return text.takeIf { ServiceIds.isValid(it) }
    }
}
