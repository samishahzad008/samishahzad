package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Product
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.InventoryViewModel
import com.example.ui.viewmodel.StockFilterOption

val PRESET_CATEGORIES = listOf(
    "Beverages", "Grocery", "Dairy", "Bakery", "Snacks", "Household", "Cosmetics", "Electronics", "General"
)

fun getCategoryIcon(category: String): ImageVector {
    return when (category.lowercase()) {
        "beverages" -> Icons.Default.LocalBar
        "grocery" -> Icons.Default.ShoppingCart
        "dairy" -> Icons.Default.WaterDrop
        "bakery" -> Icons.Default.BakeryDining
        "snacks" -> Icons.Default.Fastfood
        "household" -> Icons.Default.Home
        "cosmetics" -> Icons.Default.CleanHands
        "electronics" -> Icons.Default.ElectricalServices
        else -> Icons.Default.Folder
    }
}

fun getCategoryEmoji(category: String): String {
    return when (category.lowercase()) {
        "beverages" -> "🧃"
        "grocery" -> "🛒"
        "dairy" -> "🥛"
        "bakery" -> "🍞"
        "snacks" -> "🍿"
        "household" -> "🧹"
        "cosmetics" -> "💄"
        "electronics" -> "🔌"
        else -> "📦"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    viewModel: InventoryViewModel,
    currencySymbol: String,
    modifier: Modifier = Modifier
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val selectedFilterOption by viewModel.selectedFilterOption.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val filteredProducts by viewModel.filteredProducts.collectAsState()
    val lowStockCount by viewModel.lowStockCount.collectAsState()

    // All products without filter for folder stats calculation
    val allProductsState = viewModel.filteredProducts.collectAsState(initial = emptyList())

    var isFolderViewMode by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showBulkPasteDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var deletingProduct by remember { mutableStateOf<Product?>(null) }

    // Combine distinct categories from DB + standard presets
    val allCategoryFolders = remember(categories) {
        (categories.filter { it != "All" } + PRESET_CATEGORIES).distinct().sorted()
    }

    Scaffold(
        modifier = modifier,
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FloatingActionButton(
                    onClick = { showBulkPasteDialog = true },
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = "Bulk Paste")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Bulk Paste",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                ExtendedFloatingActionButton(
                    onClick = {
                        editingProduct = null
                        showAddDialog = true
                    },
                    icon = { Icon(Icons.Default.Add, contentDescription = "Add Product") },
                    text = {
                        Text(
                            if (selectedCategory != "All") "Add to $selectedCategory" else "Add Item"
                        )
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Mode Toggle: [ 📁 Category Folders ] | [ 📋 All Items List ]
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth()
            ) {
                SegmentedButton(
                    selected = isFolderViewMode && selectedCategory == "All",
                    onClick = {
                        isFolderViewMode = true
                        viewModel.onCategorySelected("All")
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) {
                    Icon(
                        Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Category Folders")
                }

                SegmentedButton(
                    selected = !isFolderViewMode || selectedCategory != "All",
                    onClick = {
                        isFolderViewMode = false
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) {
                    Icon(
                        Icons.Default.List,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("All Stock Items")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search stock items or SKU...") },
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

            Spacer(modifier = Modifier.height(10.dp))

            // Active Category Folder Banner or Category Filter Chips
            if (selectedCategory != "All") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(getCategoryEmoji(selectedCategory), fontSize = 22.sp)
                            Column {
                                Text(
                                    text = "$selectedCategory Folder",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${filteredProducts.size} Products inside folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        TextButton(
                            onClick = { viewModel.onCategorySelected("All") },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("All Folders")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                // Category Chips Row
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "All",
                            onClick = { viewModel.onCategorySelected("All") },
                            label = { Text("📁 All Folders") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }

                    items(allCategoryFolders) { cat ->
                        val isSelected = cat == selectedCategory
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                viewModel.onCategorySelected(cat)
                                isFolderViewMode = false
                            },
                            label = { Text("${getCategoryEmoji(cat)} $cat") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Stock Status Filter Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StockFilterOption.entries.forEach { option ->
                    val isSelected = option == selectedFilterOption
                    val labelText = when (option) {
                        StockFilterOption.ALL -> "All"
                        StockFilterOption.IN_STOCK -> "In Stock"
                        StockFilterOption.LOW_STOCK -> "Low Stock ($lowStockCount)"
                        StockFilterOption.OUT_OF_STOCK -> "Out of Stock"
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.onFilterOptionSelected(option) },
                        label = { Text(labelText, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (option == StockFilterOption.LOW_STOCK) RoseError.copy(alpha = 0.25f) else MaterialTheme.colorScheme.secondaryContainer
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // RENDER CATEGORY FOLDERS VIEW OR PRODUCT LIST VIEW
            if (isFolderViewMode && selectedCategory == "All" && searchQuery.isBlank()) {
                // CATEGORY FOLDER CARDS GRID
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category Folders (${allCategoryFolders.size})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Tap folder to view items",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    items(allCategoryFolders) { folderCat ->
                        val folderProducts = filteredProducts.filter { it.category.equals(folderCat, ignoreCase = true) }
                        val folderItemCount = folderProducts.size
                        val folderTotalUnits = folderProducts.sumOf { it.stockQuantity }
                        val folderLowStock = folderProducts.count { it.stockQuantity <= it.minStockThreshold }

                        Card(
                            onClick = {
                                viewModel.onCategorySelected(folderCat)
                                isFolderViewMode = false
                            },
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (folderLowStock > 0) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Folder Badge / Emoji Icon
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(54.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = getCategoryEmoji(folderCat),
                                            fontSize = 28.sp
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "$folderCat Folder",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                        if (folderLowStock > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = RoseError
                                            ) {
                                                Text(
                                                    text = "$folderLowStock Low Stock",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "$folderItemCount Items  •  $folderTotalUnits total units in stock",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = "Open Folder",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            } else {
                // PRODUCTS LIST INSIDE SELECTED FOLDER OR ALL ITEMS
                if (filteredProducts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Default.FolderOpen,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (selectedCategory != "All") "No items in $selectedCategory folder" else "No stock items found",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap '+ Add to ${if (selectedCategory != "All") selectedCategory else "Stock"}' to enter items.",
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
                        items(filteredProducts, key = { it.id }) { product ->
                            ProductStockCard(
                                product = product,
                                currencySymbol = currencySymbol,
                                onEditClick = {
                                    editingProduct = product
                                    showAddDialog = true
                                },
                                onDeleteClick = { deletingProduct = product },
                                onStockAdjust = { delta ->
                                    viewModel.adjustStock(product.id, delta)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Product Dialog with Folder Presets
    if (showAddDialog) {
        AddEditProductDialog(
            product = editingProduct,
            defaultCategory = if (selectedCategory != "All") selectedCategory else "Grocery",
            onDismiss = {
                showAddDialog = false
                editingProduct = null
            },
            onSave = { p ->
                if (editingProduct != null) {
                    viewModel.updateProduct(p)
                } else {
                    viewModel.addProduct(p)
                }
                showAddDialog = false
                editingProduct = null
            }
        )
    }

    // Bulk Paste Dialog
    if (showBulkPasteDialog) {
        BulkPasteDialog(
            defaultCategory = if (selectedCategory != "All") selectedCategory else "Grocery",
            onDismiss = { showBulkPasteDialog = false },
            onBulkImport = { products, updateExistingStock ->
                viewModel.bulkAddProducts(products, updateExistingStock)
            }
        )
    }

    // Delete Confirmation
    if (deletingProduct != null) {
        AlertDialog(
            onDismissRequest = { deletingProduct = null },
            title = { Text("Delete Item?") },
            text = { Text("Are you sure you want to remove '${deletingProduct?.name}' from stock?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingProduct?.let { viewModel.deleteProduct(it) }
                        deletingProduct = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingProduct = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun ProductStockCard(
    product: Product,
    currencySymbol: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onStockAdjust: (Int) -> Unit
) {
    val isLowStock = product.stockQuantity <= product.minStockThreshold
    val isOutOfStock = product.stockQuantity <= 0

    ElevatedCard(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = "${getCategoryEmoji(product.category)} ${product.category}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (product.sku.isNotBlank()) {
                        Text(
                            text = "SKU: ${product.sku}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row {
                    IconButton(onClick = onEditClick, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Sale Price: $currencySymbol ${String.format("%.2f", product.salePrice)} / ${product.unit}",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Buy Price: $currencySymbol ${String.format("%.2f", product.purchasePrice)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Stock Adjustment Controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    IconButton(
                        onClick = { onStockAdjust(-1) },
                        modifier = Modifier.size(32.dp),
                        enabled = product.stockQuantity > 0
                    ) {
                        Icon(Icons.Default.Remove, contentDescription = "Decrease Stock")
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = "${product.stockQuantity} ${product.unit}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isOutOfStock -> RoseError
                                isLowStock -> MaterialTheme.colorScheme.error
                                else -> EmeraldSuccess
                            }
                        )
                        Text(
                            text = when {
                                isOutOfStock -> "Out of Stock"
                                isLowStock -> "Low Stock"
                                else -> "In Stock"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isLowStock || isOutOfStock) RoseError else EmeraldSuccess
                        )
                    }

                    IconButton(
                        onClick = { onStockAdjust(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Increase Stock")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductDialog(
    product: Product?,
    defaultCategory: String = "Grocery",
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var category by remember { mutableStateOf(product?.category ?: defaultCategory) }
    var sku by remember { mutableStateOf(product?.sku ?: "") }
    var purchasePrice by remember { mutableStateOf(product?.purchasePrice?.toString() ?: "0.0") }
    var salePrice by remember { mutableStateOf(product?.salePrice?.toString() ?: "0.0") }
    var stockQuantity by remember { mutableStateOf(product?.stockQuantity?.toString() ?: "10") }
    var minStockThreshold by remember { mutableStateOf(product?.minStockThreshold?.toString() ?: "5") }
    var unit by remember { mutableStateOf(product?.unit ?: "Pcs") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (product != null) "Edit Stock Item" else "Add New Stock Item")
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product / Item Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Folder Preset Chips
                Text(
                    text = "Select Category Folder *",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PRESET_CATEGORIES) { cat ->
                        FilterChip(
                            selected = category.equals(cat, ignoreCase = true),
                            onClick = { category = cat },
                            label = { Text("${getCategoryEmoji(cat)} $cat") },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Custom Category") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit (Pcs/Kg)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU / Barcode") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchasePrice,
                        onValueChange = { purchasePrice = it },
                        label = { Text("Purchase Price") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = salePrice,
                        onValueChange = { salePrice = it },
                        label = { Text("Sale Price *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = stockQuantity,
                        onValueChange = { stockQuantity = it },
                        label = { Text("Current Stock *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minStockThreshold,
                        onValueChange = { minStockThreshold = it },
                        label = { Text("Low Stock Alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val newP = Product(
                            id = product?.id ?: 0,
                            name = name,
                            category = category.ifBlank { "General" },
                            sku = sku,
                            purchasePrice = purchasePrice.toDoubleOrNull() ?: 0.0,
                            salePrice = salePrice.toDoubleOrNull() ?: 0.0,
                            stockQuantity = stockQuantity.toIntOrNull() ?: 0,
                            unit = unit.ifBlank { "Pcs" },
                            minStockThreshold = minStockThreshold.toIntOrNull() ?: 5
                        )
                        onSave(newP)
                    }
                }
            ) {
                Text("Save Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkPasteDialog(
    defaultCategory: String,
    onDismiss: () -> Unit,
    onBulkImport: (products: List<Product>, updateExistingStock: Boolean) -> Unit
) {
    var pastedText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(if (defaultCategory != "All") defaultCategory else "Grocery") }
    var updateExistingStock by remember { mutableStateOf(true) }

    val parsedProducts = remember(pastedText, selectedCategory) {
        parseBulkItemsText(pastedText, selectedCategory)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text("Bulk Paste Items / Stock")
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Paste multiple items (one per line). Supports CSV, Excel tabs, or comma-separated formats:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("Supported Line Formats:", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                        Text("• Item Name, Sale Price, Stock", style = MaterialTheme.typography.bodySmall)
                        Text("• Item Name, Category, Sale Price, Purchase Price, Stock, Barcode", style = MaterialTheme.typography.bodySmall)
                        Text("• Item Name, Sale Price (Stock defaults to 1)", style = MaterialTheme.typography.bodySmall)
                    }
                }

                Text("Default Category for items without category:", style = MaterialTheme.typography.labelMedium)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(PRESET_CATEGORIES) { cat ->
                        FilterChip(
                            selected = selectedCategory.equals(cat, ignoreCase = true),
                            onClick = { selectedCategory = cat },
                            label = { Text("${getCategoryEmoji(cat)} $cat") },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = pastedText,
                    onValueChange = { pastedText = it },
                    label = { Text("Paste Items Here...") },
                    placeholder = {
                        Text("Example:\nPepsi 1.5L, 180, 50\nLays Chips, Grocery, 60, 45, 100, 890123\nMineral Water 500ml, 50, 120")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    textStyle = MaterialTheme.typography.bodyMedium
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { updateExistingStock = !updateExistingStock }
                ) {
                    Checkbox(
                        checked = updateExistingStock,
                        onCheckedChange = { updateExistingStock = it }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Add to existing stock if product already exists",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (parsedProducts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "✅ Found ${parsedProducts.size} items ready to import:",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 100.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(parsedProducts) { p ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${p.name} [${p.category}]",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "Qty: ${p.stockQuantity} | Price: ${p.salePrice}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsedProducts.isNotEmpty(),
                onClick = {
                    onBulkImport(parsedProducts, updateExistingStock)
                    onDismiss()
                }
            ) {
                Text("Import ${parsedProducts.size} Items")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

fun parseBulkItemsText(text: String, defaultCategory: String): List<Product> {
    if (text.isBlank()) return emptyList()

    val result = mutableListOf<Product>()
    val lines = text.split("\n")

    for (rawLine in lines) {
        val line = rawLine.trim()
        if (line.isBlank() || line.startsWith("#") || line.startsWith("//")) continue

        val delimiter = when {
            line.contains("\t") -> "\t"
            line.contains("|") -> "|"
            else -> ","
        }
        val parts = line.split(delimiter).map { it.trim() }

        if (parts.isEmpty() || parts[0].isBlank()) continue

        val name = parts[0]
        var category = defaultCategory
        var salePrice = 0.0
        var purchasePrice = 0.0
        var stock = 0
        var sku = ""

        when (parts.size) {
            1 -> {
                stock = 1
            }
            2 -> {
                salePrice = parts[1].toDoubleOrNull() ?: 0.0
                stock = 1
            }
            3 -> {
                salePrice = parts[1].toDoubleOrNull() ?: 0.0
                stock = parts[2].toIntOrNull() ?: 0
            }
            4 -> {
                salePrice = parts[1].toDoubleOrNull() ?: 0.0
                purchasePrice = parts[2].toDoubleOrNull() ?: 0.0
                stock = parts[3].toIntOrNull() ?: 0
            }
            5 -> {
                if (parts[1].toDoubleOrNull() == null) {
                    category = parts[1].ifBlank { defaultCategory }
                    salePrice = parts[2].toDoubleOrNull() ?: 0.0
                    purchasePrice = parts[3].toDoubleOrNull() ?: 0.0
                    stock = parts[4].toIntOrNull() ?: 0
                } else {
                    salePrice = parts[1].toDoubleOrNull() ?: 0.0
                    purchasePrice = parts[2].toDoubleOrNull() ?: 0.0
                    stock = parts[3].toIntOrNull() ?: 0
                    sku = parts[4]
                }
            }
            else -> {
                category = if (parts[1].toDoubleOrNull() == null) parts[1].ifBlank { defaultCategory } else defaultCategory
                salePrice = parts[2].toDoubleOrNull() ?: parts[1].toDoubleOrNull() ?: 0.0
                purchasePrice = parts[3].toDoubleOrNull() ?: 0.0
                stock = parts[4].toIntOrNull() ?: parts[3].toIntOrNull() ?: 0
                sku = parts[5]
            }
        }

        result.add(
            Product(
                name = name,
                category = category.ifBlank { defaultCategory },
                sku = sku,
                purchasePrice = purchasePrice,
                salePrice = salePrice,
                stockQuantity = stock,
                unit = "Pcs",
                minStockThreshold = 5
            )
        )
    }

    return result
}
