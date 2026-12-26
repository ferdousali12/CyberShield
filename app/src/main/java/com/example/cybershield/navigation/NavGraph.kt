package com.example.cybershield.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.cybershield.core.theme.*
import com.example.cybershield.ui.auth.AuthViewModel
import com.example.cybershield.ui.auth.LoginScreen
import com.example.cybershield.ui.auth.OnboardingScreen
import com.example.cybershield.ui.auth.ProfileScreen
import com.example.cybershield.ui.auth.RegisterScreen
import com.example.cybershield.ui.auth.SplashScreen
import com.example.cybershield.ui.auth.ThemeViewModel
import com.example.cybershield.ui.dashboard.*
import com.example.cybershield.ui.password.*
import com.example.cybershield.ui.phishing.*
import com.example.cybershield.ui.quiz_history.*

@Composable
fun CyberShieldNavGraph(
    themeViewModel: ThemeViewModel,
    navController: NavHostController = rememberNavController()
) {
    val authViewModel: AuthViewModel = viewModel()
    val authState by authViewModel.uiState.collectAsState()
    val onboardingCompleted by themeViewModel.onboardingCompleted.collectAsState()
    val lastOpenedLessonId by themeViewModel.lastOpenedLessonId.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val isPublicRoute = currentRoute == Screen.Onboarding.route || currentRoute == Screen.Splash.route ||
        currentRoute == Screen.Login.route || currentRoute == Screen.Register.route
    LaunchedEffect(currentRoute, authState.isAuthenticated) {
        if (currentRoute != null && !isPublicRoute && !authState.isAuthenticated) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val isBottomBarVisible = authState.isAuthenticated &&
        Screen.bottomBarScreens.any { currentRoute?.startsWith(it.route.substringBefore("?")) == true }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (isBottomBarVisible) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = PrimaryBlue
                ) {
                    Screen.bottomBarScreens.forEach { screen ->
                        val isSelected = currentRoute?.startsWith(screen.route.substringBefore("?")) == true
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(Screen.Home.route) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                screen.icon?.let { icon ->
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = screen.title,
                                        tint = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = screen.title,
                                    color = if (isSelected) PrimaryBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = if (IsCyberLightTheme) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val hasCompletedOnboarding = onboardingCompleted ?: return@Scaffold
        val initialRoute = remember {
            if (hasCompletedOnboarding) Screen.Splash.route else Screen.Onboarding.route
        }
        NavHost(
            navController = navController,
            startDestination = initialRoute,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        ) {
            // Onboarding Route
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onFinishOnboarding = {
                        navController.navigate(Screen.Splash.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    },
                    themeViewModel = themeViewModel
                )
            }

            // Splash & Auth
            composable(Screen.Splash.route) {
                SplashScreen(
                    authViewModel = authViewModel,
                    onNavigateToHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(Screen.Splash.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.Login.route) {
                LoginScreen(
                    authViewModel = authViewModel,
                    onLoginSuccess = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        authViewModel.clearError()
                        authViewModel.clearVerification()
                        navController.navigate(Screen.Register.route)
                    }
                )
            }

            composable(Screen.Register.route) {
                RegisterScreen(
                    authViewModel = authViewModel,
                    onRegisterSuccess = {
                        navController.popBackStack(Screen.Login.route, inclusive = false)
                    },
                    onNavigateToLogin = {
                        authViewModel.clearError()
                        navController.popBackStack()
                    }
                )
            }

            composable(Screen.Profile.route) {
                ProfileScreen(
                    authViewModel = authViewModel,
                    themeViewModel = themeViewModel,
                    onOpenHistory = { navController.navigate(Screen.History.route) },
                    onLogout = {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }

            // Bottom Nav: Home
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToUrlScanner = { url -> navController.navigate(Screen.Phishing.createRoute(url)) },
                    onNavigateToMessageScam = { msg -> navController.navigate(Screen.MessageScam.createRoute(msg)) },
                    onNavigateToQrScanner = { navController.navigate(Screen.QrScanner.route) },
                    onNavigateToPasswordChecker = { navController.navigate(Screen.Password.route) },
                    onNavigateToPasswordGenerator = { navController.navigate(Screen.PasswordGenerator.route) },
                    onNavigateToEmailBreach = { navController.navigate(Screen.EmailBreach.route) },
                    onNavigateToDailyChallenge = { navController.navigate(Screen.DailyChallenge.route) },
                    onNavigateToPhishingSim = { navController.navigate(Screen.PhishingSim.route) },
                    onNavigateToQuiz = { navController.navigate(Screen.Quiz.route) },
                    onNavigateToSecurityScore = { navController.navigate(Screen.SecurityScore.route) },
                    onNavigateToHistory = { navController.navigate(Screen.History.route) }
                )
            }

            // Bottom Nav: Protect (Protection Center)
            composable(Screen.Protect.route) {
                ProtectionCenterScreen(
                    onNavigateToUrlScanner = { navController.navigate(Screen.Phishing.route) },
                    onNavigateToMessageScam = { navController.navigate(Screen.MessageScam.route) },
                    onNavigateToQrScanner = { navController.navigate(Screen.QrScanner.route) },
                    onNavigateToPasswordChecker = { navController.navigate(Screen.Password.route) },
                    onNavigateToPasswordGenerator = { navController.navigate(Screen.PasswordGenerator.route) },
                    onNavigateToEmailBreach = { navController.navigate(Screen.EmailBreach.route) },
                    onNavigateToSecurityScore = { navController.navigate(Screen.SecurityScore.route) },
                    onNavigateToIncidentGuide = { navController.navigate(Screen.IncidentGuide.route) }
                )
            }

            // Bottom Nav: Learn (Awareness Hub)
            composable(Screen.Learn.route) {
                AwarenessListScreen(
                    onQuizClick = { navController.navigate(Screen.Quiz.route) },
                    lastOpenedLessonId = lastOpenedLessonId,
                    onArticleClick = { articleId ->
                        themeViewModel.rememberLesson(articleId)
                        navController.navigate(Screen.AwarenessDetail.createRoute(articleId))
                    }
                )
            }

            composable(
                route = Screen.AwarenessDetail.route,
                arguments = listOf(navArgument("articleId") { type = NavType.StringType })
            ) { backStackEntry ->
                val articleId = backStackEntry.arguments?.getString("articleId") ?: "1"
                AwarenessDetailScreen(
                    articleId = articleId,
                    onBackClick = { navController.popBackStack() }
                )
            }

            // Tool Routes with prefilled arguments support
            composable(
                route = "phishing?url={url}",
                arguments = listOf(navArgument("url") { defaultValue = "" })
            ) { entry ->
                val prefilledUrl = entry.arguments?.getString("url") ?: ""
                PhishingScanScreen(
                    prefilledUrl = prefilledUrl,
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(
                route = "message_scam?message={message}",
                arguments = listOf(navArgument("message") { defaultValue = "" })
            ) { entry ->
                val prefilledMessage = entry.arguments?.getString("message") ?: ""
                MessageScamScreen(prefilledMessage = prefilledMessage, onBackClick = { navController.popBackStack() })
            }

            composable(Screen.QrScanner.route) {
                QrScannerScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.Password.route) {
                PasswordToolsScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.PasswordGenerator.route) {
                PasswordToolsScreen(onBackClick = { navController.popBackStack() }, startWithGenerator = true)
            }

            composable(Screen.EmailBreach.route) {
                EmailBreachScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.DailyChallenge.route) {
                DailyChallengeScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.PhishingSim.route) {
                PhishingSimulationScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.Quiz.route) {
                QuizScreen(
                    onBackClick = { navController.popBackStack() },
                    onNavigateToHistory = { navController.navigate(Screen.History.route) }
                )
            }

            composable(
                route = Screen.QuizResults.route,
                arguments = listOf(
                    navArgument("score") { type = NavType.IntType },
                    navArgument("total") { type = NavType.IntType }
                )
            ) { entry ->
                val score = entry.arguments?.getInt("score") ?: 0
                val total = entry.arguments?.getInt("total") ?: 5
                QuizResultsScreen(
                    score = score,
                    total = total,
                    onRetakeQuiz = {
                        navController.navigate(Screen.Quiz.route) {
                            popUpTo(Screen.Quiz.route) { inclusive = true }
                        }
                    },
                    onNavigateHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    }
                )
            }

            composable(Screen.SecurityScore.route) {
                SecurityScoreScreen(onBackClick = { navController.popBackStack() })
            }

            composable(Screen.History.route) {
                ScanHistoryScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }

            composable(Screen.IncidentGuide.route) {
                IncidentGuideScreen(onBackClick = { navController.popBackStack() })
            }
        }
    }
}
