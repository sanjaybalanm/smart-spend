package com.sanjaybalanm.smartspend.ui.screens.ai

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sanjaybalanm.smartspend.data.api.AiHealthScoreResponseDto
import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import com.sanjaybalanm.smartspend.data.ExpenseRepository

sealed class AiUiState {
    object Loading : AiUiState()
    data class Success(val health: AiHealthScoreResponseDto) : AiUiState()
    data class Error(val message: String) : AiUiState()
}

data class ChatMessage(val text: String, val isUser: Boolean)

class AiConsultantViewModel : ViewModel() {
    private val _uiState = MutableStateFlow<AiUiState>(AiUiState.Loading)
    val uiState: StateFlow<AiUiState> = _uiState.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessage>> = _chatMessages.asStateFlow()
    
    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    init {
        viewModelScope.launch {
            ExpenseRepository.financialSummary.collectLatest { summary ->
                if (summary != null) {
                    val localHealth = AiHealthScoreResponseDto(
                        score = summary.financialHealthScore,
                        grade = summary.grade,
                        why = summary.healthWhy,
                        going_well = summary.healthGoingWell,
                        improve = summary.healthImprove,
                        risk_level = summary.riskLevel,
                        risk_reason = summary.riskReason,
                        estimated_month_end_spending = summary.projectedMonthEnd
                    )
                    _uiState.value = AiUiState.Success(localHealth)
                }
            }
        }
        fetchHealthScore()
    }

    fun fetchHealthScore() {
        // AI Enhancement can be requested here if needed, but local data is primary source of truth.
        // For now, we rely strictly on the deterministic Room-based Financial Engine for the Health Card.
    }

    fun askQuestion(question: String) {
        if (question.isBlank()) return
        
        val currentList = _chatMessages.value.toMutableList()
        currentList.add(ChatMessage(question, isUser = true))
        _chatMessages.value = currentList
        
        _isChatLoading.value = true
        
        viewModelScope.launch {
            try {
                val response = RetrofitClient.api.queryAi(
                    com.sanjaybalanm.smartspend.data.api.AiQueryRequestDto(question)
                )
                val updatedList = _chatMessages.value.toMutableList()
                updatedList.add(ChatMessage(response.answer, isUser = false))
                _chatMessages.value = updatedList
            } catch (e: Exception) {
                val summary = ExpenseRepository.financialSummary.value
                val localAnswer = if (summary != null) {
                    val q = question.lowercase()
                    when {
                        q.contains("budget") && q.contains("remaining") -> "You have ₹${summary.remainingBudget.toInt()} remaining from your ₹${summary.monthlyBudget.toInt()} budget."
                        q.contains("spend today") || q.contains("can i spend") -> "You have ₹${summary.remainingBudget.toInt()} remaining across ${summary.daysRemaining} days, giving you a safe daily limit of approximately ₹${summary.safeDailySpending.toInt()}."
                        q.contains("how much") && q.contains("spend") -> "You have spent ₹${summary.totalSpent.toInt()} so far this month."
                        q.contains("overspend") -> if (summary.totalSpent > summary.monthlyBudget) "Yes, you have overspent by ₹${(summary.totalSpent - summary.monthlyBudget).toInt()}." else "No, you are currently ₹${summary.remainingBudget.toInt()} under budget."
                        q.contains("spending most") || q.contains("where am i") -> "SmartSpend Local Analysis: Based on your local data, you've spent ₹${summary.totalSpent.toInt()} this month. Check your Analytics screen to see your top category."
                        else -> "SmartSpend Local Analysis: I'm currently offline, but based on your local data you've spent ₹${summary.totalSpent.toInt()} out of your ₹${summary.monthlyBudget.toInt()} budget. Connect to the internet for detailed AI insights!"
                    }
                } else {
                    "SmartSpend Local Analysis: I'm currently offline and loading your local data."
                }
                
                val updatedList = _chatMessages.value.toMutableList()
                updatedList.add(ChatMessage(localAnswer, isUser = false))
                _chatMessages.value = updatedList
            } finally {
                _isChatLoading.value = false
            }
        }
    }
}
