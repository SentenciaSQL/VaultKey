package dev.andresfrias.vaultkey.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.security.GeneratorOptions
import dev.andresfrias.vaultkey.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = Constants.PREFERENCES_NAME
)

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val biometricEnabled: Boolean = false,
    val autoLockSeconds: Int = Constants.DEFAULT_AUTO_LOCK_SECONDS,
    val clipboardClearSeconds: Int = Constants.DEFAULT_CLIPBOARD_CLEAR_SECONDS,
    val generatorOptions: GeneratorOptions = GeneratorOptions(),
    val vaultSetupComplete: Boolean = false
)

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = ThemeMode.fromStorage(prefs[PreferencesKeys.THEME_MODE]),
            biometricEnabled = prefs[PreferencesKeys.BIOMETRIC_ENABLED] ?: false,
            autoLockSeconds = prefs[PreferencesKeys.AUTO_LOCK_SECONDS]
                ?: Constants.DEFAULT_AUTO_LOCK_SECONDS,
            clipboardClearSeconds = prefs[PreferencesKeys.CLIPBOARD_CLEAR_SECONDS]
                ?: Constants.DEFAULT_CLIPBOARD_CLEAR_SECONDS,
            generatorOptions = GeneratorOptions(
                length = prefs[PreferencesKeys.GENERATOR_LENGTH]
                    ?: Constants.DEFAULT_GENERATOR_LENGTH,
                uppercase = prefs[PreferencesKeys.GENERATOR_UPPERCASE] ?: true,
                lowercase = prefs[PreferencesKeys.GENERATOR_LOWERCASE] ?: true,
                numbers = prefs[PreferencesKeys.GENERATOR_NUMBERS] ?: true,
                special = prefs[PreferencesKeys.GENERATOR_SPECIAL] ?: true,
                excludeAmbiguous = prefs[PreferencesKeys.GENERATOR_EXCLUDE_AMBIGUOUS] ?: true
            ),
            vaultSetupComplete = prefs[PreferencesKeys.VAULT_SETUP_COMPLETE] ?: false
        )
    }

    suspend fun getSettings(): AppSettings = settings.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[PreferencesKeys.THEME_MODE] = mode.storageValue }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoLockSeconds(seconds: Int) {
        context.dataStore.edit { it[PreferencesKeys.AUTO_LOCK_SECONDS] = seconds }
    }

    suspend fun setClipboardClearSeconds(seconds: Int) {
        context.dataStore.edit { it[PreferencesKeys.CLIPBOARD_CLEAR_SECONDS] = seconds }
    }

    suspend fun setGeneratorOptions(options: GeneratorOptions) {
        context.dataStore.edit {
            it[PreferencesKeys.GENERATOR_LENGTH] = options.length
            it[PreferencesKeys.GENERATOR_UPPERCASE] = options.uppercase
            it[PreferencesKeys.GENERATOR_LOWERCASE] = options.lowercase
            it[PreferencesKeys.GENERATOR_NUMBERS] = options.numbers
            it[PreferencesKeys.GENERATOR_SPECIAL] = options.special
            it[PreferencesKeys.GENERATOR_EXCLUDE_AMBIGUOUS] = options.excludeAmbiguous
        }
    }

    suspend fun setVaultSetupComplete(complete: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.VAULT_SETUP_COMPLETE] = complete }
    }

    suspend fun savePasswordSalt(base64: String) {
        context.dataStore.edit { it[PreferencesKeys.PASSWORD_SALT] = base64 }
    }

    suspend fun getPasswordSalt(): String? =
        context.dataStore.data.first()[PreferencesKeys.PASSWORD_SALT]

    suspend fun saveWrappedVaultKey(base64: String) {
        context.dataStore.edit { it[PreferencesKeys.WRAPPED_VAULT_KEY] = base64 }
    }

    suspend fun getWrappedVaultKey(): String? =
        context.dataStore.data.first()[PreferencesKeys.WRAPPED_VAULT_KEY]

    suspend fun saveBiometricWrappedVaultKey(base64: String?) {
        context.dataStore.edit {
            if (base64 == null) {
                it.remove(PreferencesKeys.BIOMETRIC_WRAPPED_VAULT_KEY)
            } else {
                it[PreferencesKeys.BIOMETRIC_WRAPPED_VAULT_KEY] = base64
            }
        }
    }

    suspend fun getBiometricWrappedVaultKey(): String? =
        context.dataStore.data.first()[PreferencesKeys.BIOMETRIC_WRAPPED_VAULT_KEY]
}
