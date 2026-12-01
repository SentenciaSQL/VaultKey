package dev.andresfrias.vaultkey.data.repository

import android.util.Base64
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.encryption.CryptoService
import dev.andresfrias.vaultkey.core.encryption.EncryptedPayload
import dev.andresfrias.vaultkey.core.security.KeystoreManager
import dev.andresfrias.vaultkey.core.security.VaultSessionManager
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import javax.crypto.Cipher
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val cryptoService: CryptoService,
    private val keystoreManager: KeystoreManager,
    private val sessionManager: VaultSessionManager,
    private val settingsDataStore: SettingsDataStore
) : AuthRepository {

    override suspend fun isVaultSetup(): Boolean =
        settingsDataStore.getSettings().vaultSetupComplete

    override suspend fun createVault(masterPassword: CharArray): Result<Unit> = runCatching {
        val salt = cryptoService.generateSalt()
        val derived = cryptoService.deriveKeyFromPassword(masterPassword, salt)
        val vaultKey = cryptoService.generateVaultKey()
        val wrapped = cryptoService.wrapKey(vaultKey, derived)

        settingsDataStore.savePasswordSalt(Base64.encodeToString(salt, Base64.NO_WRAP))
        settingsDataStore.saveWrappedVaultKey(wrapped.toBase64())
        settingsDataStore.setVaultSetupComplete(true)
        settingsDataStore.setBiometricEnabled(false)
        settingsDataStore.saveBiometricWrappedVaultKey(null)
        keystoreManager.deleteBiometricKey()

        sessionManager.unlock(vaultKey)
        cryptoService.secureWipe(masterPassword)
    }.fold(
        onSuccess = { Result.success(Unit) },
        onFailure = {
            cryptoService.secureWipe(masterPassword)
            Result.failure(it)
        }
    )

    override suspend fun unlockWithPassword(masterPassword: CharArray): Result<Unit> =
        runCatching {
            val saltB64 = settingsDataStore.getPasswordSalt()
                ?: error("Vault is not set up")
            val wrappedB64 = settingsDataStore.getWrappedVaultKey()
                ?: error("Vault key missing")
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val derived = cryptoService.deriveKeyFromPassword(masterPassword, salt)
            val vaultKey = cryptoService.unwrapKey(EncryptedPayload.fromBase64(wrappedB64), derived)
            sessionManager.unlock(vaultKey)
            cryptoService.secureWipe(masterPassword)
        }.fold(
            onSuccess = { Result.success(Unit) },
            onFailure = {
                cryptoService.secureWipe(masterPassword)
                Result.failure(IllegalArgumentException("Incorrect master password", it))
            }
        )

    override suspend fun prepareBiometricUnlockCipher(): Result<Cipher> = runCatching {
        check(settingsDataStore.getSettings().biometricEnabled) { "Biometrics disabled" }
        val wrapped = settingsDataStore.getBiometricWrappedVaultKey()
            ?: error("Biometric key wrap missing")
        val payload = EncryptedPayload.fromBase64(wrapped)
        keystoreManager.getCipherForDecryption(keystoreManager.extractIv(payload))
    }

    override suspend fun prepareBiometricEncryptCipher(): Result<Cipher> = runCatching {
        keystoreManager.deleteBiometricKey()
        keystoreManager.createBiometricKey()
        keystoreManager.getCipherForEncryption()
    }

    override suspend fun unlockWithBiometric(cipher: Cipher): Result<Unit> = runCatching {
        val wrapped = settingsDataStore.getBiometricWrappedVaultKey()
            ?: error("Biometric key wrap missing")
        val vaultKey = keystoreManager.unwrapVaultKey(EncryptedPayload.fromBase64(wrapped), cipher)
        sessionManager.unlock(vaultKey)
    }

    override suspend fun enableBiometric(cipher: Cipher): Result<Unit> = runCatching {
        val key = sessionManager.requireKey().encoded.copyOf()
        try {
            val wrapped = keystoreManager.wrapVaultKey(key, cipher)
            settingsDataStore.saveBiometricWrappedVaultKey(wrapped.toBase64())
            settingsDataStore.setBiometricEnabled(true)
        } finally {
            cryptoService.secureWipe(key)
        }
    }

    override suspend fun disableBiometric() {
        settingsDataStore.setBiometricEnabled(false)
        settingsDataStore.saveBiometricWrappedVaultKey(null)
        keystoreManager.deleteBiometricKey()
    }

    override fun lock() = sessionManager.lock()

    override fun isUnlocked(): Boolean = sessionManager.isUnlocked.value

    override fun touchSession() = sessionManager.touch()

    override fun shouldAutoLock(timeoutSeconds: Int): Boolean =
        sessionManager.shouldAutoLock(timeoutSeconds)
}
