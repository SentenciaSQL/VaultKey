package dev.andresfrias.vaultkey.presentation.settings

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.andresfrias.vaultkey.core.designsystem.component.PasswordInput
import dev.andresfrias.vaultkey.core.designsystem.component.SettingsItem
import dev.andresfrias.vaultkey.core.designsystem.component.SurfaceSection
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.domain.model.ThemeMode

@Composable
fun SettingsRoute(
    onAbout: () -> Unit,
    onPrivacy: () -> Unit,
    onLocked: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
    biometricAuthManager: BiometricAuthManager
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.requestImport(uri)
    }

    LaunchedEffect(state.locked) {
        if (state.locked) onLocked()
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is SettingsEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is SettingsEvent.ShareBackup -> {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        event.file
                    )
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(share, "Share VaultKey backup"))
                }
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
            Text("Settings", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = "Personalize VaultKey while keeping your vault local and encrypted.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SurfaceSection {
                SettingsItem(
                    title = "Appearance",
                    subtitle = "Light, dark, or match system",
                    icon = Icons.Outlined.DarkMode
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = state.settings.themeMode == mode,
                            onClick = { viewModel.setTheme(mode) },
                            label = { Text(mode.label) }
                        )
                    }
                }
            }

            SurfaceSection {
                SettingsItem(
                    title = "Biometric unlock",
                    subtitle = if (state.biometricAvailable) {
                        "Uses Android Keystore-wrapped vault key"
                    } else {
                        "Not available on this device"
                    },
                    icon = Icons.Outlined.Fingerprint,
                    trailing = {
                        Switch(
                            checked = state.settings.biometricEnabled,
                            enabled = state.biometricAvailable,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    viewModel.disableBiometric()
                                } else {
                                    val activity = context as? FragmentActivity ?: return@Switch
                                    viewModel.prepareEnableBiometric { cipher ->
                                        biometricAuthManager.authenticate(
                                            activity = activity,
                                            title = "Enable biometrics",
                                            subtitle = "Confirm to wrap your vault key",
                                            cipher = cipher,
                                            onSuccess = viewModel::onBiometricEnabled,
                                            onError = {}
                                        )
                                    }
                                }
                            }
                        )
                    }
                )
                SettingsItem(
                    title = "Auto-lock",
                    subtitle = "${state.settings.autoLockSeconds} seconds of inactivity",
                    icon = Icons.Outlined.Schedule
                )
                TimeoutChips(
                    selected = state.settings.autoLockSeconds,
                    options = listOf(30, 60, 120, 300, 600),
                    onSelect = viewModel::setAutoLockSeconds
                )
                SettingsItem(
                    title = "Clipboard clearing",
                    subtitle = "Clear copied secrets after ${state.settings.clipboardClearSeconds}s",
                    icon = Icons.Outlined.ContentPaste
                )
                TimeoutChips(
                    selected = state.settings.clipboardClearSeconds,
                    options = listOf(15, 30, 60, 120),
                    onSelect = viewModel::setClipboardClearSeconds
                )
                SettingsItem(
                    title = "Generator defaults",
                    subtitle = "Length ${state.settings.generatorOptions.length} · managed on Generator",
                    icon = Icons.Outlined.VpnKey
                )
            }

            SurfaceSection {
                SettingsItem(
                    title = "Export encrypted vault",
                    subtitle = "Creates a password-protected backup file",
                    icon = Icons.Outlined.FileUpload,
                    onClick = viewModel::requestExport
                )
                SettingsItem(
                    title = "Import encrypted vault",
                    subtitle = "Restore from a VaultKey backup",
                    icon = Icons.Outlined.FileDownload,
                    onClick = { importLauncher.launch(arrayOf("*/*")) }
                )
            }

            SurfaceSection {
                SettingsItem(
                    title = "About VaultKey",
                    subtitle = "Version 1.0.0",
                    icon = Icons.Outlined.Info,
                    onClick = onAbout
                )
                SettingsItem(
                    title = "Privacy",
                    subtitle = "How VaultKey handles your data",
                    icon = Icons.Outlined.PrivacyTip,
                    onClick = onPrivacy
                )
                SettingsItem(
                    title = "Lock vault now",
                    subtitle = "Require authentication to continue",
                    icon = Icons.Outlined.Lock,
                    onClick = viewModel::lockVault
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.showExportPasswordDialog || state.showImportPasswordDialog) {
        AlertDialog(
            onDismissRequest = viewModel::dismissDialogs,
            title = {
                Text(
                    if (state.showExportPasswordDialog) "Confirm master password"
                    else "Backup password"
                )
            },
            text = {
                Column {
                    Text(
                        text = if (state.showExportPasswordDialog) {
                            "Enter your master password to export an encrypted backup."
                        } else {
                            "Enter the master password used for this backup file."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    PasswordInput(
                        value = state.passwordInput,
                        onValueChange = viewModel::updatePasswordInput,
                        isError = state.passwordError != null,
                        supportingText = state.passwordError
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (state.showExportPasswordDialog) viewModel.confirmExport()
                        else viewModel.confirmImport()
                    },
                    enabled = !state.isBusy
                ) {
                    Text(if (state.isBusy) "Working…" else "Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissDialogs, enabled = !state.isBusy) {
                    Text("Cancel")
                }
            },
            shape = MaterialTheme.shapes.large
        )
    }
}

@Composable
private fun TimeoutChips(
    selected: Int,
    options: List<Int>,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { value ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = {
                    Text(
                        if (value >= 60 && value % 60 == 0) "${value / 60}m" else "${value}s"
                    )
                }
            )
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    InfoScreen(
        title = "About VaultKey",
        body = """
            VaultKey is an offline password manager built for privacy-first local storage.
            
            Version 1.0.0
            Package: dev.andresfrias.vaultkey
            
            Your vault encryption key is derived from your master password using PBKDF2-HMAC-SHA256 and protected with AES-256-GCM. Optional biometric unlock wraps that key with the Android Keystore — biometrics never replace your master password.
            
            No accounts. No analytics. No cloud.
        """.trimIndent(),
        onBack = onBack
    )
}

@Composable
fun PrivacyScreen(onBack: () -> Unit) {
    InfoScreen(
        title = "Privacy",
        body = """
            VaultKey stores credential data only on this device.
            
            • Sensitive fields are encrypted before they are written to Room.
            • Android backups for vault data are disabled.
            • Screenshots are blocked on sensitive screens.
            • Copied passwords can be cleared from the clipboard automatically.
            • Forgotten master passwords cannot be recovered by VaultKey.
            
            Exporting a backup creates an encrypted file. Keep backup files and your master password safe.
        """.trimIndent(),
        onBack = onBack
    )
}

@Composable
private fun InfoScreen(title: String, body: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        TextButton(onClick = onBack) { Text("Back") }
        Spacer(modifier = Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
