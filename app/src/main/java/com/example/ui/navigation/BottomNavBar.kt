package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag

sealed class NavScreen(val route: String, val title: String, val icon: ImageVector) {
    object Dashboard : NavScreen("dashboard", "Call Log", Icons.Default.Phone)
    object Analytics : NavScreen("analytics", "Analytics", Icons.Default.BarChart)
    object SpamPrivacy : NavScreen("spam_privacy", "Privacy & Spam", Icons.Default.Security)
}

@Composable
fun BottomNavBar(
    currentRoute: String,
    onNavigate: (NavScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        NavScreen.Dashboard,
        NavScreen.Analytics,
        NavScreen.SpamPrivacy
    )

    NavigationBar(modifier = modifier) {
        items.forEach { screen ->
            val selected = currentRoute == screen.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(screen) },
                icon = { Icon(screen.icon, contentDescription = screen.title) },
                label = { Text(screen.title) },
                modifier = Modifier.testTag("nav_tab_${screen.route}")
            )
        }
    }
}
