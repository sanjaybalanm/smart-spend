package com.sanjaybalanm.smartspend.data.api

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

// Data Transfer Objects for Retrofit
data class ExpenseDto(
    val title: String,
    val amount: Double,
    val category_id: Int = 1 // Simplified for now
)

data class ExpenseResponseDto(
    val id: Int,
    val title: String,
    val amount: Double,
    val category_id: Int,
    val date: String
)

interface SmartSpendApi {
    @GET("/expenses")
    suspend fun getExpenses(): List<ExpenseResponseDto>

    @POST("/expenses")
    suspend fun createExpense(@Body expense: ExpenseDto): ExpenseResponseDto
}

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2:8000" // Android Emulator localhost alias

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = HttpLoggingInterceptor.Level.BODY
    }

    private val client = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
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
