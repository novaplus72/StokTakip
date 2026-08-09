package com.example.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.serialization.Serializable

@Serializable
object DashboardRoute

@Serializable
object InventoryListRoute

@Serializable
object SettingsRoute

@Serializable
object StatisticsRoute

@Serializable
data class AddEditProductRoute(val barcode: String? = null, val productId: Long? = null)

@Serializable
data class CameraRoute(val isScanning: Boolean)

@Composable
fun MainApp(viewModel: InventoryViewModel) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Check if bottom bar should be shown
    val showBottomBar = remember(currentDestination) {
        val routeStr = currentDestination?.route ?: ""
        routeStr.contains("DashboardRoute") ||
                routeStr.contains("InventoryListRoute") ||
                routeStr.contains("StatisticsRoute") ||
                routeStr.contains("SettingsRoute")
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    tonalElevation = 8.dp
                ) {
                    val currentRoute = currentDestination?.route ?: ""
                    
                    NavigationBarItem(
                        selected = currentRoute.contains("DashboardRoute"),
                        onClick = {
                            if (!currentRoute.contains("DashboardRoute")) {
                                navController.navigate(DashboardRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Ana Sayfa") },
                        label = { Text("Ana Sayfa") }
                    )
                    NavigationBarItem(
                        selected = currentRoute.contains("InventoryListRoute"),
                        onClick = {
                            if (!currentRoute.contains("InventoryListRoute")) {
                                navController.navigate(InventoryListRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(Icons.Default.Inventory, contentDescription = "Envanter") },
                        label = { Text("Envanter") }
                    )
                    NavigationBarItem(
                        selected = currentRoute.contains("StatisticsRoute"),
                        onClick = {
                            if (!currentRoute.contains("StatisticsRoute")) {
                                navController.navigate(StatisticsRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(Icons.Default.TrendingUp, contentDescription = "Analiz") },
                        label = { Text("Analiz") }
                    )
                    NavigationBarItem(
                        selected = currentRoute.contains("SettingsRoute"),
                        onClick = {
                            if (!currentRoute.contains("SettingsRoute")) {
                                navController.navigate(SettingsRoute) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Ayarlar") },
                        label = { Text("Ayarlar") }
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets(0)
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = DashboardRoute,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<DashboardRoute> {
                DashboardScreen(
                    viewModel = viewModel,
                    onNavigateToInventory = {
                        navController.navigate(InventoryListRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToAddProduct = { navController.navigate(AddEditProductRoute()) },
                    onNavigateToSettings = {
                        navController.navigate(SettingsRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToStatistics = {
                        navController.navigate(StatisticsRoute) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToScanner = { navController.navigate(CameraRoute(isScanning = true)) },
                    onProductClick = { productId -> navController.navigate(AddEditProductRoute(productId = productId)) }
                )
            }
            composable<InventoryListRoute> {
                InventoryListScreen(
                    viewModel = viewModel,
                    showBackArrow = false,
                    onBack = { navController.popBackStack() },
                    onProductClick = { productId -> navController.navigate(AddEditProductRoute(productId = productId)) }
                )
            }
            composable<SettingsRoute> {
                SettingsScreen(
                    viewModel = viewModel,
                    showBackArrow = false,
                    onBack = { navController.popBackStack() }
                )
            }
            composable<StatisticsRoute> {
                StatisticsScreen(
                    viewModel = viewModel,
                    showBackArrow = false,
                    onBack = { navController.popBackStack() },
                    onProductClick = { productId -> navController.navigate(AddEditProductRoute(productId = productId)) }
                )
            }
            composable<AddEditProductRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<AddEditProductRoute>()
                AddEditProductScreen(
                    viewModel = viewModel,
                    barcode = route.barcode,
                    productId = route.productId,
                    backStackEntry = backStackEntry,
                    onBack = { navController.popBackStack() },
                    onNavigateToCamera = { navController.navigate(CameraRoute(isScanning = false)) },
                    onNavigateToScanner = { navController.navigate(CameraRoute(isScanning = true)) }
                )
            }
            composable<CameraRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<CameraRoute>()
                CameraScreen(
                    mode = if (route.isScanning) CameraMode.SCAN_BARCODE else CameraMode.TAKE_PICTURE,
                    onBarcodeScanned = { barcode ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("scanned_barcode", barcode)
                        navController.popBackStack()
                    },
                    onImageCaptured = { uri ->
                        navController.previousBackStackEntry
                            ?.savedStateHandle
                            ?.set("captured_image_uri", uri.toString())
                        navController.popBackStack()
                    },
                    onCancel = { navController.popBackStack() }
                )
            }
        }
    }
}

