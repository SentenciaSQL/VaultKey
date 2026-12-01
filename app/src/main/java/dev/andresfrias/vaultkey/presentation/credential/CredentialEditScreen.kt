package dev.andresfrias.vaultkey.presentation.credential

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.CategoryChip
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordInput
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordStrengthIndicator
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecondaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecureTextField
import dev.andresfrias.vaultkey.core.designsystem.component.VaultKeyTopBar

@Composable
fun CredentialEditRoute(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: CredentialEditViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.saved) {
        if (state.saved) onSaved()
    }

    Scaffold(
        topBar = {
            VaultKeyTopBar(
                title = if (state.isEditing) "Edit credential" else "New credential",
                onBack = onBack
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SecureTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = "Website or app name",
                isError = state.nameError != null,
                supportingText = state.nameError
            )
            SecureTextField(
                value = state.username,
                onValueChange = viewModel::updateUsername,
                label = "Username"
            )
            SecureTextField(
                value = state.email,
                onValueChange = viewModel::updateEmail,
                label = "Email",
                keyboardType = KeyboardType.Email
            )
            PasswordInput(
                value = state.password,
                onValueChange = viewModel::updatePassword,
                isError = state.passwordError != null,
                supportingText = state.passwordError,
                visible = state.passwordVisible,
                onVisibilityChange = { viewModel.togglePasswordVisibility() },
                imeAction = ImeAction.Next
            )
            PasswordStrengthIndicator(password = state.password)
            TextButton(onClick = viewModel::generatePassword) {
                Text("Generate password")
            }
            SecureTextField(
                value = state.url,
                onValueChange = viewModel::updateUrl,
                label = "Website URL",
                keyboardType = KeyboardType.Uri,
                placeholder = "https://example.com"
            )
            Text("Category", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.categories.forEach { category ->
                    CategoryChip(
                        label = category.name,
                        selected = state.categoryId == category.id,
                        onClick = { viewModel.updateCategory(category.id) }
                    )
                }
            }
            SecureTextField(
                value = state.notes,
                onValueChange = viewModel::updateNotes,
                label = "Notes",
                singleLine = false,
                minLines = 3,
                imeAction = ImeAction.Default
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Favorite", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Pin this credential for quick access",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.isFavorite, onCheckedChange = { viewModel.toggleFavorite() })
            }
            Spacer(modifier = Modifier.height(8.dp))
            PrimaryButton(
                text = "Save",
                onClick = viewModel::save,
                loading = state.isSaving
            )
            SecondaryButton(text = "Cancel", onClick = onBack)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
