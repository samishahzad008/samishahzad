package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.DateFilterChips
import com.example.ui.components.SalesBarChart
import com.example.ui.components.StatCard
import com.example.ui.theme.GoldYellowPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.DashboardViewModel
import com.example.utils.DateUtils

import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.LocalContext
import com.example.data.BillWithItems
import com.example.ui.viewmodel.TopSellingItem
import com.example.utils.PrintUtils

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onNavigateToBills: () -> Unit,
    onNavigateToInventory: () -> Unit,
    onNavigateToClosing: () -> Unit,
    onNavigateToSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val settings by viewModel.userSettings.collectAsState()
    val currency = settings?.currencySymbol ?: "Rs."

    var showTotalSalesDetail by remember { mutableStateOf(false) }
    var showTotalProfitDetail by remember { mutableStateOf(false) }
    var showMonthlySaleDetail by remember { mutableStateOf(false) }
    var showInvoicesDetail by remember { mutableStateOf(false) }
    var showStockQuantityDetail by remember { mutableStateOf(false) }
    var selectedTopItem by remember { mutableStateOf<TopSellingItem?>(null) }
    var selectedRecentBill by remember { mutableStateOf<BillWithItems?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 24.dp)
    ) {
        // 1. Company / Store Name Header Card
        item {
            ElevatedCard(
                onClick = onNavigateToSettings,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = settings?.storeName ?: "Company Name",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "👤 Owner: ${settings?.ownerName ?: "Store Manager"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "Manage",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. TOTAL SALE (Featured Card)
        item {
            ElevatedCard(
                onClick = { showTotalSalesDetail = true },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "TOTAL SALE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                ),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = uiState.selectedFilter.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "$currency ${String.format("%.2f", uiState.totalRevenue)}",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 32.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Tap to view total breakdown & orders",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
            }
        }

        // 3. Row 1: TOTAL PROFIT & MONTHLY SALE
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatCard(
                    title = "TOTAL PROFIT",
                    value = "$currency ${String.format("%.2f", uiState.totalProfit)}",
                    subtitle = "Estimated Net",
                    icon = Icons.Default.AttachMoney,
                    iconBgColor = EmeraldSuccess.copy(alpha = 0.2f),
                    iconTintColor = EmeraldSuccess,
                    onClick = { showTotalProfitDetail = true },
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "MONTHLY SALE",
                    value = "$currency ${String.format("%.2f", uiState.monthlySale)}",
                    subtitle = "This Month",
                    icon = Icons.Default.CalendarToday,
                    iconBgColor = GoldYellowPrimary.copy(alpha = 0.2f),
                    iconTintColor = GoldYellowPrimary,
                    onClick = { showMonthlySaleDetail = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 4. Row 2: TOTAL INVOICE & ALL STOCK QUANTITY
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                StatCard(
                    title = "TOTAL INVOICE",
                    value = "${uiState.totalBillsCount} Orders",
                    subtitle = "${uiState.totalItemsSold} Items Sold",
                    icon = Icons.Default.ReceiptLong,
                    iconBgColor = MaterialTheme.colorScheme.secondaryContainer,
                    iconTintColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { showInvoicesDetail = true },
                    modifier = Modifier.weight(1f)
                )

                StatCard(
                    title = "ALL STOCK QUANTITY",
                    value = "${uiState.totalStockQuantity} Pcs",
                    subtitle = "Val: $currency ${String.format("%.0f", uiState.stockValue)}",
                    icon = Icons.Default.Inventory2,
                    iconBgColor = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTintColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = { showStockQuantityDetail = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. SALE GRAPH (Sales Analytics Chart)
        item {
            ElevatedCard(
                onClick = { showTotalSalesDetail = true },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "SALE GRAPH",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = "Sales revenue trend visualization",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Details",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Date Filter Chips
                    DateFilterChips(
                        selectedFilter = uiState.selectedFilter,
                        onFilterSelected = { filter ->
                            viewModel.setDateFilter(filter)
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    SalesBarChart(
                        points = uiState.graphPoints,
                        currencySymbol = currency
                    )
                }
            }
        }

        // 6. Top Selling Items Section
        if (uiState.topSellingItems.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Top Selling Products",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        uiState.topSellingItems.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedTopItem = item }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "#${index + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.productName,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        text = "Qty Sold: ${item.totalQuantity}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "$currency ${String.format("%.0f", item.totalRevenue)}",
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = "Details",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (index < uiState.topSellingItems.size - 1) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 2.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Recent Invoices
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Invoices",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                TextButton(onClick = onNavigateToBills) {
                    Text("View All")
                }
            }
        }

        if (uiState.recentBills.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No invoices found in this period.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(uiState.recentBills) { billWithItems ->
                Card(
                    onClick = { selectedRecentBill = billWithItems },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldSuccess.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Receipt,
                                    contentDescription = null,
                                    tint = EmeraldSuccess
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = billWithItems.bill.billNumber,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "${billWithItems.bill.customerName} • ${DateUtils.formatDateTime(billWithItems.bill.dateTimestamp)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "$currency ${String.format("%.0f", billWithItems.bill.grandTotal)}",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "View",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // --- DETAIL DIALOGS / POPUPS FOR ALL DASHBOARD OPTIONS ---

    // 1. Total Sales Breakdown Dialog
    if (showTotalSalesDetail) {
        AlertDialog(
            onDismissRequest = { showTotalSalesDetail = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.TrendingUp,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Total Sales Summary",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Period: ${uiState.selectedFilter.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Revenue:", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "$currency ${String.format("%.2f", uiState.totalRevenue)}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldSuccess)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Orders / Bills Created:", style = MaterialTheme.typography.bodyMedium)
                                Text("${uiState.totalBillsCount}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Items Sold:", style = MaterialTheme.typography.bodyMedium)
                                Text("${uiState.totalItemsSold} units", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Avg Sale / Order:", style = MaterialTheme.typography.bodyMedium)
                                val avg = if (uiState.totalBillsCount > 0) uiState.totalRevenue / uiState.totalBillsCount else 0.0
                                Text("$currency ${String.format("%.2f", avg)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showTotalSalesDetail = false
                        onNavigateToBills()
                    }
                ) {
                    Text("View All Bills & Invoices")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTotalSalesDetail = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 2. Total Profit Dialog
    if (showTotalProfitDetail) {
        AlertDialog(
            onDismissRequest = { showTotalProfitDetail = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.AttachMoney,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Total Profit Breakdown",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Period: ${uiState.selectedFilter.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSuccess.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Net Profit (Est.)",
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$currency ${String.format("%.2f", uiState.totalProfit)}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = EmeraldSuccess
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Gross Sales Revenue:", style = MaterialTheme.typography.bodyMedium)
                        Text("$currency ${String.format("%.2f", uiState.totalRevenue)}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    }

                    Text(
                        text = "Profit is calculated per item from selling price minus purchase/cost price.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showTotalProfitDetail = false }) {
                    Text("OK")
                }
            }
        )
    }

    // 3. Monthly Sale Dialog
    if (showMonthlySaleDetail) {
        AlertDialog(
            onDismissRequest = { showMonthlySaleDetail = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = null,
                    tint = GoldYellowPrimary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Monthly Sales Summary",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = GoldYellowPrimary.copy(alpha = 0.15f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Current Month Total Sales",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$currency ${String.format("%.2f", uiState.monthlySale)}",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Text(
                        text = "Includes all completed bills and orders recorded since 1st of this month.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMonthlySaleDetail = false
                        onNavigateToBills()
                    }
                ) {
                    Text("View Invoices")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMonthlySaleDetail = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 4. Invoices Dialog
    if (showInvoicesDetail) {
        AlertDialog(
            onDismissRequest = { showInvoicesDetail = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Invoices Summary",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Bills Generated:", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.totalBillsCount}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Quantity Sold:", style = MaterialTheme.typography.bodyMedium)
                        Text("${uiState.totalItemsSold} Pcs", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showInvoicesDetail = false
                        onNavigateToBills()
                    }
                ) {
                    Text("Go to Bills & Create New")
                }
            },
            dismissButton = {
                TextButton(onClick = { showInvoicesDetail = false }) {
                    Text("Close")
                }
            }
        )
    }

    // 5. Stock Quantity Dialog
    if (showStockQuantityDetail) {
        AlertDialog(
            onDismissRequest = { showStockQuantityDetail = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Inventory2,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Inventory Stock Overview",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Total Available Quantity",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${uiState.totalStockQuantity} Units",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Stock Value:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "$currency ${String.format("%.2f", uiState.stockValue)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Low Stock Items:", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "${uiState.lowStockCount}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (uiState.lowStockCount > 0) RoseError else EmeraldSuccess
                            )
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showStockQuantityDetail = false
                        onNavigateToInventory()
                    }
                ) {
                    Text("Open Inventory")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStockQuantityDetail = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Selected Top Item Detail Dialog
    selectedTopItem?.let { topItem ->
        AlertDialog(
            onDismissRequest = { selectedTopItem = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Star,
                    contentDescription = null,
                    tint = GoldYellowPrimary,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = topItem.productName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Units Sold:", style = MaterialTheme.typography.bodyMedium)
                                Text("${topItem.totalQuantity}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Total Revenue Generated:", style = MaterialTheme.typography.bodyMedium)
                                Text("$currency ${String.format("%.2f", topItem.totalRevenue)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedTopItem = null
                        onNavigateToInventory()
                    }
                ) {
                    Text("View Item in Inventory")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedTopItem = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Selected Recent Bill Quick Summary Dialog
    selectedRecentBill?.let { billWithItems ->
        AlertDialog(
            onDismissRequest = { selectedRecentBill = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Receipt,
                    contentDescription = null,
                    tint = EmeraldSuccess,
                    modifier = Modifier.size(32.dp)
                )
            },
            title = {
                Text(
                    text = "Invoice ${billWithItems.bill.billNumber}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Customer:", style = MaterialTheme.typography.bodyMedium)
                        Text(billWithItems.bill.customerName, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Date & Time:", style = MaterialTheme.typography.bodySmall)
                        Text(DateUtils.formatDateTime(billWithItems.bill.dateTimestamp), style = MaterialTheme.typography.bodySmall)
                    }
                    HorizontalDivider()
                    Text("Purchased Items (${billWithItems.items.size}):", style = MaterialTheme.typography.labelMedium)
                    billWithItems.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.productName} (x${item.quantity})", style = MaterialTheme.typography.bodySmall)
                            Text("$currency ${String.format("%.0f", item.totalPrice)}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Grand Total:", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("$currency ${String.format("%.2f", billWithItems.bill.grandTotal)}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = EmeraldSuccess))
                    }
                }
            },
            confirmButton = {
                val context = LocalContext.current
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            PrintUtils.printBill(
                                context = context,
                                billWithItems = billWithItems,
                                currencySymbol = currency,
                                storeName = settings?.storeName ?: "POS Store",
                                storePhone = settings?.phone ?: "",
                                storeAddress = settings?.address ?: ""
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Print",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print")
                    }
                    Button(
                        onClick = {
                            selectedRecentBill = null
                            onNavigateToBills()
                        }
                    ) {
                        Text("Full Invoice")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedRecentBill = null }) {
                    Text("Close")
                }
            }
        )
    }
}
