package dev.andresfrias.vaultkey.presentation.generator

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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.common.Constants
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordStrengthIndicator
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecondaryButton

@Composable
fun GeneratorRoute(
    onSavePassword: () -> Unit,
    viewModel: GeneratorViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is GeneratorEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is GeneratorEvent.SavePassword -> onSavePassword()
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Generator", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Create strong, unique passwords with secure randomness.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Card(
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = state.password.ifBlank { "—" },
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Monospace),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    PasswordStrengthIndicator(strength = state.strength)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(onClick = viewModel::regenerate) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Regenerate")
                        }
                        IconButton(onClick = viewModel::copyPassword) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy")
                        }
                    }
                }
            }

            if (state.error != null) {
                Text(state.error!!, color = MaterialTheme.colorScheme.error)
            }

            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Length", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = state.options.length.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = state.options.length.toFloat(),
                    onValueChange = { viewModel.updateLength(it.toInt()) },
                    valueRange = Constants.MIN_PASSWORD_LENGTH.toFloat()..Constants.MAX_PASSWORD_LENGTH.toFloat(),
                    steps = Constants.MAX_PASSWORD_LENGTH - Constants.MIN_PASSWORD_LENGTH - 1
                )
            }

            OptionSwitch("Uppercase letters", state.options.uppercase, viewModel::toggleUppercase)
            OptionSwitch("Lowercase letters", state.options.lowercase, viewModel::toggleLowercase)
            OptionSwitch("Numbers", state.options.numbers, viewModel::toggleNumbers)
            OptionSwitch("Special characters", state.options.special, viewModel::toggleSpecial)
            OptionSwitch(
                "Exclude ambiguous characters",
                state.options.excludeAmbiguous,
                viewModel::toggleExcludeAmbiguous
            )

            PrimaryButton(text = "Save to vault", onClick = viewModel::saveAsCredential)
            SecondaryButton(text = "Save as defaults", onClick = viewModel::persistDefaults)
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun OptionSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
