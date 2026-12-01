package dev.andresfrias.vaultkey.core.encryption

import android.util.Base64

/**
 * AES-GCM ciphertext packed as iv || ciphertext+tag.
 */
data class EncryptedPayload(
    val bytes: ByteArray
) {
    fun toBase64(): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is EncryptedPayload) return false
        return bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int = bytes.contentHashCode()

    companion object {
        fun fromBase64(value: String): EncryptedPayload =
            EncryptedPayload(Base64.decode(value, Base64.NO_WRAP))
    }
}
