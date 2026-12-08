package com.app.notesapp.core.database

import android.content.Context
import com.app.notesapp.core.security.CryptoManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SQLCipher needs a passphrase. We generate 32 random bytes on first launch and store them
 * encrypted by the Keystore key. Nothing secret is hard-coded in the APK.
 */
@Singleton
class DatabasePassphraseProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val cryptoManager: CryptoManager,
) {
    private val file: File get() = File(context.noBackupFilesDir, FILE_NAME)

    @Synchronized
    fun getPassphrase(): ByteArray {
        if (file.exists()) {
            return cryptoManager.decrypt(file.readBytes())
        }
        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        file.writeBytes(cryptoManager.encrypt(passphrase))
        return passphrase
    }

    private companion object {
        const val FILE_NAME = "db_passphrase.bin"
        const val PASSPHRASE_BYTES = 32
    }
}
