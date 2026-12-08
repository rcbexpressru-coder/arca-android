package com.arca.app.ui

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*

private data class Tab(val route: String, val label: String, val icon: ImageVector)
private val tabs = listOf(
    Tab("home", "Home", Icons.Filled.Home),
    Tab("files", "Files", Icons.Filled.Folder),
    Tab("transfers", "Transfers", Icons.Filled.SwapVert),
    Tab("settings", "Settings", Icons.Filled.Settings)
)

@Composable
fun ArcaNav(vm: AppViewModel, initialSharedUri: Uri? = null) {
    val nav = rememberNavController()
    Scaffold(
        bottomBar = {
            NavigationBar {
                val entry by nav.currentBackStackEntryAsState()
                val current = entry?.destination
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current?.hierarchy?.any { it.route == tab.route } == true,
                        onClick = {
                            nav.navigate(tab.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(tab.icon, null) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(nav, "home", Modifier.padding(padding)) {
            composable("home") { HomeScreen(vm, { nav.navigate("categories") }, { nav.navigate("accounts") }) }
            composable("files") { BrowserScreen(vm, initialSharedUri) }
            composable("categories") { CategoriesScreen(vm) }
            composable("transfers") { TransfersScreen(vm) }
            composable("accounts") { AccountsScreen(vm) }
            composable("vault") { VaultScreen(vm) }
            composable("starred") { StarredScreen(vm) }
            composable("trash") { TrashScreen(vm) }
            composable("settings") {
                SettingsScreen(
                    vm,
                    onAccounts = { nav.navigate("accounts") },
                    onVault = { nav.navigate("vault") },
                    onStarred = { nav.navigate("starred") },
                    onTrash = { nav.navigate("trash") }
                )
            }
        }
    }
}