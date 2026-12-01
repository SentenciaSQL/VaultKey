package dev.andresfrias.vaultkey.core.encryption

import dev.andresfrias.vaultkey.core.common.Constants
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoService @Inject constructor() {

    private val secureRandom = SecureRandom()

    fun generateSalt(size: Int = Constants.SALT_BYTES): ByteArray =
        ByteArray(size).also { secureRandom.nextBytes(it) }

    fun generateVaultKey(): ByteArray =
        ByteArray(Constants.KEY_BYTES).also { secureRandom.nextBytes(it) }

    fun deriveKeyFromPassword(password: CharArray, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password, salt, Constants.PBKDF2_ITERATIONS, Constants.KEY_BYTES * 8)
        return try {
            val encoded = factory.generateSecret(spec).encoded
            SecretKeySpec(encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    fun wrapKey(keyToWrap: ByteArray, wrappingKey: SecretKey): EncryptedPayload =
        encrypt(keyToWrap, wrappingKey)

    fun unwrapKey(payload: EncryptedPayload, wrappingKey: SecretKey): ByteArray =
        decrypt(payload, wrappingKey)

    fun encrypt(plaintext: ByteArray, key: SecretKey): EncryptedPayload {
        val iv = ByteArray(Constants.GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(Constants.GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)
        val packed = ByteBuffer.allocate(iv.size + ciphertext.size)
            .put(iv)
            .put(ciphertext)
            .array()
        return EncryptedPayload(packed)
    }

    fun encryptString(plaintext: String, key: SecretKey): EncryptedPayload =
        encrypt(plaintext.toByteArray(Charsets.UTF_8), key)

    fun decrypt(payload: EncryptedPayload, key: SecretKey): ByteArray {
        require(payload.bytes.size > Constants.GCM_IV_BYTES) { "Invalid ciphertext" }
        val iv = payload.bytes.copyOfRange(0, Constants.GCM_IV_BYTES)
        val ciphertext = payload.bytes.copyOfRange(Constants.GCM_IV_BYTES, payload.bytes.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(Constants.GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    fun decryptString(payload: EncryptedPayload, key: SecretKey): String =
        String(decrypt(payload, key), Charsets.UTF_8)

    fun toSecretKey(raw: ByteArray): SecretKey = SecretKeySpec(raw, "AES")

    fun secureWipe(data: ByteArray) {
        secureRandom.nextBytes(data)
        data.fill(0)
    }

    fun secureWipe(chars: CharArray) {
        chars.fill('\u0000')
    }
}
