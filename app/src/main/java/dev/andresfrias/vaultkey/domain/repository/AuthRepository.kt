package dev.andresfrias.vaultkey.domain.repository

import javax.crypto.Cipher

interface AuthRepository {
    suspend fun isVaultSetup(): Boolean
    suspend fun createVault(masterPassword: CharArray): kotlin.Result<Unit>
    suspend fun unlockWithPassword(masterPassword: CharArray): kotlin.Result<Unit>
    suspend fun prepareBiometricUnlockCipher(): kotlin.Result<Cipher>
    suspend fun prepareBiometricEncryptCipher(): kotlin.Result<Cipher>
    suspend fun unlockWithBiometric(cipher: Cipher): kotlin.Result<Unit>
    suspend fun enableBiometric(cipher: Cipher): kotlin.Result<Unit>
    suspend fun disableBiometric()
    fun lock()
    fun isUnlocked(): Boolean
    fun touchSession()
    fun shouldAutoLock(timeoutSeconds: Int): Boolean
}
