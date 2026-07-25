package com.sanjaybalanm.smartspend.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.ExpenseItem
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel : ViewModel() {
    
    val expenses: StateFlow<List<ExpenseItem>> = ExpenseRepository.expenses

    val totalSpent: StateFlow<Double> = ExpenseRepository.expenses
        .map { list -> list.sumOf { it.amount } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0.0
        )

    private val _budgetLimit = kotlinx.coroutines.flow.MutableStateFlow(15000.0)
    val budgetLimit: StateFlow<Double> = _budgetLimit.asStateFlow()

    fun setBudget(newBudget: Double) {
        _budgetLimit.value = newBudget
    }

    val budgetProgress: StateFlow<Float> = kotlinx.coroutines.flow.combine(totalSpent, budgetLimit) { spent, limit ->
        if (limit > 0) (spent / limit).toFloat().coerceIn(0f, 1f) else 0f
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    private val _aiInsight = kotlinx.coroutines.flow.MutableStateFlow("Tap 'Generate Insight ✨' to analyze your spending.")
    val aiInsight: StateFlow<String> = _aiInsight.asStateFlow()

    private val _isInsightLoading = kotlinx.coroutines.flow.MutableStateFlow(false)
    val isInsightLoading: StateFlow<Boolean> = _isInsightLoading.asStateFlow()

    fun generateInsight() {
        if (_isInsightLoading.value) return
        _isInsightLoading.value = true
        viewModelScope.launch {
            val expenseList = expenses.value
            if (expenseList.isEmpty()) {
                _aiInsight.value = "You have no expenses yet to analyze!"
            } else {
                val data = expenseList.take(20).joinToString(", ") { "${it.title}: ₹${it.amount}" }
                val insight = com.sanjaybalanm.smartspend.util.GeminiHelper.generateInsight(data)
                _aiInsight.value = insight
            }
            _isInsightLoading.value = false
        }
    }
}
