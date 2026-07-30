package com.example.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.CallRecord
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.CallDetailScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.SpamPrivacyScreen
import com.example.ui.viewmodel.CallViewModel

@Composable
fun AppNavigation(
    viewModel: CallViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: NavScreen.Dashboard.route

    var selectedDetailRecord by remember { mutableStateOf<CallRecord?>(null) }

    Scaffold(
        bottomBar = {
            if (currentRoute != "detail") {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { screen ->
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.startDestinationId) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavScreen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavScreen.Dashboard.route) {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToDetail = { record ->
                        selectedDetailRecord = record
                        navController.navigate("detail")
                    }
                )
            }

            composable(NavScreen.Analytics.route) {
                AnalyticsScreen(viewModel = viewModel)
            }

            composable(NavScreen.SpamPrivacy.route) {
                SpamPrivacyScreen(viewModel = viewModel)
            }

            composable("detail") {
                selectedDetailRecord?.let { record ->
                    CallDetailScreen(
                        record = record,
                        viewModel = viewModel,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}
