package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.ui.screens.dashboard.CustomerDashboardScreen
import com.example.ui.screens.dashboard.CustomerDashboardViewModel
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.register.RegisterScreen
import com.example.ui.screens.register.RegisterViewModel

object AppRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val CUSTOMER_DASHBOARD = "customer_dashboard"
}

@Composable
fun HridoyTelecomNavHost(appContainer: AppContainer) {
    val navController = rememberNavController()
    val activeCustomer by appContainer.authRepository.activeCustomer.collectAsStateWithLifecycle(
        initialValue = null
    )

    LaunchedEffect(activeCustomer) {
        val currentRoute = navController.currentDestination?.route
        if (activeCustomer != null && currentRoute != AppRoutes.CUSTOMER_DASHBOARD) {
            navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = AppRoutes.LOGIN
    ) {
        composable(AppRoutes.LOGIN) {
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.Factory(appContainer.authRepository)
            )
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(AppRoutes.REGISTER) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.REGISTER) {
            val registerViewModel: RegisterViewModel = viewModel(
                factory = RegisterViewModel.Factory(appContainer.authRepository)
            )
            RegisterScreen(
                viewModel = registerViewModel,
                onBackClick = { navController.popBackStack() },
                onRegistrationSuccess = {
                    navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.CUSTOMER_DASHBOARD) {
            val dashboardViewModel: CustomerDashboardViewModel = viewModel(
                factory = CustomerDashboardViewModel.Factory(appContainer.authRepository)
            )
            CustomerDashboardScreen(
                viewModel = dashboardViewModel,
                onLoggedOut = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
    }
}
