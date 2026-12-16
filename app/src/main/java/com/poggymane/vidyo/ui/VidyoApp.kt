package com.poggymane.vidyo.ui

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.poggymane.vidyo.ui.home.HomeScreen
import com.poggymane.vidyo.ui.player.PlayerScreen
import com.poggymane.vidyo.ui.settings.GeneralSettingsScreen
import com.poggymane.vidyo.ui.settings.PlayerSettingsScreen
import com.poggymane.vidyo.ui.settings.SettingsScreen
import kotlinx.serialization.Serializable

@Serializable
private data object HomeRoute

@Serializable
private data object SettingsRoute

@Serializable
private data object GeneralSettingsRoute

@Serializable
private data object PlayerSettingsRoute

@Serializable
private data class PlayerRoute(val uri: String, val title: String)

@Composable
fun VidyoApp() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = HomeRoute) {
        // A screen change lasts as long as its longest animation, and the leaving player stays drawn until it
        // ends. So leaving the player skips both its exit and the home screen's return fade, and it closes at once.
        composable<HomeRoute>(
            popEnterTransition = {
                if (initialState.destination.hasRoute<PlayerRoute>()) EnterTransition.None else null
            },
        ) {
            HomeScreen(
                onOpenSettings = {
                    navController.navigate(SettingsRoute) { launchSingleTop = true }
                },
                onPlayVideo = { video ->
                    navController.navigate(PlayerRoute(video.uri, video.displayName)) { launchSingleTop = true }
                },
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onNavigateBack = { navController.navigateUp() },
                onOpenGeneralSettings = {
                    navController.navigate(GeneralSettingsRoute) { launchSingleTop = true }
                },
                onOpenPlayerSettings = {
                    navController.navigate(PlayerSettingsRoute) { launchSingleTop = true }
                },
            )
        }
        composable<GeneralSettingsRoute> {
            GeneralSettingsScreen(onNavigateBack = { navController.navigateUp() })
        }
        composable<PlayerSettingsRoute> {
            PlayerSettingsScreen(onNavigateBack = { navController.navigateUp() })
        }
        composable<PlayerRoute>(popExitTransition = { ExitTransition.None }) { backStackEntry ->
            val route = backStackEntry.toRoute<PlayerRoute>()
            PlayerScreen(
                videoUri = route.uri,
                videoTitle = route.title,
                onNavigateBack = { navController.navigateUp() },
            )
        }
    }
}
