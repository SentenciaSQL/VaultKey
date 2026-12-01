package dev.andresfrias.vaultkey.presentation.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.crypto.Cipher
import javax.inject.Inject

data class UnlockUiState(
    val password: String = "",
    val errorMessage: String? = null,
    val isLoading: Boolean = false,
    val biometricEnabled: Boolean = false,
    val biometricAvailable: Boolean = false,
    val unlocked: Boolean = false,
    val showRecoveryInfo: Boolean = false
)

@HiltViewModel
class UnlockViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsDataStore: SettingsDataStore,
    private val biometricAuthManager: BiometricAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        UnlockUiState(biometricAvailable = biometricAuthManager.canAuthenticate())
    )
    val uiState: StateFlow<UnlockUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsDataStore.settings.collect { settings ->
                _uiState.update {
                    it.copy(biometricEnabled = settings.biometricEnabled && biometricAuthManager.canAuthenticate())
                }
            }
        }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, errorMessage = null) }
    }

    fun unlockWithPassword() {
        val password = _uiState.value.password
        if (password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter your master password") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            authRepository.unlockWithPassword(password.toCharArray()).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, unlocked = true, password = "") }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Incorrect master password"
                        )
                    }
                }
            )
        }
    }

    fun prepareBiometric(onCipher: (Cipher) -> Unit) {
        viewModelScope.launch {
            authRepository.prepareBiometricUnlockCipher().fold(
                onSuccess = onCipher,
                onFailure = { error ->
                    _uiState.update {
                        it.copy(errorMessage = error.message ?: "Biometric unlock unavailable")
                    }
                }
            )
        }
    }

    fun unlockWithBiometric(cipher: Cipher) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.unlockWithBiometric(cipher).fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, unlocked = true) }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Biometric unlock failed. Use your master password."
                        )
                    }
                }
            )
        }
    }

    fun toggleRecoveryInfo() {
        _uiState.update { it.copy(showRecoveryInfo = !it.showRecoveryInfo) }
    }
}
