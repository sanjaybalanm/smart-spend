package com.sanjaybalanm.smartspend.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sanjaybalanm.smartspend.ui.screens.auth.LoginScreen
import com.sanjaybalanm.smartspend.ui.screens.auth.RegisterScreen
import com.sanjaybalanm.smartspend.ui.screens.auth.SplashScreen
import com.sanjaybalanm.smartspend.ui.screens.home.HomeScreen
import com.sanjaybalanm.smartspend.ui.screens.expenses.AddExpenseScreen

import com.sanjaybalanm.smartspend.ui.screens.analytics.AnalyticsScreen
import com.sanjaybalanm.smartspend.ui.screens.calendar.CalendarScreen

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object Register : Screen("register")
    object Home : Screen("home")
    object AddExpense : Screen("add_expense")
    object Analytics : Screen("analytics")
    object Calendar : Screen("calendar")
    object AiConsultant : Screen("ai_consultant")
    object PurchaseAdvisor : Screen("purchase_advisor")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Splash.route) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Login.route) {
            LoginScreen(
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route)
                },
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToLogin = {
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToAddExpense = {
                    navController.navigate(Screen.AddExpense.route)
                },
                onNavigateToAnalytics = {
                    navController.navigate(Screen.Analytics.route)
                },
                onNavigateToCalendar = {
                    navController.navigate(Screen.Calendar.route)
                },
                onNavigateToAiConsultant = {
                    navController.navigate(Screen.AiConsultant.route)
                },
                onNavigateToPurchaseAdvisor = {
                    navController.navigate(Screen.PurchaseAdvisor.route)
                }
            )
        }
        composable(Screen.AddExpense.route) {
            AddExpenseScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onSaveSuccess = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.Analytics.route) {
            AnalyticsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.Calendar.route) {
            CalendarScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.AiConsultant.route) {
            com.sanjaybalanm.smartspend.ui.screens.ai.AiConsultantScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
        composable(Screen.PurchaseAdvisor.route) {
            com.sanjaybalanm.smartspend.ui.screens.ai.PurchaseAdvisorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToAddExpense = { productName, price, category ->
                    // Navigate to add expense and pass args if supported, currently basic popBackStack or go to AddExpense
                    navController.navigate(Screen.AddExpense.route)
                }
            )
        }
    }
}
