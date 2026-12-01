package dev.andresfrias.vaultkey.presentation.vault

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.andresfrias.vaultkey.domain.model.Credential
import dev.andresfrias.vaultkey.domain.model.CredentialCategory
import dev.andresfrias.vaultkey.domain.model.CredentialSort
import dev.andresfrias.vaultkey.domain.repository.AuthRepository
import dev.andresfrias.vaultkey.domain.repository.CredentialRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class VaultUiState(
    val credentials: List<Credential> = emptyList(),
    val categories: List<CredentialCategory> = CredentialCategory.PREDEFINED,
    val query: String = "",
    val selectedCategoryId: String = CredentialCategory.ALL_ID,
    val sort: CredentialSort = CredentialSort.RECENT,
    val showAddCategory: Boolean = false,
    val newCategoryName: String = ""
)

@HiltViewModel
class VaultViewModel @Inject constructor(
    private val credentialRepository: CredentialRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val categoryId = MutableStateFlow(CredentialCategory.ALL_ID)
    private val sort = MutableStateFlow(CredentialSort.RECENT)
    private val showAddCategory = MutableStateFlow(false)
    private val newCategoryName = MutableStateFlow("")

    private val filters = combine(query, categoryId, sort, showAddCategory, newCategoryName) {
            q, selected, sortMode, showAdd, newName ->
        FilterState(q, selected, sortMode, showAdd, newName)
    }

    val uiState: StateFlow<VaultUiState> = combine(
        credentialRepository.observeCredentials(),
        credentialRepository.observeCategories(),
        filters
    ) { credentials, categories, filter ->
        authRepository.touchSession()

        val filtered = credentials
            .filter { credential ->
                val matchesCategory = filter.selected == CredentialCategory.ALL_ID ||
                    credential.categoryId == filter.selected
                val matchesQuery = filter.query.isBlank() ||
                    credential.name.contains(filter.query, ignoreCase = true) ||
                    credential.username.contains(filter.query, ignoreCase = true) ||
                    credential.email.contains(filter.query, ignoreCase = true) ||
                    credential.url.contains(filter.query, ignoreCase = true)
                matchesCategory && matchesQuery
            }
            .let { list ->
                when (filter.sort) {
                    CredentialSort.ALPHABETICAL -> list.sortedBy { it.name.lowercase() }
                    CredentialSort.RECENT -> list.sortedByDescending { it.updatedAt }
                }
            }

        VaultUiState(
            credentials = filtered,
            categories = categories,
            query = filter.query,
            selectedCategoryId = filter.selected,
            sort = filter.sort,
            showAddCategory = filter.showAddCategory,
            newCategoryName = filter.newCategoryName
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = VaultUiState()
    )

    private data class FilterState(
        val query: String,
        val selected: String,
        val sort: CredentialSort,
        val showAddCategory: Boolean,
        val newCategoryName: String
    )

    fun onQueryChange(value: String) {
        query.value = value
    }

    fun onCategorySelected(id: String) {
        categoryId.value = id
    }

    fun onSortChange(value: CredentialSort) {
        sort.value = value
    }

    fun toggleFavorite(credential: Credential) {
        viewModelScope.launch {
            credentialRepository.setFavorite(credential.id, !credential.isFavorite)
        }
    }

    fun openAddCategory() {
        showAddCategory.value = true
    }

    fun closeAddCategory() {
        showAddCategory.value = false
        newCategoryName.value = ""
    }

    fun onNewCategoryName(value: String) {
        newCategoryName.value = value
    }

    fun addCategory() {
        val name = newCategoryName.value.trim()
        if (name.isEmpty()) return
        viewModelScope.launch {
            val created = credentialRepository.addCustomCategory(name)
            categoryId.value = created.id
            closeAddCategory()
        }
    }
}
