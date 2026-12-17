package com.qeasy

import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import java.util.Properties

fun interface EmailSender {
    fun send(to: String, subject: String, body: String)
}

// Sends real email over SMTP. For Gmail: smtp.gmail.com, port 587, and an App Password.
class SmtpEmailSender(
    host: String,
    port: Int,
    private val user: String,
    password: String,
    private val from: String,
) : EmailSender {
    private val session: Session = Session.getInstance(
        Properties().apply {
            put("mail.smtp.host", host)
            put("mail.smtp.port", port.toString())
            put("mail.smtp.auth", "true")
            put("mail.smtp.starttls.enable", "true")
            put("mail.smtp.starttls.required", "true")
            put("mail.smtp.connectiontimeout", "10000")
            put("mail.smtp.timeout", "10000")
            put("mail.smtp.writetimeout", "10000")
        },
        object : Authenticator() {
            override fun getPasswordAuthentication() = PasswordAuthentication(user, password)
        }
    )

    override fun send(to: String, subject: String, body: String) {
        val message = MimeMessage(session).apply {
            setFrom(InternetAddress(this@SmtpEmailSender.from))
            addRecipient(Message.RecipientType.TO, InternetAddress(to))
            setSubject(subject, "UTF-8")
            setText(body, "UTF-8")
        }
        Transport.send(message)
    }
}

// Used when SMTP_USER is not set. For local testing only: the code shows in the backend terminal.
class ConsoleEmailSender : EmailSender {
    override fun send(to: String, subject: String, body: String) {
        println("---- EMAIL (not really sent) ----\nTo: $to\nSubject: $subject\n$body\n---------------------------------")
    }
}
