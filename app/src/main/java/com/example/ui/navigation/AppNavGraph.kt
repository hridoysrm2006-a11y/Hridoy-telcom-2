package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.domain.model.AuthSessionState
import com.example.ui.components.BrandLoadingScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.screens.admin.AdminForcePasswordScreen
import com.example.ui.screens.admin.AdminViewModel
import com.example.ui.screens.dashboard.CustomerDashboardScreen
import com.example.ui.screens.dashboard.CustomerDashboardViewModel
import com.example.ui.screens.login.LoginScreen
import com.example.ui.screens.login.LoginViewModel
import com.example.ui.screens.register.RegisterScreen
import com.example.ui.screens.register.RegisterViewModel
import kotlinx.coroutines.delay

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
        initialValue = null
    )
    var splashCompleted by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!splashCompleted) {
            delay(1000L)
            splashCompleted = true
        }
    }

    val resolvedState = sessionState
    val showLoading = resolvedState == null || !splashCompleted

    Crossfade(
        targetState = showLoading,
        animationSpec = tween(durationMillis = 320),
        label = "launch_crossfade"
    ) { loading ->
        if (loading || resolvedState == null) {
            BrandLoadingScreen()
            return@Crossfade
        }

    val startDestination = when (resolvedState) {
        is AuthSessionState.Customer -> AppRoutes.CUSTOMER_DASHBOARD
        is AuthSessionState.Admin -> if (resolvedState.mustChangePassword) {
            AppRoutes.ADMIN_FORCE_PASSWORD
        } else {
            AppRoutes.ADMIN_DASHBOARD
        }
        AuthSessionState.Unauthenticated -> AppRoutes.LOGIN
    }

    LaunchedEffect(resolvedState) {
        val currentRoute = navController.currentDestination?.route
        when (resolvedState) {
            is AuthSessionState.Customer -> {
                if (currentRoute != AppRoutes.CUSTOMER_DASHBOARD) {
                    navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is AuthSessionState.Admin -> {
                val target = if (resolvedState.mustChangePassword) {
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
                if (currentRoute != null && currentRoute != AppRoutes.LOGIN && currentRoute != AppRoutes.REGISTER) {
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
        startDestination = startDestination
    ) {
        composable(AppRoutes.LOGIN) {
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.Factory(appContainer.authRepository)
            )
            LoginScreen(
                viewModel = loginViewModel,
                onCustomerLoginSuccess = {
                    if (navController.currentDestination?.route != AppRoutes.CUSTOMER_DASHBOARD) {
                        navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onAdminLoginSuccess = { mustChangePassword ->
                    val target = if (mustChangePassword) {
                        AppRoutes.ADMIN_FORCE_PASSWORD
                    } else {
                        AppRoutes.ADMIN_DASHBOARD
                    }
                    if (navController.currentDestination?.route != target) {
                        navController.navigate(target) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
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
                    if (navController.currentDestination?.route != AppRoutes.CUSTOMER_DASHBOARD) {
                        navController.navigate(AppRoutes.CUSTOMER_DASHBOARD) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(AppRoutes.CUSTOMER_DASHBOARD) {
            val dashboardViewModel: CustomerDashboardViewModel = viewModel(
                factory = CustomerDashboardViewModel.Factory(appContainer.authRepository, appContainer.shopRepository)
            )
            CustomerDashboardScreen(
                viewModel = dashboardViewModel,
                onLoggedOut = {
                    if (navController.currentDestination?.route != AppRoutes.LOGIN) {
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(AppRoutes.ADMIN_FORCE_PASSWORD) {
            val adminViewModel: AdminViewModel = viewModel(
                factory = AdminViewModel.Factory(appContainer.authRepository, appContainer.shopRepository)
            )
            AdminForcePasswordScreen(
                viewModel = adminViewModel,
                onPasswordChanged = {
                    if (navController.currentDestination?.route != AppRoutes.ADMIN_DASHBOARD) {
                        navController.navigate(AppRoutes.ADMIN_DASHBOARD) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onLoggedOut = {
                    if (navController.currentDestination?.route != AppRoutes.LOGIN) {
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(AppRoutes.ADMIN_DASHBOARD) {
            val adminViewModel: AdminViewModel = viewModel(
                factory = AdminViewModel.Factory(appContainer.authRepository, appContainer.shopRepository)
            )
            AdminDashboardScreen(
                viewModel = adminViewModel,
                onLoggedOut = {
                    if (navController.currentDestination?.route != AppRoutes.LOGIN) {
                        navController.navigate(AppRoutes.LOGIN) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }
    }
}
}
