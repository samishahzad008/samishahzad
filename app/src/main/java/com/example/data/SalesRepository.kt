package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

import com.example.data.Party
import com.example.data.Expense
import com.example.data.LedgerEntry

class SalesRepository(
    private val productDao: ProductDao,
    private val billDao: BillDao,
    private val userSettingsDao: UserSettingsDao,
    private val financeDao: FinanceDao
) {
    val allProducts: Flow<List<Product>> = productDao.getAllProducts()
    val allBillsWithItems: Flow<List<BillWithItems>> = billDao.getAllBillsWithItems()
    val allBillItems: Flow<List<BillItem>> = billDao.getAllBillItems()
    val userSettings: Flow<UserSettings?> = userSettingsDao.getSettings()

    val allExpenses: Flow<List<Expense>> = financeDao.getAllExpenses()

    fun getPartiesByType(type: String): Flow<List<Party>> = financeDao.getPartiesByType(type)
    suspend fun getPartyById(id: Int): Party? = financeDao.getPartyById(id)
    suspend fun insertParty(party: Party): Long = financeDao.insertParty(party)
    suspend fun updateParty(party: Party) = financeDao.updateParty(party)
    
    suspend fun insertExpense(expense: Expense) = financeDao.insertExpense(expense)
    suspend fun deleteExpense(expense: Expense) = financeDao.deleteExpense(expense)

    fun getLedgerForParty(partyId: Int): Flow<List<LedgerEntry>> = financeDao.getLedgerForParty(partyId)
    suspend fun insertLedgerEntry(entry: LedgerEntry) = financeDao.insertLedgerEntry(entry)

    suspend fun insertProduct(product: Product): Long = productDao.insertProduct(product)
    suspend fun insertProducts(products: List<Product>) = productDao.insertProducts(products)
    suspend fun updateProduct(product: Product) = productDao.updateProduct(product)
    suspend fun deleteProduct(product: Product) = productDao.deleteProduct(product)
    suspend fun adjustStock(productId: Int, delta: Int) = productDao.adjustStock(productId, delta)

    suspend fun createBillWithItems(bill: Bill, items: List<BillItem>) {
        val billId = billDao.insertBill(bill).toInt()
        val itemsWithBillId = items.map { it.copy(billId = billId) }
        billDao.insertBillItems(itemsWithBillId)

        // Deduct inventory stock automatically
        for (item in items) {
            productDao.adjustStock(item.productId, -item.quantity)
        }
    }

    suspend fun deleteBill(billWithItems: BillWithItems) {
        // Restore stock
        for (item in billWithItems.items) {
            productDao.adjustStock(item.productId, item.quantity)
        }
        billDao.deleteBillItemsForBill(billWithItems.bill.id)
        billDao.deleteBill(billWithItems.bill)
    }

    suspend fun updateUserSettings(settings: UserSettings) {
        userSettingsDao.insertOrUpdateSettings(settings)
    }

    suspend fun seedSampleDataIfEmpty() {
        val currentProducts = allProducts.first()
        val settings = userSettingsDao.getSettingsDirect()

        if (settings == null) {
            userSettingsDao.insertOrUpdateSettings(
                UserSettings(
                    storeName = "Al-Madina Super Store",
                    ownerName = "Muhammad Sami",
                    currencySymbol = "Rs.",
                    phone = "+92 300 8765432",
                    email = "store@almadina.pk",
                    address = "Shop #12, Main Commercial Market",
                    isPinEnabled = false,
                    securityPin = "1234",
                    securityQuestion = "What is your store name?",
                    securityAnswer = "Al-Madina"
                )
            )
        }

        if (currentProducts.isEmpty()) {
            val sampleProducts = listOf(
                Product(name = "Basmati Rice 5kg", category = "Grocery", sku = "GR-001", purchasePrice = 1200.0, salePrice = 1450.0, stockQuantity = 45, unit = "Bag", minStockThreshold = 10),
                Product(name = "Cooking Oil 3L", category = "Grocery", sku = "GR-002", purchasePrice = 1350.0, salePrice = 1580.0, stockQuantity = 30, unit = "Can", minStockThreshold = 8),
                Product(name = "Wheat Flour 10kg", category = "Grocery", sku = "GR-003", purchasePrice = 1100.0, salePrice = 1280.0, stockQuantity = 12, unit = "Bag", minStockThreshold = 15), // Low stock alert
                Product(name = "Tea Pack 400g", category = "Beverages", sku = "BV-001", purchasePrice = 520.0, salePrice = 640.0, stockQuantity = 60, unit = "Pcs", minStockThreshold = 12),
                Product(name = "Refined Sugar 1kg", category = "Grocery", sku = "GR-004", purchasePrice = 130.0, salePrice = 155.0, stockQuantity = 100, unit = "Kg", minStockThreshold = 20),
                Product(name = "Full Cream Milk 1L", category = "Dairy", sku = "DY-001", purchasePrice = 220.0, salePrice = 260.0, stockQuantity = 3, unit = "Pcs", minStockThreshold = 10), // Low stock alert
                Product(name = "Mineral Water 1.5L", category = "Beverages", sku = "BV-002", purchasePrice = 60.0, salePrice = 90.0, stockQuantity = 80, unit = "Bottle", minStockThreshold = 15),
                Product(name = "Washing Powder 1kg", category = "Household", sku = "HH-001", purchasePrice = 380.0, salePrice = 460.0, stockQuantity = 25, unit = "Pack", minStockThreshold = 5),
                Product(name = "Bath Soap Bar 3-Pack", category = "Household", sku = "HH-002", purchasePrice = 240.0, salePrice = 310.0, stockQuantity = 40, unit = "Pack", minStockThreshold = 8),
                Product(name = "Instant Coffee 100g", category = "Beverages", sku = "BV-003", purchasePrice = 750.0, salePrice = 920.0, stockQuantity = 18, unit = "Jar", minStockThreshold = 5)
            )

            val insertedIds = mutableListOf<Int>()
            for (p in sampleProducts) {
                val id = productDao.insertProduct(p).toInt()
                insertedIds.add(id)
            }

            // Seed past bills over last 7 days for rich initial graphs
            val now = System.currentTimeMillis()
            val dayMs = 24 * 60 * 60 * 1000L

            val sampleSales = listOf(
                Triple(now - 0 * dayMs, "INV-1001", listOf(Pair(0, 2), Pair(3, 3))),
                Triple(now - 1 * dayMs, "INV-1002", listOf(Pair(1, 1), Pair(4, 5))),
                Triple(now - 2 * dayMs, "INV-1003", listOf(Pair(2, 2), Pair(6, 6))),
                Triple(now - 3 * dayMs, "INV-1004", listOf(Pair(3, 4), Pair(7, 2))),
                Triple(now - 4 * dayMs, "INV-1005", listOf(Pair(0, 1), Pair(1, 2), Pair(8, 2))),
                Triple(now - 5 * dayMs, "INV-1006", listOf(Pair(4, 10), Pair(9, 2))),
                Triple(now - 6 * dayMs, "INV-1007", listOf(Pair(2, 1), Pair(5, 4)))
            )

            sampleSales.forEachIndexed { index, (timestamp, billNum, itemsConfig) ->
                var subtotal = 0.0
                val billItems = mutableListOf<BillItem>()

                itemsConfig.forEach { (prodIdx, qty) ->
                    val prod = sampleProducts[prodIdx]
                    val pId = insertedIds[prodIdx]
                    val lineTotal = prod.salePrice * qty
                    subtotal += lineTotal
                    billItems.add(
                        BillItem(
                            billId = 0,
                            productId = pId,
                            productName = prod.name,
                            quantity = qty,
                            unitPrice = prod.salePrice,
                            totalPrice = lineTotal
                        )
                    )
                }

                val tax = subtotal * 0.05
                val discount = if (index % 2 == 0) 50.0 else 0.0
                val grandTotal = subtotal + tax - discount

                val userList = listOf("Admin", "User 1", "User 2", "User 3", "User 4")
                val assignedUser = userList[index % userList.size]

                val bill = Bill(
                    billNumber = billNum,
                    customerName = if (index % 2 == 0) "Walk-in Customer" else "Customer #${100 + index}",
                    customerPhone = "+92 300 00000$index",
                    dateTimestamp = timestamp,
                    subtotal = subtotal,
                    taxPercentage = 5.0,
                    taxAmount = tax,
                    discountAmount = discount,
                    grandTotal = grandTotal,
                    paymentMode = if (index % 3 == 0) "Card" else "Cash",
                    status = "Paid",
                    createdBy = assignedUser
                )

                val bId = billDao.insertBill(bill).toInt()
                billDao.insertBillItems(billItems.map { it.copy(billId = bId) })
            }
        }
    }

    suspend fun setActiveUser(userId: String) {
        val current = userSettingsDao.getSettingsDirect() ?: UserSettings()
        userSettingsDao.insertOrUpdateSettings(current.copy(activeUserId = userId))
    }
}
