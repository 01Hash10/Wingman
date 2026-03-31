package com.tindermirror.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.tindermirror.ui.screens.analytics.AnalyticsScreen
import com.tindermirror.ui.screens.auth.TokenInputScreen
import com.tindermirror.ui.screens.automation.AutomationListScreen
import com.tindermirror.ui.screens.automation.RuleEditorScreen
import com.tindermirror.ui.screens.cron.CronManagerScreen
import com.tindermirror.ui.screens.dashboard.DashboardScreen
import com.tindermirror.ui.screens.matches.MatchListScreen
import com.tindermirror.ui.screens.messages.ChatScreen
import com.tindermirror.ui.screens.settings.SettingsScreen
import com.tindermirror.ui.theme.TinderRed

sealed class Screen(val route: String, val label: String) {
    data object Auth : Screen("auth", "Login")
    data object Dashboard : Screen("dashboard", "Home")
    data object Matches : Screen("matches", "Matches")
    data object Chat : Screen("matches/{matchId}", "Chat")
    data object Automation : Screen("automation", "Auto")
    data object RuleEditor : Screen("automation/edit/{ruleId}", "Editar Regra")
    data object Cron : Screen("cron", "Cron")
    data object Analytics : Screen("analytics", "Stats")
    data object Settings : Screen("settings", "Ajustes")
}

private val bottomNavItems = listOf(
    Screen.Dashboard,
    Screen.Matches,
    Screen.Automation,
    Screen.Analytics,
    Screen.Settings
)

@Composable
fun TinderMirrorNavGraph(
    navController: NavHostController = rememberNavController()
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.hierarchy?.any { dest ->
        bottomNavItems.any { it.route == dest.route }
    } == true

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    bottomNavItems.forEach { screen ->
                        val selected = currentDestination?.hierarchy?.any {
                            it.route == screen.route
                        } == true

                        NavigationBarItem(
                            icon = {
                                Icon(
                                    imageVector = when (screen) {
                                        Screen.Dashboard -> Icons.Default.Home
                                        Screen.Matches -> Icons.Default.Favorite
                                        Screen.Automation -> Icons.Default.AutoMode
                                        Screen.Analytics -> Icons.Default.BarChart
                                        Screen.Settings -> Icons.Default.Settings
                                        else -> Icons.Default.Circle
                                    },
                                    contentDescription = screen.label
                                )
                            },
                            label = {
                                Text(
                                    screen.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            selected = selected,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(Screen.Dashboard.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = TinderRed,
                                selectedTextColor = TinderRed,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = TinderRed.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Auth.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Auth.route) {
                TokenInputScreen(
                    onTokenSaved = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Auth.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Dashboard.route) { DashboardScreen(navController) }
            composable(Screen.Matches.route) { MatchListScreen(navController) }
            composable(Screen.Chat.route) { backStackEntry ->
                val matchId = backStackEntry.arguments?.getString("matchId") ?: return@composable
                ChatScreen(matchId = matchId, navController = navController)
            }
            composable(Screen.Automation.route) { AutomationListScreen(navController) }
            composable(Screen.RuleEditor.route) { backStackEntry ->
                val ruleId = backStackEntry.arguments?.getString("ruleId")?.toLongOrNull()
                RuleEditorScreen(ruleId = ruleId, navController = navController)
            }
            composable(Screen.Cron.route) { CronManagerScreen(navController) }
            composable(Screen.Analytics.route) { AnalyticsScreen(navController) }
            composable(Screen.Settings.route) { SettingsScreen(navController) }
        }
    }
}
