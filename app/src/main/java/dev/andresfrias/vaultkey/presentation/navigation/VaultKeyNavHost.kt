package dev.andresfrias.vaultkey.presentation.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.navigation.navigation
import dev.andresfrias.vaultkey.core.designsystem.component.VaultKeyBottomBar
import dev.andresfrias.vaultkey.core.designsystem.component.bottomNavItems
import dev.andresfrias.vaultkey.core.security.BiometricAuthManager
import dev.andresfrias.vaultkey.presentation.authentication.UnlockRoute
import dev.andresfrias.vaultkey.presentation.credential.CredentialDetailRoute
import dev.andresfrias.vaultkey.presentation.credential.CredentialEditRoute
import dev.andresfrias.vaultkey.presentation.generator.GeneratorRoute
import dev.andresfrias.vaultkey.presentation.home.HomeRoute
import dev.andresfrias.vaultkey.presentation.onboarding.OnboardingRoute
import dev.andresfrias.vaultkey.presentation.settings.AboutScreen
import dev.andresfrias.vaultkey.presentation.settings.PrivacyScreen
import dev.andresfrias.vaultkey.presentation.settings.SettingsRoute
import dev.andresfrias.vaultkey.presentation.vault.VaultRoute

@Composable
fun VaultKeyNavHost(
    biometricAuthManager: BiometricAuthManager,
    rootViewModel: RootViewModel = hiltViewModel()
) {
    val rootState by rootViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    val startDestination = remember(rootState.ready, rootState.vaultSetup, rootState.unlocked) {
        when {
            !rootState.ready -> Routes.SPLASH
            !rootState.vaultSetup -> Routes.ONBOARDING
            !rootState.unlocked -> Routes.UNLOCK
            else -> Routes.MAIN
        }
    }

    LaunchedEffect(rootState.ready, rootState.vaultSetup, rootState.unlocked) {
        if (!rootState.ready) return@LaunchedEffect
        val target = when {
            !rootState.vaultSetup -> Routes.ONBOARDING
            !rootState.unlocked -> Routes.UNLOCK
            else -> Routes.MAIN
        }
        val current = navController.currentDestination?.route
        if (current != target && current?.startsWith("credential") != true &&
            current != Routes.ABOUT && current != Routes.PRIVACY &&
            !(target == Routes.MAIN && current in bottomNavItems.map { it.route })
        ) {
            navController.navigate(target) {
                popUpTo(navController.graph.findStartDestination().id) { inclusive = true }
                launchSingleTop = true
            }
        }
        if (!rootState.unlocked && current in listOf(
                Routes.HOME, Routes.VAULT, Routes.GENERATOR, Routes.SETTINGS,
                Routes.ABOUT, Routes.PRIVACY
            ) || current?.startsWith("credential") == true
        ) {
            navController.navigate(Routes.UNLOCK) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.SPLASH) {
            // RootViewModel resolves quickly; blank splash while preferences load
        }

        composable(Routes.ONBOARDING) {
            OnboardingRoute(
                onFinished = {
                    rootViewModel.refresh()
                    navController.navigate(Routes.MAIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                biometricAuthManager = biometricAuthManager
            )
        }

        composable(Routes.UNLOCK) {
            UnlockRoute(
                onUnlocked = {
                    rootViewModel.refresh()
                    navController.navigate(Routes.MAIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                biometricAuthManager = biometricAuthManager
            )
        }

        navigation(startDestination = Routes.HOME, route = Routes.MAIN) {
            composable(Routes.HOME) {
                MainScaffold(
                    navControllerRoute = Routes.HOME,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.MAIN) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    HomeRoute(
                        onAddCredential = { navController.navigate(Routes.credentialEdit()) },
                        onOpenGenerator = {
                            navController.navigate(Routes.GENERATOR) {
                                popUpTo(Routes.MAIN) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onOpenCredential = { id ->
                            navController.navigate(Routes.credentialDetail(id))
                        },
                        onOpenVault = {
                            navController.navigate(Routes.VAULT) {
                                popUpTo(Routes.MAIN) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }
            }

            composable(Routes.VAULT) {
                MainScaffold(
                    navControllerRoute = Routes.VAULT,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.MAIN) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    VaultRoute(
                        onAddCredential = { navController.navigate(Routes.credentialEdit()) },
                        onOpenCredential = { id ->
                            navController.navigate(Routes.credentialDetail(id))
                        }
                    )
                }
            }

            composable(Routes.GENERATOR) {
                MainScaffold(
                    navControllerRoute = Routes.GENERATOR,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.MAIN) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    GeneratorRoute(
                        onSavePassword = {
                            navController.navigate(Routes.credentialEdit())
                        }
                    )
                }
            }

            composable(Routes.SETTINGS) {
                MainScaffold(
                    navControllerRoute = Routes.SETTINGS,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Routes.MAIN) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                ) {
                    SettingsRoute(
                        onAbout = { navController.navigate(Routes.ABOUT) },
                        onPrivacy = { navController.navigate(Routes.PRIVACY) },
                        onLocked = {
                            rootViewModel.refresh()
                            navController.navigate(Routes.UNLOCK) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        biometricAuthManager = biometricAuthManager
                    )
                }
            }
        }

        composable(
            route = Routes.CREDENTIAL_DETAIL,
            arguments = listOf(navArgument("credentialId") { type = NavType.StringType })
        ) {
            CredentialDetailRoute(
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Routes.credentialEdit(id)) }
            )
        }

        composable(
            route = Routes.CREDENTIAL_EDIT,
            arguments = listOf(
                navArgument("credentialId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = ""
                }
            )
        ) {
            CredentialEditRoute(
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }

        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PRIVACY) {
            PrivacyScreen(onBack = { navController.popBackStack() })
        }
    }
}

@Composable
private fun MainScaffold(
    navControllerRoute: String,
    onNavigate: (String) -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        bottomBar = {
            VaultKeyBottomBar(
                currentRoute = navControllerRoute,
                onNavigate = onNavigate
            )
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
            content()
        }
    }
}
