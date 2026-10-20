package com.personalhisab.app.data.cloud

/** Pure input checks (no Android/Firebase dependency) so they are unit-testable. */
object AuthValidator {
    const val MIN_PASSWORD_LENGTH = 6 // Firebase's minimum

    private val EMAIL = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = EMAIL.matches(email.trim())
    fun isValidPassword(password: String): Boolean = password.length >= MIN_PASSWORD_LENGTH
}
