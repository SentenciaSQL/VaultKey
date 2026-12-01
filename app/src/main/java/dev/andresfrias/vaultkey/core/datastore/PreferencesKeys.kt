package dev.andresfrias.vaultkey.core.datastore

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

object PreferencesKeys {
    val VAULT_SETUP_COMPLETE = booleanPreferencesKey("vault_setup_complete")
    val PASSWORD_SALT = stringPreferencesKey("password_salt")
    val WRAPPED_VAULT_KEY = stringPreferencesKey("wrapped_vault_key")
    val BIOMETRIC_WRAPPED_VAULT_KEY = stringPreferencesKey("biometric_wrapped_vault_key")
    val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val AUTO_LOCK_SECONDS = intPreferencesKey("auto_lock_seconds")
    val CLIPBOARD_CLEAR_SECONDS = intPreferencesKey("clipboard_clear_seconds")
    val GENERATOR_LENGTH = intPreferencesKey("generator_length")
    val GENERATOR_UPPERCASE = booleanPreferencesKey("generator_uppercase")
    val GENERATOR_LOWERCASE = booleanPreferencesKey("generator_lowercase")
    val GENERATOR_NUMBERS = booleanPreferencesKey("generator_numbers")
    val GENERATOR_SPECIAL = booleanPreferencesKey("generator_special")
    val GENERATOR_EXCLUDE_AMBIGUOUS = booleanPreferencesKey("generator_exclude_ambiguous")
}
