package dev.andresfrias.vaultkey.presentation.authentication

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordInput
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.TertiaryButton
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager

@Composable
fun UnlockRoute(
    onUnlocked: () -> Unit,
    viewModel: UnlockViewModel = hiltViewModel(),
    biometricAuthManager: BiometricAuthManager
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.unlocked) {
        if (state.unlocked) onUnlocked()
    }

    LaunchedEffect(state.biometricEnabled) {
        if (state.biometricEnabled) {
            val activity = context as? FragmentActivity ?: return@LaunchedEffect
            viewModel.prepareBiometric { cipher ->
                biometricAuthManager.authenticate(
                    activity = activity,
                    title = "Unlock VaultKey",
                    subtitle = "Confirm your identity to open your vault",
                    cipher = cipher,
                    onSuccess = viewModel::unlockWithBiometric,
                    onError = {},
                    onCancel = {}
                )
            }
        }
    }

    UnlockScreen(
        state = state,
        onPasswordChange = viewModel::updatePassword,
        onUnlock = viewModel::unlockWithPassword,
        onBiometric = {
            val activity = context as? FragmentActivity ?: return@UnlockScreen
            viewModel.prepareBiometric { cipher ->
                biometricAuthManager.authenticate(
                    activity = activity,
                    title = "Unlock VaultKey",
                    subtitle = "Confirm your identity to open your vault",
                    cipher = cipher,
                    onSuccess = viewModel::unlockWithBiometric,
                    onError = {},
                    onCancel = {}
                )
            }
        },
        onToggleRecovery = viewModel::toggleRecoveryInfo
    )
}

@Composable
fun UnlockScreen(
    state: UnlockUiState,
    onPasswordChange: (String) -> Unit,
    onUnlock: () -> Unit,
    onBiometric: () -> Unit,
    onToggleRecovery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(56.dp))
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text("VaultKey", style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Welcome back. Unlock your local vault to continue.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(36.dp))
        PasswordInput(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "Master password",
            isError = state.errorMessage != null,
            supportingText = state.errorMessage,
            onImeAction = onUnlock
        )
        Spacer(modifier = Modifier.height(20.dp))
        PrimaryButton(text = "Unlock", onClick = onUnlock, loading = state.isLoading)
        if (state.biometricEnabled) {
            Spacer(modifier = Modifier.height(12.dp))
            IconButton(onClick = onBiometric) {
                Icon(
                    imageVector = Icons.Outlined.Fingerprint,
                    contentDescription = "Unlock with biometrics",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        TertiaryButton(
            text = if (state.showRecoveryInfo) "Hide recovery info" else "Forgot master password?",
            onClick = onToggleRecovery
        )
        if (state.showRecoveryInfo) {
            Text(
                text = "VaultKey cannot recover a forgotten master password. Without your master password or a previously exported encrypted backup, vault data cannot be restored.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 24.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
