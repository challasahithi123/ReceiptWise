package com.example.receiptwise.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// Everything the app can ask the database to do. Room writes the code inside.
@Dao
interface ExpenseDao {

    // All expenses, newest first. A Flow updates the screen by itself when data changes.
    @Query("SELECT * FROM expenses ORDER BY id DESC")
    fun getAll(): Flow<List<Expense>>

    // The same list but only once (not a Flow). Used for the backup and restore.
    @Query("SELECT * FROM expenses")
    suspend fun getAllNow(): List<Expense>

    // One expense by its id. Gives null if there is no match.
    @Query("SELECT * FROM expenses WHERE id = :expenseId")
    suspend fun getById(expenseId: Int): Expense?

    @Insert
    suspend fun insert(expense: Expense)

    // Saves many expenses at once (used when restoring a backup)
    @Insert
    suspend fun insertAll(expenses: List<Expense>)
}