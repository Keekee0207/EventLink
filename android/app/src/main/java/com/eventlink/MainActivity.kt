package com.eventlink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.eventlink.repository.EventLinkRepository
import com.eventlink.ui.screens.*
import com.eventlink.ui.theme.EventLinkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EventLinkTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EventLinkAppNavigation()
                }
            }
        }
    }
}

sealed class BottomNavItem(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Events : BottomNavItem("event_list", "Events", Icons.Default.Event)
    object SearchContacts : BottomNavItem("search_contacts", "Search Contacts", Icons.Default.Search)
    object Contacts : BottomNavItem("all_contacts", "All Contacts", Icons.Default.Contacts)
}

@Composable
fun EventLinkAppNavigation() {
    val context = LocalContext.current

    // Initialize repository and load saved events/contacts from local device private storage
    LaunchedEffect(Unit) {
        EventLinkRepository.init(context)
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        BottomNavItem.Events,
        BottomNavItem.SearchContacts,
        BottomNavItem.Contacts
    )

    val showBottomBar = currentRoute in listOf("event_list", "search_contacts", "all_contacts", "ai_search")

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                Column {
                    HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                    bottomNavItems.forEach { item ->
                        val isSelected = currentRoute == item.route
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.title) },
                            label = { 
                                Text(
                                    text = item.title, 
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.sp
                                ) 
                            },
                            selected = isSelected,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            onClick = {
                                if (currentRoute != item.route) {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "event_list",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("event_list") {
                EventListScreen(
                    onEventClick = { eventId ->
                        navController.navigate("event_detail/$eventId")
                    },
                    onAddEventClick = {
                        navController.navigate("add_event")
                    },
                    onAiSearchClick = {
                        navController.navigate("search_contacts")
                    },
                    onMyProfileClick = {
                        navController.navigate("my_profile")
                    }
                )
            }

            composable("search_contacts") {
                AiExpertSearchScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable("all_contacts") {
                AllContactsScreen(
                    onPersonClick = { personId ->
                        // Selected contact preview action
                    }
                )
            }

            composable("add_event") {
                AddEventScreen(
                    onBackClick = { navController.popBackStack() },
                    onEventAdded = { navController.popBackStack() }
                )
            }

            composable(
                route = "event_detail/{eventId}",
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId") ?: ""
                EventDetailScreen(
                    eventId = eventId,
                    onBackClick = { navController.popBackStack() },
                    onAddPersonClick = { targetEventId ->
                        navController.navigate("add_person/$targetEventId")
                    }
                )
            }

            composable(
                route = "add_person/{eventId}",
                arguments = listOf(navArgument("eventId") { type = NavType.StringType })
            ) { backStackEntry ->
                val eventId = backStackEntry.arguments?.getString("eventId") ?: ""
                AddPersonScreen(
                    eventId = eventId,
                    onBackClick = { navController.popBackStack() },
                    onPersonAdded = { navController.popBackStack() }
                )
            }

            composable("ai_search") {
                AiExpertSearchScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable("my_profile") {
                DigitalCardScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
