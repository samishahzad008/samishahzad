package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.utils.DateFilterType
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class DraftBillItem(
    val product: Product,
    var quantity: Int = 1
) {
    val totalPrice: Double get() = product.salePrice * quantity
}

class BillViewModel(private val repository: SalesRepository) : ViewModel() {

    // Bill List state
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDateFilter = MutableStateFlow(DateFilterType.TODAY)
    val selectedDateFilter: StateFlow<DateFilterType> = _selectedDateFilter.asStateFlow()

    private val _customStartMs = MutableStateFlow<Long?>(null)
    private val _customEndMs = MutableStateFlow<Long?>(null)

    val userSettings: StateFlow<UserSettings?> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val filteredBillsWithItems: StateFlow<List<BillWithItems>> = combine(
        repository.allBillsWithItems,
        _searchQuery,
        _selectedDateFilter,
        combine(_customStartMs, _customEndMs) { start, end -> Pair(start, end) }
    ) { bills, query, filter, (startMs, endMs) ->
        val range = DateUtils.getDateRange(filter, startMs, endMs)
        bills.filter { billWithItems ->
            val b = billWithItems.bill
            val inRange = b.dateTimestamp >= range.startMs && b.dateTimestamp <= range.endMs
            val matchesSearch = b.billNumber.contains(query, ignoreCase = true) ||
                    b.customerName.contains(query, ignoreCase = true) ||
                    b.customerPhone.contains(query, ignoreCase = true)
            inRange && matchesSearch
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Products available for bill creation
    val availableProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Create New Bill Form State
    private val _customBillNumber = MutableStateFlow("INV-${System.currentTimeMillis().toString().takeLast(6)}")
    val customBillNumber: StateFlow<String> = _customBillNumber.asStateFlow()

    private val _customerName = MutableStateFlow("")
    val customerName: StateFlow<String> = _customerName.asStateFlow()

    private val _customerPhone = MutableStateFlow("")
    val customerPhone: StateFlow<String> = _customerPhone.asStateFlow()

    private val _taxPercentage = MutableStateFlow("5.0")
    val taxPercentage: StateFlow<String> = _taxPercentage.asStateFlow()

    private val _discountAmount = MutableStateFlow("0.0")
    val discountAmount: StateFlow<String> = _discountAmount.asStateFlow()

    private val _paymentMode = MutableStateFlow("Cash")
    val paymentMode: StateFlow<String> = _paymentMode.asStateFlow()

    private val _draftItems = MutableStateFlow<List<DraftBillItem>>(emptyList())
    val draftItems: StateFlow<List<DraftBillItem>> = _draftItems.asStateFlow()

    val subtotal: StateFlow<Double> = _draftItems.map { items ->
        items.sumOf { it.totalPrice }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val grandTotal: StateFlow<Double> = combine(
        subtotal,
        _taxPercentage,
        _discountAmount
    ) { sub, taxStr, discStr ->
        val taxPct = taxStr.toDoubleOrNull() ?: 0.0
        val disc = discStr.toDoubleOrNull() ?: 0.0
        val taxVal = sub * (taxPct / 100.0)
        (sub + taxVal - disc).coerceAtLeast(0.0)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun setDateFilter(filter: DateFilterType, startMs: Long? = null, endMs: Long? = null) {
        _selectedDateFilter.value = filter
        _customStartMs.value = startMs
        _customEndMs.value = endMs
    }

    fun setCustomBillNumber(number: String) {
        _customBillNumber.value = number
    }

    fun updateCustomerDetails(name: String, phone: String) {
        _customerName.value = name
        _customerPhone.value = phone
    }

    fun updateTaxAndDiscount(tax: String, discount: String) {
        _taxPercentage.value = tax
        _discountAmount.value = discount
    }

    fun setPaymentMode(mode: String) {
        _paymentMode.value = mode
    }

    fun addProductToDraft(product: Product) {
        val current = _draftItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == product.id }
        if (index >= 0) {
            val item = current[index]
            if (item.quantity < product.stockQuantity) {
                current[index] = item.copy(quantity = item.quantity + 1)
            }
        } else {
            if (product.stockQuantity > 0) {
                current.add(DraftBillItem(product, 1))
            }
        }
        _draftItems.value = current
    }

    fun updateDraftItemQuantity(productId: Int, delta: Int) {
        val current = _draftItems.value.toMutableList()
        val index = current.indexOfFirst { it.product.id == productId }
        if (index >= 0) {
            val item = current[index]
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                current.removeAt(index)
            } else if (newQty <= item.product.stockQuantity) {
                current[index] = item.copy(quantity = newQty)
            }
        }
        _draftItems.value = current
    }

    fun removeDraftItem(productId: Int) {
        val current = _draftItems.value.filterNot { it.product.id == productId }
        _draftItems.value = current
    }

    fun clearDraft() {
        _customBillNumber.value = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
        _customerName.value = ""
        _customerPhone.value = ""
        _taxPercentage.value = "5.0"
        _discountAmount.value = "0.0"
        _paymentMode.value = "Cash"
        _draftItems.value = emptyList()
    }

    fun saveBill(onSuccess: (BillWithItems) -> Unit) {
        val items = _draftItems.value
        if (items.isEmpty()) return

        val sub = items.sumOf { it.totalPrice }
        val taxPct = _taxPercentage.value.toDoubleOrNull() ?: 0.0
        val taxAmt = sub * (taxPct / 100.0)
        val discAmt = _discountAmount.value.toDoubleOrNull() ?: 0.0
        val gTotal = (sub + taxAmt - discAmt).coerceAtLeast(0.0)

        val billNumber = _customBillNumber.value.ifBlank { "INV-${System.currentTimeMillis().toString().takeLast(6)}" }

        val activeUser = userSettings.value?.activeUserId ?: "Admin"

        val bill = Bill(
            billNumber = billNumber,
            customerName = _customerName.value.ifBlank { "Walk-in Customer" },
            customerPhone = _customerPhone.value,
            dateTimestamp = System.currentTimeMillis(),
            subtotal = sub,
            taxPercentage = taxPct,
            taxAmount = taxAmt,
            discountAmount = discAmt,
            grandTotal = gTotal,
            paymentMode = _paymentMode.value,
            status = "Paid",
            createdBy = activeUser
        )

        val billItems = items.map {
            BillItem(
                billId = 0,
                productId = it.product.id,
                productName = it.product.name,
                quantity = it.quantity,
                unitPrice = it.product.salePrice,
                totalPrice = it.totalPrice
            )
        }

        viewModelScope.launch {
            repository.createBillWithItems(bill, billItems)
            val created = BillWithItems(bill, billItems)
            clearDraft()
            onSuccess(created)
        }
    }

    fun deleteBill(billWithItems: BillWithItems) {
        viewModelScope.launch {
            repository.deleteBill(billWithItems)
        }
    }
}
