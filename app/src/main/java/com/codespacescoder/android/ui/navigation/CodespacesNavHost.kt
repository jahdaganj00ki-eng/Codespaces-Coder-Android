package com.codespacescoder.android.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.codespacescoder.android.ui.codespaces.CodespacesScreen
import com.codespacescoder.android.ui.editor.EditorScreen
import com.codespacescoder.android.ui.login.LoginScreen
import com.codespacescoder.android.ui.repos.ReposScreen
import com.codespacescoder.android.ui.settings.SettingsScreen

@Composable
fun CodespacesNavHost(
    startDestination: String = Destinations.LOGIN,
    navController: NavHostController = rememberNavController(),
) {
    NavHost(navController = navController, startDestination = startDestination) {
        composable(Destinations.LOGIN) {
            LoginScreen(onLoggedIn = {
                navController.navigate(Destinations.REPOS) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }
        composable(Destinations.REPOS) {
            ReposScreen(
                onOpenCodespaces = { owner, repo ->
                    navController.navigate(Destinations.codespaces(owner, repo))
                },
            )
        }
        composable(
            route = "${Destinations.CODESPACES}?${Destinations.ARG_OWNER}={${Destinations.ARG_OWNER}}&${Destinations.ARG_REPO}={${Destinations.ARG_REPO}}",
            arguments = listOf(
                navArgument(Destinations.ARG_OWNER) { type = NavType.StringType; defaultValue = "" },
                navArgument(Destinations.ARG_REPO) { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val owner = entry.arguments?.getString(Destinations.ARG_OWNER).orEmpty()
            val repo = entry.arguments?.getString(Destinations.ARG_REPO).orEmpty()
            CodespacesScreen(onOpenEditor = { name ->
                navController.navigate(Destinations.editor(owner, repo, name))
            })
        }
        composable(
            route = "${Destinations.EDITOR}?${Destinations.ARG_OWNER}={${Destinations.ARG_OWNER}}&${Destinations.ARG_REPO}={${Destinations.ARG_REPO}}&${Destinations.ARG_NAME}={${Destinations.ARG_NAME}}",
            arguments = listOf(
                navArgument(Destinations.ARG_OWNER) { type = NavType.StringType; defaultValue = "" },
                navArgument(Destinations.ARG_REPO) { type = NavType.StringType; defaultValue = "" },
                navArgument(Destinations.ARG_NAME) { type = NavType.StringType; defaultValue = "" },
            ),
        ) {
            EditorScreen()
        }
        composable(Destinations.SETTINGS) {
            SettingsScreen(onLogout = {
                navController.navigate(Destinations.LOGIN) {
                    popUpTo(0) { inclusive = true }
                }
            })
        }
    }
}