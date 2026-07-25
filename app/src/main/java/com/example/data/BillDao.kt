package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class BillWithItems(
    @Embedded val bill: Bill,
    @Relation(
        parentColumn = "id",
        entityColumn = "billId"
    )
    val items: List<BillItem>
)

@Dao
interface BillDao {
    @Query("SELECT * FROM bills ORDER BY dateTimestamp DESC")
    fun getAllBills(): Flow<List<Bill>>

    @Transaction
    @Query("SELECT * FROM bills ORDER BY dateTimestamp DESC")
    fun getAllBillsWithItems(): Flow<List<BillWithItems>>

    @Query("SELECT * FROM bills WHERE dateTimestamp >= :startMs AND dateTimestamp <= :endMs ORDER BY dateTimestamp DESC")
    fun getBillsByDateRange(startMs: Long, endMs: Long): Flow<List<Bill>>

    @Transaction
    @Query("SELECT * FROM bills WHERE dateTimestamp >= :startMs AND dateTimestamp <= :endMs ORDER BY dateTimestamp DESC")
    fun getBillsWithItemsByDateRange(startMs: Long, endMs: Long): Flow<List<BillWithItems>>

    @Transaction
    @Query("SELECT * FROM bills WHERE id = :billId")
    suspend fun getBillWithItemsById(billId: Int): BillWithItems?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: Bill): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItem>)

    @Delete
    suspend fun deleteBill(bill: Bill)

    @Query("DELETE FROM bill_items WHERE billId = :billId")
    suspend fun deleteBillItemsForBill(billId: Int)

    @Query("SELECT * FROM bill_items")
    fun getAllBillItems(): Flow<List<BillItem>>
}
