package com.anfaro.courier.core.data.util

import java.security.SecureRandom

/**
 * Generates 7-character IDs using the same alphabet as the backend (`generateId`).
 */
object IdGenerator {
    private const val ID_LENGTH = 7
    const val ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
    private val random = SecureRandom()

    fun newId(): String = buildString(ID_LENGTH) {
        repeat(ID_LENGTH) {
            append(ALPHABET[random.nextInt(ALPHABET.length)])
        }
    }
}
