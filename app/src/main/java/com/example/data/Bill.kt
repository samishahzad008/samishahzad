package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bills")
data class Bill(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val billNumber: String,
    val customerName: String = "Walk-in Customer",
    val customerPhone: String = "",
    val dateTimestamp: Long = System.currentTimeMillis(),
    val subtotal: Double = 0.0,
    val taxPercentage: Double = 0.0,
    val taxAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paymentMode: String = "Cash",
    val status: String = "Paid",
    val notes: String = "",
    val createdBy: String = "Admin"
)
