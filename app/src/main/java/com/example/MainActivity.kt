package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.model.StockAlertLevel
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.stringsFor
import com.example.ui.screens.CustomerBillingScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SellingManagementScreen
import com.example.ui.screens.StockManagementScreen
import com.example.ui.theme.EmeraldLightTint
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.NavyHeader
import com.example.ui.theme.StockBillingTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.util.formatInr
import com.example.util.formatNumber

private enum class AppDestination(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    STOCK("stock", Icons.Rounded.Inventory2, Icons.Outlined.Inventory2),
    SELLING("selling", Icons.Rounded.TrendingUp, Icons.Outlined.TrendingUp),
    BILLING("billing", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    REPORTS("reports", Icons.Rounded.Assessment, Icons.Outlined.Assessment)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StockBillingTheme {
                StockBillingApp()
            }
        }
    }
}

@Composable
fun StockBillingApp(mainViewModel: MainViewModel = viewModel()) {
    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { stringsFor(uiState.language) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var showAlertsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearSnackbar()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    CompositionLocalProvider(LocalAppLanguage provides uiState.language) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useNavRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val label = when (dest) {
                                    AppDestination.HOME -> strings.navHome
                                    AppDestination.STOCK -> strings.navStock
                                    AppDestination.SELLING -> strings.navSelling
                                    AppDestination.BILLING -> strings.navBilling
                                    AppDestination.REPORTS -> strings.navReports
                                }
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldLightTint,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            AppDestination.entries.forEach { dest ->
                                val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                val label = when (dest) {
                                    AppDestination.HOME -> strings.navHome
                                    AppDestination.STOCK -> strings.navStock
                                    AppDestination.SELLING -> strings.navSelling
                                    AppDestination.BILLING -> strings.navBilling
                                    AppDestination.REPORTS -> strings.navReports
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = EmeraldPrimary,
                                        selectedTextColor = EmeraldPrimary,
                                        indicatorColor = EmeraldLightTint
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.HOME.route,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 900.dp)
                        ) {
                            composable(AppDestination.HOME.route) {
                                HomeDashboardScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onToggleLanguage = mainViewModel::toggleLanguage,
                                    onNavigateToStock = { navigateToTab(AppDestination.STOCK.route) },
                                    onNavigateToSelling = { navigateToTab(AppDestination.SELLING.route) },
                                    onNavigateToBilling = { navigateToTab(AppDestination.BILLING.route) },
                                    onNavigateToReports = { navigateToTab(AppDestination.REPORTS.route) },
                                    onAlertClick = { showAlertsDialog = true }
                                )
                            }
                            composable(AppDestination.STOCK.route) {
                                StockManagementScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onToggleLanguage = mainViewModel::toggleLanguage,
                                    onAddNewStock = mainViewModel::addNewStock,
                                    onUpdatePreviousStock = mainViewModel::updatePreviousStock
                                )
                            }
                            composable(AppDestination.SELLING.route) {
                                SellingManagementScreen(
                                    uiState = uiState,
                                    onToggleLanguage = mainViewModel::toggleLanguage,
                                    onAddSale = mainViewModel::addSaleEntry,
                                    onUpdateSale = mainViewModel::updateSaleEntry,
                                    onDeleteSale = mainViewModel::deleteSaleEntry,
                                    onAddMortality = mainViewModel::addMortality
                                )
                            }
                            composable(AppDestination.BILLING.route) {
                                CustomerBillingScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onToggleLanguage = mainViewModel::toggleLanguage,
                                    onSelectCustomer = mainViewModel::selectCustomer,
                                    onAddCustomer = mainViewModel::addCustomer,
                                    onGenerateBillAndPdf = { customerId, qty, rate, payment, method, note ->
                                        mainViewModel.generateBillAndPdf(
                                            context = context,
                                            customerId = customerId,
                                            quantity = qty,
                                            rate = rate,
                                            paymentReceived = payment,
                                            paymentMethod = method,
                                            note = note
                                        )
                                    },
                                    onRecordPayment = mainViewModel::recordPayment,
                                    onViewInvoicePdf = { invoice ->
                                        mainViewModel.openOrGeneratePdfPreview(context, invoice)
                                    },
                                    onClosePdfPreview = mainViewModel::closePdfPreview
                                )
                            }
                            composable(AppDestination.REPORTS.route) {
                                ReportsScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onToggleLanguage = mainViewModel::toggleLanguage,
                                    onSelectDateFilter = mainViewModel::selectDateFilter,
                                    onSelectReportCategory = mainViewModel::selectReportCategory
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAlertsDialog) {
        val summary = uiState.snapshot.stockSummary
        val alertText = when (summary.alertLevel) {
            StockAlertLevel.HEALTHY -> strings.stockHealthyMsg
            StockAlertLevel.LOW -> strings.stockLowWarningMsg
            StockAlertLevel.CRITICAL -> strings.stockCriticalWarningMsg
        }
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            title = { Text(strings.stockStatus, color = NavyHeader) },
            text = {
                Column {
                    Text(
                        text = "• $alertText (${formatNumber(summary.remainingStock)} / ${formatNumber(summary.capacityTarget)} ${strings.birdsUnit})",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "• ${strings.totalUdhaari}: ${formatInr(uiState.snapshot.totalUdhaari)}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }
}
