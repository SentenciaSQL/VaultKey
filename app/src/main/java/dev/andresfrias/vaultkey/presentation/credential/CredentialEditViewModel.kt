package dev.andresfrias.vaultkey.presentation.credential

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.PasswordGenerator
import dev.andresfrias.vaultkey.core.security.PendingPasswordHolder
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class CredentialEditUiState(
    val isEditing: Boolean = false,
    val name: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val url: String = "",
    val categoryId: String = CredentialCategory.OTHER_ID,
    val notes: String = "",
    val isFavorite: Boolean = false,
    val categories: List<CredentialCategory> = CredentialCategory.ASSIGNABLE,
    val nameError: String? = null,
    val passwordError: String? = null,
    val passwordVisible: Boolean = false,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val createdAt: Long? = null
)

@HiltViewModel
class CredentialEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val credentialRepository: CredentialRepository,
    private val authRepository: AuthRepository,
    private val passwordGenerator: PasswordGenerator,
    private val settingsDataStore: SettingsDataStore,
    pendingPasswordHolder: PendingPasswordHolder
) : ViewModel() {

    private val credentialId: String? = savedStateHandle.get<String>("credentialId")
        ?.takeIf { it.isNotBlank() }
    private val initialPassword: String = pendingPasswordHolder.consume().orEmpty()

    private val form = MutableStateFlow(
        CredentialEditUiState(
            isEditing = credentialId != null,
            password = initialPassword,
            passwordVisible = initialPassword.isNotEmpty()
        )
    )

    val uiState: StateFlow<CredentialEditUiState> = combine(
        form,
        credentialRepository.observeCategories()
    ) { state, categories ->
        state.copy(categories = categories.filter { it.id != CredentialCategory.ALL_ID })
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = form.value
    )

    init {
        if (credentialId != null) {
            viewModelScope.launch {
                val existing = credentialRepository.getCredential(credentialId) ?: return@launch
                form.update {
                    it.copy(
                        isEditing = true,
                        name = existing.name,
                        username = existing.username,
                        email = existing.email,
                        password = existing.password,
                        url = existing.url,
                        categoryId = existing.categoryId,
                        notes = existing.notes,
                        isFavorite = existing.isFavorite,
                        createdAt = existing.createdAt
                    )
                }
            }
        }
    }

    fun updateName(value: String) = form.update { it.copy(name = value, nameError = null) }
    fun updateUsername(value: String) = form.update { it.copy(username = value) }
    fun updateEmail(value: String) = form.update { it.copy(email = value) }
    fun updatePassword(value: String) = form.update { it.copy(password = value, passwordError = null) }
    fun updateUrl(value: String) = form.update { it.copy(url = value) }
    fun updateCategory(value: String) = form.update { it.copy(categoryId = value) }
    fun updateNotes(value: String) = form.update { it.copy(notes = value) }
    fun toggleFavorite() = form.update { it.copy(isFavorite = !it.isFavorite) }
    fun togglePasswordVisibility() = form.update { it.copy(passwordVisible = !it.passwordVisible) }

    fun generatePassword() {
        viewModelScope.launch {
            val options = settingsDataStore.getSettings().generatorOptions
            val password = passwordGenerator.generate(options)
            form.update { it.copy(password = password, passwordVisible = true, passwordError = null) }
        }
    }

    fun save() {
        val current = form.value
        var valid = true
        if (current.name.isBlank()) {
            form.update { it.copy(nameError = "Name is required") }
            valid = false
        }
        if (current.password.isBlank()) {
            form.update { it.copy(passwordError = "Password is required") }
            valid = false
        }
        if (!valid) return

        viewModelScope.launch {
            form.update { it.copy(isSaving = true) }
            authRepository.touchSession()
            val now = System.currentTimeMillis()
            val credential = Credential(
                id = credentialId ?: UUID.randomUUID().toString(),
                name = current.name.trim(),
                username = current.username.trim(),
                email = current.email.trim(),
                password = current.password,
                url = current.url.trim(),
                categoryId = current.categoryId,
                notes = current.notes.trim(),
                isFavorite = current.isFavorite,
                createdAt = current.createdAt ?: now,
                updatedAt = now
            )
            credentialRepository.saveCredential(credential)
            form.update { it.copy(isSaving = false, saved = true) }
        }
    }
}
