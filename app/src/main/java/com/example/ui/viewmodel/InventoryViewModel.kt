package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Product
import com.example.data.SalesRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class StockFilterOption {
    ALL, LOW_STOCK, IN_STOCK, OUT_OF_STOCK
}

class InventoryViewModel(private val repository: SalesRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedFilterOption = MutableStateFlow(StockFilterOption.ALL)
    val selectedFilterOption: StateFlow<StockFilterOption> = _selectedFilterOption.asStateFlow()

    val categories: StateFlow<List<String>> = repository.allProducts.map { products ->
        val cats = products.map { it.category }.distinct().sorted()
        listOf("All") + cats
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), listOf("All"))

    val filteredProducts: StateFlow<List<Product>> = combine(
        repository.allProducts,
        _searchQuery,
        _selectedCategory,
        _selectedFilterOption
    ) { products, query, category, filter ->
        products.filter { p ->
            val matchesQuery = p.name.contains(query, ignoreCase = true) || p.sku.contains(query, ignoreCase = true)
            val matchesCategory = category == "All" || p.category.equals(category, ignoreCase = true)
            val matchesFilter = when (filter) {
                StockFilterOption.ALL -> true
                StockFilterOption.LOW_STOCK -> p.stockQuantity <= p.minStockThreshold && p.stockQuantity > 0
                StockFilterOption.IN_STOCK -> p.stockQuantity > p.minStockThreshold
                StockFilterOption.OUT_OF_STOCK -> p.stockQuantity <= 0
            }
            matchesQuery && matchesCategory && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalProductCount: StateFlow<Int> = repository.allProducts.map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val lowStockCount: StateFlow<Int> = repository.allProducts.map { products ->
        products.count { it.stockQuantity <= it.minStockThreshold }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onCategorySelected(category: String) {
        _selectedCategory.value = category
    }

    fun onFilterOptionSelected(option: StockFilterOption) {
        _selectedFilterOption.value = option
    }

    fun addProduct(product: Product) {
        viewModelScope.launch {
            repository.insertProduct(product)
        }
    }

    fun bulkAddProducts(newProducts: List<Product>, updateExistingStock: Boolean = true) {
        viewModelScope.launch {
            val existingProducts = repository.allProducts.first()
            val toInsert = mutableListOf<Product>()

            for (newP in newProducts) {
                val existing = existingProducts.find {
                    (newP.sku.isNotBlank() && it.sku.equals(newP.sku, ignoreCase = true)) ||
                    it.name.equals(newP.name, ignoreCase = true)
                }
                if (existing != null && updateExistingStock) {
                    val updatedProduct = existing.copy(
                        stockQuantity = existing.stockQuantity + newP.stockQuantity,
                        salePrice = if (newP.salePrice > 0) newP.salePrice else existing.salePrice,
                        purchasePrice = if (newP.purchasePrice > 0) newP.purchasePrice else existing.purchasePrice
                    )
                    repository.updateProduct(updatedProduct)
                } else {
                    toInsert.add(newP)
                }
            }
            if (toInsert.isNotEmpty()) {
                repository.insertProducts(toInsert)
            }
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
        }
    }

    fun adjustStock(productId: Int, delta: Int) {
        viewModelScope.launch {
            repository.adjustStock(productId, delta)
        }
    }
}
