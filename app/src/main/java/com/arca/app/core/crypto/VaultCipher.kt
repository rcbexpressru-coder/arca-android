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

class VaultCipher(private val store: SecureStore) {
    private val random = SecureRandom()

    fun isInitialised() = store.has(SecureStore.VAULT_WRAPPED_KEY)

    fun initialise(passphrase: CharArray) {
        require(passphrase.size >= 10) { "Use at least 10 characters" }
        val salt = ByteArray(16).also(random::nextBytes)
        val dataKey = ByteArray(32).also(random::nextBytes)
        val wrapped = encrypt(derive(passphrase, salt), dataKey)
        store.put(SecureStore.VAULT_SALT, salt.b64())
        store.put(SecureStore.VAULT_WRAPPED_KEY, wrapped.b64())
        passphrase.fill('\u0000')
    }

    fun unlock(passphrase: CharArray): SecretKey? = runCatching {
        val salt = store.get(SecureStore.VAULT_SALT)!!.bytes()
        val wrapped = store.get(SecureStore.VAULT_WRAPPED_KEY)!!.bytes()
        val raw = decrypt(derive(passphrase, salt), wrapped)
        passphrase.fill('\u0000')
        SecretKeySpec(raw, "AES")
    }.getOrNull()

    fun encryptBytes(key: SecretKey, plain: ByteArray) = encrypt(key, plain)
    fun decryptBytes(key: SecretKey, encrypted: ByteArray) = decrypt(key, encrypted)

    private fun derive(passphrase: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(passphrase, salt, 210_000, 256)
        return SecretKeySpec(
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded,
            "AES"
        )
    }

    private fun encrypt(key: SecretKey, plain: ByteArray): ByteArray {
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        return iv + cipher.doFinal(plain)
    }

    private fun decrypt(key: SecretKey, encrypted: ByteArray): ByteArray {
        require(encrypted.size >= 28) { "Invalid Vault payload" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, encrypted.copyOfRange(0, 12)))
        return cipher.doFinal(encrypted.copyOfRange(12, encrypted.size))
    }

    private fun key() = throw IllegalStateException("unreachable")
    private fun ByteArray.b64() = Base64.encodeToString(this, Base64.NO_WRAP)
    private fun String.bytes() = Base64.decode(this, Base64.NO_WRAP)
}