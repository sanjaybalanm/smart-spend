package com.sanjaybalanm.smartspend.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sanjaybalanm.smartspend.data.local.SmartSpendDatabase
import com.sanjaybalanm.smartspend.data.api.RetrofitClient
import com.sanjaybalanm.smartspend.data.api.ExpenseDto
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = SmartSpendDatabase.getDatabase(applicationContext)
        val pendingExpenses = database.expenseDao().getPendingExpenses()

        if (pendingExpenses.isEmpty()) {
            return Result.success()
        }

        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")

        var allSuccess = true

        for (expense in pendingExpenses) {
            val isoDate = sdf.format(Date(expense.date))
            val dto = ExpenseDto(
                merchant = expense.title,
                amount = expense.amount,
                category_id = expense.category,
                date = isoDate,
                payment_method = expense.paymentMethod,
                notes = expense.notes,
                location = expense.location,
                source = expense.source,
                client_id = expense.uuid
            )
            
            try {
                RetrofitClient.api.createExpense(dto)
                database.expenseDao().updateSyncStatus(expense.uuid, "SYNCED")
            } catch (e: Exception) {
                e.printStackTrace()
                allSuccess = false
            }
        }

        return if (allSuccess) Result.success() else Result.retry()
    }
}
