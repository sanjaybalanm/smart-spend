package com.sanjaybalanm.smartspend.ui.screens.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import com.sanjaybalanm.smartspend.util.GeminiHelper
import kotlinx.coroutines.launch

class AddExpenseViewModel : ViewModel() {
    
    fun saveExpense(amountStr: String, title: String, category: String, onComplete: (Boolean, Boolean) -> Unit) {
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
            
            val syncSuccess = ExpenseRepository.addExpense(amount, title, finalCategory)
            onComplete(true, syncSuccess)
        }
    }
}
