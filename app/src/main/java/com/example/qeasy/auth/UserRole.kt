package com.example.qeasy.auth

/** users/{uid}.role. New accounts are always CUSTOMER; an admin promotes staff in the Firebase console. */
enum class UserRole(val value: String) {
    CUSTOMER("customer"),
    STAFF("staff"),
    ADMIN("admin");

    val canAddWalkIns: Boolean get() = this == STAFF || this == ADMIN

    companion object {
        /** Unknown or missing roles are treated as the least powerful one. */
        fun fromValue(value: String?): UserRole = entries.firstOrNull { it.value == value } ?: CUSTOMER
    }
}
