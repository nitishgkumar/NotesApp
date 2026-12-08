package com.app.notesapp.core.security

/**
 * Encrypts small secrets (tokens, the database passphrase) before they touch disk.
 * Abstracted so tests can use a no-op implementation on the JVM.
 */
interface CryptoManager {
    fun encrypt(plain: ByteArray): ByteArray
    fun decrypt(encrypted: ByteArray): ByteArray
}
