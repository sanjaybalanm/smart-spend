package com.sanjaybalanm.smartspend.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import com.sanjaybalanm.smartspend.data.api.ReceiptDataDto

object GeminiHelper {
    
    // Categorize a manual expense
    suspend fun categorizeExpense(title: String): String = withContext(Dispatchers.IO) {
        try {
            val dto = ReceiptDataDto(merchant = title, amount = 0.0, items = title)
            val response = RetrofitClient.api.categorizeReceipt(dto)
            response.category
        } catch (e: Exception) {
            e.printStackTrace()
            "Others"
        }
    }

    suspend fun generateInsight(expensesData: String): String = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitClient.api.getDailyInsight()
            response.insight
        } catch (e: Exception) {
            e.printStackTrace()
            "Track your spending carefully to save more."
        }
    }

    // Now uses the backend
    suspend fun analyzeReceiptData(merchant: String, amount: Double, items: String): com.sanjaybalanm.smartspend.data.api.AiReceiptResponseDto? = withContext(Dispatchers.IO) {
        try {
            val dto = ReceiptDataDto(merchant, amount, items)
            RetrofitClient.api.categorizeReceipt(dto)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
