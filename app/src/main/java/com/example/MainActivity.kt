package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.ChargerRepository
import com.example.service.ChargingTrackerService
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.ChargerViewModel
import com.example.viewmodel.ChargerViewModelFactory

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: ChargerViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core MVVM Database and Repository initializations
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ChargerRepository(database.chargingDao())
        val factory = ChargerViewModelFactory(repository, application)
        viewModel = ViewModelProvider(this, factory)[ChargerViewModel::class.java]

        // Start Foreground Service tracking automatically
        startTrackingService()

        // Ask for permissions
        requestRuntimePermissions()

        setContent {
            val userSettings by viewModel.settings.collectAsState()
            
            // Manage dynamic Dark Mode state based on UserSettings preferences
            val darkTheme = when (userSettings.themeMode) {
                "Dark" -> true
                "Light" -> false
                else -> isSystemInDarkTheme()
            }

            MyApplicationTheme(darkTheme = darkTheme) {
                var showSplash by remember { mutableStateOf(true) }

                Crossfade(targetState = showSplash, label = "splash_fade") { isSplash ->
                    if (isSplash) {
                        SplashScreen(onSplashFinished = { showSplash = false })
                    } else {
                        MainLayoutContainer(viewModel = viewModel)
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        startTrackingService()
    }

    private fun startTrackingService() {
        try {
            val serviceIntent = Intent(this, ChargingTrackerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun requestRuntimePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(
                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                101
            )
        }
    }
}

// Navigation Tabs Setup
enum class TabDestination(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    Dashboard("Dashboard", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_tab_dashboard"),
    History("History", Icons.Filled.History, Icons.Outlined.History, "nav_tab_history"),
    Statistics("Statistics", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_tab_statistics"),
    Settings("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_tab_settings")
}

@Composable
fun MainLayoutContainer(viewModel: ChargerViewModel) {
    var activeTab by remember { mutableStateOf(TabDestination.Dashboard) }

    Scaffold(
        modifier = Modifier.fillMaxSize().testTag("main_layout_scaffold"),
        bottomBar = {
            NavigationBar(
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).testTag("bottom_nav_bar"),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp
            ) {
                TabDestination.values().forEach { tab ->
                    val isSelected = activeTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { activeTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title,
                                modifier = Modifier.size(24.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                color = if (isSelected) Color(0xFFD32F2F) else Color.Gray,
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color(0xFFD32F2F),
                            unselectedIconColor = Color.Gray,
                            indicatorColor = Color(0xFFFFCDD2).copy(alpha = 0.4f)
                        ),
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (activeTab) {
                TabDestination.Dashboard -> DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToHistory = { activeTab = TabDestination.History }
                )
                TabDestination.History -> HistoryScreen(viewModel = viewModel)
                TabDestination.Statistics -> StatisticsScreen(viewModel = viewModel)
                TabDestination.Settings -> SettingsScreen(viewModel = viewModel)
            }
        }
    }
}
