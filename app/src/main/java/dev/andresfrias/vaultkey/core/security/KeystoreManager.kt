package dev.andresfrias.vaultkey.core.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.encryption.EncryptedPayload
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Protects a wrapped copy of the vault key behind the Android Keystore.
 * Biometrics gate access to this wrap — they never replace password-based encryption.
 */
@Singleton
class KeystoreManager @Inject constructor() {

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    fun hasBiometricKey(): Boolean = keyStore.containsAlias(Constants.KEYSTORE_ALIAS)

    fun createBiometricKey() {
        if (hasBiometricKey()) return
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val builder = KeyGenParameterSpec.Builder(
            Constants.KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1)
        }

        keyGenerator.init(builder.build())
        keyGenerator.generateKey()
    }

    fun deleteBiometricKey() {
        if (hasBiometricKey()) {
            keyStore.deleteEntry(Constants.KEYSTORE_ALIAS)
        }
    }

    fun getCipherForEncryption(): Cipher {
        ensureKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        return cipher
    }

    fun getCipherForDecryption(iv: ByteArray): Cipher {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getSecretKey(),
            GCMParameterSpec(Constants.GCM_TAG_BITS, iv)
        )
        return cipher
    }

    fun wrapVaultKey(vaultKey: ByteArray, cipher: Cipher): EncryptedPayload {
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(vaultKey)
        return EncryptedPayload(iv + ciphertext)
    }

    fun unwrapVaultKey(payload: EncryptedPayload, cipher: Cipher): ByteArray {
        val ciphertext = payload.bytes.copyOfRange(Constants.GCM_IV_BYTES, payload.bytes.size)
        return cipher.doFinal(ciphertext)
    }

    fun extractIv(payload: EncryptedPayload): ByteArray =
        payload.bytes.copyOfRange(0, Constants.GCM_IV_BYTES)

    private fun ensureKey() {
        if (!hasBiometricKey()) createBiometricKey()
    }

    private fun getSecretKey(): SecretKey =
        (keyStore.getEntry(Constants.KEYSTORE_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}
