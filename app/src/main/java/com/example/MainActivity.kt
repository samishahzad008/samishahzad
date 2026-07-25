package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AppDatabase
import com.example.data.SalesRepository
import com.example.ui.components.PinLockDialog
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.*

class SalesViewModelFactory(private val repository: SalesRepository) : androidx.lifecycle.ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(MainViewModel::class.java) -> MainViewModel(repository) as T
            modelClass.isAssignableFrom(DashboardViewModel::class.java) -> DashboardViewModel(repository) as T
            modelClass.isAssignableFrom(InventoryViewModel::class.java) -> InventoryViewModel(repository) as T
            modelClass.isAssignableFrom(BillViewModel::class.java) -> BillViewModel(repository) as T
            modelClass.isAssignableFrom(ClosingSheetViewModel::class.java) -> ClosingSheetViewModel(repository) as T
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> SettingsViewModel(repository) as T
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
class MainActivity : ComponentActivity() {

    private lateinit var repository: SalesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getDatabase(applicationContext)
        repository = SalesRepository(db.productDao(), db.billDao(), db.userSettingsDao())

        setContent {
            val factory = remember(repository) { SalesViewModelFactory(repository) }
            val mainViewModel: MainViewModel = viewModel(factory = factory)
            val dashboardViewModel: DashboardViewModel = viewModel(factory = factory)
            val inventoryViewModel: InventoryViewModel = viewModel(factory = factory)
            val billViewModel: BillViewModel = viewModel(factory = factory)
            val closingSheetViewModel: ClosingSheetViewModel = viewModel(factory = factory)
            val settingsViewModel: SettingsViewModel = viewModel(factory = factory)

            val isDarkTheme by mainViewModel.isDarkTheme.collectAsState()
            val selectedTab by mainViewModel.selectedTab.collectAsState()
            val userSettings by mainViewModel.userSettings.collectAsState()
            val isUnlocked by mainViewModel.isUnlocked.collectAsState()

            val currency = userSettings?.currencySymbol ?: "Rs."
            val storeName = userSettings?.storeName ?: "Sales & Inventory"

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (!isUnlocked) {
                        PinLockDialog(
                            storeName = storeName,
                            onPinEntered = { mainViewModel.verifyPin(it) },
                            onForgotPasswordClick = {
                                mainViewModel.verifyPin(userSettings?.securityPin ?: "1234") // Unlock to let user reset
                                mainViewModel.selectTab(AppTab.SETTINGS)
                                settingsViewModel.setSecurityStep(SecurityStep.FORGOT_PASSWORD_VERIFY)
                            }
                        )
                    } else {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .imePadding(),
                            topBar = {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                                            Text(
                                                text = storeName,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 20.sp,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    letterSpacing = 0.5.sp
                                                )
                                            )
                                            Text(
                                                text = when (selectedTab) {
                                                    AppTab.DASHBOARD -> "Sales Dashboard"
                                                    AppTab.BILLS -> "Bills & Invoices"
                                                    AppTab.CLOSING -> "Daily Closing Sheet"
                                                    AppTab.INVENTORY -> "Stock & Category Folders"
                                                    AppTab.SETTINGS -> "Settings & Account"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface
                                    )
                                )
                            },
                            bottomBar = {
                                NavigationBar(
                                    windowInsets = WindowInsets.navigationBars
                                ) {
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.DASHBOARD,
                                        onClick = { mainViewModel.selectTab(AppTab.DASHBOARD) },
                                        icon = { Icon(Icons.Default.Dashboard, contentDescription = "Dashboard") },
                                        label = { Text("Dashboard") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.BILLS,
                                        onClick = { mainViewModel.selectTab(AppTab.BILLS) },
                                        icon = { Icon(Icons.Default.ReceiptLong, contentDescription = "Bills") },
                                        label = { Text("Bills") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.CLOSING,
                                        onClick = { mainViewModel.selectTab(AppTab.CLOSING) },
                                        icon = { Icon(Icons.Default.Payments, contentDescription = "Closing Sheet") },
                                        label = { Text("Closing") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.INVENTORY,
                                        onClick = { mainViewModel.selectTab(AppTab.INVENTORY) },
                                        icon = { Icon(Icons.Default.Inventory2, contentDescription = "Inventory") },
                                        label = { Text("Inventory") }
                                    )
                                    NavigationBarItem(
                                        selected = selectedTab == AppTab.SETTINGS,
                                        onClick = { mainViewModel.selectTab(AppTab.SETTINGS) },
                                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                                        label = { Text("Settings") }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (selectedTab) {
                                    AppTab.DASHBOARD -> {
                                        DashboardScreen(
                                            viewModel = dashboardViewModel,
                                            onNavigateToBills = { mainViewModel.selectTab(AppTab.BILLS) },
                                            onNavigateToInventory = { mainViewModel.selectTab(AppTab.INVENTORY) },
                                            onNavigateToClosing = { mainViewModel.selectTab(AppTab.CLOSING) }
                                        )
                                    }
                                    AppTab.BILLS -> {
                                        BillScreen(
                                            viewModel = billViewModel,
                                            currencySymbol = currency,
                                            storeName = storeName,
                                            storePhone = userSettings?.phone ?: "",
                                            storeAddress = userSettings?.address ?: ""
                                        )
                                    }
                                    AppTab.CLOSING -> {
                                        ClosingSheetScreen(
                                            viewModel = closingSheetViewModel,
                                            currencySymbol = currency
                                        )
                                    }
                                    AppTab.INVENTORY -> {
                                        InventoryScreen(
                                            viewModel = inventoryViewModel,
                                            currencySymbol = currency
                                        )
                                    }
                                    AppTab.SETTINGS -> {
                                        SettingsScreen(
                                            viewModel = settingsViewModel,
                                            isDarkTheme = isDarkTheme,
                                            onToggleTheme = { mainViewModel.toggleTheme() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
