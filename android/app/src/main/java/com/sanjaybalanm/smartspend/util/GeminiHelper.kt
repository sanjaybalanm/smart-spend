package com.sanjaybalanm.smartspend.util

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object GeminiHelper {
    private const val API_KEY = "YOUR_API_KEY_HERE"
    private const val URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$API_KEY"
    private val client = OkHttpClient()

    suspend fun categorizeExpense(title: String): String = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JSONObject().apply {
                put("contents", org.json.JSONArray().put(JSONObject().apply {
                    put("parts", org.json.JSONArray().put(JSONObject().apply {
                        put("text", "Categorize the following expense into one of these categories: Food, Transport, Shopping, Education, or Other. Return ONLY the category name. Expense: $title")
                    }))
                }))
            }

            val request = Request.Builder()
                .url(URL)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseData = response.body?.string()
                val jsonResponse = JSONObject(responseData ?: "")
                val text = jsonResponse
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                text.trim()
            } else {
                "Other"
            }
        } catch (e: Exception) {
            e.printStackTrace()
            "Other"
        }
    }
    suspend fun generateInsight(expensesData: String): String = withContext(Dispatchers.IO) {
        try {
            val prompt = "You are a smart financial AI. Analyze these recent expenses and provide ONE short, insightful tip (max 2 sentences) to help me save money. Expenses: $expensesData"
            
            val jsonBody = JSONObject().apply {
                put("contents", org.json.JSONArray().put(JSONObject().apply {
                    put("parts", org.json.JSONArray().put(JSONObject().apply {
                        put("text", prompt)
                    }))
                }))
            }

            val request = Request.Builder()
                .url(URL)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseData = response.body?.string()
                val jsonResponse = JSONObject(responseData ?: "")
                val text = jsonResponse
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                text.trim().replace("\n", " ")
            } else {
                "Track your spending carefully to save more."
            }
        } catch (e: Exception) {
            e.printStackTrace()
            "Track your spending carefully to save more."
        }
    }

    suspend fun analyzeReceiptImage(base64Image: String): Pair<String, Double>? = withContext(Dispatchers.IO) {
        try {
            val jsonBody = JSONObject().apply {
                put("contents", org.json.JSONArray().put(JSONObject().apply {
                    put("parts", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", "Extract the Merchant Name and Total Amount from this receipt. Return ONLY valid JSON exactly in this format without markdown: {\"title\": \"Merchant Name\", \"amount\": 12.34}")
                        })
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64Image)
                            })
                        })
                    })
                }))
            }

            val request = Request.Builder()
                .url(URL)
                .post(jsonBody.toString().toRequestBody("application/json".toMediaType()))
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val responseData = response.body?.string()
                val jsonResponse = JSONObject(responseData ?: "")
                var text = jsonResponse
                    .getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                
                text = text.replace("```json", "").replace("```", "").trim()
                val resultObj = JSONObject(text)
                val title = resultObj.optString("title", "Unknown Receipt")
                val amount = resultObj.optDouble("amount", 0.0)
                Pair(title, amount)
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
