package com.sanjaybalanm.smartspend.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity)

    @androidx.room.Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteExpense(id: Int)

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getExpenseById(id: Int): ExpenseEntity?

    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>
    
    @Query("SELECT * FROM expenses ORDER BY date DESC, id DESC")
    suspend fun getAllExpensesSync(): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE date >= :startMs AND date <= :endMs ORDER BY date DESC, id DESC")
    fun getExpensesByDateRange(startMs: Long, endMs: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE category = :category ORDER BY date DESC")
    fun getExpensesByCategory(category: String): Flow<List<ExpenseEntity>>

    @Query("SELECT SUM(amount) FROM expenses WHERE date >= :startMs AND date <= :endMs")
    fun getTotalSpentInDateRange(startMs: Long, endMs: Long): Flow<Double?>

    @Query("DELETE FROM expenses")
    suspend fun deleteAllExpenses()

    @Query("SELECT * FROM expenses WHERE syncStatus = 'PENDING'")
    suspend fun getPendingExpenses(): List<ExpenseEntity>

    @Query("UPDATE expenses SET syncStatus = :status WHERE uuid = :uuid")
    suspend fun updateSyncStatus(uuid: String, status: String)

    @Query("SELECT * FROM expenses WHERE amount = :amount AND date = :dateMs AND title = :merchant LIMIT 1")
    suspend fun getPossibleDuplicate(amount: Double, dateMs: Long, merchant: String): ExpenseEntity?

    @Query("SELECT COUNT(*) FROM expenses WHERE date >= :startMs AND date <= :endMs")
    fun getTransactionCount(startMs: Long, endMs: Long): Flow<Int>

    @Query("SELECT * FROM expenses WHERE date >= :startMs AND date <= :endMs ORDER BY amount DESC LIMIT 1")
    fun getHighestExpense(startMs: Long, endMs: Long): Flow<ExpenseEntity?>

    @Query("SELECT category, SUM(amount) as total FROM expenses WHERE date >= :startMs AND date <= :endMs GROUP BY category ORDER BY total DESC")
    fun getCategoryTotals(startMs: Long, endMs: Long): Flow<List<CategoryTotal>>
}

data class CategoryTotal(
    val category: String,
    val total: Double
)
