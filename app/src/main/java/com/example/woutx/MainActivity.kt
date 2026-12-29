package com.example.woutx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.woutx.ui.screens.ActiveWorkoutScreen
import com.example.woutx.ui.screens.ExerciseLibraryScreen
import com.example.woutx.ui.screens.HistoryScreen
import com.example.woutx.ui.screens.HomeScreen
import com.example.woutx.ui.screens.ProgressScreen
import com.example.woutx.ui.screens.RoutinesScreen
import com.example.woutx.ui.screens.SettingsScreen
import com.example.woutx.ui.theme.WOutXTheme
import com.example.woutx.ui.viewmodel.ActiveWorkoutViewModel
import com.example.woutx.ui.viewmodel.ExerciseViewModel
import com.example.woutx.ui.viewmodel.HistoryViewModel
import com.example.woutx.ui.viewmodel.ProgressViewModel
import com.example.woutx.ui.viewmodel.SettingsViewModel
import com.example.woutx.ui.viewmodel.DataManagementViewModel
import com.example.woutx.ui.viewmodel.ViewModelFactory
import com.example.woutx.data.viewmodel.TemplateViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val factory = remember { ViewModelFactory(this) }
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)
            val darkTheme by settingsViewModel.isDarkTheme.collectAsState()
            WOutXTheme(darkTheme = darkTheme ?: isSystemInDarkTheme()) {
                WOutXApp(factory, settingsViewModel)
            }
        }
    }
}

sealed class Screen(val route: String, val title: String, val icon: @Composable () -> Unit) {
    object Home : Screen("home", "Home", { Icon(Icons.Default.Home, contentDescription = "Home") })
    object Routines : Screen("routines", "Routines", { Icon(Icons.Default.List, contentDescription = "Routines") })
    object History : Screen("history", "History", { Icon(Icons.Default.CalendarMonth, contentDescription = "History") })
    object Progress : Screen("progress", "Progress", { Icon(Icons.Default.ShowChart, contentDescription = "Progress") })
    object Exercises : Screen("exercises", "Exercises", { Icon(Icons.Default.FitnessCenter, contentDescription = "Exercises") })
    object ActiveWorkout : Screen("active_workout", "Active Workout", {})
    object Settings : Screen("settings", "Settings", {})
}

@Composable
fun WOutXApp(factory: ViewModelFactory, settingsViewModel: SettingsViewModel) {
    val activeWorkoutViewModel: ActiveWorkoutViewModel = viewModel(factory = factory)
    val templateViewModel: TemplateViewModel = viewModel(factory = factory)
    val exerciseViewModel: ExerciseViewModel = viewModel(factory = factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = factory)
    val progressViewModel: ProgressViewModel = viewModel(factory = factory)
    val dataManagementViewModel: DataManagementViewModel = viewModel(factory = factory)

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavItems = listOf(
        Screen.Home,
        Screen.Routines,
        Screen.History,
        Screen.Progress,
        Screen.Exercises
    )

    val showBottomBar = currentRoute in bottomNavItems.map { it.route }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = screen.icon,
                            label = { Text(screen.title) },
                            selected = currentRoute == screen.route,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    activeWorkoutViewModel = activeWorkoutViewModel,
                    templateViewModel = templateViewModel,
                    historyViewModel = historyViewModel,
                    progressViewModel = progressViewModel,
                    settingsViewModel = settingsViewModel,
                    onNavigateToActiveWorkout = { navController.navigate(Screen.ActiveWorkout.route) },
                    onNavigateToRoutines = { navController.navigate(Screen.Routines.route) },
                    onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
                )
            }
            composable(Screen.Routines.route) {
                RoutinesScreen(
                    templateViewModel = templateViewModel,
                    activeWorkoutViewModel = activeWorkoutViewModel,
                    exerciseViewModel = exerciseViewModel,
                    onNavigateToActiveWorkout = { navController.navigate(Screen.ActiveWorkout.route) }
                )
            }
            composable(Screen.History.route) {
                HistoryScreen(
                    historyViewModel = historyViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
            composable(Screen.Progress.route) {
                ProgressScreen(
                    progressViewModel = progressViewModel,
                    exerciseViewModel = exerciseViewModel,
                    settingsViewModel = settingsViewModel
                )
            }
            composable(Screen.Exercises.route) {
                ExerciseLibraryScreen(
                    exerciseViewModel = exerciseViewModel
                )
            }
            composable(Screen.ActiveWorkout.route) {
                ActiveWorkoutScreen(
                    activeWorkoutViewModel = activeWorkoutViewModel,
                    exerciseViewModel = exerciseViewModel,
                    settingsViewModel = settingsViewModel,
                    onNavigateBack = {
                        if (!navController.popBackStack()) {
                            navController.navigate(Screen.Home.route) {
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateHome = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                            launchSingleTop = true
                        }
                    }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    settingsViewModel = settingsViewModel,
                    dataManagementViewModel = dataManagementViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
