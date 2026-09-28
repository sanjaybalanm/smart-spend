package com.sanjaybalanm.smartspend.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import com.sanjaybalanm.smartspend.BuildConfig

// Data Transfer Objects for Retrofit
data class BudgetDto(
    val amount: Double,
    val period: String,
    val start_date: String,
    val end_date: String
)

data class BudgetResponseDto(
    val id: String,
    val amount: Double,
    val period: String,
    val start_date: String,
    val end_date: String
)

data class BudgetProgressResponseDto(
    val total_spent: Double,
    val budget_limit: Double,
    val percentage: Double,
    val remaining: Double,
    val month: String,
    val year: Int
)

data class PurchaseCheckRequestDto(
    val product_name: String,
    val price: Double,
    val category: String? = null
)

data class SavingRecommendationDto(
    val category: String,
    val amount_to_save: Double
)

data class SavingPlanDto(
    val daily: Double,
    val weekly: Double,
    val estimated_weeks: Int
)

data class PurchaseCheckResponseDto(
    val decision: String,
    val current_budget: Double,
    val current_spending: Double,
    val remaining: Double,
    val purchase_price: Double,
    val remaining_after_purchase: Double,
    val projected_month_end_spending: Double,
    val financial_health: String,
    val ai_explanation: String,
    val saving_recommendations: List<SavingRecommendationDto>,
    val saving_plan: SavingPlanDto?
)

data class ExpenseDto(
    val merchant: String,
    val amount: Double,
    val category_id: String,
    val date: String,
    val payment_method: String,
    val notes: String,
    val location: String,
    val source: String,
    val client_id: String? = null
)

data class ExpenseResponseDto(
    val id: String,
    val merchant: String?,
    val amount: Double,
    val category_id: String,
    val date: String?,
    val payment_method: String?,
    val notes: String?,
    val location: String?,
    val source: String?
)

interface SmartSpendApi {
    @GET("/expenses")
    suspend fun getExpenses(): List<ExpenseResponseDto>

    @POST("/expenses")
    suspend fun createExpense(@Body expense: ExpenseDto): ExpenseResponseDto
    
    @POST("/ai/categorize")
    suspend fun categorizeReceipt(@Body receiptData: ReceiptDataDto): AiReceiptResponseDto
    
    @GET("/ai/health")
    suspend fun getHealthScore(): AiHealthScoreResponseDto
    
    @GET("/ai/spending-analysis")
    suspend fun getSpendingAnalysis(): AiSpendingAnalysisResponseDto
    
    @GET("/ai/saving-recommendations")
    suspend fun getSavingRecommendations(): AiSavingRecommendationsResponseDto
    
    @GET("/ai/summary/{period}")
    suspend fun getSummary(@retrofit2.http.Path("period") period: String): AiSummaryResponseDto
    
    @GET("/ai/daily-insight")
    suspend fun getDailyInsight(): AiInsightResponseDto
    
    @POST("/ai/query")
    suspend fun queryAi(@Body request: AiQueryRequestDto): AiQueryResponseDto
    
    @POST("/budgets/")
    suspend fun setBudget(@Body budget: BudgetDto): BudgetResponseDto
    
    @GET("/budgets/progress")
    suspend fun getBudgetProgress(): BudgetProgressResponseDto
    
    @POST("/ai/purchase-advisor")
    suspend fun checkPurchase(@Body request: PurchaseCheckRequestDto): PurchaseCheckResponseDto
}

data class ReceiptDataDto(
    val merchant: String,
    val amount: Double,
    val items: String
)

data class AiReceiptResponseDto(
    val category: String,
    val confidence: Double,
    val reason: String
)

data class AiHealthScoreResponseDto(
    val score: Int,
    val grade: String,
    val why: String,
    val going_well: String,
    val improve: String,
    val risk_level: String,
    val risk_reason: String,
    val estimated_month_end_spending: Double
)

data class AiSpendingAnalysisResponseDto(
    val summary: String,
    val recommendations: List<String>,
    val risk: String
)

data class AiSavingRecommendationDto(
    val category: String,
    val current_amount: Double,
    val suggested_amount: Double,
    val potential_saving: Double
)

data class AiSavingRecommendationsResponseDto(
    val recommendations: List<AiSavingRecommendationDto>,
    val total_potential_saving: Double
)

data class AiSummaryResponseDto(
    val summary: String,
    val top_category: String,
    val highest_expense: Double,
    val budget_usage_percent: Double,
    val recommendation: String,
    val potential_savings: Double
)

data class AiQueryRequestDto(
    val question: String
)

data class AiQueryResponseDto(
    val answer: String
)

data class AiInsightResponseDto(
    val insight: String
)

object RetrofitClient {
    private val BASE_URL = BuildConfig.API_BASE_URL

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .connectTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .writeTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
        .build()

    val api: SmartSpendApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SmartSpendApi::class.java)
    }
}
