package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SalesRepository
import com.example.utils.DateFilterType
import com.example.utils.DateUtils
import kotlinx.coroutines.flow.*

data class ClosingReport(
    val id: String,
    val timestamp: Long,
    val totalCashCounted: Double,
    val expectedSales: Double,
    val difference: Double,
    val noteCounts: Map<Int, Int>,
    val notesText: String
)

class ClosingSheetViewModel(private val repository: SalesRepository) : ViewModel() {

    // Denominations starting from 5000 down to 1 as requested by user
    val denominations = listOf(5000, 1000, 500, 100, 50, 20, 10, 5, 2, 1)

    private val _counts = MutableStateFlow<Map<Int, Int>>(denominations.associateWith { 0 })
    val counts: StateFlow<Map<Int, Int>> = _counts.asStateFlow()

    private val _notesText = MutableStateFlow("")
    val notesText: StateFlow<String> = _notesText.asStateFlow()

    private val _savedReports = MutableStateFlow<List<ClosingReport>>(emptyList())
    val savedReports: StateFlow<List<ClosingReport>> = _savedReports.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Calculate today's total revenue from bills
    val todayExpectedSales: StateFlow<Double> = repository.allBillsWithItems.map { bills ->
        val range = DateUtils.getDateRange(DateFilterType.TODAY)
        bills.filter { it.bill.dateTimestamp in range.startMs..range.endMs }
            .sumOf { it.bill.grandTotal }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Sum total cash calculated from note counts
    val totalCashCounted: StateFlow<Double> = _counts.map { map ->
        map.entries.sumOf { (denom, count) -> denom.toDouble() * count }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    fun updateCount(denomination: Int, textValue: String) {
        val cleanValue = textValue.filter { it.isDigit() }.toIntOrNull() ?: 0
        val current = _counts.value.toMutableMap()
        current[denomination] = cleanValue.coerceAtLeast(0)
        _counts.value = current
    }

    fun adjustCount(denomination: Int, delta: Int) {
        val current = _counts.value.toMutableMap()
        val currentCount = current[denomination] ?: 0
        val updated = (currentCount + delta).coerceAtLeast(0)
        current[denomination] = updated
        _counts.value = current
    }

    fun setNotes(notes: String) {
        _notesText.value = notes
    }

    // Set 18,800 example calculation requested by user:
    // 5000 x 2 = 10,000
    // 1000 x 5 = 5,000
    // 500 x 5 = 2,500
    // 100 x 10 = 1,000
    // 50 x 6 = 300
    // Total = 18,800
    fun load18800Example() {
        _counts.value = mapOf(
            5000 to 2,
            1000 to 5,
            500 to 5,
            100 to 10,
            50 to 6,
            20 to 0,
            10 to 0,
            5 to 0,
            2 to 0,
            1 to 0
        )
        _toastMessage.value = "Loaded 18,800 Rs note calculation example!"
    }

    fun clearAll() {
        _counts.value = denominations.associateWith { 0 }
        _notesText.value = ""
    }

    fun saveReport() {
        val total = totalCashCounted.value
        val expected = todayExpectedSales.value
        val diff = total - expected

        val report = ClosingReport(
            id = "CS-${System.currentTimeMillis().toString().takeLast(6)}",
            timestamp = System.currentTimeMillis(),
            totalCashCounted = total,
            expectedSales = expected,
            difference = diff,
            noteCounts = _counts.value.filter { it.value > 0 },
            notesText = _notesText.value
        )

        _savedReports.value = listOf(report) + _savedReports.value
        _toastMessage.value = "Closing sheet report saved successfully!"
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun buildShareableSummary(currencySymbol: String): String {
        val total = totalCashCounted.value
        val expected = todayExpectedSales.value
        val diff = total - expected
        val activeNotes = _counts.value.filter { it.value > 0 }

        val sb = StringBuilder()
        sb.appendLine("=== DAILY CLOSING CASH SHEET ===")
        sb.appendLine("Date: ${DateUtils.formatDateTime(System.currentTimeMillis())}")
        sb.appendLine("--------------------------------")
        sb.appendLine("CASH DENOMINATIONS BREAKDOWN:")
        if (activeNotes.isEmpty()) {
            sb.appendLine("No notes entered.")
        } else {
            activeNotes.entries.sortedByDescending { it.key }.forEach { (denom, count) ->
                val lineTotal = denom * count
                sb.appendLine("$currencySymbol $denom x $count = $currencySymbol $lineTotal")
            }
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("TOTAL CASH COUNTED: $currencySymbol ${String.format("%.0f", total)}")
        sb.appendLine("EXPECTED SYSTEM SALES: $currencySymbol ${String.format("%.0f", expected)}")
        val diffStr = when {
            diff == 0.0 -> "MATCHED (Rs. 0)"
            diff > 0 -> "SURPLUS (+$currencySymbol ${String.format("%.0f", diff)})"
            else -> "SHORTAGE (-$currencySymbol ${String.format("%.0f", kotlin.math.abs(diff))})"
        }
        sb.appendLine("DIFFERENCE: $diffStr")
        if (_notesText.value.isNotBlank()) {
            sb.appendLine("NOTES: ${_notesText.value}")
        }
        return sb.toString()
    }
}
