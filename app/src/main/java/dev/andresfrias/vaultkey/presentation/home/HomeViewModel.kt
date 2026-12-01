package dev.andresfrias.vaultkey.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.VaultStats
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import dev.andresfrias.vaultkey.domain.usecase.ComputeVaultStatsUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class HomeUiState(
    val greeting: String = "Hello",
    val credentials: List<Credential> = emptyList(),
    val favorites: List<Credential> = emptyList(),
    val recent: List<Credential> = emptyList(),
    val stats: VaultStats = VaultStats(),
    val isLoading: Boolean = true
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    credentialRepository: CredentialRepository,
    private val authRepository: AuthRepository,
    computeVaultStats: ComputeVaultStatsUseCase
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = combine(
        credentialRepository.observeCredentials(),
        credentialRepository.observeFavorites()
    ) { credentials, favorites ->
        authRepository.touchSession()
        HomeUiState(
            greeting = greetingForNow(),
            credentials = credentials,
            favorites = favorites.take(5),
            recent = credentials.sortedByDescending { it.createdAt }.take(5),
            stats = computeVaultStats(credentials),
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    private fun greetingForNow(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
}
