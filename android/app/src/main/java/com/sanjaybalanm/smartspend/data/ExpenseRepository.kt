package com.sanjaybalanm.smartspend.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import com.sanjaybalanm.smartspend.data.api.ExpenseDto

// Shared Data Model
data class ExpenseItem(
    val id: Int, 
    val title: String, 
    val amount: Double, 
    val icon: ImageVector, 
    val date: String
)

object ExpenseRepository {
    private val _expenses = MutableStateFlow<List<ExpenseItem>>(emptyList())
    val expenses: StateFlow<List<ExpenseItem>> = _expenses.asStateFlow()

    private var currentId = 1
    private val scope = CoroutineScope(Dispatchers.IO)

    suspend fun addExpense(amount: Double, title: String, category: String): Boolean {
        val icon = when (category.lowercase()) {
            "food" -> Icons.Default.ShoppingCart
            "transport" -> Icons.Default.LocationOn
            "shopping" -> Icons.Default.ShoppingCart
            else -> Icons.Default.Star
        }
        
        val dateString = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()).format(Date())

        val newExpense = ExpenseItem(
            id = currentId++,
            title = title.ifBlank { category.ifBlank { "Expense" } },
            amount = amount,
            icon = icon,
            date = dateString
        )

        val currentList = _expenses.value.toMutableList()
        currentList.add(0, newExpense) // Add to top of list instantly for UI
        _expenses.value = currentList

        // Phase 6: Cloud Sync
        return try {
            val dto = ExpenseDto(title = newExpense.title, amount = newExpense.amount)
            RetrofitClient.api.createExpense(dto)
            println("Successfully synced expense to Cloud!")
            true
        } catch (e: Exception) {
            println("Failed to sync to cloud: ${e.message}")
            false
        }
    }
}
