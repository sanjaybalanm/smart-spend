package com.sanjaybalanm.smartspend.ui.screens.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import com.sanjaybalanm.smartspend.util.GeminiHelper
import kotlinx.coroutines.launch

class AddExpenseViewModel : ViewModel() {
    
    fun saveExpense(
        amountStr: String, 
        title: String, 
        category: String, 
        dateMs: Long,
        timeStr: String,
        paymentMethod: String,
        notes: String,
        onComplete: (Boolean, Boolean) -> Unit
    ) {
        val amount = amountStr.toDoubleOrNull()
        if (amount == null || amount <= 0) {
            onComplete(false, false) // Invalid amount
            return
        }
        
        viewModelScope.launch {
            val finalCategory = if (category.isBlank() && title.isNotBlank()) {
                GeminiHelper.categorizeExpense(title)
            } else {
                category
            }
            
            val syncSuccess = ExpenseRepository.addExpense(
                amount = amount, 
                title = title, 
                category = finalCategory,
                dateMs = dateMs,
                timeStr = timeStr,
                paymentMethod = paymentMethod,
                notes = notes
            )
            onComplete(true, syncSuccess)
        }
    }

    suspend fun checkDuplicate(amountStr: String, dateMs: Long, merchant: String): Boolean {
        val amount = amountStr.toDoubleOrNull() ?: 0.0
        if (amount == 0.0) return false
        return ExpenseRepository.checkPossibleDuplicate(amount, dateMs, merchant)
    }
}
