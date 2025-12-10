package com.meuapp.autoreply.ui.main

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.meuapp.autoreply.service.ForegroundService
import com.meuapp.autoreply.ui.history.HistoryScreen
import com.meuapp.autoreply.ui.rules.CreateRuleScreen
import com.meuapp.autoreply.ui.rules.RulesListScreen
import com.meuapp.autoreply.ui.settings.SettingsScreen
import com.meuapp.autoreply.ui.theme.AutoReplyTheme
import com.meuapp.autoreply.util.NotificationHelper
import com.meuapp.autoreply.util.PreferencesManager

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startServiceIfEnabled()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Create notification channel
        NotificationHelper.createNotificationChannel(this)

        // Request notification permission for Android 13+
        requestNotificationPermission()

        // Start service if bot was enabled
        startServiceIfEnabled()

        setContent {
            AutoReplyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppNavigation()
                }
            }
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            when {
                ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED -> {
                    // Permission already granted
                }
                else -> {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    private fun startServiceIfEnabled() {
        val prefs = PreferencesManager.getInstance(this)
        if (prefs.isBotEnabled()) {
            ForegroundService.start(this)
        }
    }
}

sealed class Screen(val route: String) {
    object Main : Screen("main")
    object RulesList : Screen("rules")
    object CreateRule : Screen("create_rule?ruleId={ruleId}") {
        fun createRoute(ruleId: Long? = null) = "create_rule?ruleId=${ruleId ?: -1}"
    }
    object History : Screen("history")
    object Settings : Screen("settings")
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Main.route
    ) {
        composable(Screen.Main.route) {
            MainScreen(
                onNavigateToRules = { navController.navigate(Screen.RulesList.route) },
                onNavigateToHistory = { navController.navigate(Screen.History.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        composable(Screen.RulesList.route) {
            RulesListScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToCreate = { navController.navigate(Screen.CreateRule.createRoute()) },
                onNavigateToEdit = { ruleId ->
                    navController.navigate(Screen.CreateRule.createRoute(ruleId))
                }
            )
        }

        composable(
            route = Screen.CreateRule.route,
            arguments = listOf(
                navArgument("ruleId") {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val ruleId = backStackEntry.arguments?.getLong("ruleId")?.takeIf { it > 0 }
            CreateRuleScreen(
                ruleId = ruleId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.History.route) {
            HistoryScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Settings.route) {
            SettingsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
