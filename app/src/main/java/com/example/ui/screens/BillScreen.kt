package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import com.example.data.BillWithItems
import com.example.data.Product
import com.example.ui.components.DateFilterChips
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.BillViewModel
import com.example.utils.DateUtils
import com.example.utils.PrintUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillScreen(
    viewModel: BillViewModel,
    currencySymbol: String,
    storeName: String,
    storePhone: String,
    storeAddress: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedDateFilter by viewModel.selectedDateFilter.collectAsState()
    val billsWithItems by viewModel.filteredBillsWithItems.collectAsState()

    var showCreateBillDialog by remember { mutableStateOf(false) }
    var selectedInvoiceForPreview by remember { mutableStateOf<BillWithItems?>(null) }
    var deletingInvoice by remember { mutableStateOf<BillWithItems?>(null) }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    viewModel.clearDraft()
                    showCreateBillDialog = true
                },
                icon = { Icon(Icons.Default.Add, contentDescription = "Create Bill") },
                text = { Text("Enter New Bill") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search by Invoice #, Customer name, or Phone...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Date Filter Bar
            Column {
                Text(
                    text = "Filter Bills by Date:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DateFilterChips(
                    selectedFilter = selectedDateFilter,
                    onFilterSelected = { filter ->
                        viewModel.setDateFilter(filter)
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bills List
            if (billsWithItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No bills found in selected date range",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap '+ Enter New Bill' to generate an invoice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(billsWithItems, key = { it.bill.id }) { item ->
                        BillListItemCard(
                            billWithItems = item,
                            currencySymbol = currencySymbol,
                            onClick = { selectedInvoiceForPreview = item },
                            onPrint = {
                                PrintUtils.printBill(
                                    context = context,
                                    billWithItems = item,
                                    currencySymbol = currencySymbol,
                                    storeName = storeName,
                                    storePhone = storePhone,
                                    storeAddress = storeAddress
                                )
                            },
                            onDelete = { deletingInvoice = item }
                        )
                    }
                }
            }
        }
    }

    // Create New Bill Dialog
    if (showCreateBillDialog) {
        CreateBillDialog(
            viewModel = viewModel,
            currencySymbol = currencySymbol,
            onDismiss = { showCreateBillDialog = false },
            onBillCreated = { createdBill ->
                showCreateBillDialog = false
                selectedInvoiceForPreview = createdBill
            }
        )
    }

    // Invoice View / Print Dialog
    if (selectedInvoiceForPreview != null) {
        InvoicePreviewDialog(
            billWithItems = selectedInvoiceForPreview!!,
            currencySymbol = currencySymbol,
            storeName = storeName,
            storePhone = storePhone,
            storeAddress = storeAddress,
            onDismiss = { selectedInvoiceForPreview = null }
        )
    }

    // Delete Confirmation
    if (deletingInvoice != null) {
        AlertDialog(
            onDismissRequest = { deletingInvoice = null },
            title = { Text("Delete Bill?") },
            text = { Text("Deleting bill '${deletingInvoice?.bill?.billNumber}' will restore the item quantities back into inventory stock.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingInvoice?.let { viewModel.deleteBill(it) }
                        deletingInvoice = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete & Restore Stock")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingInvoice = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun BillListItemCard(
    billWithItems: BillWithItems,
    currencySymbol: String,
    onClick: () -> Unit,
    onPrint: () -> Unit,
    onDelete: () -> Unit
) {
    val b = billWithItems.bill

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = b.billNumber,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = DateUtils.formatDateTime(b.dateTimestamp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = EmeraldSuccess.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = b.paymentMode,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    IconButton(onClick = onPrint, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = "Print Bill",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete Bill",
                            tint = RoseError.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Customer: ${b.customerName}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        text = "${billWithItems.items.sumOf { it.quantity }} Items",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    text = "$currencySymbol ${String.format("%.2f", b.grandTotal)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun CreateBillDialog(
    viewModel: BillViewModel,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onBillCreated: (BillWithItems) -> Unit
) {
    val availableProducts by viewModel.availableProducts.collectAsState()
    val customBillNumber by viewModel.customBillNumber.collectAsState()
    val customerName by viewModel.customerName.collectAsState()
    val customerPhone by viewModel.customerPhone.collectAsState()
    val taxPercentage by viewModel.taxPercentage.collectAsState()
    val discountAmount by viewModel.discountAmount.collectAsState()
    val paymentMode by viewModel.paymentMode.collectAsState()
    val draftItems by viewModel.draftItems.collectAsState()
    val subtotal by viewModel.subtotal.collectAsState()
    val grandTotal by viewModel.grandTotal.collectAsState()

    var showProductPicker by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Enter New Bill / Invoice",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Invoice / Bill Number & Customer info
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Bill / Invoice Details", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = customBillNumber,
                                        onValueChange = { viewModel.setCustomBillNumber(it) },
                                        label = { Text("Invoice / Bill Number *") },
                                        leadingIcon = { Icon(Icons.Default.Receipt, contentDescription = null) },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { viewModel.setCustomBillNumber("INV-${System.currentTimeMillis().toString().takeLast(6)}") },
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = "Auto Generate")
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = customerName,
                                        onValueChange = { viewModel.updateCustomerDetails(it, customerPhone) },
                                        label = { Text("Customer Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = customerPhone,
                                        onValueChange = { viewModel.updateCustomerDetails(customerName, it) },
                                        label = { Text("Phone Number") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    // Add item button
                    item {
                        Button(
                            onClick = { showProductPicker = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("+ Select Product from Stock")
                        }
                    }

                    // Selected items list
                    if (draftItems.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No products added to bill yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(draftItems) { item ->
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.product.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                        Text(
                                            "$currencySymbol ${item.product.salePrice} x ${item.quantity} = $currencySymbol ${String.format("%.2f", item.totalPrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { viewModel.updateDraftItemQuantity(item.product.id, -1) }) {
                                            Icon(Icons.Default.Remove, contentDescription = null)
                                        }
                                        Text(
                                            "${item.quantity}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        IconButton(
                                            onClick = { viewModel.updateDraftItemQuantity(item.product.id, 1) },
                                            enabled = item.quantity < item.product.stockQuantity
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Calculation & Payment
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Billing Summary", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = taxPercentage,
                                        onValueChange = { viewModel.updateTaxAndDiscount(it, discountAmount) },
                                        label = { Text("Tax %") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = discountAmount,
                                        onValueChange = { viewModel.updateTaxAndDiscount(taxPercentage, it) },
                                        label = { Text("Discount Amount") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Text("Payment Method:", style = MaterialTheme.typography.labelSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("Cash", "Card", "Online/UPI").forEach { mode ->
                                        FilterChip(
                                            selected = paymentMode == mode,
                                            onClick = { viewModel.setPaymentMode(mode) },
                                            label = { Text(mode) }
                                        )
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Subtotal:", style = MaterialTheme.typography.bodyMedium)
                                    Text("$currencySymbol ${String.format("%.2f", subtotal)}", style = MaterialTheme.typography.bodyMedium)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Grand Total:", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(
                                        "$currencySymbol ${String.format("%.2f", grandTotal)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = {
                        viewModel.saveBill(onBillCreated)
                    },
                    enabled = draftItems.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save & Generate Invoice")
                }
            }
        }
    }

    // Product Picker Dialog
    if (showProductPicker) {
        ProductPickerDialog(
            products = availableProducts,
            currencySymbol = currencySymbol,
            onDismiss = { showProductPicker = false },
            onProductSelect = { p ->
                viewModel.addProductToDraft(p)
                showProductPicker = false
            }
        )
    }
}

@Composable
fun ProductPickerDialog(
    products: List<Product>,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onProductSelect: (Product) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = products.filter {
        it.name.contains(search, ignoreCase = true) || it.sku.contains(search, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Product from Stock") },
        text = {
            Column(modifier = Modifier.height(350.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Search product...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered) { p ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = p.stockQuantity > 0) { onProductSelect(p) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(p.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("Stock: ${p.stockQuantity} ${p.unit}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    "$currencySymbol ${p.salePrice}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun InvoicePreviewDialog(
    billWithItems: BillWithItems,
    currencySymbol: String,
    storeName: String,
    storePhone: String,
    storeAddress: String,
    onDismiss: () -> Unit
) {
    val b = billWithItems.bill

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                // Header
                Text(
                    text = storeName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "$storeAddress • Ph: $storePhone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Bill No: ${b.billNumber}", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Customer: ${b.customerName}", style = MaterialTheme.typography.bodySmall)
                        if (b.customerPhone.isNotBlank()) {
                            Text("Ph: ${b.customerPhone}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Date: ${DateUtils.formatDate(b.dateTimestamp)}", style = MaterialTheme.typography.bodySmall)
                        Text("Mode: ${b.paymentMode}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Itemized table header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(8.dp)
                ) {
                    Text("Item", modifier = Modifier.weight(2f), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                    Text("Qty", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center)
                    Text("Rate", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.End)
                    Text("Total", modifier = Modifier.weight(1f), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.End)
                }

                billWithItems.items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 8.dp)
                    ) {
                        Text(item.productName, modifier = Modifier.weight(2f), style = MaterialTheme.typography.bodySmall)
                        Text("${item.quantity}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                        Text("$currencySymbol${item.unitPrice}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                        Text("$currencySymbol${item.totalPrice}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal:", style = MaterialTheme.typography.bodyMedium)
                    Text("$currencySymbol ${String.format("%.2f", b.subtotal)}", style = MaterialTheme.typography.bodyMedium)
                }

                if (b.taxAmount > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tax (${b.taxPercentage}%):", style = MaterialTheme.typography.bodySmall)
                        Text("$currencySymbol ${String.format("%.2f", b.taxAmount)}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                if (b.discountAmount > 0) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Discount:", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                        Text("-$currencySymbol ${String.format("%.2f", b.discountAmount)}", style = MaterialTheme.typography.bodySmall, color = EmeraldSuccess)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Grand Total:", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "$currencySymbol ${String.format("%.2f", b.grandTotal)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, EmeraldSuccess, RoundedCornerShape(8.dp))
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("PAID - THANK YOU FOR YOUR BUSINESS!", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = EmeraldSuccess)
                }

                Spacer(modifier = Modifier.height(16.dp))

                val context = LocalContext.current

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Close")
                    }

                    Button(
                        onClick = {
                            PrintUtils.printBill(
                                context = context,
                                billWithItems = billWithItems,
                                currencySymbol = currencySymbol,
                                storeName = storeName,
                                storePhone = storePhone,
                                storeAddress = storeAddress
                            )
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Print,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print Bill")
                    }
                }
            }
        }
    }
}
