package com.asad.routines.data

import java.security.MessageDigest

/**
 * A reusable code that opens Premium without a purchase, so Google Play's reviewers
 * (who can't buy subscriptions) can check every feature. Only the hash is kept here;
 * to retire the code, replace [HASH] in an update.
 */
object AccessCode {
    private const val HASH = "98c1b4b208b85e83f57114aa4ad965164e58696590443b0111a31a3119879786"

    fun isValid(input: String): Boolean = sha256(normalize(input)) == HASH

    /** Ignores case, spaces and dashes, so the code is easy to type. */
    fun normalize(input: String): String = input.filter { it.isLetterOrDigit() }.uppercase()

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
