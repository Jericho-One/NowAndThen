package com.nowandthen.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nowandthen.ui.screens.camera.CameraScreen
import com.nowandthen.ui.screens.editor.EditorScreen
import com.nowandthen.ui.screens.home.HomeScreen

@Composable
fun NowAndThenNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = NavRoutes.HOME) {
        composable(NavRoutes.HOME) {
            HomeScreen(
                onNavigateToCamera = { overlayUri ->
                    navController.navigate(NavRoutes.camera(overlayUri))
                },
                onNavigateToEditor = { baseUri, overlayUri ->
                    navController.navigate(NavRoutes.editor(baseUri, overlayUri))
                }
            )
        }

        composable(
            route = NavRoutes.CAMERA,
            arguments = listOf(navArgument("overlayUri") { type = NavType.StringType })
        ) { backStackEntry ->
            val overlayUri = NavRoutes.decodeArg(
                backStackEntry.arguments?.getString("overlayUri") ?: ""
            )
            CameraScreen(
                overlayUri = overlayUri,
                onNavigateToEditor = { baseUri ->
                    navController.navigate(NavRoutes.editor(baseUri, overlayUri)) {
                        popUpTo(NavRoutes.HOME)
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = NavRoutes.EDITOR,
            arguments = listOf(
                navArgument("baseUri") { type = NavType.StringType },
                navArgument("overlayUri") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val baseUri = NavRoutes.decodeArg(
                backStackEntry.arguments?.getString("baseUri") ?: ""
            )
            val overlayUri = NavRoutes.decodeArg(
                backStackEntry.arguments?.getString("overlayUri") ?: ""
            )
            EditorScreen(
                baseUri = baseUri,
                overlayUri = overlayUri,
                onNavigateHome = {
                    navController.popBackStack(NavRoutes.HOME, inclusive = false)
                }
            )
        }
    }
}
