package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expenses")
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateTimestamp: Long,
    val amount: Double,
    val description: String,
    val category: String = "General"
)

@Entity(tableName = "parties")
data class Party(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val type: String, // "Customer" or "Vendor"
    val phone: String,
    val balance: Double = 0.0 // Positive means they owe us, Negative means we owe them
)

@Entity(tableName = "ledger_entries")
data class LedgerEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val partyId: Int,
    val dateTimestamp: Long,
    val amount: Double,
    val type: String, // "Credit" (Money in/Owe less) or "Debit" (Money out/Owe more)
    val description: String
)
