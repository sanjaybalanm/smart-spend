package com.sanjaybalanm.smartspend.ui.screens.ai

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.api.PurchaseCheckRequestDto
import com.sanjaybalanm.smartspend.data.api.PurchaseCheckResponseDto
import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import com.sanjaybalanm.smartspend.data.local.PurchaseCheckEntity
import com.sanjaybalanm.smartspend.data.local.SmartSpendDatabase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import com.sanjaybalanm.smartspend.data.ExpenseRepository
import com.sanjaybalanm.smartspend.data.FinancialEngine
import java.util.Calendar

class PurchaseAdvisorViewModel(application: Application) : AndroidViewModel(application) {

    private val db = SmartSpendDatabase.getDatabase(application)
    private val dao = db.purchaseCheckDao()

    val history = dao.getAllPurchaseChecks()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _result = MutableStateFlow<PurchaseCheckResponseDto?>(null)
    val result: StateFlow<PurchaseCheckResponseDto?> = _result.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun checkPurchase(productName: String, priceText: String, category: String) {
        val price = priceText.toDoubleOrNull()
        if (productName.isBlank()) {
            _error.value = "Product name cannot be empty."
            return
        }
        if (price == null || price <= 0) {
            _error.value = "Please enter a valid price greater than 0."
            return
        }

        _error.value = null
        _isLoading.value = true
        _result.value = null

        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.checkPurchase(
                    PurchaseCheckRequestDto(
                        product_name = productName,
                        price = price,
                        category = category.ifBlank { null }
                    )
                )
                
                // Save to history
                dao.insertPurchaseCheck(
                    PurchaseCheckEntity(
                        productName = productName,
                        price = price,
                        decision = response.decision
                    )
                )

                _result.value = response
            } catch (e: Exception) {
                // FALLBACK: Offline or Backend down
                val fallbackResponse = calculateOfflineFallback(productName, price)
                _result.value = fallbackResponse
                if (fallbackResponse == null) {
                    _error.value = "Could not calculate purchase impact. Please try again."
                }
                e.printStackTrace()
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            dao.clearHistory()
        }
    }
    
    fun resetResult() {
        _result.value = null
    }

    private suspend fun calculateOfflineFallback(productName: String, price: Double): PurchaseCheckResponseDto? {
        val summary = ExpenseRepository.financialSummary.value ?: return null
        val result = FinancialEngine.calculatePurchaseImpact(summary, price)
        
        return PurchaseCheckResponseDto(
            decision = result.decision,
            current_budget = result.currentBudget,
            current_spending = result.currentSpending,
            remaining = result.remainingBudget,
            purchase_price = result.purchasePrice,
            remaining_after_purchase = result.remainingAfterPurchase,
            projected_month_end_spending = result.projectedMonthEnd,
            financial_health = result.riskLevel,
            ai_explanation = result.reason,
            saving_recommendations = result.savingRecommendations,
            saving_plan = null
        )
    }
}
