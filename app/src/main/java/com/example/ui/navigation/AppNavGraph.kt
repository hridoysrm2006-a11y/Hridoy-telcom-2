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
import com.example.domain.model.AuthSessionState
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminForcePasswordScreen
import com.example.ui.screens.admin.AdminViewModel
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
    const val ADMIN_FORCE_PASSWORD = "admin_force_password"
    const val ADMIN_DASHBOARD = "admin_dashboard"
}

@Composable
fun HridoyTelecomNavHost(appContainer: AppContainer) {
    val navController = rememberNavController()
    val sessionState by appContainer.authRepository.authSessionState.collectAsStateWithLifecycle(
        initialValue = AuthSessionState.Unauthenticated
    )

    LaunchedEffect(sessionState) {
        val currentRoute = navController.currentDestination?.route
        when (val state = sessionState) {
            is AuthSessionState.Customer -> {
                if (currentRoute != AppRoutes.CUSTOMER_DASHBOARD) {
                    navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is AuthSessionState.Admin -> {
                val target = if (state.mustChangePassword) {
                    AppRoutes.ADMIN_FORCE_PASSWORD
                } else {
                    AppRoutes.ADMIN_DASHBOARD
                }
                if (currentRoute != target) {
                    navController.navigate(target) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            AuthSessionState.Unauthenticated -> {
                if (currentRoute != AppRoutes.LOGIN && currentRoute != AppRoutes.REGISTER && currentRoute != null) {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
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
                onCustomerLoginSuccess = {
                    navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                        popUpTo(AppRoutes.LOGIN) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onAdminLoginSuccess = { mustChangePassword ->
                    val target = if (mustChangePassword) {
                        AppRoutes.ADMIN_FORCE_PASSWORD
                    } else {
                        AppRoutes.ADMIN_DASHBOARD
                    }
                    navController.navigate(target) {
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

        composable(AppRoutes.ADMIN_FORCE_PASSWORD) {
            val adminViewModel: AdminViewModel = viewModel(
                factory = AdminViewModel.Factory(appContainer.authRepository)
            )
            AdminForcePasswordScreen(
                viewModel = adminViewModel,
                onPasswordChanged = {
                    navController.navigate(AppRoutes.ADMIN_DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onLoggedOut = {
                    navController.navigate(AppRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(AppRoutes.ADMIN_DASHBOARD) {
            val adminViewModel: AdminViewModel = viewModel(
                factory = AdminViewModel.Factory(appContainer.authRepository)
            )
            AdminDashboardScreen(
                viewModel = adminViewModel,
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
