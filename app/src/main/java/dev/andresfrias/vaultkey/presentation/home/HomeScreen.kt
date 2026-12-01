package dev.andresfrias.vaultkey.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.CredentialCard
import dev.andresfrias.vaultkey.core.designsystem.component.EmptyState
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecurityOverviewCard

@Composable
fun HomeRoute(
    onAddCredential: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenCredential: (String) -> Unit,
    onOpenVault: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(
        state = state,
        onAddCredential = onAddCredential,
        onOpenGenerator = onOpenGenerator,
        onOpenCredential = onOpenCredential,
        onOpenVault = onOpenVault
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onAddCredential: () -> Unit,
    onOpenGenerator: () -> Unit,
    onOpenCredential: (String) -> Unit,
    onOpenVault: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = "VaultKey",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.greeting,
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.stats.totalCredentials == 0) {
                        "Your private vault is ready when you are."
                    } else {
                        "You have ${state.stats.totalCredentials} saved credentials."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SecurityOverviewCard(
                score = state.stats.securityScore,
                label = state.stats.securityLabel,
                totalCredentials = state.stats.totalCredentials,
                weakCount = state.stats.weakPasswordCount,
                favoriteCount = state.stats.favoriteCount
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                PrimaryButton(
                    text = "Add credential",
                    onClick = onAddCredential,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                FilledTonalButton(
                    onClick = onOpenGenerator,
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Icon(Icons.Outlined.VpnKey, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate")
                }
            }
        }

        if (state.credentials.isEmpty() && !state.isLoading) {
            item {
                EmptyState(
                    title = "Your vault is empty",
                    description = "Add your first credential or generate a strong password to get started.",
                    icon = Icons.Outlined.Inventory2,
                    actionLabel = "Add credential",
                    onAction = onAddCredential
                )
            }
        } else {
            if (state.favorites.isNotEmpty()) {
                item {
                    SectionHeader(title = "Favorites", action = "See vault", onAction = onOpenVault)
                }
                items(state.favorites, key = { "fav-${it.id}" }) { credential ->
                    CredentialCard(
                        credential = credential,
                        onClick = { onOpenCredential(credential.id) },
                        onFavoriteClick = {}
                    )
                }
            }

            if (state.recent.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Recently added",
                        action = "See vault",
                        onAction = onOpenVault
                    )
                }
                items(state.recent, key = { "recent-${it.id}" }) { credential ->
                    CredentialCard(
                        credential = credential,
                        onClick = { onOpenCredential(credential.id) },
                        onFavoriteClick = {}
                    )
                }
            }

            item {
                Column {
                    SectionHeader(title = "Password strength", action = null, onAction = null)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${state.stats.strongPasswordCount} strong · ${state.stats.weakPasswordCount} weak · ${state.stats.reusedPasswordCount} reused",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String?, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge)
        if (action != null && onAction != null) {
            FilledTonalButton(onClick = onAction, shape = MaterialTheme.shapes.small) {
                Text(action)
            }
        }
    }
}
