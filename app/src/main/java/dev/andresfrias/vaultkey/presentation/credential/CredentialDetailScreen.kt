package dev.andresfrias.vaultkey.presentation.credential

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.ConfirmationDialog
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecondaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SurfaceSection
import dev.andresfrias.vaultkey.core.designsystem.component.VaultKeyTopBar
import dev.andresfrias.vaultkey.core.designsystem.component.formatDate
import dev.andresfrias.vaultkey.core.designsystem.theme.VaultKeyColors

@Composable
fun CredentialDetailRoute(
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    viewModel: CredentialDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is CredentialDetailEvent.Message -> snackbarHostState.showSnackbar(event.text)
            }
        }
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) onBack()
    }

    Scaffold(
        topBar = {
            VaultKeyTopBar(
                title = state.credential?.name ?: "Credential",
                onBack = onBack,
                actions = {
                    IconButton(onClick = viewModel::toggleFavorite) {
                        Icon(
                            imageVector = if (state.credential?.isFavorite == true) {
                                Icons.Outlined.Star
                            } else {
                                Icons.Outlined.StarOutline
                            },
                            contentDescription = "Favorite",
                            tint = if (state.credential?.isFavorite == true) {
                                VaultKeyColors.Warning
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                    IconButton(
                        onClick = { state.credential?.id?.let(onEdit) }
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = viewModel::requestDelete) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        val credential = state.credential
        if (credential == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp)
            ) {
                Text("Credential not found")
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                DetailRow(
                    label = "Username",
                    value = credential.username.ifBlank { "—" },
                    onCopy = viewModel::copyUsername
                )
                DetailRow(
                    label = "Email",
                    value = credential.email.ifBlank { "—" }
                )
                DetailRow(
                    label = "Password",
                    value = if (state.passwordVisible) credential.password else "••••••••••••",
                    monospace = true,
                    onCopy = viewModel::copyPassword,
                    trailing = {
                        IconButton(onClick = viewModel::togglePasswordVisibility) {
                            Icon(
                                imageVector = if (state.passwordVisible) {
                                    Icons.Outlined.VisibilityOff
                                } else {
                                    Icons.Outlined.Visibility
                                },
                                contentDescription = "Toggle password"
                            )
                        }
                    }
                )
                DetailRow(
                    label = "Website",
                    value = credential.url.ifBlank { "—" },
                    trailing = {
                        if (credential.url.isNotBlank()) {
                            IconButton(
                                onClick = {
                                    val url = if (credential.url.startsWith("http")) {
                                        credential.url
                                    } else {
                                        "https://${credential.url}"
                                    }
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    )
                                }
                            ) {
                                Icon(Icons.Outlined.OpenInBrowser, contentDescription = "Open website")
                            }
                        }
                    }
                )
                DetailRow(label = "Category", value = state.categoryName)
                DetailRow(
                    label = "Notes",
                    value = credential.notes.ifBlank { "—" }
                )
                DetailRow(label = "Created", value = formatDate(credential.createdAt))
                DetailRow(label = "Last modified", value = formatDate(credential.updatedAt))

                Spacer(modifier = Modifier.height(8.dp))
                PrimaryButton(text = "Edit credential", onClick = { onEdit(credential.id) })
                SecondaryButton(text = "Delete", onClick = viewModel::requestDelete)
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (state.showDeleteDialog) {
        ConfirmationDialog(
            title = "Delete credential?",
            message = "This permanently removes the credential from your local vault.",
            confirmLabel = "Delete",
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::dismissDelete,
            isDestructive = true
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    monospace: Boolean = false,
    onCopy: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    SurfaceSection {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = value,
                    style = if (monospace) {
                        MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace)
                    } else {
                        MaterialTheme.typography.bodyLarge
                    },
                    modifier = Modifier.weight(1f)
                )
                if (onCopy != null) {
                    IconButton(onClick = onCopy) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                    }
                }
                if (trailing != null) trailing()
            }
        }
    }
}
