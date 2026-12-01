package dev.andresfrias.vaultkey.presentation.generator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.GeneratorOptions
import dev.andresfrias.vaultkey.core.security.PasswordGenerator
import dev.andresfrias.vaultkey.core.security.PasswordStrength
import dev.andresfrias.vaultkey.core.security.PasswordStrengthEvaluator
import dev.andresfrias.vaultkey.core.security.PendingPasswordHolder
import dev.andresfrias.vaultkey.core.security.SecureClipboardManager
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GeneratorUiState(
    val password: String = "",
    val options: GeneratorOptions = GeneratorOptions(),
    val strength: PasswordStrength = PasswordStrengthEvaluator.evaluate(""),
    val error: String? = null
)

sealed interface GeneratorEvent {
    data class Message(val text: String) : GeneratorEvent
    data class SavePassword(val password: String) : GeneratorEvent
}

@HiltViewModel
class GeneratorViewModel @Inject constructor(
    private val passwordGenerator: PasswordGenerator,
    private val settingsDataStore: SettingsDataStore,
    private val clipboardManager: SecureClipboardManager,
    private val authRepository: AuthRepository,
    private val pendingPasswordHolder: PendingPasswordHolder
) : ViewModel() {

    private val _uiState = MutableStateFlow(GeneratorUiState())
    val uiState: StateFlow<GeneratorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<GeneratorEvent>()
    val events: SharedFlow<GeneratorEvent> = _events.asSharedFlow()

    init {
        viewModelScope.launch {
            val options = settingsDataStore.getSettings().generatorOptions
            _uiState.update { it.copy(options = options) }
            regenerate()
        }
    }

    fun updateLength(length: Int) {
        updateOptions(_uiState.value.options.copy(length = length.coerceIn(Constants.MIN_PASSWORD_LENGTH, Constants.MAX_PASSWORD_LENGTH)))
    }

    fun toggleUppercase(enabled: Boolean) = updateOptions(_uiState.value.options.copy(uppercase = enabled))
    fun toggleLowercase(enabled: Boolean) = updateOptions(_uiState.value.options.copy(lowercase = enabled))
    fun toggleNumbers(enabled: Boolean) = updateOptions(_uiState.value.options.copy(numbers = enabled))
    fun toggleSpecial(enabled: Boolean) = updateOptions(_uiState.value.options.copy(special = enabled))
    fun toggleExcludeAmbiguous(enabled: Boolean) =
        updateOptions(_uiState.value.options.copy(excludeAmbiguous = enabled))

    fun regenerate() {
        authRepository.touchSession()
        val options = _uiState.value.options
        if (!options.uppercase && !options.lowercase && !options.numbers && !options.special) {
            _uiState.update { it.copy(error = "Select at least one character set") }
            return
        }
        runCatching { passwordGenerator.generate(options) }
            .onSuccess { password ->
                _uiState.update {
                    it.copy(
                        password = password,
                        strength = PasswordStrengthEvaluator.evaluate(password),
                        error = null
                    )
                }
            }
            .onFailure { error ->
                _uiState.update { it.copy(error = error.message) }
            }
    }

    fun copyPassword() {
        viewModelScope.launch {
            val password = _uiState.value.password
            if (password.isBlank()) return@launch
            val seconds = settingsDataStore.getSettings().clipboardClearSeconds
            clipboardManager.copySensitive("Generated password", password, seconds)
            _events.emit(GeneratorEvent.Message("Password copied · clears in ${seconds}s"))
        }
    }

    fun saveAsCredential() {
        viewModelScope.launch {
            val password = _uiState.value.password
            if (password.isNotBlank()) {
                pendingPasswordHolder.set(password)
                _events.emit(GeneratorEvent.SavePassword(password))
            }
        }
    }

    fun persistDefaults() {
        viewModelScope.launch {
            settingsDataStore.setGeneratorOptions(_uiState.value.options)
            _events.emit(GeneratorEvent.Message("Generator defaults saved"))
        }
    }

    private fun updateOptions(options: GeneratorOptions) {
        _uiState.update { it.copy(options = options) }
        regenerate()
    }
}
