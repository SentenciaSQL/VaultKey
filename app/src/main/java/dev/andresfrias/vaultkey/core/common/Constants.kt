package dev.andresfrias.vaultkey.core.common

object Constants {
    const val PBKDF2_ITERATIONS = 310_000
    const val SALT_BYTES = 16
    const val KEY_BYTES = 32
    const val GCM_IV_BYTES = 12
    const val GCM_TAG_BITS = 128
    const val BACKUP_MAGIC = "VKBF"
    const val BACKUP_VERSION = 1
    const val KEYSTORE_ALIAS = "vaultkey_biometric_wrap"
    const val DATABASE_NAME = "vaultkey.db"
    const val PREFERENCES_NAME = "vaultkey_prefs"
    const val MIN_PASSWORD_LENGTH = 8
    const val MAX_PASSWORD_LENGTH = 64
    const val DEFAULT_GENERATOR_LENGTH = 20
    const val DEFAULT_CLIPBOARD_CLEAR_SECONDS = 30
    const val DEFAULT_AUTO_LOCK_SECONDS = 60
}
