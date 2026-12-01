package dev.andresfrias.vaultkey.presentation.vault

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.CategoryChip
import dev.andresfrias.vaultkey.core.designsystem.component.CredentialCard
import dev.andresfrias.vaultkey.core.designsystem.component.EmptyState
import dev.andresfrias.vaultkey.core.designsystem.component.SearchBar
import dev.andresfrias.vaultkey.core.designsystem.component.SecureTextField
import dev.andresfrias.vaultkey.domain.model.CredentialSort

@Composable
fun VaultRoute(
    onAddCredential: () -> Unit,
    onOpenCredential: (String) -> Unit,
    viewModel: VaultViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    VaultScreen(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        onSortChange = viewModel::onSortChange,
        onFavorite = viewModel::toggleFavorite,
        onAddCredential = onAddCredential,
        onOpenCredential = onOpenCredential,
        onOpenAddCategory = viewModel::openAddCategory,
        onCloseAddCategory = viewModel::closeAddCategory,
        onNewCategoryName = viewModel::onNewCategoryName,
        onAddCategory = viewModel::addCategory
    )
}

@Composable
fun VaultScreen(
    state: VaultUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onSortChange: (CredentialSort) -> Unit,
    onFavorite: (dev.andresfrias.vaultkey.domain.model.Credential) -> Unit,
    onAddCredential: () -> Unit,
    onOpenCredential: (String) -> Unit,
    onOpenAddCategory: () -> Unit,
    onCloseAddCategory: () -> Unit,
    onNewCategoryName: (String) -> Unit,
    onAddCategory: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCredential,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add credential")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                Text("Vault", style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.credentials.size} credentials",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                SearchBar(query = state.query, onQueryChange = onQueryChange)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.categories.forEach { category ->
                        CategoryChip(
                            label = category.name,
                            selected = state.selectedCategoryId == category.id,
                            onClick = { onCategorySelected(category.id) }
                        )
                    }
                    CategoryChip(
                        label = "+ Category",
                        selected = false,
                        onClick = onOpenAddCategory
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row {
                    TextButton(
                        onClick = { onSortChange(CredentialSort.RECENT) }
                    ) {
                        Text(
                            text = "Recent",
                            color = if (state.sort == CredentialSort.RECENT) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    TextButton(
                        onClick = { onSortChange(CredentialSort.ALPHABETICAL) }
                    ) {
                        Text(
                            text = "A–Z",
                            color = if (state.sort == CredentialSort.ALPHABETICAL) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            if (state.credentials.isEmpty()) {
                EmptyState(
                    title = if (state.query.isNotBlank()) "No matches" else "No credentials yet",
                    description = if (state.query.isNotBlank()) {
                        "Try a different search or category filter."
                    } else {
                        "Save website logins and app accounts in your encrypted vault."
                    },
                    icon = Icons.Outlined.Inventory2,
                    actionLabel = "Add credential",
                    onAction = onAddCredential
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(state.credentials, key = { it.id }) { credential ->
                        CredentialCard(
                            credential = credential,
                            onClick = { onOpenCredential(credential.id) },
                            onFavoriteClick = { onFavorite(credential) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (state.showAddCategory) {
        AlertDialog(
            onDismissRequest = onCloseAddCategory,
            title = { Text("New category") },
            text = {
                SecureTextField(
                    value = state.newCategoryName,
                    onValueChange = onNewCategoryName,
                    label = "Category name",
                    placeholder = "e.g. Travel"
                )
            },
            confirmButton = {
                TextButton(onClick = onAddCategory) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = onCloseAddCategory) { Text("Cancel") }
            },
            shape = MaterialTheme.shapes.large
        )
    }
}
