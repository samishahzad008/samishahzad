package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.viewmodel.ClosingSheetViewModel
import com.example.ui.viewmodel.FinanceViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    closingSheetViewModel: ClosingSheetViewModel,
    financeViewModel: FinanceViewModel,
    currencySymbol: String
) {
    var selectedTabIndex by remember { mutableStateOf(0) }
    val tabs = listOf("Closing (Roznamcha)", "Ledger (Parties)", "Expenses")

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTabIndex) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTabIndex == index,
                    onClick = { selectedTabIndex = index },
                    text = { Text(title) }
                )
            }
        }

        when (selectedTabIndex) {
            0 -> ClosingSheetScreen(
                viewModel = closingSheetViewModel,
                currencySymbol = currencySymbol
            )
            1 -> LedgerScreen(
                viewModel = financeViewModel,
                currencySymbol = currencySymbol
            )
            2 -> ExpenseScreen(
                viewModel = financeViewModel,
                currencySymbol = currencySymbol
            )
        }
    }
}
