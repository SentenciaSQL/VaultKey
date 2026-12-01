package dev.andresfrias.vaultkey

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import dev.andresfrias.vaultkey.core.designsystem.theme.VaultKeyTheme
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.presentation.navigation.RootViewModel
import dev.andresfrias.vaultkey.presentation.navigation.VaultKeyNavHost
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var biometricAuthManager: BiometricAuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Prevent screenshots and recent-app previews of sensitive vault content.
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        setContent {
            val rootViewModel: RootViewModel = hiltViewModel()
            val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()

            VaultKeyTheme(themeMode = rootState.themeMode) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VaultKeyNavHost(
                        biometricAuthManager = biometricAuthManager,
                        rootViewModel = rootViewModel
                    )
                }
            }
        }
    }

    override fun onUserInteraction() {
        super.onUserInteraction()
        // Touch session through a lightweight approach — RootViewModel observes activity lifecycle
        // via unlock state polling; interaction resets via AuthRepository when screens load.
    }
}
