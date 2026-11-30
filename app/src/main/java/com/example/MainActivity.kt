package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.PinLockScreen
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.StoreViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemDark) }

            MyApplicationTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val storeViewModel: StoreViewModel = viewModel()
                    MainAppContent(
                        viewModel = storeViewModel,
                        isDarkTheme = isDarkTheme,
                        onToggleDarkTheme = { isDarkTheme = it }
                    )
                }
            }
        }
    }
}

@Composable
fun MainAppContent(
    viewModel: StoreViewModel,
    isDarkTheme: Boolean,
    onToggleDarkTheme: (Boolean) -> Unit
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val isAppLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    BackHandler(enabled = currentScreen != AppScreen.HOME) {
        viewModel.navigateBack()
    }

    if (isAppLocked && settings?.isPinEnabled == true && settings?.pinCode?.isNotBlank() == true) {
        PinLockScreen(
            correctPin = settings!!.pinCode,
            onUnlocked = { viewModel.unlockApp() }
        )
    } else {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "ScreenTransition"
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(viewModel = viewModel)
                AppScreen.NEW_SALE -> NewSaleScreen(viewModel = viewModel)
                AppScreen.INVOICES -> InvoicesListScreen(viewModel = viewModel)
                AppScreen.INVOICE_DETAIL -> InvoiceDetailScreen(viewModel = viewModel)
                AppScreen.INVENTORY -> InventoryScreen(viewModel = viewModel)
                AppScreen.CUSTOMERS -> CustomersScreen(viewModel = viewModel)
                AppScreen.CUSTOMER_STATEMENT -> CustomerStatementScreen(viewModel = viewModel)
                AppScreen.DEBTS -> DebtsScreen(viewModel = viewModel)
                AppScreen.PURCHASES -> PurchasesScreen(viewModel = viewModel)
                AppScreen.RETURNS -> ReturnsScreen(viewModel = viewModel)
                AppScreen.EXPENSES -> ExpensesScreen(viewModel = viewModel)
                AppScreen.SALES_PROFIT -> SalesProfitScreen(viewModel = viewModel)
                AppScreen.REPORTS -> ReportsScreen(viewModel = viewModel)
                AppScreen.SEARCH -> GlobalSearchScreen(viewModel = viewModel)
                AppScreen.SETTINGS -> SettingsScreen(
                    viewModel = viewModel,
                    isDarkTheme = isDarkTheme,
                    onToggleDarkTheme = onToggleDarkTheme
                )
            }
        }
    }
}
