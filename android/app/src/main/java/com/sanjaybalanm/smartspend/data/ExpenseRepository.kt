package com.sanjaybalanm.smartspend.data

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.combine
import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import com.sanjaybalanm.smartspend.data.api.ExpenseDto
import com.sanjaybalanm.smartspend.data.api.BudgetDto
import com.sanjaybalanm.smartspend.data.local.ExpenseEntity
import com.sanjaybalanm.smartspend.data.local.SmartSpendDatabase
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

// Shared Data Model
data class ExpenseItem(
    val id: Int, 
    val title: String, 
    val category: String,
    val amount: Double, 
    val icon: ImageVector, 
    val date: Long,
    val time: String,
    val paymentMethod: String,
    val notes: String,
    val location: String,
    val source: String
)

object ExpenseRepository {
    private val _expenses = MutableStateFlow<List<ExpenseItem>>(emptyList())
    val expenses: StateFlow<List<ExpenseItem>> = _expenses.asStateFlow()

    private val _budgetLimit = MutableStateFlow(10000.0)
    val budgetLimit: StateFlow<Double> = _budgetLimit.asStateFlow()

    private val _financialSummary = MutableStateFlow<FinancialSummary?>(null)
    val financialSummary: StateFlow<FinancialSummary?> = _financialSummary.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO)
    private var database: SmartSpendDatabase? = null

    private lateinit var appContext: Context

    fun init(context: Context) {
        if (database == null) {
            appContext = context.applicationContext
            
            // Load persistent budget
            val prefs = appContext.getSharedPreferences("smart_spend_prefs", Context.MODE_PRIVATE)
            val savedBudget = prefs.getFloat("budget_limit", 15000f).toDouble()
            _budgetLimit.value = savedBudget

            database = SmartSpendDatabase.getDatabase(context)
            scope.launch {
                database!!.expenseDao().getAllExpenses().collectLatest { entities ->
                    val items = entities.map { mapEntityToItem(it) }
                    _expenses.value = items
                }
            }
            
            // Reactive Financial Engine
            scope.launch {
                combine(expenses, budgetLimit) { expenseList, budget ->
                    FinancialEngine.calculateSummary(expenseList, budget)
                }.collectLatest { summary ->
                    _financialSummary.value = summary
                }
            }
        }
    }

    fun setBudget(newBudget: Double) {
        _budgetLimit.value = newBudget
        val prefs = appContext.getSharedPreferences("smart_spend_prefs", Context.MODE_PRIVATE)
        prefs.edit().putFloat("budget_limit", newBudget.toFloat()).apply()
        
        scope.launch {
            syncDataToCloud(newBudget)
        }
    }

    private fun mapEntityToItem(entity: ExpenseEntity): ExpenseItem {
        val icon = when (entity.category.lowercase()) {
            "food" -> Icons.Default.ShoppingCart
            "transport" -> Icons.Default.LocationOn
            "shopping" -> Icons.Default.ShoppingCart
            else -> Icons.Default.Star
        }
        return ExpenseItem(
            id = entity.id,
            title = entity.title,
            category = entity.category,
            amount = entity.amount,
            icon = icon,
            date = entity.date,
            time = entity.time,
            paymentMethod = entity.paymentMethod,
            notes = entity.notes,
            location = entity.location,
            source = entity.source
        )
    }

    fun getExpensesByDateRange(startMs: Long, endMs: Long): kotlinx.coroutines.flow.Flow<List<ExpenseItem>> {
        return database?.expenseDao()?.getExpensesByDateRange(startMs, endMs)?.map { entities ->
            entities.map { mapEntityToItem(it) }
        } ?: flowOf(emptyList())
    }

    fun getTotalSpentInDateRange(startMs: Long, endMs: Long): kotlinx.coroutines.flow.Flow<Double> {
        return database?.expenseDao()?.getTotalSpentInDateRange(startMs, endMs)?.map { it ?: 0.0 } ?: flowOf(0.0)
    }

    fun getTransactionCount(startMs: Long, endMs: Long): kotlinx.coroutines.flow.Flow<Int> {
        return database?.expenseDao()?.getTransactionCount(startMs, endMs) ?: flowOf(0)
    }

    fun getHighestExpense(startMs: Long, endMs: Long): kotlinx.coroutines.flow.Flow<ExpenseItem?> {
        return database?.expenseDao()?.getHighestExpense(startMs, endMs)?.map { entity ->
            entity?.let { mapEntityToItem(it) }
        } ?: flowOf(null)
    }

    fun getCategoryTotals(startMs: Long, endMs: Long): kotlinx.coroutines.flow.Flow<List<com.sanjaybalanm.smartspend.data.local.CategoryTotal>> {
        return database?.expenseDao()?.getCategoryTotals(startMs, endMs) ?: flowOf(emptyList())
    }

    suspend fun addExpense(
        amount: Double, 
        title: String, 
        category: String,
        dateMs: Long = System.currentTimeMillis(),
        timeStr: String = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()),
        paymentMethod: String = "",
        notes: String = ""
    ): Boolean {
        val finalTitle = title.ifBlank { category.ifBlank { "Expense" } }

        val newExpense = ExpenseEntity(
            title = finalTitle,
            category = category,
            amount = amount,
            date = dateMs,
            time = timeStr,
            paymentMethod = paymentMethod,
            notes = notes,
            source = "MANUAL",
            syncStatus = "PENDING",
            uuid = java.util.UUID.randomUUID().toString()
        )

        // Save to Room IMMEDIATELY
        database?.expenseDao()?.insertExpense(newExpense)

        // Enqueue WorkManager for Background Sync
        val constraints = androidx.work.Constraints.Builder()
            .setRequiredNetworkType(androidx.work.NetworkType.CONNECTED)
            .build()
            
        val syncWorkRequest = androidx.work.OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                java.util.concurrent.TimeUnit.MINUTES.toMillis(15),
                java.util.concurrent.TimeUnit.MILLISECONDS
            )
            .build()
            
        androidx.work.WorkManager.getInstance(appContext).enqueueUniqueWork(
            "ExpenseSync",
            androidx.work.ExistingWorkPolicy.APPEND_OR_REPLACE,
            syncWorkRequest
        )
        
        return true
    }

    suspend fun checkPossibleDuplicate(amount: Double, dateMs: Long, merchant: String): Boolean {
        val duplicate = database?.expenseDao()?.getPossibleDuplicate(amount, dateMs, merchant)
        return duplicate != null
    }

    suspend fun updateExpense(expense: ExpenseItem) {
        val entity = ExpenseEntity(
            id = expense.id,
            title = expense.title,
            category = expense.category,
            amount = expense.amount,
            date = expense.date,
            time = expense.time,
            paymentMethod = expense.paymentMethod,
            notes = expense.notes,
            location = expense.location,
            source = expense.source
        )
        database?.expenseDao()?.updateExpense(entity)
        // Note: Backend sync for update needs to be added to SmartSpendApi later
    }

    suspend fun deleteExpense(id: Int) {
        database?.expenseDao()?.deleteExpense(id)
        // Note: Backend sync for delete needs to be added to SmartSpendApi later
    }

    suspend fun syncDataToCloud(budgetAmount: Double) {
        try {
            // 1. Sync Budget
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            val nowStr = sdf.format(Date())
            
            val calendar = java.util.Calendar.getInstance()
            calendar.set(java.util.Calendar.DAY_OF_MONTH, 1)
            val startStr = sdf.format(calendar.time)
            calendar.set(java.util.Calendar.DAY_OF_MONTH, calendar.getActualMaximum(java.util.Calendar.DAY_OF_MONTH))
            val endStr = sdf.format(calendar.time)

            val budgetDto = BudgetDto(
                amount = budgetAmount,
                period = "monthly",
                start_date = startStr,
                end_date = endStr
            )
            RetrofitClient.api.setBudget(budgetDto)
            println("Successfully synced budget to Cloud!")

            // 2. Sync Offline Expenses
            val cloudExpenses = RetrofitClient.api.getExpenses()
            val localExpenses = database?.expenseDao()?.getAllExpensesSync() ?: emptyList()

            val cloudMatches = cloudExpenses.map { "${it.amount}_${it.merchant}" }

            for (local in localExpenses) {
                if (!cloudMatches.contains("${local.amount}_${local.title}")) {
                    val isoDate = sdf.format(Date(local.date))
                    val dto = ExpenseDto(
                        merchant = local.title, 
                        amount = local.amount, 
                        category_id = local.category,
                        date = isoDate,
                        payment_method = local.paymentMethod,
                        notes = local.notes,
                        location = local.location,
                        source = local.source
                    )
                    try {
                        RetrofitClient.api.createExpense(dto)
                        println("Successfully synced offline expense to Cloud: ${local.title}")
                    } catch (e: Exception) {
                        println("Failed to sync expense: ${e.message}")
                    }
                }
            }
        } catch (e: Exception) {
            println("Failed to sync data to cloud: ${e.message}")
        }
    }
}
