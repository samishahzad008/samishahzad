package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_settings")
data class UserSettings(
    @PrimaryKey
    val id: Int = 1,
    val storeName: String = "My General Store",
    val ownerName: String = "Store Manager",
    val currencySymbol: String = "Rs.",
    val phone: String = "+92 300 1234567",
    val email: String = "store@example.com",
    val address: String = "Main Market, City",
    val isPinEnabled: Boolean = false,
    val securityPin: String = "1234",
    val securityQuestion: String = "What is your store's founding city?",
    val securityAnswer: String = "Lahore",
    val activeUserId: String = "Admin",
    val user1Name: String = "User ID 1",
    val user2Name: String = "User ID 2",
    val user3Name: String = "User ID 3",
    val user4Name: String = "User ID 4",
    val branches: String = "Main Branch"
)
