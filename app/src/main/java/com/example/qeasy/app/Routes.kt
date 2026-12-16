package com.example.qeasy.app

import android.net.Uri

/** Screen names for navigation. Arguments are kept in the route so a screen can be reopened. */
object Routes {
    const val REGISTER = "register"
    const val LOGIN = "login"
    const val SERVICES = "services"
    const val SERVICE = "service/{serviceId}"
    const val SCAN = "scan"
    const val JOIN_CODE = "join/{code}"
    const val CONFIRMATION = "confirmation/{serviceId}/{date}?already={already}"
    const val WALKIN = "walkin"

    fun service(serviceId: String) = "service/${Uri.encode(serviceId)}"
    fun joinCode(code: String) = "join/${Uri.encode(code)}"
    fun confirmation(serviceId: String, date: String, already: Boolean) =
        "confirmation/${Uri.encode(serviceId)}/$date?already=$already"
}
