package dev.andresfrias.vaultkey.core.security

import dev.andresfrias.vaultkey.core.encryption.CryptoService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.SecretKey
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VaultSessionManager @Inject constructor(
    private val cryptoService: CryptoService
) {
    private var vaultKey: SecretKey? = null
    private val lastActivityMs = AtomicLong(0L)

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    fun unlock(rawKey: ByteArray) {
        vaultKey?.encoded?.let { cryptoService.secureWipe(it) }
        vaultKey = cryptoService.toSecretKey(rawKey.copyOf())
        cryptoService.secureWipe(rawKey)
        touch()
        _isUnlocked.value = true
    }

    fun lock() {
        vaultKey?.encoded?.let { cryptoService.secureWipe(it) }
        vaultKey = null
        _isUnlocked.value = false
    }

    fun requireKey(): SecretKey =
        vaultKey ?: error("Vault is locked")

    fun getKeyOrNull(): SecretKey? = vaultKey

    fun touch() {
        lastActivityMs.set(System.currentTimeMillis())
    }

    fun shouldAutoLock(timeoutSeconds: Int): Boolean {
        if (!_isUnlocked.value || timeoutSeconds <= 0) return false
        val elapsed = System.currentTimeMillis() - lastActivityMs.get()
        return elapsed >= timeoutSeconds * 1000L
    }
}
