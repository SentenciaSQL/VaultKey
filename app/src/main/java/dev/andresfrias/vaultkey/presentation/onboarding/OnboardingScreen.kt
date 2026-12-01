package dev.andresfrias.vaultkey.presentation.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhonelinkLock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordInput
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordStrengthIndicator
import dev.andresfrias.vaultkey.core.designsystem.component.PrimaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.SecondaryButton
import dev.andresfrias.vaultkey.core.designsystem.component.TertiaryButton
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
    biometricAuthManager: BiometricAuthManager
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(state.completed) {
        if (state.completed) onFinished()
    }

    OnboardingScreen(
        state = state,
        onNext = viewModel::nextStep,
        onBack = viewModel::previousStep,
        onPasswordChange = viewModel::updatePassword,
        onConfirmChange = viewModel::updateConfirmPassword,
        onValidatePassword = viewModel::validatePasswordAndContinue,
        onCreateVault = viewModel::validateConfirmAndCreateVault,
        onEnableBiometric = {
            val activity = context as? FragmentActivity ?: return@OnboardingScreen
            viewModel.prepareBiometricEnable(
                onCipher = { cipher ->
                    biometricAuthManager.authenticate(
                        activity = activity,
                        title = "Enable biometrics",
                        subtitle = "Protect quick unlock with your biometric",
                        cipher = cipher,
                        onSuccess = viewModel::onBiometricEnabled,
                        onError = { /* surfaced via snackbar elsewhere if needed */ }
                    )
                },
                onError = {}
            )
        },
        onSkipBiometric = viewModel::skipBiometric,
        onFinish = viewModel::finish
    )
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onNext: () -> Unit,
    onBack: () -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmChange: (String) -> Unit,
    onValidatePassword: () -> Unit,
    onCreateVault: () -> Unit,
    onEnableBiometric: () -> Unit,
    onSkipBiometric: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        StepIndicator(current = state.step, total = 6)
        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 3 } + fadeOut())
            },
            label = "onboardingStep",
            modifier = Modifier.weight(1f)
        ) { step ->
            when (step) {
                0 -> WelcomeStep(onNext = onNext)
                1 -> LocalStorageStep(onNext = onNext, onBack = onBack)
                2 -> CreatePasswordStep(
                    password = state.password,
                    error = state.passwordError,
                    onPasswordChange = onPasswordChange,
                    onNext = onValidatePassword,
                    onBack = onBack
                )
                3 -> ConfirmPasswordStep(
                    password = state.confirmPassword,
                    error = state.confirmError,
                    isLoading = state.isLoading,
                    globalError = state.errorMessage,
                    onPasswordChange = onConfirmChange,
                    onNext = onCreateVault,
                    onBack = onBack
                )
                4 -> BiometricStep(
                    available = state.biometricAvailable,
                    isLoading = state.isLoading,
                    onEnable = onEnableBiometric,
                    onSkip = onSkipBiometric
                )
                else -> SuccessStep(biometricEnabled = state.biometricEnabled, onFinish = onFinish)
            }
        }
    }
}

@Composable
private fun StepIndicator(current: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(
                        if (index <= current) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                    )
            )
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    OnboardingHero(
        icon = Icons.Outlined.Shield,
        brand = "VaultKey",
        title = "Your passwords, beautifully protected",
        description = "A friendly offline vault that keeps every credential encrypted on this device.",
        primaryLabel = "Get started",
        onPrimary = onNext
    )
}

@Composable
private fun LocalStorageStep(onNext: () -> Unit, onBack: () -> Unit) {
    OnboardingHero(
        icon = Icons.Outlined.PhonelinkLock,
        brand = "Private by design",
        title = "Everything stays on your phone",
        description = "VaultKey works fully offline. No accounts, no cloud sync, no tracking — just local encryption you control.",
        primaryLabel = "Continue",
        onPrimary = onNext,
        secondaryLabel = "Back",
        onSecondary = onBack
    )
}

@Composable
private fun CreatePasswordStep(
    password: String,
    error: String?,
    onPasswordChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        HeroIcon(Icons.Outlined.Lock)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Create master password", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "This password unlocks your vault. Choose something memorable and strong — it cannot be recovered later.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))
        PasswordInput(
            value = password,
            onValueChange = onPasswordChange,
            label = "Master password",
            isError = error != null,
            supportingText = error
        )
        Spacer(modifier = Modifier.height(12.dp))
        PasswordStrengthIndicator(password = password)
        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))
        PrimaryButton(text = "Continue", onClick = onNext)
        Spacer(modifier = Modifier.height(8.dp))
        SecondaryButton(text = "Back", onClick = onBack)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ConfirmPasswordStep(
    password: String,
    error: String?,
    isLoading: Boolean,
    globalError: String?,
    onPasswordChange: (String) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        HeroIcon(Icons.Outlined.Security)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Confirm master password", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Re-enter your master password to make sure it is correct before we create your encrypted vault.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(28.dp))
        PasswordInput(
            value = password,
            onValueChange = onPasswordChange,
            label = "Confirm password",
            isError = error != null,
            supportingText = error,
            onImeAction = onNext
        )
        if (globalError != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(globalError, color = MaterialTheme.colorScheme.error)
        }
        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(24.dp))
        PrimaryButton(text = "Create vault", onClick = onNext, loading = isLoading)
        Spacer(modifier = Modifier.height(8.dp))
        SecondaryButton(text = "Back", onClick = onBack, enabled = !isLoading)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun BiometricStep(
    available: Boolean,
    isLoading: Boolean,
    onEnable: () -> Unit,
    onSkip: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        HeroIcon(Icons.Outlined.Fingerprint)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Unlock faster with biometrics", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (available) {
                "Biometrics only unlock a Keystore-wrapped copy of your vault key. Your master password remains the primary protection."
            } else {
                "Biometrics are not available on this device. You can continue with your master password."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        if (available) {
            PrimaryButton(text = "Enable biometrics", onClick = onEnable, loading = isLoading)
            Spacer(modifier = Modifier.height(8.dp))
            SecondaryButton(text = "Not now", onClick = onSkip, enabled = !isLoading)
        } else {
            PrimaryButton(text = "Continue", onClick = onSkip)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun SuccessStep(biometricEnabled: Boolean, onFinish: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))
        HeroIcon(Icons.Outlined.CheckCircle)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Vault ready", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (biometricEnabled) {
                "Your encrypted vault is ready, with biometric unlock enabled."
            } else {
                "Your encrypted vault is ready. Use your master password whenever you need to unlock."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(text = "Enter VaultKey", onClick = onFinish)
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun OnboardingHero(
    icon: ImageVector,
    brand: String,
    title: String,
    description: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Spacer(modifier = Modifier.height(24.dp))
        HeroIcon(icon)
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = brand,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(text = title, style = MaterialTheme.typography.headlineLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = description,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.weight(1f))
        PrimaryButton(text = primaryLabel, onClick = onPrimary)
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(modifier = Modifier.height(8.dp))
            SecondaryButton(text = secondaryLabel, onClick = onSecondary)
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HeroIcon(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(84.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(36.dp)
        )
    }
}
