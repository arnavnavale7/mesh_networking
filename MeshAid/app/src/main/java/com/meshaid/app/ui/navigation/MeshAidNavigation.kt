package com.meshaid.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.meshaid.app.ui.screens.chat.ChatListScreen
import com.meshaid.app.ui.screens.map.MapScreen
import com.meshaid.app.ui.screens.peers.PeersScreen
import com.meshaid.app.ui.screens.sos.SosScreen
import com.meshaid.app.ui.theme.DarkSurface
import com.meshaid.app.ui.theme.Orange60
import com.meshaid.app.ui.theme.TextSecondary

/**
 * Navigation routes for the bottom navigation bar.
 */
sealed class Screen(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    data object Chat : Screen("chat", "Chat", Icons.Default.Chat)
    data object Sos : Screen("sos", "SOS", Icons.Default.Warning)
    data object Map : Screen("map", "Map", Icons.Default.Map)
    data object Peers : Screen("peers", "Peers", Icons.Default.People)
}

private val bottomNavScreens = listOf(
    Screen.Chat,
    Screen.Sos,
    Screen.Map,
    Screen.Peers
)

/**
 * Main app scaffold with bottom navigation and content area.
 */
@Composable
fun MeshAidNavigation() {
    val navController = rememberNavController()

    Scaffold(
        bottomBar = { MeshAidBottomBar(navController) }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Chat.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Chat.route) { ChatListScreen(navController) }
            composable(Screen.Sos.route) { SosScreen() }
            composable(Screen.Map.route) { MapScreen() }
            composable(Screen.Peers.route) { PeersScreen() }
        }
    }
}

@Composable
private fun MeshAidBottomBar(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    NavigationBar(
        containerColor = DarkSurface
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
                    selectedIconColor = Orange60,
                    selectedTextColor = Orange60,
                    unselectedIconColor = TextSecondary,
                    unselectedTextColor = TextSecondary,
                    indicatorColor = DarkSurface
                )
            )
        }
    }
}
