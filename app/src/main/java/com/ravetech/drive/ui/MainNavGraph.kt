package com.ravetech.drive.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ravetech.drive.ui.screen.HistoryScreen
import com.ravetech.drive.ui.screen.LeaderboardScreen
import com.ravetech.drive.ui.screen.LiveRaceScreen
import com.ravetech.drive.ui.screen.LobbyScreen
import com.ravetech.drive.ui.screen.LoginScreen
import com.ravetech.drive.ui.screen.HomeScreen
import com.ravetech.drive.ui.screen.RaceScreen

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Home : Screen("home")
    object Race : Screen("race")
    object Lobby : Screen("lobby")
    object LiveRace : Screen("live_race/{roomCode}/{isHost}") {
        fun createRoute(roomCode: String, isHost: Boolean) = "live_race/$roomCode/$isHost"
    }
    object History : Screen("history")
    object Leaderboard : Screen("leaderboard")
}

@Composable
fun MainNavGraph(startLoggedIn: Boolean) {
    val navController = rememberNavController()
    val startDest = if (startLoggedIn) Screen.Home.route else Screen.Login.route

    NavHost(navController = navController, startDestination = startDest) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = { navController.navigate(Screen.Home.route) { popUpTo(Screen.Login.route) { inclusive = true } } }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToRace = { navController.navigate(Screen.Race.route) },
                onNavigateToLobby = { navController.navigate(Screen.Lobby.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToLeaderboard = { navController.navigate(Screen.Leaderboard.route) }
            )
        }
        composable(Screen.Race.route) {
            RaceScreen()
        }
        composable(Screen.Lobby.route) {
            LobbyScreen(
                onRaceStart = { code, isHost ->
                    navController.navigate(Screen.LiveRace.createRoute(code, isHost))
                }
            )
        }
        composable(
            route = Screen.LiveRace.route,
            arguments = listOf(
                navArgument("roomCode") { type = NavType.StringType },
                navArgument("isHost") { type = NavType.BoolType }
            )
        ) { back ->
            val roomCode = back.arguments?.getString("roomCode") ?: ""
            val isHost = back.arguments?.getBoolean("isHost") ?: false
            LiveRaceScreen(roomCode = roomCode, isHost = isHost)
        }
        composable(Screen.History.route) {
            HistoryScreen()
        }
        composable(Screen.Leaderboard.route) {
            LeaderboardScreen()
        }
    }
}
