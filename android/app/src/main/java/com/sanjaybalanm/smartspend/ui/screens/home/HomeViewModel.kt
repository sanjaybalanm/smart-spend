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

    val budgetLimit: StateFlow<Double> = ExpenseRepository.budgetLimit

    init {
        viewModelScope.launch {
            try {
                val progress = com.sanjaybalanm.smartspend.data.api.RetrofitClient.api.getBudgetProgress()
                if (progress.budget_limit > 0) {
                    ExpenseRepository.setBudget(progress.budget_limit)
                }
            } catch (e: Exception) {
                println("Failed to fetch budget progress: ${e.message}")
            }
            // Trigger an initial sync of offline expenses and current budget
            ExpenseRepository.syncDataToCloud(budgetLimit.value)
        }
    }

    fun setBudget(newBudget: Double) {
        ExpenseRepository.setBudget(newBudget)
    }

    val budgetProgress: StateFlow<Float> = ExpenseRepository.financialSummary.map { summary ->
        summary?.let {
            if (it.monthlyBudget > 0) (it.totalSpent / it.monthlyBudget).toFloat().coerceIn(0f, 1f) else 0f
        } ?: 0f
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0f
    )

    val safeDailySpending: StateFlow<Double> = ExpenseRepository.financialSummary.map { summary ->
        summary?.safeDailySpending ?: 0.0
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0.0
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

    fun deleteExpense(id: Int) {
        viewModelScope.launch {
            ExpenseRepository.deleteExpense(id)
        }
    }
}
