package com.eventlink

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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

@Composable
fun EventLinkAppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "event_list"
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
                    navController.navigate("ai_search")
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
    }
}
