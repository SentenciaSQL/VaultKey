package dev.andresfrias.vaultkey.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.crypto.Cipher
import javax.inject.Inject

data class OnboardingUiState(
    val step: Int = 0,
    val password: String = "",
    val confirmPassword: String = "",
    val passwordError: String? = null,
    val confirmError: String? = null,
    val biometricAvailable: Boolean = false,
    val biometricEnabled: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val completed: Boolean = false
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val biometricAuthManager: BiometricAuthManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        OnboardingUiState(biometricAvailable = biometricAuthManager.canAuthenticate())
    )
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun nextStep() {
        _uiState.update { it.copy(step = (it.step + 1).coerceAtMost(5), errorMessage = null) }
    }

    fun previousStep() {
        _uiState.update { it.copy(step = (it.step - 1).coerceAtLeast(0), errorMessage = null) }
    }

    fun updatePassword(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null) }
    }

    fun updateConfirmPassword(value: String) {
        _uiState.update { it.copy(confirmPassword = value, confirmError = null) }
    }

    fun validatePasswordAndContinue() {
        val password = _uiState.value.password
        when {
            password.length < Constants.MIN_PASSWORD_LENGTH -> {
                _uiState.update {
                    it.copy(passwordError = "Use at least ${Constants.MIN_PASSWORD_LENGTH} characters")
                }
            }
            else -> nextStep()
        }
    }

    fun validateConfirmAndCreateVault() {
        val state = _uiState.value
        if (state.confirmPassword != state.password) {
            _uiState.update { it.copy(confirmError = "Passwords do not match") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = authRepository.createVault(state.password.toCharArray())
            result.fold(
                onSuccess = {
                    _uiState.update { it.copy(isLoading = false, step = 4) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not create vault"
                        )
                    }
                }
            )
        }
    }

    fun prepareBiometricEnable(onCipher: (Cipher) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            authRepository.prepareBiometricEncryptCipher().fold(
                onSuccess = onCipher,
                onFailure = { onError(it.message ?: "Biometric setup failed") }
            )
        }
    }

    fun onBiometricEnabled(cipher: Cipher) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            authRepository.enableBiometric(cipher).fold(
                onSuccess = {
                    _uiState.update {
                        it.copy(isLoading = false, biometricEnabled = true, step = 5)
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = error.message ?: "Could not enable biometrics"
                        )
                    }
                }
            )
        }
    }

    fun skipBiometric() {
        _uiState.update { it.copy(step = 5, biometricEnabled = false) }
    }

    fun finish() {
        _uiState.update { it.copy(completed = true) }
    }
}
