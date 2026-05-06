package com.example.saathi

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.saathi.ui.viewmodel.SafetyViewModel
import com.example.saathi.data.ProfileRepository
import com.example.saathi.data.UserProfile
import com.example.saathi.ui.screens.assistant.AISafetyAssistantScreen
import com.example.saathi.ui.screens.auth.AuthScreen
import com.example.saathi.ui.screens.home.EmergencyHubScreen
import com.example.saathi.ui.screens.map.SafetyMapScreen
import com.example.saathi.ui.screens.night.NightSafetyScreen
import com.example.saathi.ui.screens.onboarding.OnboardingScreen
import com.example.saathi.ui.screens.settings.SettingsScreen
import com.example.saathi.ui.screens.sos.SOSActiveScreen
import com.example.saathi.ui.screens.vault.DocumentVaultScreen
import com.example.saathi.ui.theme.SafeHavenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val sharedPref = getSharedPreferences("saathi_prefs", Context.MODE_PRIVATE)
        val onboardingCompleted = sharedPref.getBoolean("onboarding_completed", false)
        
        // We want to authenticate every time the app opens, 
        // unless you want a "Session" that persists for a while.
        // For now, let's force authentication on every cold start.
        val authenticated = false
        
        val startDestination = when {
            !onboardingCompleted -> "onboarding"
            !authenticated -> "auth"
            else -> Screen.SOS.route
        }

        setContent {
            SafeHavenApp(startDestination)
        }
    }
}

sealed class Screen(val route: String, val label: String, val icon: ImageVector) {
    object Map : Screen("map", "Map", Icons.Default.Map)
    object AIChat : Screen("assistant", "AI Chat", Icons.Default.SmartToy)
    object SOS : Screen("home", "SOS", Icons.Default.Emergency)
    object Vault : Screen("vault", "Vault", Icons.Default.Lock)
    object Settings : Screen("settings", "Settings", Icons.Default.Settings)
}

@Composable
fun SafeHavenApp(startDestination: String) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val profileRepo = remember { ProfileRepository(context) }
    val safetyViewModel: SafetyViewModel = viewModel()
    val uiState by safetyViewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        safetyViewModel.syncTheme(context)
    }

    SafeHavenTheme(darkTheme = uiState.isDarkMode) {
        val items = listOf(
            Screen.Map,
            Screen.AIChat,
            Screen.SOS,
            Screen.Vault,
            Screen.Settings
        )

        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination
        val showBottomBar = currentDestination?.route in items.map { it.route }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ) {
                        items.forEach { screen ->
                            NavigationBarItem(
                                icon = { Icon(screen.icon, contentDescription = null) },
                                label = { Text(screen.label, fontSize = 10.sp) },
                                selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                                onClick = {
                                    navController.navigate(screen.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                    indicatorColor = Color.Transparent
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = startDestination,
                modifier = Modifier.padding(innerPadding)
            ) {
                composable("onboarding") {
                    OnboardingScreen(
                        onComplete = {
                            val sharedPref = context.getSharedPreferences("saathi_prefs", Context.MODE_PRIVATE)
                            sharedPref.edit().putBoolean("onboarding_completed", true).apply()
                            navController.navigate("auth") {
                                popUpTo("onboarding") { inclusive = true }
                            }
                        }
                    )
                }
                composable("auth") {
                    AuthScreen(
                        onAuthSuccess = { name, email ->
                            // Save the current user's email to prefs so we know who is logged in
                            profileRepo.setCurrentUserEmail(email)

                            val sharedPref = context.getSharedPreferences("saathi_prefs", Context.MODE_PRIVATE)
                            sharedPref.edit().putBoolean("authenticated", true).apply()
                            navController.navigate(Screen.SOS.route) {
                                popUpTo("auth") { inclusive = true }
                            }
                        }
                    )
                }
                composable(Screen.SOS.route) {
                    EmergencyHubScreen(
                        onActivateSOS = {
                            navController.navigate("sos")
                        },
                        onNavigateToProfile = {
                            navController.navigate(Screen.Settings.route)
                        },
                        viewModel = safetyViewModel
                    )
                }
                composable(Screen.Map.route) {
                    SafetyMapScreen(viewModel = safetyViewModel)
                }
                composable(Screen.AIChat.route) {
                    AISafetyAssistantScreen(viewModel = safetyViewModel)
                }
                composable(Screen.Vault.route) {
                    DocumentVaultScreen()
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        onSignOut = {
                            val sharedPref = context.getSharedPreferences("saathi_prefs", Context.MODE_PRIVATE)
                            sharedPref.edit().putBoolean("authenticated", false).apply()
                            navController.navigate("auth") {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                        viewModel = safetyViewModel
                    )
                }
                composable("night") {
                    NightSafetyScreen()
                }
                composable("sos") {
                    SOSActiveScreen(
                        onCancel = {
                            navController.popBackStack()
                        },
                        onConfirmed = { }
                    )
                }
            }
        }
    }
}
