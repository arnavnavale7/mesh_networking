package com.meshaid.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.meshaid.app.ui.screens.ai.EmergencyAiScreen
import com.meshaid.app.ui.screens.chat.ChatListScreen
import com.meshaid.app.ui.screens.chat.ChatScreen
import com.meshaid.app.ui.screens.home.HomeScreen
import com.meshaid.app.ui.screens.map.MapScreen
import com.meshaid.app.ui.screens.settings.SettingsScreen
import com.meshaid.app.ui.screens.sos.SosScreen

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Navigation routes for the bottom navigation bar.
 */
sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Home : Screen("home", "Home", Icons.Default.Home)
    data object Map : Screen("map", "Map", Icons.Default.Map)
    data object Messages : Screen("messages", "Messages", Icons.Default.Chat)
    data object EmergencyAi : Screen("emergency_ai", "Emergency AI", Icons.Default.AutoAwesome)
}

private val bottomNavScreens = listOf(
    Screen.Home,
    Screen.Map,
    Screen.Messages,
    Screen.EmergencyAi
)

/**
 * Main app scaffold with dynamic top bar and bottom navigation.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeshAidNavigation() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    var isSearchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(currentRoute) {
        if (currentRoute != "messages") {
            isSearchActive = false
            searchQuery = ""
        }
    }

    val isPrimaryScreen = currentRoute in listOf("home", "map", "messages", "emergency_ai")

    Scaffold(
        topBar = {
            if (currentRoute != null) {
                if (currentRoute == "messages" && isSearchActive) {
                    TopAppBar(
                        title = {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search people or messages") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { searchQuery = "" }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                )
                            )
                        },
                        navigationIcon = {
                            IconButton(onClick = {
                                isSearchActive = false
                                searchQuery = ""
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                } else {
                    val title = when {
                        currentRoute == "home" -> "MeshAid Emergency Hub"
                        currentRoute == "map" -> "Offline Map"
                        currentRoute == "messages" -> "Messages"
                        currentRoute == "emergency_ai" -> "Offline Assistant"
                        currentRoute == "settings" -> "Settings"
                        currentRoute == "sos" -> "SOS Emergency Beacon"
                        currentRoute.startsWith("chat/") -> {
                            val fp = currentRoute.substringAfter("chat/")
                            "Device ${fp.take(6)}"
                        }
                        else -> "MeshAid"
                    }

                    TopAppBar(
                        title = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        navigationIcon = {
                            if (!isPrimaryScreen) {
                                IconButton(onClick = { navController.popBackStack() }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        },
                        actions = {
                            if (currentRoute == "messages") {
                                IconButton(onClick = { isSearchActive = true }) {
                                    Icon(
                                        imageVector = Icons.Default.Search,
                                        contentDescription = "Search messages and people"
                                    )
                                }
                            }
                            if (isPrimaryScreen) {
                                IconButton(onClick = { navController.navigate("settings") }) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Settings"
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            titleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            navigationIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }
            }
        },
        bottomBar = {
            if (isPrimaryScreen) {
                MeshAidBottomBar(navController)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") { HomeScreen(navController) }
            composable("map") { MapScreen() }
            composable("messages") {
                ChatListScreen(
                    navController = navController,
                    searchQuery = searchQuery,
                    isSearchActive = isSearchActive
                )
            }
            composable("emergency_ai") { EmergencyAiScreen() }
            composable("settings") { SettingsScreen() }
            composable("sos") { SosScreen() }
            composable(
                route = "chat/{peerFingerprint}",
                arguments = listOf(navArgument("peerFingerprint") { type = NavType.StringType })
            ) { backStackEntry ->
                val peerFingerprint = backStackEntry.arguments?.getString("peerFingerprint") ?: ""
                ChatScreen(peerFingerprint = peerFingerprint)
            }
        }
    }
}

@Composable
private fun MeshAidBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        windowInsets = WindowInsets.navigationBars
    ) {
        bottomNavScreens.forEach { screen ->
            val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true

            NavigationBarItem(
                icon = {
                    Icon(
                        imageVector = screen.icon,
                        contentDescription = screen.label
                    )
                },
                label = { Text(screen.label) },
                selected = selected,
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
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
    }
}
