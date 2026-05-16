package com.visionwild.igtracker.ui.navigation

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.visionwild.igtracker.BuildConfig
import com.visionwild.igtracker.data.model.FollowListType
import com.visionwild.igtracker.ui.screens.*
import com.visionwild.igtracker.ui.theme.LocalAppColors
import com.visionwild.igtracker.viewmodel.MainViewModel
import com.visionwild.igtracker.viewmodel.UiState

private const val TAG = "VW_Nav"

private inline fun logNav(message: () -> String) {
    if (BuildConfig.DEBUG) Log.d(TAG, message())
}

object Routes {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val HOME = "home"
    const val FOLLOW_LIST = "follow_list/{type}"
    const val CHANGES = "changes"
    const val SETTINGS = "settings"

    fun followList(type: FollowListType) = "follow_list/${type.route}"
}

@Composable
fun AppNavigation(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()

    // Global state-driven navigation
    LaunchedEffect(uiState) {
        val currentRoute = navController.currentBackStackEntry?.destination?.route
        logNav { "uiState=${uiState::class.simpleName} currentRoute=$currentRoute" }
        when (uiState) {
            is UiState.NeedLogin -> {
                if (currentRoute != Routes.LOGIN) {
                    navController.navigate(Routes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            is UiState.Home -> {
                if (currentRoute == Routes.SPLASH ||
                    currentRoute == Routes.LOGIN
                ) {
                    navController.navigate(Routes.HOME) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            }
            else -> {}
        }
    }

    val c = LocalAppColors.current
    NavHost(
        navController = navController,
        startDestination = Routes.SPLASH,
        modifier = Modifier
            .fillMaxSize()
            .background(c.surface)
    ) {
        composable(Routes.SPLASH) {
            SplashScreen()
        }

        composable(Routes.LOGIN) {
            LoginScreen(viewModel = viewModel)
        }

        composable(Routes.HOME) {
            HomeScreen(
                viewModel = viewModel,
                onNavigateToList = { type ->
                    navController.navigate(Routes.followList(type))
                },
                onNavigateToChanges = {
                    navController.navigate(Routes.CHANGES)
                },
                onNavigateToSettings = {
                    navController.navigate(Routes.SETTINGS)
                }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FOLLOW_LIST) { backStack ->
            val typeRoute = backStack.arguments?.getString("type") ?: return@composable
            val listType = FollowListType.entries.firstOrNull { it.route == typeRoute }
                ?: return@composable
            FollowListScreen(
                viewModel = viewModel,
                listType = listType,
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CHANGES) {
            ChangesScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
