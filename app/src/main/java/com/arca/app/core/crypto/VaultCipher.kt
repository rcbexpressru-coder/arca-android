package com.arca.app.core.crypto

import android.util.Base64
import com.arca.app.core.security.SecureStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Phone-side encryption for the Vault.
 *
 * A passphrase is stretched with PBKDF2-HMAC-SHA256 (210,000 iterations) into a
 * key-encryption key, which wraps a random 256-bit data key. Only the wrapped key
 * and its salt are stored. The cloud never sees a readable file or its real name.
 *
 * Payload layout: [12-byte IV][ciphertext + 16-byte GCM tag]
 */
class VaultCipher(private val store: SecureStore) {

    private val random = SecureRandom()

    fun isInitialised(): Boolean = store.has(SecureStore.VAULT_WRAPPED_KEY)

    /** Creates the Vault. Clears the passphrase from memory when done. */
    fun initialise(passphrase: CharArray) {
        require(passphrase.size >= MIN_PASSPHRASE) { "Use at least $MIN_PASSPHRASE characters" }
        try {
            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val dataKey = ByteArray(KEY_BYTES).also(random::nextBytes)
            val wrapped = encrypt(derive(passphrase, salt), dataKey)
            store.put(SecureStore.VAULT_SALT, salt.toBase64())
            store.put(SecureStore.VAULT_WRAPPED_KEY, wrapped.toBase64())
        } finally {
            passphrase.fill('\u0000')
        }
    }

    /** Returns the data key when the passphrase is correct, otherwise null. */
    fun unlock(passphrase: CharArray): SecretKey? = try {
        val salt = store.get(SecureStore.VAULT_SALT)?.fromBase64()
        val wrapped = store.get(SecureStore.VAULT_WRAPPED_KEY)?.fromBase64()
        if (salt == null || wrapped == null) null
        else SecretKeySpec(decrypt(derive(passphrase, salt), wrapped), "AES")
    } catch (e: Exception) {
        null
    } finally {
        passphrase.fill('\u0000')
    }

    fun encryptBytes(key: SecretKey, plain: ByteArray): ByteArray = encrypt(key, plain)

    fun decryptBytes(key: SecretKey, payload: ByteArray): ByteArray = decrypt(key, payload)

    /** Vault files are stored under an opaque name; the real one lives only in the local index. */
    fun opaqueName(fileId: String): String = "vault-$fileId.bin"

    private fun derive(passphrase: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(passphrase, salt, PBKDF2_ITERATIONS, KEY_BYTES * 8)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun encrypt(key: SecretKey, plain: ByteArray): ByteArray {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return iv + cipher.doFinal(plain)
    }

    private fun decrypt(key: SecretKey, payload: ByteArray): ByteArray {
        require(payload.size > IV_BYTES + TAG_BITS / 8) { "Invalid Vault payload" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            key,
            GCMParameterSpec(TAG_BITS, payload.copyOfRange(0, IV_BYTES))
        )
        return cipher.doFinal(payload.copyOfRange(IV_BYTES, payload.size))
    }

    private fun ByteArray.toBase64(): String = Base64.encodeToString(this, Base64.NO_WRAP)

    private fun String.fromBase64(): ByteArray = Base64.decode(this, Base64.NO_WRAP)

    companion object {
        const val MIN_PASSPHRASE = 10
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ITERATIONS = 210_000
        private const val SALT_BYTES = 16
        private const val KEY_BYTES = 32
        private const val IV_BYTES = 12
        private const val TAG_BITS = 128
    }
}
