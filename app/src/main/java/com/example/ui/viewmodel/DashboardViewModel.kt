package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.utils.DateFilterType
import com.example.utils.DateRange
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class SalesGraphPoint(
    val label: String,
    val dateMs: Long,
    val salesAmount: Double,
    val billCount: Int
)

data class TopSellingItem(
    val productName: String,
    val totalQuantity: Int,
    val totalRevenue: Double
)

data class DashboardUiState(
    val totalRevenue: Double = 0.0,
    val totalProfit: Double = 0.0,
    val monthlySale: Double = 0.0,
    val totalBillsCount: Int = 0,
    val totalStockQuantity: Int = 0,
    val totalItemsSold: Int = 0,
    val lowStockCount: Int = 0,
    val stockValue: Double = 0.0,
    val graphPoints: List<SalesGraphPoint> = emptyList(),
    val topSellingItems: List<TopSellingItem> = emptyList(),
    val recentBills: List<BillWithItems> = emptyList(),
    val selectedFilter: DateFilterType = DateFilterType.LAST_7_DAYS,
    val customStartMs: Long? = null,
    val customEndMs: Long? = null
)

class DashboardViewModel(private val repository: SalesRepository) : ViewModel() {

    private val _selectedFilter = MutableStateFlow(DateFilterType.LAST_7_DAYS)
    val selectedFilter: StateFlow<DateFilterType> = _selectedFilter.asStateFlow()

    private val _customStartMs = MutableStateFlow<Long?>(null)
    private val _customEndMs = MutableStateFlow<Long?>(null)

    val userSettings: StateFlow<UserSettings?> = repository.userSettings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.allBillsWithItems,
        repository.allProducts,
        _selectedFilter,
        combine(_customStartMs, _customEndMs) { start, end -> Pair(start, end) }
    ) { billsWithItems, products, filter, (customStart, customEnd) ->

        val range = DateUtils.getDateRange(filter, customStart, customEnd)
        val dateFilteredBills = billsWithItems.filter {
            it.bill.dateTimestamp >= range.startMs && it.bill.dateTimestamp <= range.endMs
        }

        val productsMap = products.associateBy { it.id }

        fun calcProfit(billList: List<BillWithItems>): Double {
            return billList.flatMap { it.items }.sumOf { item ->
                val product = productsMap[item.productId]
                val costPrice = if (product != null && product.purchasePrice > 0.0) {
                    product.purchasePrice * item.quantity
                } else {
                    item.totalPrice * 0.70
                }
                (item.totalPrice - costPrice).coerceAtLeast(0.0)
            }
        }

        val totalRevenue = dateFilteredBills.sumOf { it.bill.grandTotal }
        val totalBillsCount = dateFilteredBills.size
        val totalItemsSold = dateFilteredBills.flatMap { it.items }.sumOf { it.quantity }
        val totalProfit = calcProfit(dateFilteredBills)

        // Calculate Monthly Sale (Current calendar month)
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfMonth = cal.timeInMillis
        val monthlyBills = billsWithItems.filter { it.bill.dateTimestamp >= startOfMonth }
        val monthlySale = monthlyBills.sumOf { it.bill.grandTotal }

        // All Stock Quantity & Value
        val totalStockQuantity = products.sumOf { it.stockQuantity }
        val lowStockCount = products.count { it.stockQuantity <= it.minStockThreshold }
        val stockValue = products.sumOf { it.stockQuantity * it.salePrice }

        // Generate sales graph points
        val graphPoints = calculateGraphPoints(dateFilteredBills, range)

        // Calculate top selling items
        val topItemsMap = mutableMapOf<String, Pair<Int, Double>>()
        dateFilteredBills.flatMap { it.items }.forEach { item ->
            val existing = topItemsMap[item.productName] ?: Pair(0, 0.0)
            topItemsMap[item.productName] = Pair(
                existing.first + item.quantity,
                existing.second + item.totalPrice
            )
        }

        val topSellingItems = topItemsMap.map { (name, pair) ->
            TopSellingItem(name, pair.first, pair.second)
        }.sortedByDescending { it.totalRevenue }.take(5)

        DashboardUiState(
            totalRevenue = totalRevenue,
            totalProfit = totalProfit,
            monthlySale = monthlySale,
            totalBillsCount = totalBillsCount,
            totalStockQuantity = totalStockQuantity,
            totalItemsSold = totalItemsSold,
            lowStockCount = lowStockCount,
            stockValue = stockValue,
            graphPoints = graphPoints,
            topSellingItems = topSellingItems,
            recentBills = dateFilteredBills.take(5),
            selectedFilter = filter,
            customStartMs = customStart,
            customEndMs = customEnd
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardUiState())

    init {
        viewModelScope.launch {
            repository.seedSampleDataIfEmpty()
        }
    }

    fun setDateFilter(filter: DateFilterType, customStart: Long? = null, customEnd: Long? = null) {
        _selectedFilter.value = filter
        _customStartMs.value = customStart
        _customEndMs.value = customEnd
    }

    private fun calculateGraphPoints(bills: List<BillWithItems>, range: DateRange): List<SalesGraphPoint> {
        val points = mutableListOf<SalesGraphPoint>()
        val cal = Calendar.getInstance()

        val numDays = when (range.type) {
            DateFilterType.TODAY, DateFilterType.YESTERDAY -> 24 // hourly
            DateFilterType.LAST_7_DAYS -> 7
            DateFilterType.LAST_30_DAYS -> 15 // 2-day blocks or 15 points
            DateFilterType.CUSTOM -> 7
        }

        val daySdf = SimpleDateFormat("dd MMM", Locale.getDefault())
        val hourSdf = SimpleDateFormat("ha", Locale.getDefault())

        if (range.type == DateFilterType.TODAY || range.type == DateFilterType.YESTERDAY) {
            // Group by hour
            for (h in 0..23 step 3) {
                cal.timeInMillis = range.startMs
                cal.set(Calendar.HOUR_OF_DAY, h)
                cal.set(Calendar.MINUTE, 0)
                val hourStart = cal.timeInMillis
                cal.add(Calendar.HOUR_OF_DAY, 3)
                val hourEnd = cal.timeInMillis

                val hourBills = bills.filter { it.bill.dateTimestamp in hourStart until hourEnd }
                val label = hourSdf.format(Date(hourStart))
                points.add(SalesGraphPoint(label, hourStart, hourBills.sumOf { it.bill.grandTotal }, hourBills.size))
            }
        } else {
            // Group by days
            val totalDays = ((range.endMs - range.startMs) / (24 * 60 * 60 * 1000L)).coerceAtLeast(1L).toInt()
            val step = (totalDays / 7).coerceAtLeast(1)

            var currMs = range.startMs
            while (currMs <= range.endMs) {
                val nextMs = currMs + step * 24 * 60 * 60 * 1000L
                val intervalBills = bills.filter { it.bill.dateTimestamp >= currMs && it.bill.dateTimestamp < nextMs }
                val label = daySdf.format(Date(currMs))
                points.add(SalesGraphPoint(label, currMs, intervalBills.sumOf { it.bill.grandTotal }, intervalBills.size))
                currMs = nextMs
            }
        }

        return points
    }
}
