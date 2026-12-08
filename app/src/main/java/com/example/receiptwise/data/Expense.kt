package com.example.receiptwise.data

import androidx.room.Entity
import androidx.room.PrimaryKey

// One expense. Each variable becomes a column in the "expenses" table.
@Entity(tableName = "expenses")
data class Expense(
    // Room makes the id by itself, so a new expense starts with 0
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val shopName: String,
    val date: String,
    val amount: Double,
    val category: String,
    // The currency the expense was paid in. GBP is the home currency.
    val currency: String = "GBP"
)