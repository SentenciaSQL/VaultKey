package dev.andresfrias.vaultkey.presentation.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.core.datastore.SettingsDataStore
import dev.andresfrias.vaultkey.core.security.VaultSessionManager
import dev.andresfrias.vaultkey.domain.model.ThemeMode
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RootUiState(
    val ready: Boolean = false,
    val vaultSetup: Boolean = false,
    val unlocked: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

@HiltViewModel
class RootViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val authRepository: AuthRepository,
    sessionManager: VaultSessionManager
) : ViewModel() {

    private val refreshTick = MutableStateFlow(0)

    val uiState: StateFlow<RootUiState> = combine(
        settingsDataStore.settings,
        sessionManager.isUnlocked,
        refreshTick
    ) { settings, unlocked, _ ->
        RootUiState(
            ready = true,
            vaultSetup = settings.vaultSetupComplete,
            unlocked = unlocked,
            themeMode = settings.themeMode
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = RootUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                val timeout = settingsDataStore.getSettings().autoLockSeconds
                if (authRepository.shouldAutoLock(timeout)) {
                    authRepository.lock()
                }
            }
        }
    }

    fun refresh() {
        refreshTick.update { it + 1 }
    }

    fun onUserInteraction() {
        authRepository.touchSession()
    }
}
