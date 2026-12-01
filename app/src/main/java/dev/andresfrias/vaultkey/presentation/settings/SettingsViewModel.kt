package dev.andresfrias.vaultkey.presentation.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.datastore.AppSettings
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.core.security.GeneratorOptions
import dev.andresfrias.vaultkey.domain.model.ThemeMode
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.BackupRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.crypto.Cipher
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val biometricAvailable: Boolean = false,
    val showExportPasswordDialog: Boolean = false,
    val showImportPasswordDialog: Boolean = false,
    val pendingImportUri: Uri? = null,
    val passwordInput: String = "",
    val passwordError: String? = null,
    val isBusy: Boolean = false,
    val locked: Boolean = false,
    val exportedFile: File? = null
)

sealed interface SettingsEvent {
    data class Message(val text: String) : SettingsEvent
    data class ShareBackup(val file: File) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val authRepository: AuthRepository,
    private val backupRepository: BackupRepository,
    private val biometricAuthManager: BiometricAuthManager
) : ViewModel() {

    private val dialogState = MutableStateFlow(DialogState())

    private val _events = MutableSharedFlow<SettingsEvent>()
    val events: SharedFlow<SettingsEvent> = _events.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsDataStore.settings,
        dialogState
    ) { settings, dialog ->
        SettingsUiState(
            settings = settings,
            biometricAvailable = biometricAuthManager.canAuthenticate(),
            showExportPasswordDialog = dialog.showExport,
            showImportPasswordDialog = dialog.showImport,
            pendingImportUri = dialog.importUri,
            passwordInput = dialog.password,
            passwordError = dialog.passwordError,
            isBusy = dialog.isBusy,
            locked = dialog.locked,
            exportedFile = dialog.exportedFile
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(biometricAvailable = biometricAuthManager.canAuthenticate())
    )

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setAutoLockSeconds(seconds: Int) {
        viewModelScope.launch { settingsDataStore.setAutoLockSeconds(seconds) }
    }

    fun setClipboardClearSeconds(seconds: Int) {
        viewModelScope.launch { settingsDataStore.setClipboardClearSeconds(seconds) }
    }

    fun updateGeneratorDefaults(options: GeneratorOptions) {
        viewModelScope.launch { settingsDataStore.setGeneratorOptions(options) }
    }

    fun prepareEnableBiometric(onCipher: (Cipher) -> Unit) {
        viewModelScope.launch {
            authRepository.prepareBiometricEncryptCipher().fold(
                onSuccess = onCipher,
                onFailure = {
                    _events.emit(SettingsEvent.Message(it.message ?: "Biometric setup failed"))
                }
            )
        }
    }

    fun onBiometricEnabled(cipher: Cipher) {
        viewModelScope.launch {
            authRepository.enableBiometric(cipher).fold(
                onSuccess = { _events.emit(SettingsEvent.Message("Biometric unlock enabled")) },
                onFailure = {
                    _events.emit(SettingsEvent.Message(it.message ?: "Could not enable biometrics"))
                }
            )
        }
    }

    fun disableBiometric() {
        viewModelScope.launch {
            authRepository.disableBiometric()
            _events.emit(SettingsEvent.Message("Biometric unlock disabled"))
        }
    }

    fun requestExport() {
        dialogState.update { it.copy(showExport = true, password = "", passwordError = null) }
    }

    fun requestImport(uri: Uri) {
        dialogState.update {
            it.copy(showImport = true, importUri = uri, password = "", passwordError = null)
        }
    }

    fun updatePasswordInput(value: String) {
        dialogState.update { it.copy(password = value, passwordError = null) }
    }

    fun dismissDialogs() {
        dialogState.update {
            it.copy(
                showExport = false,
                showImport = false,
                importUri = null,
                password = "",
                passwordError = null
            )
        }
    }

    fun confirmExport() {
        val password = dialogState.value.password
        if (password.length < Constants.MIN_PASSWORD_LENGTH) {
            dialogState.update { it.copy(passwordError = "Enter your master password") }
            return
        }
        viewModelScope.launch {
            dialogState.update { it.copy(isBusy = true) }
            val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
            val file = File(context.cacheDir, "backups/vaultkey-backup-$stamp.vkbackup")
            backupRepository.exportEncryptedBackup(file, password.toCharArray()).fold(
                onSuccess = { exported ->
                    dialogState.update {
                        it.copy(
                            isBusy = false,
                            showExport = false,
                            password = "",
                            exportedFile = exported
                        )
                    }
                    _events.emit(SettingsEvent.ShareBackup(exported))
                    _events.emit(SettingsEvent.Message("Encrypted backup ready"))
                },
                onFailure = {
                    dialogState.update {
                        it.copy(
                            isBusy = false,
                            passwordError = "Export failed. Check your master password."
                        )
                    }
                }
            )
        }
    }

    fun confirmImport() {
        val password = dialogState.value.password
        val uri = dialogState.value.importUri
        if (uri == null) return
        if (password.length < Constants.MIN_PASSWORD_LENGTH) {
            dialogState.update { it.copy(passwordError = "Enter the backup master password") }
            return
        }
        viewModelScope.launch {
            dialogState.update { it.copy(isBusy = true) }
            runCatching {
                context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open backup file")
            }.fold(
                onSuccess = { input ->
                    backupRepository.importEncryptedBackup(input, password.toCharArray()).fold(
                        onSuccess = {
                            dialogState.update {
                                it.copy(
                                    isBusy = false,
                                    showImport = false,
                                    importUri = null,
                                    password = ""
                                )
                            }
                            _events.emit(SettingsEvent.Message("Backup restored successfully"))
                        },
                        onFailure = {
                            dialogState.update {
                                it.copy(
                                    isBusy = false,
                                    passwordError = "Import failed. Invalid password or backup file."
                                )
                            }
                        }
                    )
                },
                onFailure = { error ->
                    dialogState.update { state ->
                        state.copy(
                            isBusy = false,
                            passwordError = error.message ?: "Could not read file"
                        )
                    }
                }
            )
        }
    }

    fun lockVault() {
        authRepository.lock()
        dialogState.update { it.copy(locked = true) }
    }

    private data class DialogState(
        val showExport: Boolean = false,
        val showImport: Boolean = false,
        val importUri: Uri? = null,
        val password: String = "",
        val passwordError: String? = null,
        val isBusy: Boolean = false,
        val locked: Boolean = false,
        val exportedFile: File? = null
    )
}
