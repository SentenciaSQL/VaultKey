package dev.andresfrias.vaultkey.presentation.credential

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.SecureClipboardManager
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CredentialDetailUiState(
    val credential: Credential? = null,
    val categoryName: String = "",
    val passwordVisible: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val deleted: Boolean = false
)

sealed interface CredentialDetailEvent {
    data class Message(val text: String) : CredentialDetailEvent
}

@HiltViewModel
class CredentialDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val credentialRepository: CredentialRepository,
    private val authRepository: AuthRepository,
    private val clipboardManager: SecureClipboardManager,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    private val credentialId: String = checkNotNull(savedStateHandle["credentialId"])
    private val passwordVisible = MutableStateFlow(false)
    private val showDeleteDialog = MutableStateFlow(false)
    private val deleted = MutableStateFlow(false)

    private val _events = MutableSharedFlow<CredentialDetailEvent>()
    val events: SharedFlow<CredentialDetailEvent> = _events.asSharedFlow()

    val uiState: StateFlow<CredentialDetailUiState> = combine(
        credentialRepository.observeCredentials(),
        credentialRepository.observeCategories(),
        passwordVisible,
        showDeleteDialog,
        deleted
    ) { credentials, categories, visible, deleteDialog, isDeleted ->
        authRepository.touchSession()
        val credential = credentials.firstOrNull { it.id == credentialId }
        val categoryName = categories.firstOrNull { it.id == credential?.categoryId }?.name
            ?: CredentialCategory.ASSIGNABLE.firstOrNull { it.id == credential?.categoryId }?.name
            ?: "Other"
        CredentialDetailUiState(
            credential = credential,
            categoryName = categoryName,
            passwordVisible = visible,
            showDeleteDialog = deleteDialog,
            deleted = isDeleted
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CredentialDetailUiState()
    )

    fun togglePasswordVisibility() {
        passwordVisible.value = !passwordVisible.value
    }

    fun toggleFavorite() {
        val credential = uiState.value.credential ?: return
        viewModelScope.launch {
            credentialRepository.setFavorite(credential.id, !credential.isFavorite)
        }
    }

    fun copyUsername() {
        val credential = uiState.value.credential ?: return
        val value = credential.username.ifBlank { credential.email }
        if (value.isBlank()) return
        viewModelScope.launch {
            clipboardManager.copy("Username", value)
            _events.emit(CredentialDetailEvent.Message("Username copied"))
        }
    }

    fun copyPassword() {
        val credential = uiState.value.credential ?: return
        viewModelScope.launch {
            val seconds = settingsDataStore.getSettings().clipboardClearSeconds
            clipboardManager.copySensitive("Password", credential.password, seconds)
            _events.emit(
                CredentialDetailEvent.Message(
                    "Password copied · clears in ${seconds}s"
                )
            )
        }
    }

    fun requestDelete() {
        showDeleteDialog.value = true
    }

    fun dismissDelete() {
        showDeleteDialog.value = false
    }

    fun confirmDelete() {
        viewModelScope.launch {
            credentialRepository.deleteCredential(credentialId)
            deleted.value = true
            showDeleteDialog.value = false
            _events.emit(CredentialDetailEvent.Message("Credential deleted"))
        }
    }
}
